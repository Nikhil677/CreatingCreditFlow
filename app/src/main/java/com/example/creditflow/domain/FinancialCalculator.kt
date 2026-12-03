package com.example.creditflow.domain

import com.example.creditflow.domain.model.BillAttachment
import com.example.creditflow.domain.model.CollectionSummary
import com.example.creditflow.domain.model.CreditTransactionSummary
import com.example.creditflow.domain.model.Customer
import com.example.creditflow.domain.model.CustomerPaymentStatus
import com.example.creditflow.domain.model.CustomerSummary
import com.example.creditflow.domain.model.DateRange
import com.example.creditflow.domain.model.DueDateChange
import com.example.creditflow.domain.model.HistoryEvent
import com.example.creditflow.domain.model.HistoryEventType
import com.example.creditflow.domain.model.PaymentRecord
import com.example.creditflow.domain.model.TransactionStatus
import com.example.creditflow.domain.model.ValidationResult

/**
 * Pure, deterministic financial calculation and business-rule engine for CreditFlow.
 * Uses integer paise (Long) exclusively and derives all balances from permanent records.
 */
object FinancialCalculator {

    data class RawCreditTransaction(
        val id: Long,
        val customerId: Long,
        val referenceCode: String,
        val originalAmountPaise: Long,
        val creditDateEpochDay: Long,
        val originalDueDateEpochDay: Long,
        val currentDueDateEpochDay: Long,
        val notes: String?,
        val createdAt: Long,
        val isSampleData: Boolean
    )

    fun calculateTransactionSummary(
        tx: RawCreditTransaction,
        customerName: String,
        payments: List<PaymentRecord>,
        dueDateChanges: List<DueDateChange>,
        attachments: List<BillAttachment>,
        todayEpochDay: Long,
        dueSoonThresholdDays: Int
    ): CreditTransactionSummary {
        val sortedPayments = payments.sortedWith(
            compareBy<PaymentRecord> { it.paymentDateEpochDay }.thenBy { it.createdAt }.thenBy { it.id }
        )
        val sortedChanges = dueDateChanges.sortedWith(
            compareBy<DueDateChange> { it.changedAt }.thenBy { it.id }
        )
        val totalPaid = sortedPayments.sumOf { it.amountPaise }
        val remaining = (tx.originalAmountPaise - totalPaid).coerceAtLeast(0L)
        val isPartiallyPaid = totalPaid > 0L && remaining > 0L

        val status = computeTransactionStatus(
            remainingBalancePaise = remaining,
            currentDueDateEpochDay = tx.currentDueDateEpochDay,
            todayEpochDay = todayEpochDay,
            dueSoonThresholdDays = dueSoonThresholdDays
        )

        return CreditTransactionSummary(
            id = tx.id,
            customerId = tx.customerId,
            customerName = customerName,
            referenceCode = tx.referenceCode,
            originalAmountPaise = tx.originalAmountPaise,
            totalPaidPaise = totalPaid,
            remainingBalancePaise = remaining,
            creditDateEpochDay = tx.creditDateEpochDay,
            originalDueDateEpochDay = tx.originalDueDateEpochDay,
            currentDueDateEpochDay = tx.currentDueDateEpochDay,
            notes = tx.notes,
            createdAt = tx.createdAt,
            status = status,
            isPartiallyPaid = isPartiallyPaid,
            payments = sortedPayments,
            dueDateChanges = sortedChanges,
            attachments = attachments.sortedBy { it.createdAt },
            isSampleData = tx.isSampleData
        )
    }

    fun computeTransactionStatus(
        remainingBalancePaise: Long,
        currentDueDateEpochDay: Long,
        todayEpochDay: Long,
        dueSoonThresholdDays: Int
    ): TransactionStatus {
        if (remainingBalancePaise <= 0L) return TransactionStatus.FULLY_PAID
        return when {
            currentDueDateEpochDay < todayEpochDay -> TransactionStatus.OVERDUE
            currentDueDateEpochDay <= todayEpochDay + dueSoonThresholdDays.coerceAtLeast(0) -> TransactionStatus.DUE_SOON
            else -> TransactionStatus.UPCOMING
        }
    }

