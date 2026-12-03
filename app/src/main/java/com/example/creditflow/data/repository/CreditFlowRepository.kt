package com.example.creditflow.data.repository

import androidx.room.withTransaction
import com.example.creditflow.data.local.CreditFlowDatabase
import com.example.creditflow.data.local.UserPreferencesRepository
import com.example.creditflow.data.local.entity.BillAttachmentEntity
import com.example.creditflow.data.local.entity.CreditTransactionEntity
import com.example.creditflow.data.local.entity.CustomerEntity
import com.example.creditflow.data.local.entity.DueDateChangeEntity
import com.example.creditflow.data.local.entity.PaymentRecordEntity
import com.example.creditflow.data.mapper.toDomain
import com.example.creditflow.data.mapper.toRaw
import com.example.creditflow.domain.FinancialCalculator
import com.example.creditflow.domain.model.CreditTransactionSummary
import com.example.creditflow.domain.model.CustomerPaymentStatus
import com.example.creditflow.domain.model.CustomerSummary
import com.example.creditflow.domain.model.HistoryEvent
import com.example.creditflow.domain.model.PaymentRecord
import com.example.creditflow.domain.model.UserPreferences
import com.example.creditflow.domain.model.ValidationResult
import com.example.creditflow.notifications.ReminderScheduler
import com.example.creditflow.util.DateFormatter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate
import java.time.ZoneId

data class LedgerSnapshot(
    val customers: List<CustomerSummary> = emptyList(),
    val pendingCustomers: List<CustomerSummary> = emptyList(),
    val completedCustomers: List<CustomerSummary> = emptyList(),
    val archivedCustomers: List<CustomerSummary> = emptyList(),
    val allTransactions: List<CreditTransactionSummary> = emptyList(),
    val allPayments: List<PaymentRecord> = emptyList(),
    val historyEvents: List<HistoryEvent> = emptyList(),
    val totalOutstandingPaise: Long = 0L,
    val totalCreditIssuedPaise: Long = 0L,
    val totalPaymentsReceivedPaise: Long = 0L,
    val pendingCustomerCount: Int = 0,
    val overdueCustomerCount: Int = 0,
    val hasSampleData: Boolean = false,
    val preferences: UserPreferences = UserPreferences()
)

data class CreditCreationResult(
    val customerId: Long,
    val customerName: String,
    val transactionId: Long,
    val referenceCode: String,
    val newCustomerTotalOutstandingPaise: Long
)

data class PaymentRecordingResult(
    val paymentId: Long,
    val customerId: Long,
    val customerName: String,
    val transactionReference: String,
    val amountPaidPaise: Long,
    val transactionRemainingAfterPaise: Long,
    val transactionFullyPaid: Boolean,
    val customerMovedToCompleted: Boolean
)

/**
 * Single source of truth for all CreditFlow financial records.
 * Performs atomic Room transactions, enforces exact integer-paise financial rules,
 * preserves append-only payment and due-date histories, and keeps sample data strictly isolated.
 */
