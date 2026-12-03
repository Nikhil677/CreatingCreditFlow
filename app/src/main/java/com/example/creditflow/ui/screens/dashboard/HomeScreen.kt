package com.example.creditflow.ui.screens.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import com.example.creditflow.domain.model.CollectionSummary
import com.example.creditflow.domain.model.CustomerPaymentStatus
import com.example.creditflow.domain.model.CustomerSummary
import com.example.creditflow.domain.model.DateRange
import com.example.creditflow.ui.components.CreditFlowLogoMark
import com.example.creditflow.ui.components.CustomerStatusBadge
import com.example.creditflow.ui.components.DateRangeSelectorSheet
import com.example.creditflow.ui.components.EmptyStatePanel
import com.example.creditflow.ui.components.LedgerCard
import com.example.creditflow.ui.components.QuickCallIconButton
import com.example.creditflow.ui.theme.CreditFlowColors
import com.example.creditflow.util.DateFormatter
import com.example.creditflow.util.DialerHelper
import com.example.creditflow.util.IndianCurrencyFormatter
import com.example.creditflow.viewmodel.LedgerUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    uiState: LedgerUiState,
    onOpenSettings: () -> Unit,
    onOpenPending: () -> Unit,
    onOpenNewCredit: () -> Unit,
    onOpenCustomerDetails: (Long) -> Unit,
    onDateRangeSelected: (DateRange) -> Unit,
    onLoadSampleData: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showDateRangeSheet by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CreditFlowColors.MainBackground)
    ) {
        TopAppBar(
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CreditFlowLogoMark(size = 36.dp)
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineSmall,
                            color = CreditFlowColors.DarkNavy,
                            maxLines = 1
                        )
                        val shopName = uiState.snapshot.preferences.shopName
                        if (shopName.isNotBlank()) {
                            Text(
                                text = shopName,
                                style = MaterialTheme.typography.labelSmall,
                                color = CreditFlowColors.MutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            },
            actions = {
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("home_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = stringResource(R.string.cd_settings),
                        tint = CreditFlowColors.DarkNavy
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = CreditFlowColors.MainBackground,
                titleContentColor = CreditFlowColors.DarkNavy
            )
        )

        if (uiState.isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = CreditFlowColors.DeepNavy)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 4.dp,
                    bottom = 104.dp
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (uiState.snapshot.hasSampleData) {
                    item(key = "sample_banner") {
                        Surface(
                            color = CreditFlowColors.LightOrange,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CreditFlowColors.WarningOrange.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(R.string.dashboard_sample_banner),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CreditFlowColors.DeepCharcoal,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = onOpenSettings) {
                                    Text("Manage", color = CreditFlowColors.DarkNavy)
                                }
                            }
                        }
                    }
                }

                // Financial Overview Hero + 2 KPI Tiles
                item(key = "financial_overview") {
                    FinancialOverviewSection(
                        totalOutstandingPaise = uiState.snapshot.totalOutstandingPaise,
                        pendingCustomerCount = uiState.snapshot.pendingCustomerCount,
                        overdueCustomerCount = uiState.snapshot.overdueCustomerCount,
                        onOpenPending = onOpenPending
                    )
                }

                // Collection Summary Card (payment date based)
                item(key = "collection_summary") {
                    CollectionSummaryCard(
                        summary = uiState.collectionSummary,
                        onChangeRange = { showDateRangeSheet = true }
                    )
                }

                // Pending Collections Section
                if (uiState.priorityPendingCustomers.isEmpty()) {
                    item(key = "empty_state") {
                        EmptyStatePanel(
                            title = stringResource(R.string.dashboard_empty_title),
                            subtitle = stringResource(R.string.dashboard_empty_subtitle),
                            primaryActionLabel = "+ ${stringResource(R.string.action_new_credit)}",
                            onPrimaryAction = onOpenNewCredit,
                            secondaryActionLabel = if (uiState.snapshot.customers.isEmpty()) {
                                stringResource(R.string.dashboard_try_sample_data)
                            } else null,
                            onSecondaryAction = if (uiState.snapshot.customers.isEmpty()) {
                                onLoadSampleData
                            } else null,
                            modifier = Modifier.testTag("dashboard_empty_state")
                        )
                    }
                } else {
                    item(key = "pending_header") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.dashboard_pending_collections),
                                style = MaterialTheme.typography.titleLarge,
                                color = CreditFlowColors.DarkNavy
                            )
                            TextButton(
                                onClick = onOpenPending,
                                modifier = Modifier.testTag("dashboard_view_all_pending")
                            ) {
                                Text(
                                    text = stringResource(R.string.dashboard_view_all),
                                    color = CreditFlowColors.DeepNavy
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = CreditFlowColors.DeepNavy,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    items(
                        items = uiState.priorityPendingCustomers.take(5),
                        key = { "dash_customer_${it.customer.id}" }
                    ) { customerSummary ->
                        DashboardPendingCustomerRow(
                            summary = customerSummary,
                            onClick = { onOpenCustomerDetails(customerSummary.customer.id) },
                            onCall = {
                                DialerHelper.openDialer(context, customerSummary.customer.phoneNumber)
                            }
                        )
                    }
                }
            }
        }
    }

    if (showDateRangeSheet) {
        DateRangeSelectorSheet(
            initialRange = uiState.dashboardDateRange,
            onApply = onDateRangeSelected,
            onDismiss = { showDateRangeSheet = false }
        )
    }
}

