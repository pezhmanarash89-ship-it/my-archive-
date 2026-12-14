package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.FinancialTransactionEntity
import com.example.data.local.entity.RecordEntity
import com.example.data.local.entity.TransactionRecordLinkEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FinanceDao {
    @Query("SELECT * FROM financial_transactions WHERE isDeleted = 0 ORDER BY transactionDate DESC, id DESC")
    fun observeAllActive(): Flow<List<FinancialTransactionEntity>>

    @Query("SELECT * FROM financial_transactions WHERE isDeleted = 1 ORDER BY deletedAt DESC")
    fun observeTrash(): Flow<List<FinancialTransactionEntity>>

    @Query("SELECT * FROM financial_transactions WHERE id = :id")
    fun observeById(id: Long): Flow<FinancialTransactionEntity?>

    @Query("SELECT * FROM financial_transactions WHERE id = :id")
    suspend fun getById(id: Long): FinancialTransactionEntity?

    @Query("SELECT * FROM financial_transactions")
    suspend fun getAllSync(): List<FinancialTransactionEntity>

    @Query("SELECT COUNT(*) FROM financial_transactions WHERE isDeleted = 0")
    fun observeCount(): Flow<Int>

    @Query("SELECT COALESCE(SUM(amount), 0) FROM financial_transactions WHERE isDeleted = 0 AND type = 'INCOME'")
    fun observeTotalIncome(): Flow<Long>

    @Query("SELECT COALESCE(SUM(amount), 0) FROM financial_transactions WHERE isDeleted = 0 AND type = 'EXPENSE'")
    fun observeTotalExpense(): Flow<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(transaction: FinancialTransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(transactions: List<FinancialTransactionEntity>)

    @Update
    suspend fun update(transaction: FinancialTransactionEntity)

    @Query("UPDATE financial_transactions SET isDeleted = 1, deletedAt = :deletedAt, updatedAt = :deletedAt WHERE id = :id")
    suspend fun softDelete(id: Long, deletedAt: Long)

    @Query("UPDATE financial_transactions SET isDeleted = 0, deletedAt = NULL, updatedAt = :updatedAt WHERE id = :id")
    suspend fun restoreFromTrash(id: Long, updatedAt: Long)

    @Query("DELETE FROM financial_transactions WHERE id = :id")
    suspend fun deletePermanently(id: Long)

    @Query("DELETE FROM financial_transactions WHERE isDeleted = 1")
    suspend fun emptyTrash()

    @Query("DELETE FROM financial_transactions")
    suspend fun deleteAll()

    // Transaction-Record links
    @Query(
        """
        SELECT r.* FROM records r
        INNER JOIN transaction_record_links trl ON trl.recordId = r.id
        WHERE trl.transactionId = :transactionId AND r.isDeleted = 0
        """
    )
    fun observeLinkedRecordsForTransaction(transactionId: Long): Flow<List<RecordEntity>>

    @Query(
        """
        SELECT t.* FROM financial_transactions t
        INNER JOIN transaction_record_links trl ON trl.transactionId = t.id
        WHERE trl.recordId = :recordId AND t.isDeleted = 0
        ORDER BY t.transactionDate DESC
        """
    )
    fun observeTransactionsForRecord(recordId: Long): Flow<List<FinancialTransactionEntity>>

    @Query("SELECT * FROM transaction_record_links")
    suspend fun getAllTransactionLinksSync(): List<TransactionRecordLinkEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTransactionRecordLink(link: TransactionRecordLinkEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllTransactionLinks(links: List<TransactionRecordLinkEntity>)

    @Query("DELETE FROM transaction_record_links WHERE transactionId = :transactionId")
    suspend fun clearLinksForTransaction(transactionId: Long)

    @Query("DELETE FROM transaction_record_links")
    suspend fun deleteAllTransactionLinks()
}