class CreditFlowRepository(
    private val database: CreditFlowDatabase,
    private val preferencesRepository: UserPreferencesRepository,
    private val reminderScheduler: ReminderScheduler? = null,
    private val todayProvider: () -> Long = { DateFormatter.todayEpochDay() }
) {
    private val customerDao = database.customerDao()
    private val transactionDao = database.creditTransactionDao()
    private val paymentDao = database.paymentRecordDao()
    private val dueDateChangeDao = database.dueDateChangeDao()
    private val attachmentDao = database.billAttachmentDao()

    private data class RawLedgerRows(
        val customers: List<CustomerEntity>,
        val transactions: List<CreditTransactionEntity>,
        val payments: List<PaymentRecordEntity>,
        val dueDateChanges: List<DueDateChangeEntity>,
        val attachments: List<BillAttachmentEntity>
    )

    private val rawRowsFlow: Flow<RawLedgerRows> = combine(
        customerDao.observeAllCustomers(),
        transactionDao.observeAllTransactions(),
        paymentDao.observeAllPayments(),
        dueDateChangeDao.observeAllDueDateChanges(),
        attachmentDao.observeAllAttachments()
    ) { customers, transactions, payments, dueDateChanges, attachments ->
        RawLedgerRows(customers, transactions, payments, dueDateChanges, attachments)
    }

    val ledgerSnapshotFlow: Flow<LedgerSnapshot> = combine(
        rawRowsFlow,
        preferencesRepository.preferencesFlow
    ) { raw, prefs ->
        buildLedgerSnapshot(raw, prefs)
    }

    val preferencesFlow: Flow<UserPreferences> = preferencesRepository.preferencesFlow

    private fun buildLedgerSnapshot(
        raw: RawLedgerRows,
        prefs: UserPreferences
    ): LedgerSnapshot {
        val today = todayProvider()
        val customerMap = raw.customers.associateBy { it.id }
        val paymentsByTx = raw.payments.map { it.toDomain() }.groupBy { it.creditTransactionId }
        val changesByTx = raw.dueDateChanges.map { it.toDomain() }.groupBy { it.creditTransactionId }
        val attachmentsByTx = raw.attachments.map { it.toDomain() }.groupBy { it.creditTransactionId }

        val allTxSummaries = raw.transactions
            .filter { !it.isArchived }
            .mapNotNull { txEntity ->
                val customer = customerMap[txEntity.customerId] ?: return@mapNotNull null
                FinancialCalculator.calculateTransactionSummary(
                    tx = txEntity.toRaw(),
                    customerName = customer.name,
                    payments = paymentsByTx[txEntity.id].orEmpty(),
                    dueDateChanges = changesByTx[txEntity.id].orEmpty(),
                    attachments = attachmentsByTx[txEntity.id].orEmpty(),
                    todayEpochDay = today,
                    dueSoonThresholdDays = prefs.dueSoonThresholdDays
                )
            }

        val txByCustomer = allTxSummaries.groupBy { it.customerId }
        val customerSummaries = raw.customers.map { entity ->
            val domainCustomer = entity.toDomain()
            FinancialCalculator.calculateCustomerSummary(
                customer = domainCustomer,
                transactions = txByCustomer[entity.id].orEmpty()
            )
        }

        val pendingCustomers = customerSummaries.filter { it.belongsInPending }
        val completedCustomers = customerSummaries.filter { it.belongsInCompleted }
        val archivedCustomers = customerSummaries.filter { it.customer.isArchived }

        val activeCustomerIds = raw.customers.filter { !it.isArchived }.map { it.id }.toSet()
        val activeTransactions = allTxSummaries.filter { it.customerId in activeCustomerIds }
        val activePayments = raw.payments
            .filter { it.customerId in activeCustomerIds }
            .map { it.toDomain() }

        val totalOutstanding = pendingCustomers.sumOf { it.totalOutstandingPaise }
        val totalCreditIssued = activeTransactions.sumOf { it.originalAmountPaise }
        val totalReceived = activePayments.sumOf { it.amountPaise }
        val overdueCount = pendingCustomers.count { it.status == CustomerPaymentStatus.OVERDUE }
        val historyEvents = FinancialCalculator.buildHistoryEvents(allTxSummaries)

        return LedgerSnapshot(
            customers = customerSummaries,
            pendingCustomers = pendingCustomers,
            completedCustomers = completedCustomers,
            archivedCustomers = archivedCustomers,
            allTransactions = allTxSummaries,
            allPayments = activePayments,
            historyEvents = historyEvents,
            totalOutstandingPaise = totalOutstanding,
            totalCreditIssuedPaise = totalCreditIssued,
            totalPaymentsReceivedPaise = totalReceived,
            pendingCustomerCount = pendingCustomers.size,
            overdueCustomerCount = overdueCount,
            hasSampleData = raw.customers.any { it.isSampleData },
            preferences = prefs
        )
    }

    /**
     * Creates a new credit for either a new customer or an existing customer.
     * Prevents duplicate customer records by reusing an existing active customer with the same normalized name.
     */
    suspend fun createCredit(
        existingCustomerId: Long?,
        newCustomerName: String?,
        newCustomerPhone: String?,
        amountPaise: Long,
        creditDateEpochDay: Long = todayProvider(),
        dueDateEpochDay: Long,
        notes: String?,
        attachmentPaths: List<String> = emptyList()
    ): Result<CreditCreationResult> {
        val amountCheck = FinancialCalculator.validateNewCreditAmount(amountPaise)
        if (amountCheck is ValidationResult.Invalid) {
            return Result.failure(IllegalArgumentException(amountCheck.message))
        }

        return runCatching {
            val now = System.currentTimeMillis()
            val creation = database.withTransaction {
                val resolvedCustomer: CustomerEntity = if (existingCustomerId != null) {
                    customerDao.getCustomerById(existingCustomerId)
                        ?: throw IllegalArgumentException("Selected customer could not be found.")
                } else {
                    val nameTrimmed = newCustomerName?.trim().orEmpty()
                    val nameCheck = FinancialCalculator.validateCustomerName(nameTrimmed)
                    if (nameCheck is ValidationResult.Invalid) {
                        throw IllegalArgumentException(nameCheck.message)
                    }
                    val existingByName = customerDao.findActiveByNormalizedName(nameTrimmed)
                    if (existingByName != null) {
                        val cleanedPhone = newCustomerPhone?.trim().takeUnless { it.isNullOrEmpty() }
                        if (existingByName.phoneNumber.isNullOrBlank() && cleanedPhone != null) {
                            val updated = existingByName.copy(phoneNumber = cleanedPhone, updatedAt = now)
                            customerDao.updateCustomer(updated)
                            updated
                        } else {
                            existingByName
                        }
                    } else {
                        val entity = CustomerEntity(
                            name = nameTrimmed,
                            phoneNumber = newCustomerPhone?.trim().takeUnless { it.isNullOrEmpty() },
                            createdAt = now,
                            updatedAt = now,
                            isArchived = false,
                            isSampleData = false
                        )
                        val newId = customerDao.insertCustomer(entity)
                        entity.copy(id = newId)
                    }
                }

                // Restore customer automatically if adding new credit to an archived account
                if (resolvedCustomer.isArchived) {
                    customerDao.updateCustomer(
                        resolvedCustomer.copy(isArchived = false, archivedAt = null, updatedAt = now)
                    )
                }

                val nextSeq = transactionDao.getMaxTransactionId() + 1L
                val referenceCode = FinancialCalculator.formatReferenceCode(nextSeq)
                val txEntity = CreditTransactionEntity(
                    customerId = resolvedCustomer.id,
                    referenceCode = referenceCode,
                    originalAmountPaise = amountPaise,
                    creditDateEpochDay = creditDateEpochDay,
                    originalDueDateEpochDay = dueDateEpochDay,
                    currentDueDateEpochDay = dueDateEpochDay,
                    notes = notes?.trim().takeUnless { it.isNullOrEmpty() },
                    createdAt = now,
                    isSampleData = false
                )
                val txId = transactionDao.insertTransaction(txEntity)

                if (attachmentPaths.isNotEmpty()) {
                    attachmentDao.insertAttachments(
                        attachmentPaths.map { path ->
                            BillAttachmentEntity(
                                creditTransactionId = txId,
                                filePath = path,
                                createdAt = now,
                                isSampleData = false
                            )
                        }
                    )
                }

                // Compute updated customer total outstanding directly from persistent tables
                val customerTxs = transactionDao.getAllTransactionsSnapshot()
                    .filter { it.customerId == resolvedCustomer.id && !it.isArchived }
                val totalOutstanding = customerTxs.sumOf { tx ->
                    val paid = paymentDao.getTotalPaidForTransaction(tx.id)
                    (tx.originalAmountPaise - paid).coerceAtLeast(0L)
                }

                CreditCreationResult(
                    customerId = resolvedCustomer.id,
                    customerName = resolvedCustomer.name,
                    transactionId = txId,
                    referenceCode = referenceCode,
                    newCustomerTotalOutstandingPaise = totalOutstanding
                )
            }

            syncRemindersWithCurrentLedger()
            creation
        }
    }

    /**
     * Records a new permanent PaymentRecord against a specific CreditTransaction.
     * Optionally records a DueDateChange when a partial payment leaves a remaining balance.
     * Never overwrites earlier payments or the original due date.
     */
    suspend fun recordPayment(
        creditTransactionId: Long,
        amountPaise: Long,
        paymentDateEpochDay: Long = todayProvider(),
        notes: String? = null,
        revisedDueDateEpochDay: Long? = null
    ): Result<PaymentRecordingResult> {
        return runCatching {
            val now = System.currentTimeMillis()
            val result = database.withTransaction {
                val tx = transactionDao.getTransactionById(creditTransactionId)
                    ?: throw IllegalArgumentException("Selected credit transaction could not be found.")
                val customer = customerDao.getCustomerById(tx.customerId)
                    ?: throw IllegalArgumentException("Customer record could not be found.")

                val alreadyPaid = paymentDao.getTotalPaidForTransaction(tx.id)
                val remainingBefore = (tx.originalAmountPaise - alreadyPaid).coerceAtLeast(0L)

                val validation = FinancialCalculator.validatePaymentAmount(amountPaise, remainingBefore)
                if (validation is ValidationResult.Invalid) {
                    throw IllegalArgumentException(validation.message)
                }

                val paymentEntity = PaymentRecordEntity(
                    creditTransactionId = tx.id,
                    customerId = tx.customerId,
                    amountPaise = amountPaise,
                    paymentDateEpochDay = paymentDateEpochDay,
                    notes = notes?.trim().takeUnless { it.isNullOrEmpty() },
                    createdAt = now,
                    isSampleData = tx.isSampleData
                )
                val paymentId = paymentDao.insertPayment(paymentEntity)

                val remainingAfter = (remainingBefore - amountPaise).coerceAtLeast(0L)
                val txFullyPaid = remainingAfter == 0L

                if (!txFullyPaid && revisedDueDateEpochDay != null && revisedDueDateEpochDay != tx.currentDueDateEpochDay) {
                    dueDateChangeDao.insertDueDateChange(
                        DueDateChangeEntity(
                            creditTransactionId = tx.id,
                            previousDueDateEpochDay = tx.currentDueDateEpochDay,
                            newDueDateEpochDay = revisedDueDateEpochDay,
                            changedAt = now,
                            isSampleData = tx.isSampleData
                        )
                    )
                    transactionDao.updateCurrentDueDate(tx.id, revisedDueDateEpochDay)
                }

                val customerTxs = transactionDao.getAllTransactionsSnapshot()
                    .filter { it.customerId == tx.customerId && !it.isArchived }
                val customerRemainingTotal = customerTxs.sumOf { item ->
                    val paid = paymentDao.getTotalPaidForTransaction(item.id)
                    (item.originalAmountPaise - paid).coerceAtLeast(0L)
                }

                PaymentRecordingResult(
                    paymentId = paymentId,
                    customerId = customer.id,
                    customerName = customer.name,
                    transactionReference = tx.referenceCode,
                    amountPaidPaise = amountPaise,
                    transactionRemainingAfterPaise = remainingAfter,
                    transactionFullyPaid = txFullyPaid,
                    customerMovedToCompleted = customerRemainingTotal == 0L
                )
            }

            syncRemindersWithCurrentLedger()
            result
        }
    }

    /**
     * Independently revises a transaction's due date while keeping originalDueDateEpochDay intact.
     */
    suspend fun reviseTransactionDueDate(
        creditTransactionId: Long,
        newDueDateEpochDay: Long
    ): Result<Unit> {
        return runCatching {
            val now = System.currentTimeMillis()
            database.withTransaction {
                val tx = transactionDao.getTransactionById(creditTransactionId)
                    ?: throw IllegalArgumentException("Credit transaction not found.")
                if (newDueDateEpochDay != tx.currentDueDateEpochDay) {
                    dueDateChangeDao.insertDueDateChange(
                        DueDateChangeEntity(
                            creditTransactionId = tx.id,
                            previousDueDateEpochDay = tx.currentDueDateEpochDay,
                            newDueDateEpochDay = newDueDateEpochDay,
                            changedAt = now,
                            isSampleData = tx.isSampleData
                        )
                    )
                    transactionDao.updateCurrentDueDate(tx.id, newDueDateEpochDay)
                }
            }
            syncRemindersWithCurrentLedger()
        }
    }

    suspend fun addBillAttachments(
        creditTransactionId: Long,
        filePaths: List<String>
    ): Result<Unit> {
        if (filePaths.isEmpty()) return Result.success(Unit)
        return runCatching {
            val now = System.currentTimeMillis()
            val tx = transactionDao.getTransactionById(creditTransactionId)
                ?: throw IllegalArgumentException("Credit transaction not found.")
            attachmentDao.insertAttachments(
                filePaths.map { path ->
                    BillAttachmentEntity(
                        creditTransactionId = tx.id,
                        filePath = path,
                        createdAt = now,
                        isSampleData = tx.isSampleData
                    )
                }
            )
        }
    }

    suspend fun updateCustomer(
        customerId: Long,
        newName: String,
        newPhoneNumber: String?
    ): Result<Unit> {
        val nameCheck = FinancialCalculator.validateCustomerName(newName)
        if (nameCheck is ValidationResult.Invalid) {
            return Result.failure(IllegalArgumentException(nameCheck.message))
        }
        return runCatching {
            database.withTransaction {
                val existing = customerDao.getCustomerById(customerId)
                    ?: throw IllegalArgumentException("Customer not found.")
                val trimmed = newName.trim()
                val duplicate = customerDao.findActiveByNormalizedName(trimmed)
                if (duplicate != null && duplicate.id != customerId) {
                    throw IllegalArgumentException("Another active customer with this name already exists.")
                }
                customerDao.updateCustomer(
                    existing.copy(
                        name = trimmed,
                        phoneNumber = newPhoneNumber?.trim().takeUnless { it.isNullOrEmpty() },
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    /**
     * Archives a customer without destroying any transactions, payments, or history.
     */
    suspend fun archiveCustomer(customerId: Long): Result<Unit> {
        return runCatching {
            val now = System.currentTimeMillis()
            database.withTransaction {
                val existing = customerDao.getCustomerById(customerId)
                    ?: throw IllegalArgumentException("Customer not found.")
                customerDao.updateCustomer(
                    existing.copy(isArchived = true, archivedAt = now, updatedAt = now)
                )
            }
            syncRemindersWithCurrentLedger()
        }
    }

    suspend fun restoreCustomer(customerId: Long): Result<Unit> {
        return runCatching {
            val now = System.currentTimeMillis()
            database.withTransaction {
                val existing = customerDao.getCustomerById(customerId)
                    ?: throw IllegalArgumentException("Customer not found.")
                customerDao.updateCustomer(
                    existing.copy(isArchived = false, archivedAt = null, updatedAt = now)
                )
            }
            syncRemindersWithCurrentLedger()
        }
    }

    /**
     * Inserts clearly tagged sample Indian shopkeeper records (around November 2026)
     * matching all sample scenarios. Can be cleared at any time without affecting real records.
     */
    suspend fun loadSampleData(): Result<Unit> {
        return runCatching {
            database.withTransaction {
                if (customerDao.countSampleCustomers() > 0) return@withTransaction

                val today = LocalDate.ofEpochDay(todayProvider())
                // Anchor sample records around November 2026 relative to today
                val baseDate = if (today.year == 2026 && today.monthValue in 11..12) {
                    today
                } else {
                    LocalDate.of(2026, 11, 28)
                }

                fun epochMillisFor(date: LocalDate, hour: Int = 11): Long =
                    date.atTime(hour, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

                val baseSeq = transactionDao.getMaxTransactionId()

                // 1. Ramesh Kumar — ₹40,000 outstanding (2 transactions: 1 partially paid & overdue w/ due-date revision + 1 upcoming)
                val rameshId = customerDao.insertCustomer(
                    CustomerEntity(
                        name = "Ramesh Kumar",
                        phoneNumber = "98201 44512",
                        createdAt = epochMillisFor(baseDate.minusDays(24), 10),
                        updatedAt = epochMillisFor(baseDate.minusDays(4), 15),
                        isSampleData = true
                    )
                )
                val rameshTx1CreditDate = baseDate.minusDays(24)
                val rameshTx1OrigDue = baseDate.minusDays(10)
                val rameshTx1RevDue = baseDate.minusDays(5) // Overdue
                val rameshTx1Id = transactionDao.insertTransaction(
                    CreditTransactionEntity(
                        customerId = rameshId,
                        referenceCode = FinancialCalculator.formatReferenceCode(baseSeq + 1),
                        originalAmountPaise = 35_000_00L,
                        creditDateEpochDay = rameshTx1CreditDate.toEpochDay(),
                        originalDueDateEpochDay = rameshTx1OrigDue.toEpochDay(),
                        currentDueDateEpochDay = rameshTx1RevDue.toEpochDay(),
                        notes = "Wholesale rice, oil tins & pulses — Bill #412",
                        createdAt = epochMillisFor(rameshTx1CreditDate, 10),
                        isSampleData = true
                    )
                )
                paymentDao.insertPayment(
                    PaymentRecordEntity(
                        creditTransactionId = rameshTx1Id,
                        customerId = rameshId,
                        amountPaise = 10_000_00L,
                        paymentDateEpochDay = baseDate.minusDays(12).toEpochDay(),
                        notes = "Part cash received at counter",
                        createdAt = epochMillisFor(baseDate.minusDays(12), 16),
                        isSampleData = true
                    )
                )
                dueDateChangeDao.insertDueDateChange(
                    DueDateChangeEntity(
                        creditTransactionId = rameshTx1Id,
                        previousDueDateEpochDay = rameshTx1OrigDue.toEpochDay(),
                        newDueDateEpochDay = rameshTx1RevDue.toEpochDay(),
                        changedAt = epochMillisFor(baseDate.minusDays(12), 16),
                        isSampleData = true
                    )
                )
                val rameshTx2Date = baseDate.minusDays(6)
                transactionDao.insertTransaction(
                    CreditTransactionEntity(
                        customerId = rameshId,
                        referenceCode = FinancialCalculator.formatReferenceCode(baseSeq + 2),
                        originalAmountPaise = 15_000_00L,
                        creditDateEpochDay = rameshTx2Date.toEpochDay(),
                        originalDueDateEpochDay = baseDate.plusDays(12).toEpochDay(),
                        currentDueDateEpochDay = baseDate.plusDays(12).toEpochDay(),
                        notes = "Festival stock refill — sugar & flour bags",
                        createdAt = epochMillisFor(rameshTx2Date, 11),
                        isSampleData = true
                    )
                )

                // 2. Suresh Patel — ₹15,500 outstanding (Partially paid + Due Soon)
                val sureshId = customerDao.insertCustomer(
                    CustomerEntity(
                        name = "Suresh Patel",
                        phoneNumber = "98790 22310",
                        createdAt = epochMillisFor(baseDate.minusDays(19), 9),
                        updatedAt = epochMillisFor(baseDate.minusDays(7), 14),
                        isSampleData = true
                    )
                )
                val sureshTxId = transactionDao.insertTransaction(
                    CreditTransactionEntity(
                        customerId = sureshId,
                        referenceCode = FinancialCalculator.formatReferenceCode(baseSeq + 3),
                        originalAmountPaise = 25_500_00L,
                        creditDateEpochDay = baseDate.minusDays(19).toEpochDay(),
                        originalDueDateEpochDay = baseDate.plusDays(2).toEpochDay(),
                        currentDueDateEpochDay = baseDate.plusDays(2).toEpochDay(),
                        notes = "Hardware & electrical fittings",
                        createdAt = epochMillisFor(baseDate.minusDays(19), 9),
                        isSampleData = true
                    )
                )
                paymentDao.insertPayment(
                    PaymentRecordEntity(
                        creditTransactionId = sureshTxId,
                        customerId = sureshId,
                        amountPaise = 10_000_00L,
                        paymentDateEpochDay = baseDate.minusDays(7).toEpochDay(),
                        notes = "UPI transfer received",
                        createdAt = epochMillisFor(baseDate.minusDays(7), 14),
                        isSampleData = true
                    )
                )

                // 3. Mahesh Sharma — ₹8,000 outstanding (Single unpaid Upcoming transaction)
                val maheshId = customerDao.insertCustomer(
                    CustomerEntity(
                        name = "Mahesh Sharma",
                        phoneNumber = "99102 67890",
                        createdAt = epochMillisFor(baseDate.minusDays(8), 12),
                        updatedAt = epochMillisFor(baseDate.minusDays(8), 12),
                        isSampleData = true
                    )
                )
                transactionDao.insertTransaction(
                    CreditTransactionEntity(
                        customerId = maheshId,
                        referenceCode = FinancialCalculator.formatReferenceCode(baseSeq + 4),
                        originalAmountPaise = 8_000_00L,
                        creditDateEpochDay = baseDate.minusDays(8).toEpochDay(),
                        originalDueDateEpochDay = baseDate.plusDays(14).toEpochDay(),
                        currentDueDateEpochDay = baseDate.plusDays(14).toEpochDay(),
                        notes = "Monthly kirana order",
                        createdAt = epochMillisFor(baseDate.minusDays(8), 12),
                        isSampleData = true
                    )
                )

                // 4. Sunil Jain — ₹32,000 outstanding (Overdue unpaid transaction)
                val sunilId = customerDao.insertCustomer(
                    CustomerEntity(
                        name = "Sunil Jain",
                        phoneNumber = "98114 33021",
                        createdAt = epochMillisFor(baseDate.minusDays(26), 13),
                        updatedAt = epochMillisFor(baseDate.minusDays(26), 13),
                        isSampleData = true
                    )
                )
                transactionDao.insertTransaction(
                    CreditTransactionEntity(
                        customerId = sunilId,
                        referenceCode = FinancialCalculator.formatReferenceCode(baseSeq + 5),
                        originalAmountPaise = 32_000_00L,
                        creditDateEpochDay = baseDate.minusDays(26).toEpochDay(),
                        originalDueDateEpochDay = baseDate.minusDays(7).toEpochDay(),
                        currentDueDateEpochDay = baseDate.minusDays(7).toEpochDay(),
                        notes = "Bulk packaging & cartons",
                        createdAt = epochMillisFor(baseDate.minusDays(26), 13),
                        isSampleData = true
                    )
                )

                // 5. Rajesh Gupta — ₹25,000 fully settled (2 partial payments)
                val rajeshId = customerDao.insertCustomer(
                    CustomerEntity(
                        name = "Rajesh Gupta",
                        phoneNumber = "97654 11890",
                        createdAt = epochMillisFor(baseDate.minusDays(29), 11),
                        updatedAt = epochMillisFor(baseDate.minusDays(15), 18),
                        isSampleData = true
                    )
                )
                val rajeshTxId = transactionDao.insertTransaction(
                    CreditTransactionEntity(
                        customerId = rajeshId,
                        referenceCode = FinancialCalculator.formatReferenceCode(baseSeq + 6),
                        originalAmountPaise = 25_000_00L,
                        creditDateEpochDay = baseDate.minusDays(29).toEpochDay(),
                        originalDueDateEpochDay = baseDate.minusDays(14).toEpochDay(),
                        currentDueDateEpochDay = baseDate.minusDays(14).toEpochDay(),
                        notes = "Catering dry fruits & spices",
                        createdAt = epochMillisFor(baseDate.minusDays(29), 11),
                        isSampleData = true
                    )
                )
                paymentDao.insertPayment(
                    PaymentRecordEntity(
                        creditTransactionId = rajeshTxId,
                        customerId = rajeshId,
                        amountPaise = 15_000_00L,
                        paymentDateEpochDay = baseDate.minusDays(20).toEpochDay(),
                        notes = "First installment via cash",
                        createdAt = epochMillisFor(baseDate.minusDays(20), 17),
                        isSampleData = true
                    )
                )
                paymentDao.insertPayment(
                    PaymentRecordEntity(
                        creditTransactionId = rajeshTxId,
                        customerId = rajeshId,
                        amountPaise = 10_000_00L,
                        paymentDateEpochDay = baseDate.minusDays(15).toEpochDay(),
                        notes = "Final settlement received",
                        createdAt = epochMillisFor(baseDate.minusDays(15), 18),
                        isSampleData = true
                    )
                )
            }
            syncRemindersWithCurrentLedger()
        }
    }

    /**
     * Removes ONLY clearly marked sample data records without touching any real user records.
     */
    suspend fun clearSampleData(): Result<Unit> {
        return runCatching {
            database.withTransaction {
                attachmentDao.deleteSampleAttachments()
                dueDateChangeDao.deleteSampleDueDateChanges()
                paymentDao.deleteSamplePayments()
                transactionDao.deleteSampleTransactions()
                customerDao.deleteSampleCustomers()
            }
            syncRemindersWithCurrentLedger()
        }
    }

    // Settings updates
    suspend fun updateShopName(name: String) = preferencesRepository.updateShopName(name)

    suspend fun updateDueSoonThresholdDays(days: Int) {
        preferencesRepository.updateDueSoonThresholdDays(days)
        syncRemindersWithCurrentLedger()
    }

    suspend fun updateRemindersEnabled(enabled: Boolean) {
        preferencesRepository.updateRemindersEnabled(enabled)
        syncRemindersWithCurrentLedger()
    }

    suspend fun updateUpcomingRemindersEnabled(enabled: Boolean) {
        preferencesRepository.updateUpcomingRemindersEnabled(enabled)
        syncRemindersWithCurrentLedger()
    }

    suspend fun updateOverdueRemindersEnabled(enabled: Boolean) {
        preferencesRepository.updateOverdueRemindersEnabled(enabled)
        syncRemindersWithCurrentLedger()
    }

    suspend fun updateReminderTime(hour: Int, minute: Int) {
        preferencesRepository.updateReminderTime(hour, minute)
        syncRemindersWithCurrentLedger()
    }

    fun triggerImmediateReminderCheck() {
        reminderScheduler?.triggerImmediateCheck()
    }

    private suspend fun syncRemindersWithCurrentLedger() {
        val scheduler = reminderScheduler ?: return
        val prefs = preferencesRepository.getSnapshot()
        val customers = customerDao.getAllCustomersSnapshot().filter { !it.isArchived }.map { it.id }.toSet()
        val txs = transactionDao.getAllTransactionsSnapshot().filter { !it.isArchived && it.customerId in customers }
        val hasAnyUnpaid = txs.any { tx ->
            val paid = paymentDao.getTotalPaidForTransaction(tx.id)
            tx.originalAmountPaise - paid > 0L
        }
        scheduler.syncReminders(prefs, hasAnyUnpaid)
    }
}