    fun calculateCustomerSummary(
        customer: Customer,
        transactions: List<CreditTransactionSummary>
    ): CustomerSummary {
        val totalCredit = transactions.sumOf { it.originalAmountPaise }
        val totalReceived = transactions.sumOf { it.totalPaidPaise }
        val totalOutstanding = transactions.sumOf { it.remainingBalancePaise }
        val activeTransactions = transactions.filter { it.remainingBalancePaise > 0L }
        val nextDueDate = activeTransactions.minOfOrNull { it.currentDueDateEpochDay }
        val latestCreditDate = transactions.maxOfOrNull { it.creditDateEpochDay }

        val finalSettlementDate = if (transactions.isNotEmpty() && totalOutstanding == 0L) {
            transactions.flatMap { it.payments }.maxOfOrNull { it.paymentDateEpochDay }
                ?: latestCreditDate
        } else {
            null
        }

        // Customer status prioritizes Overdue > Due Soon > Upcoming so an overdue tx is never hidden.
        val customerStatus = when {
            transactions.isNotEmpty() && totalOutstanding == 0L -> CustomerPaymentStatus.FULLY_PAID
            activeTransactions.any { it.status == TransactionStatus.OVERDUE } -> CustomerPaymentStatus.OVERDUE
            activeTransactions.any { it.status == TransactionStatus.DUE_SOON } -> CustomerPaymentStatus.DUE_SOON
            else -> CustomerPaymentStatus.UPCOMING
        }

        return CustomerSummary(
            customer = customer,
            transactions = transactions.sortedByDescending { it.creditDateEpochDay },
            totalCreditPaise = totalCredit,
            totalReceivedPaise = totalReceived,
            totalOutstandingPaise = totalOutstanding,
            activeTransactionCount = activeTransactions.size,
            nextDueDateEpochDay = nextDueDate,
            latestCreditDateEpochDay = latestCreditDate,
            finalSettlementDateEpochDay = finalSettlementDate,
            status = customerStatus,
            hasPartiallyPaidTransaction = activeTransactions.any { it.isPartiallyPaid }
        )
    }

    /**
     * Computes collections strictly based on paymentDateEpochDay (never credit creation date),
     * plus comparison against the immediately preceding range of equal length.
     */
    fun calculateCollectionSummary(
        allPayments: List<PaymentRecord>,
        dateRange: DateRange
    ): CollectionSummary {
        val currentPayments = allPayments.filter { payment ->
            payment.paymentDateEpochDay in dateRange.startEpochDay..dateRange.endEpochDay
        }
        val currentTotal = currentPayments.sumOf { it.amountPaise }

        val spanDays = dateRange.dayCount
        val previousEnd = dateRange.startEpochDay - 1L
        val previousStart = previousEnd - spanDays + 1L
        val previousTotal = allPayments
            .filter { it.paymentDateEpochDay in previousStart..previousEnd }
            .sumOf { it.amountPaise }

        return CollectionSummary(
            dateRange = dateRange,
            collectedPaise = currentTotal,
            paymentCount = currentPayments.size,
            previousPeriodCollectedPaise = previousTotal,
            deltaPaise = currentTotal - previousTotal
        )
    }