@Composable
private fun FinancialOverviewSection(
    totalOutstandingPaise: Long,
    pendingCustomerCount: Int,
    overdueCustomerCount: Int,
    onOpenPending: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Hero Deep Navy Total Outstanding Card
        LedgerCard(
            containerColor = CreditFlowColors.DarkNavy,
            borderColor = CreditFlowColors.MutedBlueBorder,
            onClick = onOpenPending,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("dashboard_total_outstanding_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Text(
                    text = stringResource(R.string.dashboard_total_outstanding).uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = CreditFlowColors.SoftBeigeOnDark
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = IndianCurrencyFormatter.formatPaise(totalOutstandingPaise),
                    style = MaterialTheme.typography.displayLarge,
                    color = CreditFlowColors.BeigeOnDark,
                    modifier = Modifier.testTag("dashboard_total_outstanding_value")
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Active receivables across all unpaid credit bills",
                    style = MaterialTheme.typography.bodySmall,
                    color = CreditFlowColors.SoftBeigeOnDark
                )
            }
        }

        // Pending Customers & Overdue Customers Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LedgerCard(
                containerColor = CreditFlowColors.PrimarySurface,
                borderColor = CreditFlowColors.BorderSand,
                onClick = onOpenPending,
                modifier = Modifier
                    .weight(1f)
                    .testTag("dashboard_pending_customers_card")
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.People,
                            contentDescription = null,
                            tint = CreditFlowColors.DeepNavy,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.dashboard_pending_customers),
                            style = MaterialTheme.typography.labelMedium,
                            color = CreditFlowColors.MutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = pendingCustomerCount.toString(),
                        style = MaterialTheme.typography.displaySmall,
                        color = CreditFlowColors.DarkNavy,
                        modifier = Modifier.testTag("dashboard_pending_count")
                    )
                }
            }

            val hasOverdue = overdueCustomerCount > 0
            LedgerCard(
                containerColor = if (hasOverdue) CreditFlowColors.LightRed else CreditFlowColors.PrimarySurface,
                borderColor = if (hasOverdue) CreditFlowColors.OverdueRed.copy(alpha = 0.55f) else CreditFlowColors.BorderSand,
                onClick = onOpenPending,
                modifier = Modifier
                    .weight(1f)
                    .testTag("dashboard_overdue_customers_card")
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.WarningAmber,
                            contentDescription = null,
                            tint = if (hasOverdue) CreditFlowColors.OverdueRed else CreditFlowColors.MutedText,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.dashboard_overdue_customers),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (hasOverdue) CreditFlowColors.DarkRed else CreditFlowColors.MutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = overdueCustomerCount.toString(),
                        style = MaterialTheme.typography.displaySmall,
                        color = if (hasOverdue) CreditFlowColors.OverdueRed else CreditFlowColors.Charcoal,
                        modifier = Modifier.testTag("dashboard_overdue_count")
                    )
                }
            }
        }
    }
}

