package com.example.creditflow.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "customers",
    indices = [Index(value = ["name"]), Index(value = ["isArchived"])]
)
data class CustomerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val phoneNumber: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val isArchived: Boolean = false,
    val archivedAt: Long? = null,
    val isSampleData: Boolean = false
)

@Entity(
    tableName = "credit_transactions",
    foreignKeys = [
        ForeignKey(
            entity = CustomerEntity::class,
            parentColumns = ["id"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index(value = ["customerId"]), Index(value = ["currentDueDateEpochDay"])]
)
data class CreditTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val customerId: Long,
    val referenceCode: String,
    val originalAmountPaise: Long,
    val creditDateEpochDay: Long,
    val originalDueDateEpochDay: Long,
    val currentDueDateEpochDay: Long,
    val notes: String? = null,
    val createdAt: Long,
    val isArchived: Boolean = false,
    val isSampleData: Boolean = false
)

@Entity(
    tableName = "payment_records",
    foreignKeys = [
        ForeignKey(
            entity = CreditTransactionEntity::class,
            parentColumns = ["id"],
            childColumns = ["creditTransactionId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = CustomerEntity::class,
            parentColumns = ["id"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["creditTransactionId"]),
        Index(value = ["customerId"]),
        Index(value = ["paymentDateEpochDay"])
    ]
)
data class PaymentRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val creditTransactionId: Long,
    val customerId: Long,
    val amountPaise: Long,
    val paymentDateEpochDay: Long,
    val notes: String? = null,
    val createdAt: Long,
    val isSampleData: Boolean = false
)

@Entity(
    tableName = "due_date_changes",
    foreignKeys = [
        ForeignKey(
            entity = CreditTransactionEntity::class,
            parentColumns = ["id"],
            childColumns = ["creditTransactionId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index(value = ["creditTransactionId"])]
)
data class DueDateChangeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val creditTransactionId: Long,
    val previousDueDateEpochDay: Long,
    val newDueDateEpochDay: Long,
    val changedAt: Long,
    val isSampleData: Boolean = false
)

@Entity(
    tableName = "bill_attachments",
    foreignKeys = [
        ForeignKey(
            entity = CreditTransactionEntity::class,
            parentColumns = ["id"],
            childColumns = ["creditTransactionId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index(value = ["creditTransactionId"])]
)
data class BillAttachmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val creditTransactionId: Long,
    val filePath: String,
    val createdAt: Long,
    val isSampleData: Boolean = false
)