    /**
     * Builds a complete, append-only chronological ledger of all financial events with accurate
     * post-event transaction balances.
     */
    fun buildHistoryEvents(
        transactions: List<CreditTransactionSummary>
    ): List<HistoryEvent> {
        val events = mutableListOf<HistoryEvent>()

        for (tx in transactions) {
            events += HistoryEvent(
                uniqueKey = "credit_${tx.id}",
                eventType = HistoryEventType.CREDIT_ADDED,
                customerId = tx.customerId,
                customerName = tx.customerName,
                creditTransactionId = tx.id,
                transactionReference = tx.referenceCode,
                transactionStatus = tx.status,
                isTransactionPartiallyPaid = tx.isPartiallyPaid,
                eventDateEpochDay = tx.creditDateEpochDay,
                timestampMillis = tx.createdAt,
                amountPaise = tx.originalAmountPaise,
                balanceAfterEventPaise = tx.originalAmountPaise,
                notes = tx.notes
            )

            var runningBalance = tx.originalAmountPaise
            val orderedPayments = tx.payments.sortedWith(
                compareBy<PaymentRecord> { it.paymentDateEpochDay }.thenBy { it.createdAt }.thenBy { it.id }
            )
            for (payment in orderedPayments) {
                runningBalance = (runningBalance - payment.amountPaise).coerceAtLeast(0L)
                events += HistoryEvent(
                    uniqueKey = "payment_${payment.id}",
                    eventType = HistoryEventType.PAYMENT_RECEIVED,
                    customerId = tx.customerId,
                    customerName = tx.customerName,
                    creditTransactionId = tx.id,
                    transactionReference = tx.referenceCode,
                    transactionStatus = tx.status,
                    isTransactionPartiallyPaid = tx.isPartiallyPaid,
                    eventDateEpochDay = payment.paymentDateEpochDay,
                    timestampMillis = payment.createdAt,
                    amountPaise = payment.amountPaise,
                    balanceAfterEventPaise = runningBalance,
                    notes = payment.notes
                )
            }

            for (change in tx.dueDateChanges) {
                val changeEpochDay = java.time.Instant.ofEpochMilli(change.changedAt)
                    .atZone(java.time.ZoneId.systemDefault())
                    .toLocalDate()
                    .toEpochDay()
                events += HistoryEvent(
                    uniqueKey = "duedate_${change.id}",
                    eventType = HistoryEventType.DUE_DATE_CHANGED,
                    customerId = tx.customerId,
                    customerName = tx.customerName,
                    creditTransactionId = tx.id,
                    transactionReference = tx.referenceCode,
                    transactionStatus = tx.status,
                    isTransactionPartiallyPaid = tx.isPartiallyPaid,
                    eventDateEpochDay = changeEpochDay,
                    timestampMillis = change.changedAt,
                    amountPaise = null,
                    balanceAfterEventPaise = null,
                    previousDueDateEpochDay = change.previousDueDateEpochDay,
                    newDueDateEpochDay = change.newDueDateEpochDay
                )
            }
        }

        return events.sortedWith(
            compareByDescending<HistoryEvent> { it.eventDateEpochDay }
                .thenByDescending { it.timestampMillis }
        )
    }

    fun validateCustomerName(name: String): ValidationResult {
        val trimmed = name.trim()
        return when {
            trimmed.isEmpty() -> ValidationResult.Invalid("Please enter the customer's name.")
            trimmed.length < 2 -> ValidationResult.Invalid("Customer name must be at least 2 characters.")
            else -> ValidationResult.Valid
        }
    }

    fun validateNewCreditAmount(amountPaise: Long?): ValidationResult {
        return when {
            amountPaise == null || amountPaise <= 0L ->
                ValidationResult.Invalid("Enter a valid credit amount greater than ₹0.")
            else -> ValidationResult.Valid
        }
    }

    fun validatePaymentAmount(
        paymentAmountPaise: Long?,
        transactionRemainingPaise: Long
    ): ValidationResult {
        return when {
            paymentAmountPaise == null || paymentAmountPaise <= 0L ->
                ValidationResult.Invalid("Enter a valid payment amount greater than ₹0.")
            transactionRemainingPaise <= 0L ->
                ValidationResult.Invalid("This credit transaction is already fully paid.")
            paymentAmountPaise > transactionRemainingPaise ->
                ValidationResult.Invalid("Payment cannot exceed the remaining transaction balance.")
            else -> ValidationResult.Valid
        }
    }

    fun validateDateRange(startEpochDay: Long, endEpochDay: Long): ValidationResult {
        return if (endEpochDay < startEpochDay) {
            ValidationResult.Invalid("End date cannot be earlier than start date.")
        } else {
            ValidationResult.Valid
        }
    }

    fun formatReferenceCode(sequenceNumber: Long): String {
        return "CR-${sequenceNumber.toString().padStart(3, '0')}"
    }
}
