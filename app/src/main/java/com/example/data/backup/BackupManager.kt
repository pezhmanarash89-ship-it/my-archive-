package com.example.data.backup

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import androidx.room.withTransaction
import com.example.data.local.MyArchiveDatabase
import com.example.data.local.entity.AppSettingsEntity
import com.example.data.local.entity.AttachmentEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.CustomFieldDefinitionEntity
import com.example.data.local.entity.CustomFieldValueEntity
import com.example.data.local.entity.FinancialTransactionEntity
import com.example.data.local.entity.RecentSearchEntity
import com.example.data.local.entity.RecordEntity
import com.example.data.local.entity.RecordLinkEntity
import com.example.data.local.entity.RecordTagCrossRef
import com.example.data.local.entity.TagEntity
import com.example.data.local.entity.TransactionRecordLinkEntity
import com.example.data.preferences.PreferencesManager
import com.example.data.storage.AttachmentStorageManager
import com.example.domain.model.AppPreferences
import com.example.domain.model.BackupSummary
import com.example.domain.model.CurrencyUnit
import com.example.domain.model.NumeralMode
import com.example.domain.model.PersianDateFormat
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.security.SecureRandom
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

class BackupManager(
    private val context: Context,
    private val database: MyArchiveDatabase,
    private val storageManager: AttachmentStorageManager,
    private val preferencesManager: PreferencesManager
) {
    companion object {
        const val BACKUP_FORMAT_VERSION = 1
        private const val ENTRY_MANIFEST = "manifest.json"
        private const val ENTRY_DATABASE_JSON = "database.json"
        private const val ENTRY_DATABASE_ENC = "database.enc"
        private const val PREFIX_ATTACHMENTS = "attachments/"
        private const val PBKDF2_ITERATIONS = 15_000
    }

    sealed class InspectResult {
        data class Valid(val summary: BackupSummary) : InspectResult()
        data class NeedsPassword(val summary: BackupSummary) : InspectResult()
        data class Invalid(val errorMessage: String) : InspectResult()
    }

    sealed class RestoreResult {
        data class Success(val summary: BackupSummary, val verifiedAttachments: Int) : RestoreResult()
        data class Failure(val errorMessage: String) : RestoreResult()
    }

    suspend fun createBackupToUri(
        destinationUri: Uri,
        password: String? = null,
        onProgress: (Float, String) -> Unit = { _, _ -> }
    ): BackupSummary = withContext(Dispatchers.IO) {
        val outputStream = context.contentResolver.openOutputStream(destinationUri)
            ?: throw IllegalStateException("امکان باز کردن مسیر ذخیره‌سازی وجود ندارد")
        outputStream.use { out ->
            val summary = writeBackupToStream(out, password, onProgress)
            val size = queryUriSize(destinationUri)
            summary.copy(fileSizeBytes = size)
        }
    }

    suspend fun createBackupToFile(
        destinationFile: File,
        password: String? = null,
        onProgress: (Float, String) -> Unit = { _, _ -> }
    ): BackupSummary = withContext(Dispatchers.IO) {
        FileOutputStream(destinationFile).use { out ->
            val summary = writeBackupToStream(out, password, onProgress)
            summary.copy(fileSizeBytes = destinationFile.length())
        }
    }

    private suspend fun writeBackupToStream(
        outputStream: OutputStream,
        password: String?,
        onProgress: (Float, String) -> Unit
    ): BackupSummary {
        onProgress(0.1f, "در حال خواندن اطلاعات پایگاه داده...")
        val categories = database.categoryDao().getAllSync()
        val records = database.recordDao().getAllSync()
        val definitions = database.customFieldDao().getAllDefinitionsSync()
        val values = database.customFieldDao().getAllValuesSync()
        val attachments = database.attachmentDao().getAllSync()
        val transactions = database.financeDao().getAllSync()
        val txLinks = database.financeDao().getAllTransactionLinksSync()
        val recordLinks = database.recordDao().getAllLinksSync()
        val tags = database.tagDao().getAllSync()
        val recordTags = database.tagDao().getAllRecordTagsSync()
        val prefs = preferencesManager.getSnapshot()
        val now = System.currentTimeMillis()

        val useEncryption = !password.isNullOrBlank()
        val salt = if (useEncryption) ByteArray(16).also { SecureRandom().nextBytes(it) } else ByteArray(0)
        val secretKey = if (useEncryption) deriveKey(password!!, salt) else null

        onProgress(0.3f, "در حال آماده‌سازی داده‌های ساختاریافته...")
        val dbJson = JSONObject().apply {
            put("categories", JSONArray().apply {
                categories.forEach { c ->
                    put(JSONObject().apply {
                        put("id", c.id)
                        put("parentId", c.parentId ?: JSONObject.NULL)
                        put("name", c.name)
                        put("description", c.description)
                        put("iconName", c.iconName)
                        put("colorHex", c.colorHex)
                        put("sortOrder", c.sortOrder)
                        put("isFavorite", c.isFavorite)
                        put("isArchived", c.isArchived)
                        put("isDeleted", c.isDeleted)
                        put("createdAt", c.createdAt)
                        put("updatedAt", c.updatedAt)
                    })
                }
            })
            put("records", JSONArray().apply {
                records.forEach { r ->
                    put(JSONObject().apply {
                        put("id", r.id)
                        put("categoryId", r.categoryId ?: JSONObject.NULL)
                        put("title", r.title)
                        put("description", r.description)
                        put("eventDate", r.eventDate ?: JSONObject.NULL)
                        put("monetaryAmount", r.monetaryAmount ?: JSONObject.NULL)
                        put("isFavorite", r.isFavorite)
                        put("isArchived", r.isArchived)
                        put("isDeleted", r.isDeleted)
                        put("deletedAt", r.deletedAt ?: JSONObject.NULL)
                        put("createdAt", r.createdAt)
                        put("updatedAt", r.updatedAt)
                    })
                }
            })
            put("customFieldDefinitions", JSONArray().apply {
                definitions.forEach { d ->
                    put(JSONObject().apply {
                        put("id", d.id)
                        put("categoryId", d.categoryId)
                        put("name", d.name)
                        put("fieldType", d.fieldType)
                        put("optionsJson", d.optionsJson)
                        put("defaultValue", d.defaultValue)
                        put("isRequired", d.isRequired)
                        put("sortOrder", d.sortOrder)
                        put("createdAt", d.createdAt)
                        put("updatedAt", d.updatedAt)
                    })
                }
            })
            put("customFieldValues", JSONArray().apply {
                values.forEach { v ->
                    put(JSONObject().apply {
                        put("id", v.id)
                        put("recordId", v.recordId)
                        put("fieldDefinitionId", v.fieldDefinitionId)
                        put("value", v.value)
                        put("updatedAt", v.updatedAt)
                    })
                }
            })
            put("attachments", JSONArray().apply {
                attachments.forEach { a ->
                    put(JSONObject().apply {
                        put("id", a.id)
                        put("recordId", a.recordId ?: JSONObject.NULL)
                        put("transactionId", a.transactionId ?: JSONObject.NULL)
                        put("fileName", a.fileName)
                        put("storedRelativePath", a.storedRelativePath)
                        put("thumbnailRelativePath", a.thumbnailRelativePath ?: JSONObject.NULL)
                        put("mimeType", a.mimeType)
                        put("attachmentType", a.attachmentType)
                        put("fileSizeBytes", a.fileSizeBytes)
                        put("caption", a.caption)
                        put("isDeleted", a.isDeleted)
                        put("createdAt", a.createdAt)
                        put("updatedAt", a.updatedAt)
                    })
                }
            })
            put("financialTransactions", JSONArray().apply {
                transactions.forEach { t ->
                    put(JSONObject().apply {
                        put("id", t.id)
                        put("title", t.title)
                        put("description", t.description)
                        put("amount", t.amount)
                        put("type", t.type)
                        put("transactionDate", t.transactionDate)
                        put("financialCategory", t.financialCategory)
                        put("paymentMethod", t.paymentMethod)
                        put("isDeleted", t.isDeleted)
                        put("deletedAt", t.deletedAt ?: JSONObject.NULL)
                        put("createdAt", t.createdAt)
                        put("updatedAt", t.updatedAt)
                    })
                }
            })
            put("transactionRecordLinks", JSONArray().apply {
                txLinks.forEach { l ->
                    put(JSONObject().apply {
                        put("transactionId", l.transactionId)
                        put("recordId", l.recordId)
                        put("createdAt", l.createdAt)
                    })
                }
            })
            put("recordLinks", JSONArray().apply {
                recordLinks.forEach { l ->
                    put(JSONObject().apply {
                        put("id", l.id)
                        put("sourceRecordId", l.sourceRecordId)
                        put("targetRecordId", l.targetRecordId)
                        put("note", l.note)
                        put("createdAt", l.createdAt)
                    })
                }
            })
            put("tags", JSONArray().apply {
                tags.forEach { t ->
                    put(JSONObject().apply {
                        put("id", t.id)
                        put("name", t.name)
                        put("colorHex", t.colorHex)
                        put("createdAt", t.createdAt)
                    })
                }
            })
            put("recordTags", JSONArray().apply {
                recordTags.forEach { rt ->
                    put(JSONObject().apply {
                        put("recordId", rt.recordId)
                        put("tagId", rt.tagId)
                    })
                }
            })
            put("appSettings", JSONObject().apply {
                put("themeMode", prefs.themeMode.name)
                put("dateFormat", prefs.dateFormat.name)
                put("numeralMode", prefs.numeralMode.name)
                put("currencyUnit", prefs.currencyUnit.name)
                put("customCurrencyLabel", prefs.customCurrencyLabel)
                put("isPinEnabled", prefs.isPinEnabled)
                put("pinHash", prefs.pinHash)
                put("pinSalt", prefs.pinSalt)
                put("isBiometricEnabled", prefs.isBiometricEnabled)
            })
        }

        val manifestJson = JSONObject().apply {
            put("formatVersion", BACKUP_FORMAT_VERSION)
            put("createdAt", now)
            put("categoryCount", categories.size)
            put("recordCount", records.size)
            put("attachmentCount", attachments.size)
            put("transactionCount", transactions.size)
            put("tagCount", tags.size)
            put("isEncrypted", useEncryption)
            if (useEncryption) {
                put("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            }
        }

        ZipOutputStream(BufferedOutputStream(outputStream)).use { zip ->
            zip.putNextEntry(ZipEntry(ENTRY_MANIFEST))
            zip.write(manifestJson.toString(2).toByteArray(Charsets.UTF_8))
            zip.closeEntry()

            onProgress(0.45f, "در حال ذخیره‌سازی اطلاعات در فایل پشتیبان...")
            val dbBytes = dbJson.toString().toByteArray(Charsets.UTF_8)
            if (useEncryption && secretKey != null) {
                zip.putNextEntry(ZipEntry(ENTRY_DATABASE_ENC))
                zip.write(encryptBytes(dbBytes, secretKey))
                zip.closeEntry()
            } else {
                zip.putNextEntry(ZipEntry(ENTRY_DATABASE_JSON))
                zip.write(dbBytes)
                zip.closeEntry()
            }

            // Package all stored files inside attachments directory
            val attachmentFiles = storageManager.attachmentsRoot.walkTopDown()
                .filter { it.isFile }
                .toList()
            val totalFiles = attachmentFiles.size.coerceAtLeast(1)
            attachmentFiles.forEachIndexed { idx, file ->
                val rel = file.relativeTo(storageManager.attachmentsRoot).invariantSeparatorsPath
                onProgress(0.45f + (0.5f * (idx + 1) / totalFiles), "در حال افزودن پیوست‌ها...")
                val bytes = file.readBytes()
                val outBytes = if (useEncryption && secretKey != null) {
                    encryptBytes(bytes, secretKey)
                } else {
                    bytes
                }
                zip.putNextEntry(ZipEntry(PREFIX_ATTACHMENTS + rel))
                zip.write(outBytes)
                zip.closeEntry()
            }
        }
        onProgress(1f, "پشتیبان‌گیری با موفقیت تکمیل شد")

        return BackupSummary(
            formatVersion = BACKUP_FORMAT_VERSION,
            createdAt = now,
            categoryCount = categories.size,
            recordCount = records.size,
            attachmentCount = attachments.size,
            transactionCount = transactions.size,
            tagCount = tags.size,
            isEncrypted = useEncryption,
            fileSizeBytes = 0L
        )
    }

    suspend fun inspectBackupUri(uri: Uri, password: String? = null): InspectResult =
        withContext(Dispatchers.IO) {
            val size = queryUriSize(uri)
            val tempFile = File.createTempFile("inspect_backup_", ".zip", context.cacheDir)
            try {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(tempFile).use { out -> input.copyTo(out) }
                } ?: return@withContext InspectResult.Invalid("امکان خواندن فایل پشتیبان وجود ندارد")
                inspectBackupFile(tempFile, password, size)
            } finally {
                tempFile.delete()
            }
        }

    suspend fun inspectBackupFile(
        file: File,
        password: String? = null,
        overrideSizeBytes: Long? = null
    ): InspectResult = withContext(Dispatchers.IO) {
        if (!file.exists() || file.length() == 0L) {
            return@withContext InspectResult.Invalid("فایل پشتیبان خالی یا نامعتبر است")
        }
        val size = overrideSizeBytes ?: file.length()
        return@withContext runCatching {
            val entries = readZipEntriesMetadata(FileInputStream(file))
            val manifestBytes = entries[ENTRY_MANIFEST]
                ?: return@runCatching InspectResult.Invalid("ساختار فایل پشتیبان نامعتبر است (manifest یافت نشد)")
            val manifest = JSONObject(String(manifestBytes, Charsets.UTF_8))
            val version = manifest.optInt("formatVersion", -1)
            if (version <= 0 || version > BACKUP_FORMAT_VERSION) {
                return@runCatching InspectResult.Invalid("نسخه فایل پشتیبان پشتیبانی نمی‌شود")
            }
            val isEncrypted = manifest.optBoolean("isEncrypted", false)
            val summary = BackupSummary(
                formatVersion = version,
                createdAt = manifest.optLong("createdAt", 0L),
                categoryCount = manifest.optInt("categoryCount", 0),
                recordCount = manifest.optInt("recordCount", 0),
                attachmentCount = manifest.optInt("attachmentCount", 0),
                transactionCount = manifest.optInt("transactionCount", 0),
                tagCount = manifest.optInt("tagCount", 0),
                isEncrypted = isEncrypted,
                fileSizeBytes = size
            )
            if (isEncrypted && password.isNullOrBlank()) {
                return@runCatching InspectResult.NeedsPassword(summary)
            }
            val dbBytes = if (isEncrypted) {
                val enc = entries[ENTRY_DATABASE_ENC]
                    ?: return@runCatching InspectResult.Invalid("داده رمزنگاری‌شده در فایل یافت نشد")
                val saltB64 = manifest.optString("salt", "")
                if (saltB64.isBlank()) {
                    return@runCatching InspectResult.Invalid("اطلاعات رمزنگاری ناقص است")
                }
                val key = deriveKey(password!!, Base64.decode(saltB64, Base64.NO_WRAP))
                runCatching { decryptBytes(enc, key) }.getOrElse {
                    return@runCatching InspectResult.Invalid("رمز عبور فایل پشتیبان نادرست است یا فایل آسیب دیده است")
                }
            } else {
                entries[ENTRY_DATABASE_JSON]
                    ?: return@runCatching InspectResult.Invalid("فایل پایگاه داده در پشتیبان یافت نشد")
            }

            val dbJson = JSONObject(String(dbBytes, Charsets.UTF_8))
            val validationError = validateDatabaseJson(dbJson, entries.keys)
            if (validationError != null) {
                InspectResult.Invalid(validationError)
            } else {
                InspectResult.Valid(summary)
            }
        }.getOrElse {
            InspectResult.Invalid("فایل پشتیبان خراب است یا فرمت ZIP معتبری ندارد")
        }
    }

    suspend fun restoreBackupFromUri(
        uri: Uri,
        password: String? = null,
        onProgress: (Float, String) -> Unit = { _, _ -> }
    ): RestoreResult = withContext(Dispatchers.IO) {
        val tempFile = File.createTempFile("restore_backup_", ".zip", context.cacheDir)
        try {
            onProgress(0.1f, "در حال بارگذاری فایل پشتیبان...")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempFile).use { out -> input.copyTo(out) }
            } ?: return@withContext RestoreResult.Failure("امکان باز کردن فایل پشتیبان وجود ندارد")
            restoreBackupFromFile(tempFile, password, queryUriSize(uri), onProgress)
        } finally {
            tempFile.delete()
        }
    }

    suspend fun restoreBackupFromFile(
        file: File,
        password: String? = null,
        overrideSizeBytes: Long? = null,
        onProgress: (Float, String) -> Unit = { _, _ -> }
    ): RestoreResult = withContext(Dispatchers.IO) {
        val stagingDir = File(context.cacheDir, "restore_staging_${System.currentTimeMillis()}")
        val backupOldDir = File(context.cacheDir, "restore_old_attachments_${System.currentTimeMillis()}")
        try {
            onProgress(0.2f, "در حال اعتبارسنجی یکپارچگی فایل پشتیبان...")
            val entries = readZipEntriesMetadata(FileInputStream(file))
            val manifestBytes = entries[ENTRY_MANIFEST]
                ?: return@withContext RestoreResult.Failure("فایل پشتیبان نامعتبر است")
            val manifest = JSONObject(String(manifestBytes, Charsets.UTF_8))
            val version = manifest.optInt("formatVersion", -1)
            if (version <= 0 || version > BACKUP_FORMAT_VERSION) {
                return@withContext RestoreResult.Failure("نسخه فایل پشتیبان پشتیبانی نمی‌شود")
            }
            val isEncrypted = manifest.optBoolean("isEncrypted", false)
            val secretKey = if (isEncrypted) {
                if (password.isNullOrBlank()) {
                    return@withContext RestoreResult.Failure("برای بازیابی این پشتیبان وارد کردن رمز عبور الزامی است")
                }
                val saltB64 = manifest.optString("salt", "")
                deriveKey(password, Base64.decode(saltB64, Base64.NO_WRAP))
            } else null

            val dbBytes = if (isEncrypted && secretKey != null) {
                val enc = entries[ENTRY_DATABASE_ENC]
                    ?: return@withContext RestoreResult.Failure("داده پایگاه داده در فایل پشتیبان یافت نشد")
                runCatching { decryptBytes(enc, secretKey) }.getOrElse {
                    return@withContext RestoreResult.Failure("رمز عبور اشتباه است یا فایل خراب شده است")
                }
            } else {
                entries[ENTRY_DATABASE_JSON]
                    ?: return@withContext RestoreResult.Failure("فایل database.json یافت نشد")
            }

            val dbJson = JSONObject(String(dbBytes, Charsets.UTF_8))
            val validationError = validateDatabaseJson(dbJson, entries.keys)
            if (validationError != null) {
                return@withContext RestoreResult.Failure(validationError)
            }

            onProgress(0.45f, "در حال آماده‌سازی پیوست‌ها...")
            stagingDir.mkdirs()
            val attachmentEntries = entries.filterKeys { it.startsWith(PREFIX_ATTACHMENTS) }
            attachmentEntries.forEach { (entryName, rawBytes) ->
                val relPath = entryName.removePrefix(PREFIX_ATTACHMENTS)
                if (relPath.isNotBlank() && !relPath.contains("..")) {
                    val outFile = File(stagingDir, relPath)
                    outFile.parentFile?.mkdirs()
                    val decoded = if (isEncrypted && secretKey != null) {
                        decryptBytes(rawBytes, secretKey)
                    } else rawBytes
                    outFile.writeBytes(decoded)
                }
            }

            val categories = parseCategories(dbJson.getJSONArray("categories"))
            val records = parseRecords(dbJson.getJSONArray("records"))
            val definitions = parseDefinitions(dbJson.getJSONArray("customFieldDefinitions"))
            val values = parseValues(dbJson.getJSONArray("customFieldValues"))
            val attachments = parseAttachments(dbJson.getJSONArray("attachments"))
            val transactions = parseTransactions(dbJson.getJSONArray("financialTransactions"))
            val txLinks = parseTxLinks(dbJson.getJSONArray("transactionRecordLinks"))
            val recordLinks = parseRecordLinks(dbJson.getJSONArray("recordLinks"))
            val tags = parseTags(dbJson.getJSONArray("tags"))
            val recordTags = parseRecordTags(dbJson.getJSONArray("recordTags"))
            val settingsObj = dbJson.optJSONObject("appSettings")

            // Verify every active attachment exists in stagingDir before touching live DB
            val activeAttachments = attachments.filter { !it.isDeleted }
            for (att in activeAttachments) {
                val stagedFile = File(stagingDir, att.storedRelativePath)
                if (!stagedFile.exists()) {
                    return@withContext RestoreResult.Failure("پیوست ${att.fileName} در فایل پشتیبان ناقص است")
                }
            }

            onProgress(0.7f, "در حال جایگزینی امن پایگاه داده...")
            database.withTransaction {
                database.customFieldDao().deleteAllValues()
                database.customFieldDao().deleteAllDefinitions()
                database.financeDao().deleteAllTransactionLinks()
                database.recordDao().deleteAllLinks()
                database.tagDao().deleteAllRecordTags()
                database.attachmentDao().deleteAll()
                database.financeDao().deleteAll()
                database.recordDao().deleteAll()
                database.tagDao().deleteAllTags()
                database.categoryDao().deleteAll()
                database.appSettingsDao().deleteAll()

                database.categoryDao().insertAll(categories)
                database.recordDao().insertAll(records)
                database.customFieldDao().insertAllDefinitions(definitions)
                database.customFieldDao().insertAllValues(values)
                database.financeDao().insertAll(transactions)
                database.attachmentDao().insertAll(attachments)
                database.financeDao().insertAllTransactionLinks(txLinks)
                database.recordDao().insertAllLinks(recordLinks)
                database.tagDao().insertAll(tags)
                database.tagDao().insertAllRecordTags(recordTags)

                if (settingsObj != null) {
                    val prefs = parseAppPreferences(settingsObj)
                    database.appSettingsDao().upsertSettings(
                        AppSettingsEntity(
                            id = 1,
                            themeMode = prefs.themeMode.name,
                            dateFormat = prefs.dateFormat.name,
                            numeralMode = prefs.numeralMode.name,
                            currencyUnit = prefs.currencyUnit.name,
                            customCurrencyLabel = prefs.customCurrencyLabel,
                            isPinEnabled = prefs.isPinEnabled,
                            pinHash = prefs.pinHash,
                            pinSalt = prefs.pinSalt,
                            isBiometricEnabled = prefs.isBiometricEnabled
                        )
                    )
                }
            }

            onProgress(0.88f, "در حال انتقال و بررسی پیوست‌ها...")
            val liveAttachmentsDir = storageManager.attachmentsRoot
            if (liveAttachmentsDir.exists()) {
                liveAttachmentsDir.copyRecursively(backupOldDir, overwrite = true)
                liveAttachmentsDir.deleteRecursively()
            }
            liveAttachmentsDir.mkdirs()
            stagingDir.copyRecursively(liveAttachmentsDir, overwrite = true)

            // Final verification that all active attachments exist in live storage
            var verifiedCount = 0
            for (att in activeAttachments) {
                val restoredFile = storageManager.resolveFile(att.storedRelativePath)
                if (!restoredFile.exists()) {
                    // Rollback files if verification fails
                    liveAttachmentsDir.deleteRecursively()
                    if (backupOldDir.exists()) {
                        backupOldDir.copyRecursively(liveAttachmentsDir, overwrite = true)
                    }
                    return@withContext RestoreResult.Failure("تأیید پیوست‌های بازیابی‌شده با خطا مواجه شد")
                }
                verifiedCount++
            }

            if (settingsObj != null) {
                preferencesManager.restorePreferences(parseAppPreferences(settingsObj))
            }

            onProgress(1f, "بازیابی با موفقیت انجام شد")
            val summary = BackupSummary(
                formatVersion = version,
                createdAt = manifest.optLong("createdAt", 0L),
                categoryCount = categories.size,
                recordCount = records.size,
                attachmentCount = attachments.size,
                transactionCount = transactions.size,
                tagCount = tags.size,
                isEncrypted = isEncrypted,
                fileSizeBytes = overrideSizeBytes ?: file.length()
            )
            RestoreResult.Success(summary, verifiedCount)
        } catch (e: Exception) {
            RestoreResult.Failure("خطا در بازیابی پشتیبان: ${e.localizedMessage ?: "فایل نامعتبر"}")
        } finally {
            stagingDir.deleteRecursively()
            backupOldDir.deleteRecursively()
        }
    }

    private fun readZipEntriesMetadata(stream: InputStream): Map<String, ByteArray> {
        val map = LinkedHashMap<String, ByteArray>()
        ZipInputStream(BufferedInputStream(stream)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    map[entry.name] = zip.readBytes()
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
        return map
    }

    private fun validateDatabaseJson(dbJson: JSONObject, entryNames: Set<String>): String? {
        val requiredArrays = listOf(
            "categories", "records", "customFieldDefinitions", "customFieldValues",
            "attachments", "financialTransactions", "transactionRecordLinks",
            "recordLinks", "tags", "recordTags"
        )
        for (key in requiredArrays) {
            if (!dbJson.has(key) || dbJson.optJSONArray(key) == null) {
                return "فایل پشتیبان ناقص است: جدول $key وجود ندارد"
            }
        }
        val attachments = dbJson.getJSONArray("attachments")
        for (i in 0 until attachments.length()) {
            val att = attachments.getJSONObject(i)
            if (!att.optBoolean("isDeleted", false)) {
                val rel = att.optString("storedRelativePath", "")
                if (rel.isBlank() || (PREFIX_ATTACHMENTS + rel) !in entryNames) {
                    return "فایل پیوست ${att.optString("fileName")} در بسته پشتیبان یافت نشد"
                }
            }
        }
        return null
    }

    private fun deriveKey(password: String, salt: ByteArray): SecretKey {
        val spec = PBEKeySpec(password.toCharArray(), salt, PBKDF2_ITERATIONS, 256)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val bytes = factory.generateSecret(spec).encoded
        return SecretKeySpec(bytes, "AES")
    }

    private fun encryptBytes(plain: ByteArray, key: SecretKey): ByteArray {
        val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        val encrypted = cipher.doFinal(plain)
        return iv + encrypted
    }

    private fun decryptBytes(payload: ByteArray, key: SecretKey): ByteArray {
        require(payload.size > 12) { "Encrypted payload too short" }
        val iv = payload.copyOfRange(0, 12)
        val cipherBytes = payload.copyOfRange(12, payload.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        return cipher.doFinal(cipherBytes)
    }

    private fun queryUriSize(uri: Uri): Long {
        if (uri.scheme == "file") return File(uri.path ?: "").length()
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getLong(0) else 0L
            } ?: 0L
        }.getOrDefault(0L)
    }

    private fun parseCategories(arr: JSONArray): List<CategoryEntity> = List(arr.length()) { i ->
        val o = arr.getJSONObject(i)
        CategoryEntity(
            id = o.getLong("id"),
            parentId = if (o.isNull("parentId")) null else o.getLong("parentId"),
            name = o.getString("name"),
            description = o.optString("description", ""),
            iconName = o.optString("iconName", "folder"),
            colorHex = o.optLong("colorHex", 0xFF263D58L),
            sortOrder = o.optInt("sortOrder", 0),
            isFavorite = o.optBoolean("isFavorite", false),
            isArchived = o.optBoolean("isArchived", false),
            isDeleted = o.optBoolean("isDeleted", false),
            createdAt = o.optLong("createdAt", 0L),
            updatedAt = o.optLong("updatedAt", 0L)
        )
    }

    private fun parseRecords(arr: JSONArray): List<RecordEntity> = List(arr.length()) { i ->
        val o = arr.getJSONObject(i)
        RecordEntity(
            id = o.getLong("id"),
            categoryId = if (o.isNull("categoryId")) null else o.getLong("categoryId"),
            title = o.getString("title"),
            description = o.optString("description", ""),
            eventDate = if (o.isNull("eventDate")) null else o.getLong("eventDate"),
            monetaryAmount = if (o.isNull("monetaryAmount")) null else o.getLong("monetaryAmount"),
            isFavorite = o.optBoolean("isFavorite", false),
            isArchived = o.optBoolean("isArchived", false),
            isDeleted = o.optBoolean("isDeleted", false),
            deletedAt = if (o.isNull("deletedAt")) null else o.getLong("deletedAt"),
            createdAt = o.optLong("createdAt", 0L),
            updatedAt = o.optLong("updatedAt", 0L)
        )
    }

    private fun parseDefinitions(arr: JSONArray): List<CustomFieldDefinitionEntity> = List(arr.length()) { i ->
        val o = arr.getJSONObject(i)
        CustomFieldDefinitionEntity(
            id = o.getLong("id"),
            categoryId = o.getLong("categoryId"),
            name = o.getString("name"),
            fieldType = o.getString("fieldType"),
            optionsJson = o.optString("optionsJson", "[]"),
            defaultValue = o.optString("defaultValue", ""),
            isRequired = o.optBoolean("isRequired", false),
            sortOrder = o.optInt("sortOrder", 0),
            createdAt = o.optLong("createdAt", 0L),
            updatedAt = o.optLong("updatedAt", 0L)
        )
    }

    private fun parseValues(arr: JSONArray): List<CustomFieldValueEntity> = List(arr.length()) { i ->
        val o = arr.getJSONObject(i)
        CustomFieldValueEntity(
            id = o.getLong("id"),
            recordId = o.getLong("recordId"),
            fieldDefinitionId = o.getLong("fieldDefinitionId"),
            value = o.optString("value", ""),
            updatedAt = o.optLong("updatedAt", 0L)
        )
    }

    private fun parseAttachments(arr: JSONArray): List<AttachmentEntity> = List(arr.length()) { i ->
        val o = arr.getJSONObject(i)
        AttachmentEntity(
            id = o.getLong("id"),
            recordId = if (o.isNull("recordId")) null else o.getLong("recordId"),
            transactionId = if (o.isNull("transactionId")) null else o.getLong("transactionId"),
            fileName = o.getString("fileName"),
            storedRelativePath = o.getString("storedRelativePath"),
            thumbnailRelativePath = if (o.isNull("thumbnailRelativePath")) null else o.getString("thumbnailRelativePath"),
            mimeType = o.optString("mimeType", "application/octet-stream"),
            attachmentType = o.optString("attachmentType", "DOCUMENT"),
            fileSizeBytes = o.optLong("fileSizeBytes", 0L),
            caption = o.optString("caption", ""),
            isDeleted = o.optBoolean("isDeleted", false),
            createdAt = o.optLong("createdAt", 0L),
            updatedAt = o.optLong("updatedAt", 0L)
        )
    }

    private fun parseTransactions(arr: JSONArray): List<FinancialTransactionEntity> = List(arr.length()) { i ->
        val o = arr.getJSONObject(i)
        FinancialTransactionEntity(
            id = o.getLong("id"),
            title = o.getString("title"),
            description = o.optString("description", ""),
            amount = o.getLong("amount"),
            type = o.getString("type"),
            transactionDate = o.getLong("transactionDate"),
            financialCategory = o.optString("financialCategory", "سایر"),
            paymentMethod = o.optString("paymentMethod", "نقد"),
            isDeleted = o.optBoolean("isDeleted", false),
            deletedAt = if (o.isNull("deletedAt")) null else o.getLong("deletedAt"),
            createdAt = o.optLong("createdAt", 0L),
            updatedAt = o.optLong("updatedAt", 0L)
        )
    }

    private fun parseTxLinks(arr: JSONArray): List<TransactionRecordLinkEntity> = List(arr.length()) { i ->
        val o = arr.getJSONObject(i)
        TransactionRecordLinkEntity(
            transactionId = o.getLong("transactionId"),
            recordId = o.getLong("recordId"),
            createdAt = o.optLong("createdAt", 0L)
        )
    }

    private fun parseRecordLinks(arr: JSONArray): List<RecordLinkEntity> = List(arr.length()) { i ->
        val o = arr.getJSONObject(i)
        RecordLinkEntity(
            id = o.getLong("id"),
            sourceRecordId = o.getLong("sourceRecordId"),
            targetRecordId = o.getLong("targetRecordId"),
            note = o.optString("note", ""),
            createdAt = o.optLong("createdAt", 0L)
        )
    }

    private fun parseTags(arr: JSONArray): List<TagEntity> = List(arr.length()) { i ->
        val o = arr.getJSONObject(i)
        TagEntity(
            id = o.getLong("id"),
            name = o.getString("name"),
            colorHex = o.optLong("colorHex", 0xFF263D58L),
            createdAt = o.optLong("createdAt", 0L)
        )
    }

    private fun parseRecordTags(arr: JSONArray): List<RecordTagCrossRef> = List(arr.length()) { i ->
        val o = arr.getJSONObject(i)
        RecordTagCrossRef(
            recordId = o.getLong("recordId"),
            tagId = o.getLong("tagId")
        )
    }

    private fun parseAppPreferences(o: JSONObject): AppPreferences = AppPreferences(
        themeMode = runCatching { ThemeMode.valueOf(o.optString("themeMode", "LIGHT")) }.getOrDefault(ThemeMode.LIGHT),
        dateFormat = PersianDateFormat.fromString(o.optString("dateFormat", "LONG")),
        numeralMode = NumeralMode.fromString(o.optString("numeralMode", "PERSIAN")),
        currencyUnit = CurrencyUnit.fromString(o.optString("currencyUnit", "TOMAN")),
        customCurrencyLabel = o.optString("customCurrencyLabel", ""),
        isPinEnabled = o.optBoolean("isPinEnabled", false),
        pinHash = o.optString("pinHash", ""),
        pinSalt = o.optString("pinSalt", ""),
        isBiometricEnabled = o.optBoolean("isBiometricEnabled", false)
    )
}
