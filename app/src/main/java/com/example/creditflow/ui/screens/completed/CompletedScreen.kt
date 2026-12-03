package com.example.creditflow.ui.screens.completed

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.creditflow.domain.model.CustomerPaymentStatus
import com.example.creditflow.domain.model.CustomerSummary
import com.example.creditflow.ui.components.CreditFlowSearchBar
import com.example.creditflow.ui.components.CustomerStatusBadge
import com.example.creditflow.ui.components.EmptyStatePanel
import com.example.creditflow.ui.components.LedgerCard
import com.example.creditflow.ui.theme.CreditFlowColors
import com.example.creditflow.util.DateFormatter
import com.example.creditflow.util.IndianCurrencyFormatter
import com.example.creditflow.viewmodel.LedgerUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompletedScreen(
    uiState: LedgerUiState,
    onSearchChange: (String) -> Unit,
    onOpenCustomerDetails: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val totalSettledPaise = uiState.snapshot.completedCustomers.sumOf { it.totalReceivedPaise }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CreditFlowColors.MainBackground)
    ) {
        TopAppBar(
            title = {
                Text(
                    text = "Completed Accounts",
                    style = MaterialTheme.typography.headlineMedium,
                    color = CreditFlowColors.DarkNavy
                )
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
            item(key = "completed_summary_strip") {
                LedgerCard(
                    containerColor = CreditFlowColors.SuccessGreen,
                    borderColor = CreditFlowColors.DarkGreen,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "TOTAL SETTLED",
                                style = MaterialTheme.typography.labelSmall,
                                color = CreditFlowColors.SoftBeigeOnDark
                            )
                            Text(
                                text = IndianCurrencyFormatter.formatPaise(totalSettledPaise),
                                style = MaterialTheme.typography.headlineLarge,
                                color = CreditFlowColors.BeigeOnDark
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${uiState.snapshot.completedCustomers.size}",
                                style = MaterialTheme.typography.headlineMedium,
                                color = CreditFlowColors.BeigeOnDark
                            )
                            Text(
                                text = "settled accounts",
                                style = MaterialTheme.typography.labelSmall,
                                color = CreditFlowColors.SoftBeigeOnDark
                            )
                        }
                    }
                }
            }

            item(key = "completed_search") {
                CreditFlowSearchBar(
                    query = uiState.completedSearchQuery,
                    onQueryChange = onSearchChange,
                    placeholder = "Search settled customers...",
                    testTag = "completed_search_input"
                )
            }

            if (uiState.filteredCompletedCustomers.isEmpty()) {
                item(key = "completed_empty") {
                    val isSearching = uiState.completedSearchQuery.isNotBlank()
                    EmptyStatePanel(
                        title = if (isSearching) "No Matching Accounts" else "No Fully Settled Accounts Yet",
                        subtitle = if (isSearching) {
                            "No completed customer matched \"${uiState.completedSearchQuery}\"."
                        } else {
                            "Customers appear here automatically once all their credit transactions reach ₹0 outstanding."
                        },
                        primaryActionLabel = if (isSearching) "Clear Search" else null,
                        onPrimaryAction = if (isSearching) {
                            { onSearchChange("") }
                        } else null
                    )
                }
            } else {
                items(
                    items = uiState.filteredCompletedCustomers,
                    key = { "completed_customer_${it.customer.id}" }
                ) { summary ->
                    CompletedCustomerCard(
                        summary = summary,
                        onClick = { onOpenCustomerDetails(summary.customer.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun CompletedCustomerCard(
    summary: CustomerSummary,
    onClick: () -> Unit
) {
    LedgerCard(
        onClick = onClick,
        borderColor = CreditFlowColors.SuccessGreen.copy(alpha = 0.45f),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("completed_card_${summary.customer.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = summary.customer.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = CreditFlowColors.Charcoal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                CustomerStatusBadge(status = CustomerPaymentStatus.FULLY_PAID)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Total Credit",
                        style = MaterialTheme.typography.labelSmall,
                        color = CreditFlowColors.MutedText
                    )
                    Text(
                        text = IndianCurrencyFormatter.formatPaise(summary.totalCreditPaise),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = CreditFlowColors.DarkNavy
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Total Received",
                        style = MaterialTheme.typography.labelSmall,
                        color = CreditFlowColors.MutedText
                    )
                    Text(
                        text = IndianCurrencyFormatter.formatPaise(summary.totalReceivedPaise),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = CreditFlowColors.SuccessGreen
                    )
                }
            }

            HorizontalDivider(color = CreditFlowColors.SecondarySurface)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${summary.transactions.size} credit transaction${if (summary.transactions.size == 1) "" else "s"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = CreditFlowColors.MutedText
                )
                val settledDate = summary.finalSettlementDateEpochDay?.let {
                    "Settled ${DateFormatter.formatEpochDay(it)}"
                } ?: "Settled"
                Text(
                    text = settledDate,
                    style = MaterialTheme.typography.labelMedium,
                    color = CreditFlowColors.DarkGreen
                )
            }
        }
    }
}