@Composable
private fun CollectionSummaryCard(
    summary: CollectionSummary,
    onChangeRange: () -> Unit
) {
    LedgerCard(
        containerColor = CreditFlowColors.PrimarySurface,
        borderColor = CreditFlowColors.BorderSand,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_collection_summary_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.dashboard_collection_summary),
                        style = MaterialTheme.typography.titleMedium,
                        color = CreditFlowColors.DarkNavy
                    )
                    Text(
                        text = "${DateFormatter.formatEpochDay(summary.dateRange.startEpochDay)} – ${DateFormatter.formatEpochDay(summary.dateRange.endEpochDay)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = CreditFlowColors.MutedText
                    )
                }
                OutlinedButton(
                    onClick = onChangeRange,
                    border = BorderStroke(1.dp, CreditFlowColors.DeepNavy),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("dashboard_change_date_range_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarMonth,
                        contentDescription = null,
                        tint = CreditFlowColors.DeepNavy,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = summary.dateRange.preset.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = CreditFlowColors.DeepNavy
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Amount Received",
                        style = MaterialTheme.typography.labelSmall,
                        color = CreditFlowColors.MutedText
                    )
                    Text(
                        text = IndianCurrencyFormatter.formatPaise(summary.collectedPaise),
                        style = MaterialTheme.typography.headlineLarge,
                        color = CreditFlowColors.SuccessGreen,
                        modifier = Modifier.testTag("dashboard_collection_amount")
                    )
                }
                Surface(
                    color = CreditFlowColors.LightGreen,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "${summary.paymentCount} payment${if (summary.paymentCount == 1) "" else "s"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = CreditFlowColors.DarkGreen,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            HorizontalDivider(color = CreditFlowColors.SecondarySurface)

            val delta = summary.deltaPaise
            val isPositive = delta >= 0L
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = if (isPositive) Icons.AutoMirrored.Filled.TrendingUp else Icons.AutoMirrored.Filled.TrendingDown,
                    contentDescription = null,
                    tint = if (isPositive) CreditFlowColors.SuccessGreen else CreditFlowColors.WarningOrange,
                    modifier = Modifier.size(16.dp)
                )
                val deltaText = if (summary.previousPeriodCollectedPaise == 0L && summary.collectedPaise == 0L) {
                    "No collections recorded in this or the previous period"
                } else {
                    val sign = if (delta >= 0L) "+" else "-"
                    val absFormatted = IndianCurrencyFormatter.formatPaise(kotlin.math.abs(delta))
                    "$sign$absFormatted vs previous ${summary.dateRange.dayCount}-day period (${IndianCurrencyFormatter.formatPaise(summary.previousPeriodCollectedPaise)})"
                }
                Text(
                    text = deltaText,
                    style = MaterialTheme.typography.bodySmall,
                    color = CreditFlowColors.MutedText
                )
            }
        }
    }
}

@Composable
private fun DashboardPendingCustomerRow(
    summary: CustomerSummary,
    onClick: () -> Unit,
    onCall: () -> Unit
) {
    val borderColor = if (summary.status == CustomerPaymentStatus.OVERDUE) {
        CreditFlowColors.OverdueRed.copy(alpha = 0.45f)
    } else {
        CreditFlowColors.BorderSand
    }

    LedgerCard(
        onClick = onClick,
        borderColor = borderColor,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_customer_card_${summary.customer.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = summary.customer.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = CreditFlowColors.Charcoal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    CustomerStatusBadge(status = summary.status)
                }
                Text(
                    text = IndianCurrencyFormatter.formatPaise(summary.totalOutstandingPaise),
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (summary.status == CustomerPaymentStatus.OVERDUE) {
                        CreditFlowColors.OverdueRed
                    } else {
                        CreditFlowColors.DarkNavy
                    }
                )
                val nextDueText = summary.nextDueDateEpochDay?.let {
                    "Next due: ${DateFormatter.formatEpochDay(it)}"
                } ?: "No due date"
                Text(
                    text = "$nextDueText • ${summary.activeTransactionCount} active bill${if (summary.activeTransactionCount == 1) "" else "s"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = CreditFlowColors.MutedText
                )
            }

            QuickCallIconButton(
                phoneNumber = summary.customer.phoneNumber,
                onCall = onCall,
                modifier = Modifier.testTag("dashboard_call_${summary.customer.id}")
            )
        }
    }
}
