package com.example.creditflow.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.creditflow.data.local.dao.BillAttachmentDao
import com.example.creditflow.data.local.dao.CreditTransactionDao
import com.example.creditflow.data.local.dao.CustomerDao
import com.example.creditflow.data.local.dao.DueDateChangeDao
import com.example.creditflow.data.local.dao.PaymentRecordDao
import com.example.creditflow.data.local.entity.BillAttachmentEntity
import com.example.creditflow.data.local.entity.CreditTransactionEntity
import com.example.creditflow.data.local.entity.CustomerEntity
import com.example.creditflow.data.local.entity.DueDateChangeEntity
import com.example.creditflow.data.local.entity.PaymentRecordEntity

@Database(
    entities = [
        CustomerEntity::class,
        CreditTransactionEntity::class,
        PaymentRecordEntity::class,
        DueDateChangeEntity::class,
        BillAttachmentEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class CreditFlowDatabase : RoomDatabase() {
    abstract fun customerDao(): CustomerDao
    abstract fun creditTransactionDao(): CreditTransactionDao
    abstract fun paymentRecordDao(): PaymentRecordDao
    abstract fun dueDateChangeDao(): DueDateChangeDao
    abstract fun billAttachmentDao(): BillAttachmentDao

    companion object {
        private const val DATABASE_NAME = "creditflow_ledger.db"

        @Volatile
        private var INSTANCE: CreditFlowDatabase? = null

        fun getInstance(context: Context): CreditFlowDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CreditFlowDatabase::class.java,
                    DATABASE_NAME
                ).build().also { INSTANCE = it }
            }
        }
    }
}
