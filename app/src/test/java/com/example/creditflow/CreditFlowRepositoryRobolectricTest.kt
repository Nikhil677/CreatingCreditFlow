package com.example.creditflow

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.creditflow.data.local.CreditFlowDatabase
import com.example.creditflow.data.local.UserPreferencesRepository
import com.example.creditflow.data.repository.CreditFlowRepository
import com.example.creditflow.domain.model.HistoryEventType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CreditFlowRepositoryRobolectricTest {

    private lateinit var database: CreditFlowDatabase
    private lateinit var repository: CreditFlowRepository
    private val fixedToday = LocalDate.of(2026, 11, 20).toEpochDay()

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, CreditFlowDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val prefs = UserPreferencesRepository(context)
        repository = CreditFlowRepository(
            database = database,
            preferencesRepository = prefs,
            reminderScheduler = null,
            todayProvider = { fixedToday }
        )
    }

    @After
    fun teardown() {
        database.close()
    }

    @Test
    fun `full credit lifecycle preserves history prevents duplicates and transitions customer to completed`() = runBlocking {
        // 1. Add new customer and first credit (₹40,000)
        val firstCredit = repository.createCredit(
            existingCustomerId = null,
            newCustomerName = "Ramesh Kumar",
            newCustomerPhone = "9820144512",
            amountPaise = 40_000_00L,
            creditDateEpochDay = fixedToday - 10,
            dueDateEpochDay = fixedToday + 5,
            notes = "Initial bill",
            attachmentPaths = listOf("/app/files/bill_1.jpg", "/app/files/bill_2.jpg")
        ).getOrThrow()

        // 2. Add second credit to same customer without duplicating customer record (₹15,000)
        val secondCredit = repository.createCredit(
            existingCustomerId = firstCredit.customerId,
            newCustomerName = null,
            newCustomerPhone = null,
            amountPaise = 15_000_00L,
            creditDateEpochDay = fixedToday - 2,
            dueDateEpochDay = fixedToday + 12,
            notes = "Second bill"
        ).getOrThrow()

        var snapshot = repository.ledgerSnapshotFlow.first()
        assertEquals(1, snapshot.customers.size)
        assertEquals(55_000_00L, snapshot.totalOutstandingPaise)
        assertEquals(2, snapshot.customers.first().transactions.size)
        assertEquals(2, snapshot.customers.first().transactions.first { it.id == firstCredit.transactionId }.attachments.size)

        // 3. Reject overpayment greater than transaction remaining balance
        val invalidOverpayment = repository.recordPayment(
            creditTransactionId = firstCredit.transactionId,
            amountPaise = 45_000_00L,
            paymentDateEpochDay = fixedToday
        )
        assertTrue(invalidOverpayment.isFailure)

        // 4. Partial payment (₹20,000) with revised due date — original due date must remain intact
        val partialResult = repository.recordPayment(
            creditTransactionId = firstCredit.transactionId,
            amountPaise = 20_000_00L,
            paymentDateEpochDay = fixedToday - 1,
            notes = "First partial",
            revisedDueDateEpochDay = fixedToday + 15
        ).getOrThrow()
        assertEquals(20_000_00L, partialResult.transactionRemainingAfterPaise)
        assertFalse(partialResult.transactionFullyPaid)
        assertFalse(partialResult.customerMovedToCompleted)

        // 5. Second payment settles first transaction completely while second remains pending
        val settleTx1 = repository.recordPayment(
            creditTransactionId = firstCredit.transactionId,
            amountPaise = 20_000_00L,
            paymentDateEpochDay = fixedToday,
            notes = "Settle CR-001"
        ).getOrThrow()
        assertTrue(settleTx1.transactionFullyPaid)
        assertFalse(settleTx1.customerMovedToCompleted)

        snapshot = repository.ledgerSnapshotFlow.first()
        assertEquals(1, snapshot.pendingCustomers.size)
        assertEquals(0, snapshot.completedCustomers.size)
        assertEquals(15_000_00L, snapshot.totalOutstandingPaise)

        val tx1Summary = snapshot.allTransactions.first { it.id == firstCredit.transactionId }
        assertEquals(fixedToday + 5, tx1Summary.originalDueDateEpochDay)
        assertEquals(fixedToday + 15, tx1Summary.currentDueDateEpochDay)
        assertEquals(1, tx1Summary.dueDateChanges.size)
        assertEquals(2, tx1Summary.payments.size)

        // 6. Settle second (final) transaction — customer moves to Completed
        val settleTx2 = repository.recordPayment(
            creditTransactionId = secondCredit.transactionId,
            amountPaise = 15_000_00L,
            paymentDateEpochDay = fixedToday
        ).getOrThrow()
        assertTrue(settleTx2.customerMovedToCompleted)

        snapshot = repository.ledgerSnapshotFlow.first()
        assertEquals(0, snapshot.pendingCustomers.size)
        assertEquals(1, snapshot.completedCustomers.size)
        assertEquals(0L, snapshot.totalOutstandingPaise)

        // 7. All historical events remain intact (2 credits + 3 payments + 1 due-date change = 6 events)
        assertEquals(6, snapshot.historyEvents.size)
        assertEquals(2, snapshot.historyEvents.count { it.eventType == HistoryEventType.CREDIT_ADDED })
        assertEquals(3, snapshot.historyEvents.count { it.eventType == HistoryEventType.PAYMENT_RECEIVED })
        assertEquals(1, snapshot.historyEvents.count { it.eventType == HistoryEventType.DUE_DATE_CHANGED })

        // 8. Archiving customer preserves all financial history
        repository.archiveCustomer(firstCredit.customerId).getOrThrow()
        snapshot = repository.ledgerSnapshotFlow.first()
        assertEquals(0, snapshot.completedCustomers.size)
        assertEquals(1, snapshot.archivedCustomers.size)
        assertEquals(6, snapshot.historyEvents.size)
    }

    @Test
    fun `sample data loads cleanly and clears without touching real user records`() = runBlocking {
        // Real user credit
        repository.createCredit(
            existingCustomerId = null,
            newCustomerName = "Real Shop Customer",
            newCustomerPhone = null,
            amountPaise = 5_000_00L,
            creditDateEpochDay = fixedToday,
            dueDateEpochDay = fixedToday + 7,
            notes = null
        ).getOrThrow()

        // Load sample data
        repository.loadSampleData().getOrThrow()
        var snapshot = repository.ledgerSnapshotFlow.first()
        assertTrue(snapshot.hasSampleData)
        assertEquals(6, snapshot.customers.size) // 1 real + 5 sample
        // Sample pending (40k + 15.5k + 8k + 32k = 95.5k) + real 5k = 1,00,500
        assertEquals(100_500_00L, snapshot.totalOutstandingPaise)

        // Clear sample data — real customer must remain completely untouched
        repository.clearSampleData().getOrThrow()
        snapshot = repository.ledgerSnapshotFlow.first()
        assertFalse(snapshot.hasSampleData)
        assertEquals(1, snapshot.customers.size)
        assertEquals("Real Shop Customer", snapshot.customers.first().customer.name)
        assertEquals(5_000_00L, snapshot.totalOutstandingPaise)
    }
}
