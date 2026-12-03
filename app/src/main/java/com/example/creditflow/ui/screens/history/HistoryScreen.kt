package com.example.creditflow.ui.screens.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.creditflow.R
import com.example.creditflow.domain.model.CreditTransactionSummary
import com.example.creditflow.domain.model.CustomerSummary
import com.example.creditflow.domain.model.DateRangePreset
import com.example.creditflow.domain.model.HistoryEvent
import com.example.creditflow.domain.model.HistoryEventType
import com.example.creditflow.domain.model.StatusFilter
import com.example.creditflow.ui.components.BillPhotoViewerDialog
import com.example.creditflow.ui.components.CreditFlowSearchBar
import com.example.creditflow.ui.components.DateRangeSelectorSheet
import com.example.creditflow.ui.components.EmptyStatePanel
import com.example.creditflow.ui.components.LedgerCard
import com.example.creditflow.ui.components.PartiallyPaidBadge
import com.example.creditflow.ui.components.TransactionStatusBadge
import com.example.creditflow.ui.components.creditFlowFilterChipColors
import com.example.creditflow.ui.theme.CreditFlowColors
import com.example.creditflow.util.DateFormatter
import com.example.creditflow.util.IndianCurrencyFormatter
import com.example.creditflow.viewmodel.HistoryFilterState
import com.example.creditflow.viewmodel.LedgerUiState
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    uiState: LedgerUiState,
    onSearchChange: (String) -> Unit,
    onUpdateFilter: (HistoryFilterState) -> Unit,
    onClearFilters: () -> Unit,
    onOpenCustomerDetails: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var showFilterSheet by remember { mutableStateOf(false) }
    var inspectedTransactionId by remember { mutableStateOf<Long?>(null) }
    var viewingPhotoPath by remember { mutableStateOf<Pair<String, String>?>(null) }

    val filter = uiState.historyFilter
    val filteredEvents = uiState.filteredHistoryEvents

    val creditsInViewPaise = filteredEvents
        .filter { it.eventType == HistoryEventType.CREDIT_ADDED }
        .sumOf { it.amountPaise ?: 0L }
    val paymentsInViewPaise = filteredEvents
        .filter { it.eventType == HistoryEventType.PAYMENT_RECEIVED }
        .sumOf { it.amountPaise ?: 0L }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CreditFlowColors.MainBackground)
    ) {
        TopAppBar(
            title = {
                Text(
                    text = "Credit History",
                    style = MaterialTheme.typography.headlineMedium,
                    color = CreditFlowColors.DarkNavy
                )
            },
            actions = {
                OutlinedButton(
                    onClick = { showFilterSheet = true },
                    border = BorderStroke(
                        1.dp,
                        if (filter.activeFilterCount > 0) CreditFlowColors.DeepNavy else CreditFlowColors.BorderSand
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .padding(end = 12.dp)
                        .testTag("history_filter_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.FilterList,
                        contentDescription = null,
                        tint = CreditFlowColors.DeepNavy,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (filter.activeFilterCount > 0) "Filters (${filter.activeFilterCount})" else "Filters",
                        style = MaterialTheme.typography.labelMedium,
                        color = CreditFlowColors.DeepNavy
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = CreditFlowColors.MainBackground
            )
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 4.dp,
                bottom = 104.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Financial summary ledger header
            item(key = "history_summary") {
                LedgerCard(
                    containerColor = CreditFlowColors.DarkNavy,
                    borderColor = CreditFlowColors.MutedBlueBorder,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${filteredEvents.size} RECORDED EVENT${if (filteredEvents.size == 1) "" else "S"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = CreditFlowColors.SoftBeigeOnDark
                            )
                            Text(
                                text = "Outstanding: ${IndianCurrencyFormatter.formatPaise(uiState.snapshot.totalOutstandingPaise)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = CreditFlowColors.BeigeOnDark
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Credits Issued",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CreditFlowColors.SoftBeigeOnDark
                                )
                                Text(
                                    text = IndianCurrencyFormatter.formatPaise(creditsInViewPaise),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = CreditFlowColors.BeigeOnDark
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Payments Received",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CreditFlowColors.SoftBeigeOnDark
                                )
                                Text(
                                    text = IndianCurrencyFormatter.formatPaise(paymentsInViewPaise),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = CreditFlowColors.LightGreen
                                )
                            }
                        }
                    }
                }
            }

            item(key = "history_search") {
                CreditFlowSearchBar(
                    query = filter.searchQuery,
                    onQueryChange = onSearchChange,
                    placeholder = "Search history by customer or bill ref...",
                    testTag = "history_search_input"
                )
            }

            if (filteredEvents.isEmpty()) {
                item(key = "history_empty") {
                    val isFiltering = filter.searchQuery.isNotBlank() || filter.activeFilterCount > 0
                    EmptyStatePanel(
                        title = if (isFiltering) "No Matching Records" else "No Financial History Yet",
                        subtitle = if (isFiltering) {
                            "No ledger events match your current search and filter criteria."
                        } else {
                            "Every credit issued, payment received, and due-date change is permanently logged here."
                        },
                        primaryActionLabel = if (isFiltering) "Clear All Filters" else null,
                        onPrimaryAction = if (isFiltering) {
                            {
                                onSearchChange("")
                                onClearFilters()
                            }
                        } else null
                    )
                }
            } else {
                items(
                    items = filteredEvents,
                    key = { it.uniqueKey }
                ) { event ->
                    HistoryEventCard(
                        event = event,
                        onClick = { inspectedTransactionId = event.creditTransactionId }
                    )
                }
            }
        }
    }

    if (showFilterSheet) {
        HistoryFilterSheet(
            currentFilter = filter,
            customers = uiState.snapshot.customers,
            onApply = { updated ->
                onUpdateFilter(updated)
                showFilterSheet = false
            },
            onClearAll = {
                onClearFilters()
                showFilterSheet = false
            },
            onDismiss = { showFilterSheet = false }
        )
    }

    val inspectedTx = inspectedTransactionId?.let { txId ->
        uiState.snapshot.allTransactions.firstOrNull { it.id == txId }
    }
    if (inspectedTx != null) {
        HistoryTransactionDetailSheet(
            transaction = inspectedTx,
            onDismiss = { inspectedTransactionId = null },
            onViewPhoto = { path ->
                viewingPhotoPath = path to "${inspectedTx.customerName} • ${inspectedTx.referenceCode}"
            },
            onOpenCustomer = {
                val custId = inspectedTx.customerId
                inspectedTransactionId = null
                onOpenCustomerDetails(custId)
            }
        )
    }

    viewingPhotoPath?.let { (path, title) ->
        BillPhotoViewerDialog(
            filePath = path,
            title = title,
            onDismiss = { viewingPhotoPath = null }
        )
    }
}

