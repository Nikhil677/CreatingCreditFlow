package com.example.creditflow.domain.model

enum class TransactionStatus(val label: String) {
    OVERDUE("Overdue"),
    DUE_SOON("Due Soon"),
    UPCOMING("Upcoming"),
    FULLY_PAID("Fully Paid")
}

enum class CustomerPaymentStatus(val label: String) {
    OVERDUE("Overdue"),
    DUE_SOON("Due Soon"),
    UPCOMING("Upcoming"),
    FULLY_PAID("Fully Paid")
}

enum class PendingSortOrder(val label: String) {
    HIGHEST_OUTSTANDING("Highest Outstanding"),
    OLDEST_DUE_DATE("Oldest Due Date"),
    NEWEST_CREDIT("Newest Credit")
}

enum class StatusFilter(val label: String) {
    OVERDUE("Overdue"),
    DUE_SOON("Due Soon"),
    UPCOMING("Upcoming"),
    PARTIALLY_PAID("Partially Paid"),
    FULLY_PAID("Fully Paid")
}

enum class DateRangePreset(val label: String) {
    TODAY("Today"),
    LAST_7_DAYS("Last 7 Days"),
    LAST_30_DAYS("Last 30 Days"),
    THIS_MONTH("This Month"),
    PREVIOUS_MONTH("Previous Month"),
    CUSTOM("Custom Range")
}

data class DateRange(
    val startEpochDay: Long,
    val endEpochDay: Long,
    val preset: DateRangePreset = DateRangePreset.LAST_30_DAYS
) {
    val isValid: Boolean
        get() = endEpochDay >= startEpochDay

    val dayCount: Long
        get() = (endEpochDay - startEpochDay + 1L).coerceAtLeast(1L)
}

data class Customer(
    val id: Long,
    val name: String,
    val phoneNumber: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val isArchived: Boolean,
    val archivedAt: Long?,
    val isSampleData: Boolean
)

data class PaymentRecord(
    val id: Long,
    val creditTransactionId: Long,
    val customerId: Long,
    val amountPaise: Long,
    val paymentDateEpochDay: Long,
    val notes: String?,
    val createdAt: Long,
    val isSampleData: Boolean
)

data class DueDateChange(
    val id: Long,
    val creditTransactionId: Long,
    val previousDueDateEpochDay: Long,
    val newDueDateEpochDay: Long,
    val changedAt: Long,
    val isSampleData: Boolean
)

data class BillAttachment(
    val id: Long,
    val creditTransactionId: Long,
    val filePath: String,
    val createdAt: Long,
    val isSampleData: Boolean
)

data class CreditTransactionSummary(
    val id: Long,
    val customerId: Long,
    val customerName: String,
    val referenceCode: String,
    val originalAmountPaise: Long,
    val totalPaidPaise: Long,
    val remainingBalancePaise: Long,
    val creditDateEpochDay: Long,
    val originalDueDateEpochDay: Long,
    val currentDueDateEpochDay: Long,
    val notes: String?,
    val createdAt: Long,
    val status: TransactionStatus,
    val isPartiallyPaid: Boolean,
    val payments: List<PaymentRecord>,
    val dueDateChanges: List<DueDateChange>,
    val attachments: List<BillAttachment>,
    val isSampleData: Boolean
) {
    val isFullyPaid: Boolean get() = remainingBalancePaise == 0L
    val hasDueDateRevision: Boolean get() = dueDateChanges.isNotEmpty() || currentDueDateEpochDay != originalDueDateEpochDay
}

data class CustomerSummary(
    val customer: Customer,
    val transactions: List<CreditTransactionSummary>,
    val totalCreditPaise: Long,
    val totalReceivedPaise: Long,
    val totalOutstandingPaise: Long,
    val activeTransactionCount: Int,
    val nextDueDateEpochDay: Long?,
    val latestCreditDateEpochDay: Long?,
    val finalSettlementDateEpochDay: Long?,
    val status: CustomerPaymentStatus,
    val hasPartiallyPaidTransaction: Boolean
) {
    val belongsInPending: Boolean
        get() = !customer.isArchived && totalOutstandingPaise > 0L

    val belongsInCompleted: Boolean
        get() = !customer.isArchived && transactions.isNotEmpty() && totalOutstandingPaise == 0L
}

enum class HistoryEventType(val label: String) {
    CREDIT_ADDED("Credit Added"),
    PAYMENT_RECEIVED("Payment Received"),
    DUE_DATE_CHANGED("Due Date Changed")
}

data class HistoryEvent(
    val uniqueKey: String,
    val eventType: HistoryEventType,
    val customerId: Long,
    val customerName: String,
    val creditTransactionId: Long,
    val transactionReference: String,
    val transactionStatus: TransactionStatus,
    val isTransactionPartiallyPaid: Boolean,
    val eventDateEpochDay: Long,
    val timestampMillis: Long,
    val amountPaise: Long?,
    val balanceAfterEventPaise: Long?,
    val previousDueDateEpochDay: Long? = null,
    val newDueDateEpochDay: Long? = null,
    val notes: String? = null
)

data class CollectionSummary(
    val dateRange: DateRange,
    val collectedPaise: Long,
    val paymentCount: Int,
    val previousPeriodCollectedPaise: Long,
    val deltaPaise: Long
)

data class UserPreferences(
    val shopName: String = "",
    val remindersEnabled: Boolean = false,
    val upcomingRemindersEnabled: Boolean = true,
    val overdueRemindersEnabled: Boolean = true,
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0,
    val dueSoonThresholdDays: Int = 3
)

sealed class ValidationResult {
    data object Valid : ValidationResult()
    data class Invalid(val message: String) : ValidationResult()
}
