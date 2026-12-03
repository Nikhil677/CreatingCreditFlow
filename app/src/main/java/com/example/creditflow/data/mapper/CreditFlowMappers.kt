package com.example.creditflow.data.mapper

import com.example.creditflow.data.local.entity.BillAttachmentEntity
import com.example.creditflow.data.local.entity.CreditTransactionEntity
import com.example.creditflow.data.local.entity.CustomerEntity
import com.example.creditflow.data.local.entity.DueDateChangeEntity
import com.example.creditflow.data.local.entity.PaymentRecordEntity
import com.example.creditflow.domain.FinancialCalculator
import com.example.creditflow.domain.model.BillAttachment
import com.example.creditflow.domain.model.Customer
import com.example.creditflow.domain.model.DueDateChange
import com.example.creditflow.domain.model.PaymentRecord

fun CustomerEntity.toDomain(): Customer = Customer(
    id = id,
    name = name,
    phoneNumber = phoneNumber,
    createdAt = createdAt,
    updatedAt = updatedAt,
    isArchived = isArchived,
    archivedAt = archivedAt,
    isSampleData = isSampleData
)

fun CreditTransactionEntity.toRaw(): FinancialCalculator.RawCreditTransaction =
    FinancialCalculator.RawCreditTransaction(
        id = id,
        customerId = customerId,
        referenceCode = referenceCode,
        originalAmountPaise = originalAmountPaise,
        creditDateEpochDay = creditDateEpochDay,
        originalDueDateEpochDay = originalDueDateEpochDay,
        currentDueDateEpochDay = currentDueDateEpochDay,
        notes = notes,
        createdAt = createdAt,
        isSampleData = isSampleData
    )

fun PaymentRecordEntity.toDomain(): PaymentRecord = PaymentRecord(
    id = id,
    creditTransactionId = creditTransactionId,
    customerId = customerId,
    amountPaise = amountPaise,
    paymentDateEpochDay = paymentDateEpochDay,
    notes = notes,
    createdAt = createdAt,
    isSampleData = isSampleData
)

fun DueDateChangeEntity.toDomain(): DueDateChange = DueDateChange(
    id = id,
    creditTransactionId = creditTransactionId,
    previousDueDateEpochDay = previousDueDateEpochDay,
    newDueDateEpochDay = newDueDateEpochDay,
    changedAt = changedAt,
    isSampleData = isSampleData
)

fun BillAttachmentEntity.toDomain(): BillAttachment = BillAttachment(
    id = id,
    creditTransactionId = creditTransactionId,
    filePath = filePath,
    createdAt = createdAt,
    isSampleData = isSampleData
)