@Composable
private fun HistoryEventCard(
    event: HistoryEvent,
    onClick: () -> Unit
) {
    val (accentColor, badgeBg, icon) = when (event.eventType) {
        HistoryEventType.CREDIT_ADDED -> Triple(
            CreditFlowColors.DeepNavy,
            CreditFlowColors.SoftNavyTint,
            Icons.AutoMirrored.Filled.ReceiptLong
        )
        HistoryEventType.PAYMENT_RECEIVED -> Triple(
            CreditFlowColors.SuccessGreen,
            CreditFlowColors.LightGreen,
            Icons.Default.Payments
        )
        HistoryEventType.DUE_DATE_CHANGED -> Triple(
            CreditFlowColors.WarningOrange,
            CreditFlowColors.LightOrange,
            Icons.Default.EditCalendar
        )
    }

    LedgerCard(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("history_item_${event.uniqueKey}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = badgeBg,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = event.customerName,
                        style = MaterialTheme.typography.titleMedium,
                        color = CreditFlowColors.Charcoal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (event.amountPaise != null) {
                        val prefix = if (event.eventType == HistoryEventType.PAYMENT_RECEIVED) "+" else ""
                        Text(
                            text = "$prefix${IndianCurrencyFormatter.formatPaise(event.amountPaise)}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = accentColor
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = event.eventType.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = accentColor
                    )
                    Text("•", color = CreditFlowColors.MutedText)
                    Text(
                        text = event.transactionReference,
                        style = MaterialTheme.typography.labelMedium,
                        color = CreditFlowColors.DarkNavy
                    )
                    Text("•", color = CreditFlowColors.MutedText)
                    Text(
                        text = DateFormatter.formatEpochDay(event.eventDateEpochDay),
                        style = MaterialTheme.typography.bodySmall,
                        color = CreditFlowColors.MutedText
                    )
                }

                if (event.eventType == HistoryEventType.DUE_DATE_CHANGED &&
                    event.previousDueDateEpochDay != null &&
                    event.newDueDateEpochDay != null
                ) {
                    Text(
                        text = "${DateFormatter.formatEpochDay(event.previousDueDateEpochDay)} → ${DateFormatter.formatEpochDay(event.newDueDateEpochDay)}",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = CreditFlowColors.DarkOrange
                    )
                }

                if (event.balanceAfterEventPaise != null) {
                    Text(
                        text = "Balance after event: ${IndianCurrencyFormatter.formatPaise(event.balanceAfterEventPaise)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = CreditFlowColors.MutedText
                    )
                }

                if (!event.notes.isNullOrBlank()) {
                    Text(
                        text = event.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = CreditFlowColors.MutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun HistoryFilterSheet(
    currentFilter: HistoryFilterState,
    customers: List<CustomerSummary>,
    onApply: (HistoryFilterState) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedRange by remember(currentFilter) { mutableStateOf(currentFilter.dateRange) }
    var selectedTypes by remember(currentFilter) { mutableStateOf(currentFilter.selectedEventTypes) }
    var selectedStatuses by remember(currentFilter) { mutableStateOf(currentFilter.selectedStatuses) }
    var selectedCustomerId by remember(currentFilter) { mutableStateOf(currentFilter.selectedCustomerId) }
    var showDateRangeSheet by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CreditFlowColors.PrimarySurface,
        contentColor = CreditFlowColors.Charcoal
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Filter History",
                style = MaterialTheme.typography.headlineMedium,
                color = CreditFlowColors.DarkNavy
            )

            // Date range
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Date Range", style = MaterialTheme.typography.titleSmall, color = CreditFlowColors.Charcoal)
                OutlinedButton(
                    onClick = { showDateRangeSheet = true },
                    border = BorderStroke(1.dp, CreditFlowColors.DeepNavy),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Default.CalendarMonth, null, tint = CreditFlowColors.DeepNavy, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = selectedRange?.let {
                            "${DateFormatter.formatEpochDay(it.startEpochDay)} – ${DateFormatter.formatEpochDay(it.endEpochDay)}"
                        } ?: "Any Date Range",
                        color = CreditFlowColors.DeepNavy
                    )
                }
            }

            // Transaction Type
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Event Type", style = MaterialTheme.typography.titleSmall, color = CreditFlowColors.Charcoal)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HistoryEventType.entries.forEach { type ->
                        val selected = type in selectedTypes
                        FilterChip(
                            selected = selected,
                            onClick = {
                                selectedTypes = if (selected) selectedTypes - type else selectedTypes + type
                            },
                            label = { Text(type.label) },
                            leadingIcon = if (selected) {
                                { Icon(Icons.Default.Check, null, Modifier.size(16.dp)) }
                            } else null,
                            colors = creditFlowFilterChipColors()
                        )
                    }
                }
            }

            // Payment Status
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Transaction Status", style = MaterialTheme.typography.titleSmall, color = CreditFlowColors.Charcoal)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatusFilter.entries.forEach { status ->
                        val selected = status in selectedStatuses
                        FilterChip(
                            selected = selected,
                            onClick = {
                                selectedStatuses = if (selected) selectedStatuses - status else selectedStatuses + status
                            },
                            label = { Text(status.label) },
                            leadingIcon = if (selected) {
                                { Icon(Icons.Default.Check, null, Modifier.size(16.dp)) }
                            } else null,
                            colors = creditFlowFilterChipColors()
                        )
                    }
                }
            }

            // Customer Filter
            if (customers.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Customer", style = MaterialTheme.typography.titleSmall, color = CreditFlowColors.Charcoal)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedCustomerId == null,
                            onClick = { selectedCustomerId = null },
                            label = { Text("All Customers") },
                            colors = creditFlowFilterChipColors()
                        )
                        customers.forEach { summary ->
                            val selected = selectedCustomerId == summary.customer.id
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    selectedCustomerId = if (selected) null else summary.customer.id
                                },
                                label = { Text(summary.customer.name) },
                                colors = creditFlowFilterChipColors()
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onClearAll,
                    border = BorderStroke(1.dp, CreditFlowColors.BorderSand),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("Clear All", color = CreditFlowColors.Charcoal)
                }
                Button(
                    onClick = {
                        onApply(
                            currentFilter.copy(
                                dateRange = selectedRange,
                                selectedEventTypes = selectedTypes,
                                selectedStatuses = selectedStatuses,
                                selectedCustomerId = selectedCustomerId
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CreditFlowColors.DeepNavy,
                        contentColor = CreditFlowColors.BeigeOnDark
                    ),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("Apply Filters")
                }
            }
        }
    }

    if (showDateRangeSheet) {
        DateRangeSelectorSheet(
            initialRange = selectedRange ?: DateFormatter.resolvePresetRange(DateRangePreset.LAST_30_DAYS),
            onApply = { selectedRange = it },
            onDismiss = { showDateRangeSheet = false },
            allowClear = true,
            onClear = { selectedRange = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HistoryTransactionDetailSheet(
    transaction: CreditTransactionSummary,
    onDismiss: () -> Unit,
    onViewPhoto: (String) -> Unit,
    onOpenCustomer: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CreditFlowColors.PrimarySurface,
        contentColor = CreditFlowColors.Charcoal
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${transaction.referenceCode} • ${transaction.customerName}",
                        style = MaterialTheme.typography.headlineSmall,
                        color = CreditFlowColors.DarkNavy
                    )
                    Text(
                        text = "Credit Date: ${DateFormatter.formatEpochDay(transaction.creditDateEpochDay)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = CreditFlowColors.MutedText
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TransactionStatusBadge(status = transaction.status)
                    if (transaction.isPartiallyPaid) PartiallyPaidBadge()
                }
            }

            // Summary numbers
            Surface(
                color = CreditFlowColors.MainBackground,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, CreditFlowColors.BorderSand),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Original", style = MaterialTheme.typography.labelSmall, color = CreditFlowColors.MutedText)
                        Text(
                            IndianCurrencyFormatter.formatPaise(transaction.originalAmountPaise),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = CreditFlowColors.DarkNavy
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Received", style = MaterialTheme.typography.labelSmall, color = CreditFlowColors.MutedText)
                        Text(
                            IndianCurrencyFormatter.formatPaise(transaction.totalPaidPaise),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = CreditFlowColors.SuccessGreen
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Remaining", style = MaterialTheme.typography.labelSmall, color = CreditFlowColors.MutedText)
                        Text(
                            IndianCurrencyFormatter.formatPaise(transaction.remainingBalancePaise),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (transaction.remainingBalancePaise > 0L) CreditFlowColors.OverdueRed else CreditFlowColors.SuccessGreen
                        )
                    }
                }
            }

            // Due Dates
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Original Due Date: ${DateFormatter.formatEpochDay(transaction.originalDueDateEpochDay)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CreditFlowColors.Charcoal
                )
                if (transaction.hasDueDateRevision) {
                    Text(
                        text = "Current Revised Due Date: ${DateFormatter.formatEpochDay(transaction.currentDueDateEpochDay)}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = CreditFlowColors.DarkOrange
                    )
                    transaction.dueDateChanges.forEach { change ->
                        Text(
                            text = "• Revised: ${DateFormatter.formatEpochDay(change.previousDueDateEpochDay)} → ${DateFormatter.formatEpochDay(change.newDueDateEpochDay)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = CreditFlowColors.MutedText
                        )
                    }
                }
            }

            if (!transaction.notes.isNullOrBlank()) {
                Text(
                    text = "Notes: ${transaction.notes}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CreditFlowColors.Charcoal
                )
            }

            // Payments list
            HorizontalDivider(color = CreditFlowColors.BorderSand)
            Text(
                text = "Payments (${transaction.payments.size})",
                style = MaterialTheme.typography.titleSmall,
                color = CreditFlowColors.DarkNavy
            )
            if (transaction.payments.isEmpty()) {
                Text(
                    text = "No payments recorded against this credit yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CreditFlowColors.MutedText
                )
            } else {
                var running = transaction.originalAmountPaise
                transaction.payments.forEach { payment ->
                    running = (running - payment.amountPaise).coerceAtLeast(0L)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = DateFormatter.formatEpochDay(payment.paymentDateEpochDay),
                                style = MaterialTheme.typography.labelLarge,
                                color = CreditFlowColors.Charcoal
                            )
                            if (!payment.notes.isNullOrBlank()) {
                                Text(
                                    text = payment.notes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CreditFlowColors.MutedText
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "+${IndianCurrencyFormatter.formatPaise(payment.amountPaise)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = CreditFlowColors.SuccessGreen
                            )
                            Text(
                                text = "Bal: ${IndianCurrencyFormatter.formatPaise(running)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = CreditFlowColors.MutedText
                            )
                        }
                    }
                }
            }

            // Bill photos
            if (transaction.attachments.isNotEmpty()) {
                HorizontalDivider(color = CreditFlowColors.BorderSand)
                Text(
                    text = "Bill Photographs (${transaction.attachments.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = CreditFlowColors.DarkNavy
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(transaction.attachments, key = { it.id }) { attachment ->
                        AsyncImage(
                            model = File(attachment.filePath),
                            contentDescription = stringResource(R.string.cd_bill_photo),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(84.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(CreditFlowColors.SecondarySurface)
                                .clickable { onViewPhoto(attachment.filePath) }
                        )
                    }
                }
            }

            Button(
                onClick = onOpenCustomer,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CreditFlowColors.DeepNavy,
                    contentColor = CreditFlowColors.BeigeOnDark
                ),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("Open Full Customer Account")
            }
        }
    }
}
