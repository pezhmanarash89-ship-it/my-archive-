package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.backup.BackupManager
import com.example.data.local.MyArchiveDatabase
import com.example.data.preferences.PreferencesManager
import com.example.data.repository.ArchiveRepository
import com.example.data.storage.AttachmentStorageManager
import com.example.domain.model.CategoryDeleteAction
import com.example.domain.model.CustomFieldType
import com.example.domain.model.SearchFilter
import com.example.domain.model.SearchResultItem
import com.example.domain.model.TransactionType
import com.example.util.JalaliCalendar
import com.example.util.PinSecurityHelper
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ArchiveCoreTest {

    private lateinit var context: Context
    private lateinit var db: MyArchiveDatabase
    private lateinit var storage: AttachmentStorageManager
    private lateinit var prefs: PreferencesManager
    private lateinit var repo: ArchiveRepository
    private lateinit var backupManager: BackupManager

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, MyArchiveDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        storage = AttachmentStorageManager(context)
        storage.attachmentsRoot.deleteRecursively()
        storage.attachmentsRoot.mkdirs()
        prefs = PreferencesManager(context)
        repo = ArchiveRepository(db, storage)
        backupManager = BackupManager(context, db, storage, prefs)
    }

    @After
    fun tearDown() {
        db.close()
        storage.attachmentsRoot.deleteRecursively()
    }

    @Test
    fun `unlimited nested categories and cycle prevention and safe move`() = runTest {
        val carId = repo.createCategory("خودرو", null)
        val expensesId = repo.createCategory("هزینه‌ها", carId)
        val repairsId = repo.createCategory("تعمیرات", expensesId)
        val engineId = repo.createCategory("موتور", repairsId)
        val deepId = repo.createCategory("سرسیلندر", engineId)

        val breadcrumbs = repo.getBreadcrumbs(deepId)
        assertEquals(5, breadcrumbs.size)
        assertEquals(listOf("خودرو", "هزینه‌ها", "تعمیرات", "موتور", "سرسیلندر"), breadcrumbs.map { it.name })

        // Cycle prevention: moving parent into its own descendant must fail
        val cycleAttempt = repo.moveCategory(carId, deepId)
        assertTrue(cycleAttempt.isFailure)

        // Valid move: move engineId directly under carId
        val validMove = repo.moveCategory(engineId, carId)
        assertTrue(validMove.isSuccess)
        val updatedCrumbs = repo.getBreadcrumbs(deepId)
        assertEquals(listOf("خودرو", "موتور", "سرسیلندر"), updatedCrumbs.map { it.name })

        // Descendants include moved subtree
        val descendants = repo.getDescendantCategoryIds(carId)
        assertTrue(descendants.containsAll(listOf(carId, expensesId, repairsId, engineId, deepId)))

        // Safe delete preserves records by moving them to parent
        val recId = repo.saveRecord(null, engineId, "فاکتور تعمیر سرسیلندر", "", null, null, false, emptyMap(), emptySet())
        repo.deleteCategorySafely(engineId, CategoryDeleteAction.MOVE_TO_PARENT)
        val movedRecord = repo.getRecordById(recId)
        assertNotNull(movedRecord)
        assertEquals(carId, movedRecord?.categoryId)
    }

    @Test
    fun `record creation editing and custom field persistence across definition changes`() = runTest {
        val catId = repo.createCategory("خودرو", null)
        val modelFieldId = repo.saveCustomFieldDefinition(
            id = null,
            categoryId = catId,
            name = "مدل",
            fieldType = CustomFieldType.SHORT_TEXT,
            options = emptyList(),
            defaultValue = "",
            isRequired = true
        )
        val yearFieldId = repo.saveCustomFieldDefinition(
            id = null,
            categoryId = catId,
            name = "سال ساخت",
            fieldType = CustomFieldType.INTEGER,
            options = emptyList(),
            defaultValue = "1403",
            isRequired = false
        )

        val recId = repo.saveRecord(
            recordId = null,
            categoryId = catId,
            title = "شاهین پلاس",
            description = "سند خودرو شخصی",
            eventDate = null,
            monetaryAmount = 950_000_000L,
            isFavorite = true,
            customFieldValues = mapOf(modelFieldId to "شاهین اتومات", yearFieldId to "1404"),
            tagIds = emptySet()
        )

        // Edit record & rename custom field definition; existing values must remain intact
        repo.saveCustomFieldDefinition(
            id = modelFieldId,
            categoryId = catId,
            name = "تیپ خودرو",
            fieldType = CustomFieldType.LONG_TEXT,
            options = emptyList(),
            defaultValue = "",
            isRequired = true
        )
        repo.saveRecord(
            recordId = recId,
            categoryId = catId,
            title = "شاهین پلاس سفید",
            description = "به‌روزرسانی توضیحات",
            eventDate = null,
            monetaryAmount = 960_000_000L,
            isFavorite = true,
            customFieldValues = mapOf(modelFieldId to "شاهین اتومات", yearFieldId to "1404"),
            tagIds = emptySet()
        )

        val loaded = repo.getRecordById(recId)!!
        assertEquals("شاهین پلاس سفید", loaded.title)
        assertEquals(960_000_000L, loaded.monetaryAmount)

        val values = repo.getFieldValuesForRecordSync(recId).associateBy { it.fieldDefinitionId }
        assertEquals("شاهین اتومات", values[modelFieldId]?.value)
        assertEquals("1404", values[yearFieldId]?.value)
    }

    @Test
    fun `image and document attachment persistence`() = runTest {
        val catId = repo.createCategory("اسناد", null)
        val recId = repo.saveRecord(null, catId, "بیمه‌نامه", "", null, null, false, emptyMap(), emptySet())

        val tempImg = File(context.cacheDir, "test_photo.jpg").apply {
            writeBytes(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xD9.toByte()))
        }
        val tempDoc = File(context.cacheDir, "contract.pdf").apply {
            writeText("%PDF-1.4 test document")
        }

        val imgAttId = repo.addAttachmentFromFile(recId, null, tempImg, "insurance_card.jpg", "image/jpeg")
        val docAttId = repo.addAttachmentFromFile(recId, null, tempDoc, "contract.pdf", "application/pdf")

        val attachments = repo.observeAttachmentsForRecord(recId).first()
        assertEquals(2, attachments.size)
        val imgAtt = attachments.first { it.id == imgAttId }
        val docAtt = attachments.first { it.id == docAttId }

        assertTrue(storage.resolveFile(imgAtt.storedRelativePath).exists())
        assertTrue(storage.resolveFile(docAtt.storedRelativePath).exists())

        tempImg.delete()
        tempDoc.delete()
    }

    @Test
    fun `financial integer calculations and net balance accuracy`() = runTest {
        repo.saveTransaction(null, "فروش پروژه", "", 15_000_000L, TransactionType.INCOME, 1700000000000L, "فروش", "کارت بانکی", emptySet())
        repo.saveTransaction(null, "پاداش", "", 2_500_000L, TransactionType.INCOME, 1700000000000L, "حقوق", "انتقال وجه", emptySet())
        repo.saveTransaction(null, "تعمیر خودرو", "", 4_250_000L, TransactionType.EXPENSE, 1700000000000L, "تعمیرات", "کارت بانکی", emptySet())

        val totalIncome = repo.totalIncome.first()
        val totalExpense = repo.totalExpense.first()
        assertEquals(17_500_000L, totalIncome)
        assertEquals(4_250_000L, totalExpense)
        assertEquals(13_250_000L, totalIncome - totalExpense)
    }

    @Test
    fun `many to many record links deduplication and unlinking`() = runTest {
        val a = repo.saveRecord(null, null, "فاکتور تعمیر", "", null, null, false, emptyMap(), emptySet())
        val b = repo.saveRecord(null, null, "خودرو شاهین", "", null, null, false, emptyMap(), emptySet())
        val c = repo.saveRecord(null, null, "بیمه بدنه", "", null, null, false, emptyMap(), emptySet())

        repo.linkRecords(a, b)
        repo.linkRecords(b, a) // duplicate in reverse order must be ignored
        repo.linkRecords(a, c)

        val linkedToA = repo.observeLinkedRecords(a).first()
        assertEquals(2, linkedToA.size)
        val linkedToB = repo.observeLinkedRecords(b).first()
        assertEquals(1, linkedToB.size)
        assertEquals(a, linkedToB.first().id)

        repo.unlinkRecords(a, b)
        assertEquals(1, repo.observeLinkedRecords(a).first().size)
    }

    @Test
    fun `global search across records custom fields tags and transactions`() = runTest {
        val catId = repo.createCategory("املاک", null)
        val fieldId = repo.saveCustomFieldDefinition(null, catId, "پلاک ثبتی", CustomFieldType.SHORT_TEXT, emptyList(), "", false)
        val tagId = repo.createTag("مهم", 0xFF263D58L).getOrThrow()

        repo.saveRecord(
            recordId = null,
            categoryId = catId,
            title = "سند آپارتمان سعادت‌آباد",
            description = "سند تک‌برگ",
            eventDate = null,
            monetaryAmount = null,
            isFavorite = false,
            customFieldValues = mapOf(fieldId to "۴۵۸۹-ب"),
            tagIds = setOf(tagId)
        )
        repo.saveTransaction(null, "پرداخت مالیات ملک", "مرتبط با ۴۵۸۹-ب", 3_000_000L, TransactionType.EXPENSE, System.currentTimeMillis(), "مالیات", "کارت بانکی", emptySet())

        val byFieldValue = repo.searchGlobal(SearchFilter(query = "۴۵۸۹-ب"))
        assertEquals(2, byFieldValue.size)
        assertTrue(byFieldValue.any { it is SearchResultItem.RecordMatch })
        assertTrue(byFieldValue.any { it is SearchResultItem.TransactionMatch })

        val byTagName = repo.searchGlobal(SearchFilter(query = "مهم", includeTransactions = false))
        assertEquals(1, byTagName.size)
    }

    @Test
    fun `backup creation restoration and corrupted backup safety`() = runTest {
        val catId = repo.createCategory("پروژه‌ها", null)
        val tagId = repo.createTag("تکمیل‌شده", 0xFF1B7A4AL).getOrThrow()
        val recId = repo.saveRecord(null, catId, "قرارداد شرکت", "نسخه نهایی", null, 50_000_000L, true, emptyMap(), setOf(tagId))
        repo.saveTransaction(null, "پیش‌پرداخت قرارداد", "", 20_000_000L, TransactionType.INCOME, System.currentTimeMillis(), "فروش", "انتقال وجه", setOf(recId))

        val doc = File(context.cacheDir, "agreement.txt").apply { writeText("Contract content UTF-8") }
        repo.addAttachmentFromFile(recId, null, doc, "agreement.txt", "text/plain")
        doc.delete()

        val zipFile = File(context.cacheDir, "test_backup.zip")
        val summary = backupManager.createBackupToFile(zipFile, password = "secret123")
        assertTrue(zipFile.exists())
        assertTrue(summary.isEncrypted)
        assertEquals(1, summary.recordCount)
        assertEquals(1, summary.attachmentCount)

        // Wrong password check
        val wrongPwdInspect = backupManager.inspectBackupFile(zipFile, "wrong")
        assertTrue(wrongPwdInspect is BackupManager.InspectResult.Invalid)

        // Valid inspect
        val validInspect = backupManager.inspectBackupFile(zipFile, "secret123")
        assertTrue(validInspect is BackupManager.InspectResult.Valid)

        // Wipe DB and attachments, then restore
        db.clearAllTables()
        storage.attachmentsRoot.deleteRecursively()
        storage.attachmentsRoot.mkdirs()

        val restoreResult = backupManager.restoreBackupFromFile(zipFile, "secret123")
        assertTrue(restoreResult is BackupManager.RestoreResult.Success)
        assertEquals(1, (restoreResult as BackupManager.RestoreResult.Success).verifiedAttachments)

        // Verify restored data & attachment file
        val restoredRecords = repo.allActiveRecords.first()
        assertEquals(1, restoredRecords.size)
        assertEquals("قرارداد شرکت", restoredRecords.first().title)
        val restoredAttachments = repo.observeAttachmentsForRecord(restoredRecords.first().id).first()
        assertEquals(1, restoredAttachments.size)
        assertTrue(storage.resolveFile(restoredAttachments.first().storedRelativePath).exists())

        // Corrupted backup must NOT destroy existing database
        val corruptZip = File(context.cacheDir, "corrupt.zip").apply { writeText("not a valid zip archive") }
        val corruptRestore = backupManager.restoreBackupFromFile(corruptZip, null)
        assertTrue(corruptRestore is BackupManager.RestoreResult.Failure)
        assertEquals(1, repo.allActiveRecords.first().size)

        zipFile.delete()
        corruptZip.delete()
    }

    @Test
    fun `file backed database persists across reopen`() = runTest {
        val dbName = "restart_persistence_test.db"
        context.deleteDatabase(dbName)
        val db1 = Room.databaseBuilder(context, MyArchiveDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .build()
        val repo1 = ArchiveRepository(db1, storage)
        val catId = repo1.createCategory("بایگانی ماندگار", null)
        repo1.saveRecord(null, catId, "رکورد ماندگار", "پس از راه‌اندازی مجدد", null, null, false, emptyMap(), emptySet())
        db1.close()

        val db2 = Room.databaseBuilder(context, MyArchiveDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .build()
        val repo2 = ArchiveRepository(db2, storage)
        val records = repo2.allActiveRecords.first()
        assertEquals(1, records.size)
        assertEquals("رکورد ماندگار", records.first().title)
        db2.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun `jalali calendar conversion and pin hashing`() {
        val jalali = JalaliCalendar.gregorianToJalali(2026, 12, 14)
        assertEquals(1405, jalali.year)
        assertEquals(9, jalali.month)
        assertEquals(23, jalali.day)

        val greg = JalaliCalendar.jalaliToGregorian(1405, 9, 23)
        assertEquals(Triple(2026, 12, 14), greg)
        assertTrue(JalaliCalendar.isJalaliLeapYear(1403))
        assertFalse(JalaliCalendar.isJalaliLeapYear(1404))

        val salt = PinSecurityHelper.generateSalt()
        val hash = PinSecurityHelper.hashPin("1357", salt)
        assertTrue(PinSecurityHelper.verifyPin("1357", hash, salt))
        assertFalse(PinSecurityHelper.verifyPin("9999", hash, salt))
    }
}
