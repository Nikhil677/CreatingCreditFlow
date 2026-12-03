package com.example.creditflow.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.creditflow.data.local.entity.BillAttachmentEntity
import com.example.creditflow.data.local.entity.CreditTransactionEntity
import com.example.creditflow.data.local.entity.CustomerEntity
import com.example.creditflow.data.local.entity.DueDateChangeEntity
import com.example.creditflow.data.local.entity.PaymentRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomerDao {
    @Query("SELECT * FROM customers ORDER BY name COLLATE NOCASE ASC")
    fun observeAllCustomers(): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers WHERE id = :customerId LIMIT 1")
    suspend fun getCustomerById(customerId: Long): CustomerEntity?

    @Query("SELECT * FROM customers WHERE LOWER(TRIM(name)) = LOWER(TRIM(:name)) AND isArchived = 0 LIMIT 1")
    suspend fun findActiveByNormalizedName(name: String): CustomerEntity?

    @Query("SELECT * FROM customers")
    suspend fun getAllCustomersSnapshot(): List<CustomerEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCustomer(customer: CustomerEntity): Long

    @Update
    suspend fun updateCustomer(customer: CustomerEntity)

    @Query("DELETE FROM customers WHERE isSampleData = 1")
    suspend fun deleteSampleCustomers()

    @Query("SELECT COUNT(*) FROM customers WHERE isSampleData = 1")
    suspend fun countSampleCustomers(): Int
}

@Dao
interface CreditTransactionDao {
    @Query("SELECT * FROM credit_transactions ORDER BY creditDateEpochDay DESC, createdAt DESC")
    fun observeAllTransactions(): Flow<List<CreditTransactionEntity>>

    @Query("SELECT * FROM credit_transactions WHERE id = :transactionId LIMIT 1")
    suspend fun getTransactionById(transactionId: Long): CreditTransactionEntity?

    @Query("SELECT * FROM credit_transactions")
    suspend fun getAllTransactionsSnapshot(): List<CreditTransactionEntity>

    @Query("SELECT COALESCE(MAX(id), 0) FROM credit_transactions")
    suspend fun getMaxTransactionId(): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTransaction(transaction: CreditTransactionEntity): Long

    @Query("UPDATE credit_transactions SET currentDueDateEpochDay = :newDueDateEpochDay WHERE id = :transactionId")
    suspend fun updateCurrentDueDate(transactionId: Long, newDueDateEpochDay: Long)

    @Query("DELETE FROM credit_transactions WHERE isSampleData = 1")
    suspend fun deleteSampleTransactions()
}

@Dao
interface PaymentRecordDao {
    @Query("SELECT * FROM payment_records ORDER BY paymentDateEpochDay DESC, createdAt DESC")
    fun observeAllPayments(): Flow<List<PaymentRecordEntity>>

    @Query("SELECT * FROM payment_records WHERE creditTransactionId = :transactionId ORDER BY paymentDateEpochDay ASC, createdAt ASC")
    suspend fun getPaymentsForTransaction(transactionId: Long): List<PaymentRecordEntity>

    @Query("SELECT COALESCE(SUM(amountPaise), 0) FROM payment_records WHERE creditTransactionId = :transactionId")
    suspend fun getTotalPaidForTransaction(transactionId: Long): Long

    @Query("SELECT * FROM payment_records")
    suspend fun getAllPaymentsSnapshot(): List<PaymentRecordEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPayment(payment: PaymentRecordEntity): Long

    @Query("DELETE FROM payment_records WHERE isSampleData = 1")
    suspend fun deleteSamplePayments()
}

@Dao
interface DueDateChangeDao {
    @Query("SELECT * FROM due_date_changes ORDER BY changedAt DESC")
    fun observeAllDueDateChanges(): Flow<List<DueDateChangeEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertDueDateChange(change: DueDateChangeEntity): Long

    @Query("DELETE FROM due_date_changes WHERE isSampleData = 1")
    suspend fun deleteSampleDueDateChanges()
}

@Dao
interface BillAttachmentDao {
    @Query("SELECT * FROM bill_attachments ORDER BY createdAt ASC")
    fun observeAllAttachments(): Flow<List<BillAttachmentEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAttachments(attachments: List<BillAttachmentEntity>)

    @Query("DELETE FROM bill_attachments WHERE isSampleData = 1")
    suspend fun deleteSampleAttachments()
}
