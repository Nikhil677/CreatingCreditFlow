package com.example.creditflow

import com.example.creditflow.domain.FinancialCalculator
import com.example.creditflow.domain.model.Customer
import com.example.creditflow.domain.model.CustomerPaymentStatus
import com.example.creditflow.domain.model.DateRange
import com.example.creditflow.domain.model.DueDateChange
import com.example.creditflow.domain.model.HistoryEventType
import com.example.creditflow.domain.model.PaymentRecord
import com.example.creditflow.domain.model.TransactionStatus
import com.example.creditflow.domain.model.ValidationResult
import com.example.creditflow.util.DateFormatter
import com.example.creditflow.util.IndianCurrencyFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class FinancialCalculatorTest {

    private val nov17 = LocalDate.of(2026, 11, 17).toEpochDay()

    @Test
    fun `indian currency formatting uses exact 3-2-2 grouping and paise`() {
        assertEquals("₹0", IndianCurrencyFormatter.formatPaise(0L))
        assertEquals("₹500", IndianCurrencyFormatter.formatPaise(500_00L))
        assertEquals("₹8,000", IndianCurrencyFormatter.formatPaise(8_000_00L))
        assertEquals("₹15,500", IndianCurrencyFormatter.formatPaise(15_500_00L))
        assertEquals("₹1,25,000", IndianCurrencyFormatter.formatPaise(1_25_000_00L))
        assertEquals("₹12,34,567.50", IndianCurrencyFormatter.formatPaise(12_34_567_50L))
    }

    @Test
    fun `parsing rupees to paise rejects invalid and preserves exact paise`() {
        assertEquals(40_000_00L, IndianCurrencyFormatter.parseRupeesToPaise("40000"))
        assertEquals(15_500_75L, IndianCurrencyFormatter.parseRupeesToPaise("15,500.75"))
        assertEquals(0L, IndianCurrencyFormatter.parseRupeesToPaise("0"))
        assertNull(IndianCurrencyFormatter.parseRupeesToPaise(""))
        assertNull(IndianCurrencyFormatter.parseRupeesToPaise("-100"))
        assertNull(IndianCurrencyFormatter.parseRupeesToPaise("10.123"))
        assertNull(IndianCurrencyFormatter.parseRupeesToPaise("abc"))
    }

    @Test
    fun `date formatting uses DD MMM YYYY`() {
        assertEquals("17 Nov 2026", DateFormatter.formatEpochDay(nov17))
    }

    @Test
    fun `transaction status accurately distinguishes overdue due soon upcoming and fully paid`() {
        assertEquals(
            TransactionStatus.OVERDUE,
            FinancialCalculator.computeTransactionStatus(100_00L, nov17 - 1, nov17, 3)
        )
        assertEquals(
            TransactionStatus.DUE_SOON,
            FinancialCalculator.computeTransactionStatus(100_00L, nov17 + 3, nov17, 3)
        )
        assertEquals(
            TransactionStatus.UPCOMING,
            FinancialCalculator.computeTransactionStatus(100_00L, nov17 + 4, nov17, 3)
        )
        assertEquals(
            TransactionStatus.FULLY_PAID,
            FinancialCalculator.computeTransactionStatus(0L, nov17 - 10, nov17, 3)
        )
    }

    @Test
    fun `customer with multiple transactions sums exact balances and surfaces overdue status`() {
        val customer = Customer(1L, "Ramesh Kumar", "9820144512", 1L, 1L, false, null, false)

        val tx1 = FinancialCalculator.calculateTransactionSummary(
            tx = FinancialCalculator.RawCreditTransaction(
                id = 1L,
                customerId = 1L,
                referenceCode = "CR-001",
                originalAmountPaise = 40_000_00L,
                creditDateEpochDay = nov17 - 20,
                originalDueDateEpochDay = nov17 - 5,
                currentDueDateEpochDay = nov17 - 2,
                notes = null,
                createdAt = 100L,
                isSampleData = false
            ),
            customerName = customer.name,
            payments = listOf(
                PaymentRecord(1L, 1L, 1L, 20_000_00L, nov17 - 10, "Part 1", 200L, false)
            ),
            dueDateChanges = listOf(
                DueDateChange(1L, 1L, nov17 - 5, nov17 - 2, 250L, false)
            ),
            attachments = emptyList(),
            todayEpochDay = nov17,
            dueSoonThresholdDays = 3
        )

        val tx2 = FinancialCalculator.calculateTransactionSummary(
            tx = FinancialCalculator.RawCreditTransaction(
                id = 2L,
                customerId = 1L,
                referenceCode = "CR-002",
                originalAmountPaise = 15_000_00L,
                creditDateEpochDay = nov17 - 3,
                originalDueDateEpochDay = nov17 + 12,
                currentDueDateEpochDay = nov17 + 12,
                notes = null,
                createdAt = 300L,
                isSampleData = false
            ),
            customerName = customer.name,
            payments = emptyList(),
            dueDateChanges = emptyList(),
            attachments = emptyList(),
            todayEpochDay = nov17,
            dueSoonThresholdDays = 3
        )

        val summary = FinancialCalculator.calculateCustomerSummary(customer, listOf(tx1, tx2))
        assertEquals(55_000_00L, summary.totalCreditPaise)
        assertEquals(20_000_00L, summary.totalReceivedPaise)
        assertEquals(35_000_00L, summary.totalOutstandingPaise)
        assertEquals(2, summary.activeTransactionCount)
        assertEquals(CustomerPaymentStatus.OVERDUE, summary.status)
        assertTrue(summary.belongsInPending)
        assertFalse(summary.belongsInCompleted)
        assertTrue(tx1.isPartiallyPaid)
        assertTrue(tx1.hasDueDateRevision)
    }

    @Test
    fun `collection summary filters strictly by payment date and computes previous period delta`() {
        val range = DateRange(startEpochDay = nov17 - 6, endEpochDay = nov17) // 7 days
        val payments = listOf(
            // Inside current 7-day window
            PaymentRecord(1L, 1L, 1L, 10_000_00L, nov17 - 2, null, 1L, false),
            PaymentRecord(2L, 2L, 2L, 5_500_00L, nov17, null, 2L, false),
            // Inside previous 7-day window (nov17 - 13 .. nov17 - 7)
            PaymentRecord(3L, 3L, 3L, 8_000_00L, nov17 - 10, null, 3L, false),
            // Outside both windows
            PaymentRecord(4L, 4L, 4L, 25_000_00L, nov17 - 40, null, 4L, false)
        )

        val summary = FinancialCalculator.calculateCollectionSummary(payments, range)
        assertEquals(15_500_00L, summary.collectedPaise)
        assertEquals(2, summary.paymentCount)
        assertEquals(8_000_00L, summary.previousPeriodCollectedPaise)
        assertEquals(7_500_00L, summary.deltaPaise)
    }

    @Test
    fun `history builder computes exact running balances across multiple partial payments`() {
        val tx = FinancialCalculator.calculateTransactionSummary(
            tx = FinancialCalculator.RawCreditTransaction(
                id = 10L,
                customerId = 1L,
                referenceCode = "CR-010",
                originalAmountPaise = 25_000_00L,
                creditDateEpochDay = nov17 - 15,
                originalDueDateEpochDay = nov17 - 2,
                currentDueDateEpochDay = nov17 - 2,
                notes = null,
                createdAt = 100L,
                isSampleData = false
            ),
            customerName = "Rajesh Gupta",
            payments = listOf(
                PaymentRecord(1L, 10L, 1L, 15_000_00L, nov17 - 10, "Part 1", 200L, false),
                PaymentRecord(2L, 10L, 1L, 10_000_00L, nov17 - 5, "Final", 300L, false)
            ),
            dueDateChanges = emptyList(),
            attachments = emptyList(),
            todayEpochDay = nov17,
            dueSoonThresholdDays = 3
        )

        val events = FinancialCalculator.buildHistoryEvents(listOf(tx))
        assertEquals(3, events.size)
        val paymentEvents = events.filter { it.eventType == HistoryEventType.PAYMENT_RECEIVED }
        // Newest first: final settlement has 0 balance, first payment had 10,000 remaining
        assertEquals(0L, paymentEvents[0].balanceAfterEventPaise)
        assertEquals(10_000_00L, paymentEvents[1].balanceAfterEventPaise)
    }

    @Test
    fun `payment and date range validations reject invalid inputs`() {
        assertTrue(FinancialCalculator.validatePaymentAmount(0L, 10_000_00L) is ValidationResult.Invalid)
        assertTrue(FinancialCalculator.validatePaymentAmount(-500L, 10_000_00L) is ValidationResult.Invalid)
        assertTrue(FinancialCalculator.validatePaymentAmount(10_000_01L, 10_000_00L) is ValidationResult.Invalid)
        assertTrue(FinancialCalculator.validatePaymentAmount(10_000_00L, 10_000_00L) is ValidationResult.Valid)

        assertTrue(FinancialCalculator.validateDateRange(nov17, nov17 - 1) is ValidationResult.Invalid)
        assertTrue(FinancialCalculator.validateDateRange(nov17, nov17) is ValidationResult.Valid)
    }
}
