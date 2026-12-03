package com.example.creditflow.ui.screens.pending

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.creditflow.R
import com.example.creditflow.domain.model.CustomerPaymentStatus
import com.example.creditflow.domain.model.CustomerSummary
import com.example.creditflow.domain.model.PendingSortOrder
import com.example.creditflow.domain.model.StatusFilter
import com.example.creditflow.ui.components.ArchiveCustomerDialog
import com.example.creditflow.ui.components.CreditFlowSearchBar
import com.example.creditflow.ui.components.CustomerStatusBadge
import com.example.creditflow.ui.components.EditCustomerDialog
import com.example.creditflow.ui.components.EmptyStatePanel
import com.example.creditflow.ui.components.LedgerCard
import com.example.creditflow.ui.components.PartiallyPaidBadge
import com.example.creditflow.ui.components.creditFlowFilterChipColors
import com.example.creditflow.ui.theme.CreditFlowColors
import com.example.creditflow.util.DateFormatter
import com.example.creditflow.util.DialerHelper
import com.example.creditflow.util.IndianCurrencyFormatter
import com.example.creditflow.viewmodel.LedgerUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PendingScreen(
    uiState: LedgerUiState,
    onSearchChange: (String) -> Unit,
    onSortChange: (PendingSortOrder) -> Unit,
    onStatusFiltersChange: (Set<StatusFilter>) -> Unit,
    onClearFilters: () -> Unit,
    onOpenCustomerDetails: (Long) -> Unit,
    onUpdatePayment: (Long) -> Unit,
    onAddNewCreditForCustomer: (Long) -> Unit,
    onOpenNewCredit: () -> Unit,
    onEditCustomer: (Long, String, String?) -> Unit,
    onArchiveCustomer: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showFilterSheet by remember { mutableStateOf(false) }
    var editingCustomer by remember { mutableStateOf<CustomerSummary?>(null) }
    var archivingCustomer by remember { mutableStateOf<CustomerSummary?>(null) }

    val filter = uiState.pendingFilter
    val activeFilterCount = filter.selectedStatuses.size +
        if (filter.sortOrder != PendingSortOrder.OLDEST_DUE_DATE) 1 else 0

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CreditFlowColors.MainBackground)
    ) {
        TopAppBar(
            title = {
                Text(
                    text = "Pending Credits",
                    style = MaterialTheme.typography.headlineMedium,
                    color = CreditFlowColors.DarkNavy
                )
            },
            actions = {
                OutlinedButton(
                    onClick = { showFilterSheet = true },
                    border = BorderStroke(
                        1.dp,
                        if (activeFilterCount > 0) CreditFlowColors.DeepNavy else CreditFlowColors.BorderSand
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .padding(end = 12.dp)
                        .testTag("pending_filter_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.FilterList,
                        contentDescription = null,
                        tint = CreditFlowColors.DeepNavy,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (activeFilterCount > 0) "Sort & Filter ($activeFilterCount)" else "Sort & Filter",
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
            // Summary header bar
            item(key = "pending_summary_strip") {
                LedgerCard(
                    containerColor = CreditFlowColors.DarkNavy,
                    borderColor = CreditFlowColors.MutedBlueBorder,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "TOTAL OUTSTANDING",
                                style = MaterialTheme.typography.labelSmall,
                                color = CreditFlowColors.SoftBeigeOnDark
                            )
                            Text(
                                text = IndianCurrencyFormatter.formatPaise(uiState.snapshot.totalOutstandingPaise),
                                style = MaterialTheme.typography.headlineLarge,
                                color = CreditFlowColors.BeigeOnDark
                            )
                        }
                        Surface(
                            color = CreditFlowColors.DeepNavy,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, CreditFlowColors.MutedBlueBorder)
                        ) {
                            Text(
                                text = "${uiState.snapshot.pendingCustomerCount} pending",
                                style = MaterialTheme.typography.labelLarge,
                                color = CreditFlowColors.BeigeOnDark,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // Search bar
            item(key = "pending_search") {
                CreditFlowSearchBar(
                    query = filter.searchQuery,
                    onQueryChange = onSearchChange,
                    placeholder = "Search customer by name or phone...",
                    testTag = "pending_search_input"
                )
            }

            // Quick status filter row
            item(key = "pending_quick_filters") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(StatusFilter.OVERDUE, StatusFilter.DUE_SOON, StatusFilter.UPCOMING).forEach { status ->
                        val selected = status in filter.selectedStatuses
                        FilterChip(
                            selected = selected,
                            onClick = {
                                val next = if (selected) {
                                    filter.selectedStatuses - status
                                } else {
                                    filter.selectedStatuses + status
                                }
                                onStatusFiltersChange(next)
                            },
                            label = { Text(status.label, style = MaterialTheme.typography.labelMedium) },
                            colors = creditFlowFilterChipColors(),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = CreditFlowColors.BorderSand,
                                selectedBorderColor = CreditFlowColors.DeepNavy
                            ),
                            modifier = Modifier.testTag("pending_chip_${status.name.lowercase()}")
                        )
                    }
                }
            }

            if (uiState.filteredPendingCustomers.isEmpty()) {
                item(key = "pending_empty") {
                    val isFiltering = filter.searchQuery.isNotBlank() || filter.selectedStatuses.isNotEmpty()
                    EmptyStatePanel(
                        title = if (isFiltering) "No Matching Customers" else "No Pending Balances",
                        subtitle = if (isFiltering) {
                            "Try adjusting your search or status filters."
                        } else {
                            "All customer credits are settled. Add a new credit whenever goods are sold on udhaar."
                        },
                        primaryActionLabel = if (isFiltering) "Clear Filters" else "+ New Credit",
                        onPrimaryAction = if (isFiltering) {
                            {
                                onSearchChange("")
                                onClearFilters()
                            }
                        } else onOpenNewCredit
                    )
                }
            } else {
                items(
                    items = uiState.filteredPendingCustomers,
                    key = { "pending_customer_${it.customer.id}" }
                ) { summary ->
                    PendingCustomerCard(
                        summary = summary,
                        onOpenDetails = { onOpenCustomerDetails(summary.customer.id) },
                        onUpdatePayment = { onUpdatePayment(summary.customer.id) },
                        onCall = { DialerHelper.openDialer(context, summary.customer.phoneNumber) },
                        onAddCredit = { onAddNewCreditForCustomer(summary.customer.id) },
                        onEdit = { editingCustomer = summary },
                        onArchive = { archivingCustomer = summary }
                    )
                }
            }
        }
    }

    if (showFilterSheet) {
        PendingSortFilterSheet(
            currentSort = filter.sortOrder,
            currentStatuses = filter.selectedStatuses,
            onApply = { sort, statuses ->
                onSortChange(sort)
                onStatusFiltersChange(statuses)
                showFilterSheet = false
            },
            onClearAll = {
                onClearFilters()
                showFilterSheet = false
            },
            onDismiss = { showFilterSheet = false }
        )
    }

    editingCustomer?.let { target ->
        EditCustomerDialog(
            initialName = target.customer.name,
            initialPhone = target.customer.phoneNumber,
            onDismiss = { editingCustomer = null },
            onConfirm = { newName, newPhone ->
                onEditCustomer(target.customer.id, newName, newPhone)
                editingCustomer = null
            }
        )
    }

    archivingCustomer?.let { target ->
        ArchiveCustomerDialog(
            customerName = target.customer.name,
            hasOutstanding = target.totalOutstandingPaise > 0L,
            onDismiss = { archivingCustomer = null },
            onConfirm = {
                onArchiveCustomer(target.customer.id)
                archivingCustomer = null
            }
        )
    }
}

@Composable
private fun PendingCustomerCard(
    summary: CustomerSummary,
    onOpenDetails: () -> Unit,
    onUpdatePayment: () -> Unit,
    onCall: () -> Unit,
    onAddCredit: () -> Unit,
    onEdit: () -> Unit,
    onArchive: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    val borderColor = when (summary.status) {
        CustomerPaymentStatus.OVERDUE -> CreditFlowColors.OverdueRed.copy(alpha = 0.5f)
        CustomerPaymentStatus.DUE_SOON -> CreditFlowColors.WarningOrange.copy(alpha = 0.5f)
        else -> CreditFlowColors.BorderSand
    }

    LedgerCard(
        onClick = onOpenDetails,
        borderColor = borderColor,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pending_card_${summary.customer.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = summary.customer.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = CreditFlowColors.Charcoal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CustomerStatusBadge(status = summary.status)
                        if (summary.hasPartiallyPaidTransaction) {
                            PartiallyPaidBadge()
                        }
                    }
                }

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.testTag("pending_more_${summary.customer.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = stringResource(R.string.cd_more_options),
                            tint = CreditFlowColors.Charcoal
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = CreditFlowColors.PrimarySurface
                    ) {
                        DropdownMenuItem(
                            text = { Text("View Details", color = CreditFlowColors.Charcoal) },
                            leadingIcon = {
                                Icon(Icons.Default.Visibility, null, tint = CreditFlowColors.DeepNavy)
                            },
                            onClick = {
                                menuExpanded = false
                                onOpenDetails()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Add New Credit", color = CreditFlowColors.Charcoal) },
                            leadingIcon = {
                                Icon(Icons.Default.Add, null, tint = CreditFlowColors.DeepNavy)
                            },
                            onClick = {
                                menuExpanded = false
                                onAddCredit()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Edit Customer", color = CreditFlowColors.Charcoal) },
                            leadingIcon = {
                                Icon(Icons.Default.Edit, null, tint = CreditFlowColors.DeepNavy)
                            },
                            onClick = {
                                menuExpanded = false
                                onEdit()
                            }
                        )
                        HorizontalDivider(color = CreditFlowColors.BorderSand)
                        DropdownMenuItem(
                            text = { Text("Archive Customer", color = CreditFlowColors.OverdueRed) },
                            leadingIcon = {
                                Icon(Icons.Default.Archive, null, tint = CreditFlowColors.OverdueRed)
                            },
                            onClick = {
                                menuExpanded = false
                                onArchive()
                            }
                        )
                    }
                }
            }

            // Financial metrics row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = "Outstanding Balance",
                        style = MaterialTheme.typography.labelSmall,
                        color = CreditFlowColors.MutedText
                    )
                    Text(
                        text = IndianCurrencyFormatter.formatPaise(summary.totalOutstandingPaise),
                        style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (summary.status == CustomerPaymentStatus.OVERDUE) {
                            CreditFlowColors.OverdueRed
                        } else {
                            CreditFlowColors.DarkNavy
                        }
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = summary.nextDueDateEpochDay?.let {
                            "Due ${DateFormatter.formatEpochDay(it)}"
                        } ?: "No due date",
                        style = MaterialTheme.typography.labelLarge,
                        color = CreditFlowColors.Charcoal
                    )
                    Text(
                        text = "${summary.activeTransactionCount} active credit${if (summary.activeTransactionCount == 1) "" else "s"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = CreditFlowColors.MutedText
                    )
                }
            }

            HorizontalDivider(color = CreditFlowColors.SecondarySurface)

            // Action row: Call + Update Payment
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val hasPhone = !summary.customer.phoneNumber.isNullOrBlank()
                OutlinedButton(
                    onClick = onCall,
                    enabled = hasPhone,
                    border = BorderStroke(
                        1.dp,
                        if (hasPhone) CreditFlowColors.DeepNavy else CreditFlowColors.BorderSand
                    ),
                    modifier = Modifier
                        .weight(0.38f)
                        .height(48.dp)
                        .testTag("pending_call_${summary.customer.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Phone,
                        contentDescription = null,
                        tint = if (hasPhone) CreditFlowColors.DeepNavy else CreditFlowColors.MutedText,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Call",
                        color = if (hasPhone) CreditFlowColors.DeepNavy else CreditFlowColors.MutedText
                    )
                }
                Button(
                    onClick = onUpdatePayment,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CreditFlowColors.DeepNavy,
                        contentColor = CreditFlowColors.BeigeOnDark
                    ),
                    modifier = Modifier
                        .weight(0.62f)
                        .height(48.dp)
                        .testTag("pending_update_payment_${summary.customer.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Payments,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Update Payment")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun PendingSortFilterSheet(
    currentSort: PendingSortOrder,
    currentStatuses: Set<StatusFilter>,
    onApply: (PendingSortOrder, Set<StatusFilter>) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedSort by remember(currentSort) { mutableStateOf(currentSort) }
    var selectedStatuses by remember(currentStatuses) { mutableStateOf(currentStatuses) }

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
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Sort & Filter Pending",
                style = MaterialTheme.typography.headlineMedium,
                color = CreditFlowColors.DarkNavy
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Sort By",
                    style = MaterialTheme.typography.titleSmall,
                    color = CreditFlowColors.Charcoal
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PendingSortOrder.entries.forEach { order ->
                        val isSelected = selectedSort == order
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedSort = order },
                            label = { Text(order.label) },
                            leadingIcon = if (isSelected) {
                                { Icon(Icons.Default.Check, null, Modifier.size(16.dp)) }
                            } else null,
                            colors = creditFlowFilterChipColors()
                        )
                    }
                }
            }

            HorizontalDivider(color = CreditFlowColors.BorderSand)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Payment Status",
                    style = MaterialTheme.typography.titleSmall,
                    color = CreditFlowColors.Charcoal
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        StatusFilter.OVERDUE,
                        StatusFilter.DUE_SOON,
                        StatusFilter.UPCOMING,
                        StatusFilter.PARTIALLY_PAID
                    ).forEach { status ->
                        val isSelected = status in selectedStatuses
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedStatuses = if (isSelected) {
                                    selectedStatuses - status
                                } else {
                                    selectedStatuses + status
                                }
                            },
                            label = { Text(status.label) },
                            leadingIcon = if (isSelected) {
                                { Icon(Icons.Default.Check, null, Modifier.size(16.dp)) }
                            } else null,
                            colors = creditFlowFilterChipColors()
                        )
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
                    onClick = { onApply(selectedSort, selectedStatuses) },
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
}
