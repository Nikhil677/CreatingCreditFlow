package com.example.creditflow.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.creditflow.data.local.AttachmentStorageManager
import com.example.creditflow.data.repository.CreditFlowRepository
import com.example.creditflow.data.repository.LedgerSnapshot
import com.example.creditflow.domain.FinancialCalculator
import com.example.creditflow.domain.model.CollectionSummary
import com.example.creditflow.domain.model.CustomerPaymentStatus
import com.example.creditflow.domain.model.CustomerSummary
import com.example.creditflow.domain.model.DateRange
import com.example.creditflow.domain.model.DateRangePreset
import com.example.creditflow.domain.model.HistoryEvent
import com.example.creditflow.domain.model.HistoryEventType
import com.example.creditflow.domain.model.PendingSortOrder
import com.example.creditflow.domain.model.StatusFilter
import com.example.creditflow.domain.model.TransactionStatus
import com.example.creditflow.util.DateFormatter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PendingFilterState(
    val searchQuery: String = "",
    val sortOrder: PendingSortOrder = PendingSortOrder.OLDEST_DUE_DATE,
    val selectedStatuses: Set<StatusFilter> = emptySet()
)

data class HistoryFilterState(
    val searchQuery: String = "",
    val dateRange: DateRange? = null,
    val selectedEventTypes: Set<HistoryEventType> = emptySet(),
    val selectedStatuses: Set<StatusFilter> = emptySet(),
    val selectedCustomerId: Long? = null
) {
    val activeFilterCount: Int
        get() = (if (dateRange != null) 1 else 0) +
            (if (selectedEventTypes.isNotEmpty()) 1 else 0) +
            (if (selectedStatuses.isNotEmpty()) 1 else 0) +
            (if (selectedCustomerId != null) 1 else 0)
}

data class LedgerUiState(
    val isLoading: Boolean = true,
    val snapshot: LedgerSnapshot = LedgerSnapshot(),
    val dashboardDateRange: DateRange = DateFormatter.resolvePresetRange(DateRangePreset.LAST_30_DAYS),
    val collectionSummary: CollectionSummary = CollectionSummary(
        dateRange = DateFormatter.resolvePresetRange(DateRangePreset.LAST_30_DAYS),
        collectedPaise = 0L,
        paymentCount = 0,
        previousPeriodCollectedPaise = 0L,
        deltaPaise = 0L
    ),
    val priorityPendingCustomers: List<CustomerSummary> = emptyList(),
    val pendingFilter: PendingFilterState = PendingFilterState(),
    val filteredPendingCustomers: List<CustomerSummary> = emptyList(),
    val completedSearchQuery: String = "",
    val filteredCompletedCustomers: List<CustomerSummary> = emptyList(),
    val historyFilter: HistoryFilterState = HistoryFilterState(),
    val filteredHistoryEvents: List<HistoryEvent> = emptyList(),
    val statusMessage: String? = null
)

class LedgerViewModel(
    private val repository: CreditFlowRepository,
    private val attachmentStorageManager: AttachmentStorageManager
) : ViewModel() {

    private val _dashboardDateRange = MutableStateFlow(
        DateFormatter.resolvePresetRange(DateRangePreset.LAST_30_DAYS)
    )
    private val _pendingFilter = MutableStateFlow(PendingFilterState())
    private val _completedSearch = MutableStateFlow("")
    private val _historyFilter = MutableStateFlow(HistoryFilterState())
    private val _statusMessage = MutableStateFlow<String?>(null)

    private val filterBundleFlow = combine(
        _dashboardDateRange,
        _pendingFilter,
        _completedSearch,
        _historyFilter,
        _statusMessage
    ) { range, pendingFilter, completedSearch, historyFilter, message ->
        FilterBundle(range, pendingFilter, completedSearch, historyFilter, message)
    }

    private data class FilterBundle(
        val dashboardDateRange: DateRange,
        val pendingFilter: PendingFilterState,
        val completedSearch: String,
        val historyFilter: HistoryFilterState,
        val statusMessage: String?
    )

    val uiState: StateFlow<LedgerUiState> = combine(
        repository.ledgerSnapshotFlow,
        filterBundleFlow
    ) { snapshot, bundle ->
        val collectionSummary = FinancialCalculator.calculateCollectionSummary(
            allPayments = snapshot.allPayments,
            dateRange = bundle.dashboardDateRange
        )

        val priorityPending = snapshot.pendingCustomers
            .sortedWith(
                compareBy<CustomerSummary> {
                    when (it.status) {
                        CustomerPaymentStatus.OVERDUE -> 0
                        CustomerPaymentStatus.DUE_SOON -> 1
                        CustomerPaymentStatus.UPCOMING -> 2
                        CustomerPaymentStatus.FULLY_PAID -> 3
                    }
                }.thenBy { it.nextDueDateEpochDay ?: Long.MAX_VALUE }
                    .thenByDescending { it.totalOutstandingPaise }
            )

        val filteredPending = applyPendingFilters(snapshot.pendingCustomers, bundle.pendingFilter)

        val completedQuery = bundle.completedSearch.trim()
        val filteredCompleted = snapshot.completedCustomers
            .filter { summary ->
                completedQuery.isEmpty() ||
                    summary.customer.name.contains(completedQuery, ignoreCase = true) ||
                    (summary.customer.phoneNumber?.contains(completedQuery, ignoreCase = true) == true)
            }
            .sortedByDescending { it.finalSettlementDateEpochDay ?: 0L }

        val filteredHistory = applyHistoryFilters(snapshot.historyEvents, bundle.historyFilter)

        LedgerUiState(
            isLoading = false,
            snapshot = snapshot,
            dashboardDateRange = bundle.dashboardDateRange,
            collectionSummary = collectionSummary,
            priorityPendingCustomers = priorityPending,
            pendingFilter = bundle.pendingFilter,
            filteredPendingCustomers = filteredPending,
            completedSearchQuery = bundle.completedSearch,
            filteredCompletedCustomers = filteredCompleted,
            historyFilter = bundle.historyFilter,
            filteredHistoryEvents = filteredHistory,
            statusMessage = bundle.statusMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LedgerUiState(isLoading = true)
    )

    private fun applyPendingFilters(
        customers: List<CustomerSummary>,
        filter: PendingFilterState
    ): List<CustomerSummary> {
        val query = filter.searchQuery.trim()
        val filtered = customers.filter { summary ->
            val matchesQuery = query.isEmpty() ||
                summary.customer.name.contains(query, ignoreCase = true) ||
                (summary.customer.phoneNumber?.contains(query, ignoreCase = true) == true)

            val matchesStatus = if (filter.selectedStatuses.isEmpty()) {
                true
            } else {
                filter.selectedStatuses.any { statusFilter ->
                    when (statusFilter) {
                        StatusFilter.OVERDUE -> summary.status == CustomerPaymentStatus.OVERDUE
                        StatusFilter.DUE_SOON -> summary.status == CustomerPaymentStatus.DUE_SOON
                        StatusFilter.UPCOMING -> summary.status == CustomerPaymentStatus.UPCOMING
                        StatusFilter.PARTIALLY_PAID -> summary.hasPartiallyPaidTransaction
                        StatusFilter.FULLY_PAID -> summary.status == CustomerPaymentStatus.FULLY_PAID
                    }
                }
            }
            matchesQuery && matchesStatus
        }

        return when (filter.sortOrder) {
            PendingSortOrder.HIGHEST_OUTSTANDING -> filtered.sortedByDescending { it.totalOutstandingPaise }
            PendingSortOrder.OLDEST_DUE_DATE -> filtered.sortedWith(
                compareBy<CustomerSummary> { it.nextDueDateEpochDay ?: Long.MAX_VALUE }
                    .thenByDescending { it.totalOutstandingPaise }
            )
            PendingSortOrder.NEWEST_CREDIT -> filtered.sortedByDescending { it.latestCreditDateEpochDay ?: 0L }
        }
    }

    private fun applyHistoryFilters(
        events: List<HistoryEvent>,
        filter: HistoryFilterState
    ): List<HistoryEvent> {
        val query = filter.searchQuery.trim()
        return events.filter { event ->
            val matchesQuery = query.isEmpty() ||
                event.customerName.contains(query, ignoreCase = true) ||
                event.transactionReference.contains(query, ignoreCase = true)

            val matchesRange = filter.dateRange == null ||
                event.eventDateEpochDay in filter.dateRange.startEpochDay..filter.dateRange.endEpochDay

            val matchesType = filter.selectedEventTypes.isEmpty() ||
                event.eventType in filter.selectedEventTypes

            val matchesCustomer = filter.selectedCustomerId == null ||
                event.customerId == filter.selectedCustomerId

            val matchesStatus = if (filter.selectedStatuses.isEmpty()) {
                true
            } else {
                filter.selectedStatuses.any { statusFilter ->
                    when (statusFilter) {
                        StatusFilter.OVERDUE -> event.transactionStatus == TransactionStatus.OVERDUE
                        StatusFilter.DUE_SOON -> event.transactionStatus == TransactionStatus.DUE_SOON
                        StatusFilter.UPCOMING -> event.transactionStatus == TransactionStatus.UPCOMING
                        StatusFilter.FULLY_PAID -> event.transactionStatus == TransactionStatus.FULLY_PAID
                        StatusFilter.PARTIALLY_PAID -> event.isTransactionPartiallyPaid
                    }
                }
            }

            matchesQuery && matchesRange && matchesType && matchesCustomer && matchesStatus
        }
    }

    // Dashboard actions
    fun updateDashboardDateRange(range: DateRange) {
        if (range.isValid) {
            _dashboardDateRange.value = range
        }
    }

    // Pending actions
    fun updatePendingSearch(query: String) {
        _pendingFilter.update { it.copy(searchQuery = query) }
    }

    fun updatePendingSort(sortOrder: PendingSortOrder) {
        _pendingFilter.update { it.copy(sortOrder = sortOrder) }
    }

    fun updatePendingStatusFilters(statuses: Set<StatusFilter>) {
        _pendingFilter.update { it.copy(selectedStatuses = statuses) }
    }

    fun clearPendingFilters() {
        _pendingFilter.update { it.copy(selectedStatuses = emptySet(), sortOrder = PendingSortOrder.OLDEST_DUE_DATE) }
    }

    // Completed actions
    fun updateCompletedSearch(query: String) {
        _completedSearch.value = query
    }

    // History actions
    fun updateHistorySearch(query: String) {
        _historyFilter.update { it.copy(searchQuery = query) }
    }

    fun updateHistoryFilter(newFilter: HistoryFilterState) {
        _historyFilter.value = newFilter
    }

    fun clearHistoryFilters() {
        _historyFilter.update {
            HistoryFilterState(searchQuery = it.searchQuery)
        }
    }

    // Customer management actions
    fun updateCustomer(customerId: Long, name: String, phone: String?) {
        viewModelScope.launch {
            repository.updateCustomer(customerId, name, phone)
                .onSuccess { _statusMessage.value = "Customer details updated." }
                .onFailure { _statusMessage.value = it.message ?: "Could not update customer." }
        }
    }

    fun archiveCustomer(customerId: Long) {
        viewModelScope.launch {
            repository.archiveCustomer(customerId)
                .onSuccess { _statusMessage.value = "Customer archived. Financial history preserved." }
                .onFailure { _statusMessage.value = it.message ?: "Could not archive customer." }
        }
    }

    fun restoreCustomer(customerId: Long) {
        viewModelScope.launch {
            repository.restoreCustomer(customerId)
                .onSuccess { _statusMessage.value = "Customer restored to active ledger." }
                .onFailure { _statusMessage.value = it.message ?: "Could not restore customer." }
        }
    }

    fun reviseDueDate(transactionId: Long, newDueDateEpochDay: Long) {
        viewModelScope.launch {
            repository.reviseTransactionDueDate(transactionId, newDueDateEpochDay)
                .onSuccess { _statusMessage.value = "Due date revised. Original due date preserved." }
                .onFailure { _statusMessage.value = it.message ?: "Could not revise due date." }
        }
    }

    fun attachPhotosToTransaction(transactionId: Long, uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val savedPaths = attachmentStorageManager.copyUrisToAppStorage(uris)
            if (savedPaths.isEmpty()) {
                _statusMessage.value = "Could not save selected bill photo."
                return@launch
            }
            repository.addBillAttachments(transactionId, savedPaths)
                .onSuccess {
                    val count = savedPaths.size
                    _statusMessage.value = if (count == 1) "Bill photo attached." else "$count bill photos attached."
                }
                .onFailure { _statusMessage.value = it.message ?: "Could not attach bill photo." }
        }
    }

    // Sample data actions
    fun loadSampleData() {
        viewModelScope.launch {
            repository.loadSampleData()
                .onSuccess { _statusMessage.value = "Sample ledger loaded. Clear anytime in Settings." }
                .onFailure { _statusMessage.value = it.message ?: "Could not load sample data." }
        }
    }

    fun clearSampleData() {
        viewModelScope.launch {
            repository.clearSampleData()
                .onSuccess { _statusMessage.value = "Sample data cleared. Your real records are safe." }
                .onFailure { _statusMessage.value = it.message ?: "Could not clear sample data." }
        }
    }

    // Settings actions
    fun updateShopName(name: String) {
        viewModelScope.launch { repository.updateShopName(name) }
    }

    fun updateDueSoonThresholdDays(days: Int) {
        viewModelScope.launch { repository.updateDueSoonThresholdDays(days) }
    }

    fun updateRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.updateRemindersEnabled(enabled) }
    }

    fun updateUpcomingRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.updateUpcomingRemindersEnabled(enabled) }
    }

    fun updateOverdueRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.updateOverdueRemindersEnabled(enabled) }
    }

    fun updateReminderTime(hour: Int, minute: Int) {
        viewModelScope.launch { repository.updateReminderTime(hour, minute) }
    }

    fun triggerImmediateReminderCheck() {
        repository.triggerImmediateReminderCheck()
        _statusMessage.value = "Reminder check scheduled."
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    companion object {
        fun factory(
            repository: CreditFlowRepository,
            attachmentStorageManager: AttachmentStorageManager
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return LedgerViewModel(repository, attachmentStorageManager) as T
            }
        }
    }
}
