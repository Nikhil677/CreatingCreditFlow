package com.example.creditflow.ui.screens.payment

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.creditflow.R
import com.example.creditflow.data.repository.PaymentRecordingResult
import com.example.creditflow.domain.model.CreditTransactionSummary
import com.example.creditflow.domain.model.CustomerSummary
import com.example.creditflow.ui.components.CreditFlowTextFieldColors
import com.example.creditflow.ui.components.DateSelectorBox
import com.example.creditflow.ui.components.EmptyStatePanel
import com.example.creditflow.ui.components.LedgerCard
import com.example.creditflow.ui.components.NoWhiteDatePickerDialog
import com.example.creditflow.ui.components.TransactionStatusBadge
import com.example.creditflow.ui.theme.CreditFlowColors
import com.example.creditflow.util.DateFormatter
import com.example.creditflow.util.IndianCurrencyFormatter
import com.example.creditflow.viewmodel.RecordPaymentUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordPaymentScreen(
    customerSummary: CustomerSummary?,
    uiState: RecordPaymentUiState,
    onBack: () -> Unit,
    onAutoSelectSingle: (List<CreditTransactionSummary>) -> Unit,
    onSelectTransaction: (CreditTransactionSummary) -> Unit,
    onAmountChange: (String) -> Unit,
    onFillFullBalance: (Long) -> Unit,
    onPaymentDateChange: (Long) -> Unit,
    onNotesChange: (String) -> Unit,
    onToggleReviseDueDate: (Boolean, Long) -> Unit,
    onRevisedDueDateChange: (Long) -> Unit,
    onConfirmPayment: (CreditTransactionSummary?) -> Unit,
    onViewCustomer: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var showPaymentDatePicker by remember { mutableStateOf(false) }
    var showRevisedDuePicker by remember { mutableStateOf(false) }

    val unpaidTransactions = remember(customerSummary) {
        customerSummary?.transactions?.filter { !it.isFullyPaid }.orEmpty()
    }

    LaunchedEffect(unpaidTransactions) {
        onAutoSelectSingle(unpaidTransactions)
    }

    val selectedTx = unpaidTransactions.firstOrNull { it.id == uiState.selectedTransactionId }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CreditFlowColors.MainBackground)
            .imePadding()
    ) {
        TopAppBar(
            title = {
                Text(
                    text = "Record Payment",
                    style = MaterialTheme.typography.headlineMedium,
                    color = CreditFlowColors.DarkNavy
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("record_payment_back")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = CreditFlowColors.DarkNavy
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = CreditFlowColors.MainBackground
            )
        )

        val result = uiState.result
        if (result != null) {
            PaymentSuccessView(
                result = result,
                onViewCustomer = { onViewCustomer(result.customerId) },
                onDone = onBack
            )
        } else if (customerSummary == null || unpaidTransactions.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyStatePanel(
                    title = "No Unpaid Transactions",
                    subtitle = "This customer currently has ₹0 outstanding balance.",
                    primaryActionLabel = "Go Back",
                    onPrimaryAction = onBack
                )
            }
        } else {
            val enteredPaise = uiState.parsedAmountPaise ?: 0L
            val previousOutstanding = selectedTx?.remainingBalancePaise ?: 0L
            val remainingAfter = (previousOutstanding - enteredPaise).coerceAtLeast(0L)
            val exceedsBalance = selectedTx != null && enteredPaise > selectedTx.remainingBalancePaise

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Customer Overview Strip
                LedgerCard(
                    containerColor = CreditFlowColors.DarkNavy,
                    borderColor = CreditFlowColors.MutedBlueBorder,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = customerSummary.customer.name,
                                style = MaterialTheme.typography.titleLarge,
                                color = CreditFlowColors.BeigeOnDark
                            )
                            Text(
                                text = "Total Customer Outstanding",
                                style = MaterialTheme.typography.labelSmall,
                                color = CreditFlowColors.SoftBeigeOnDark
                            )
                        }
                        Text(
                            text = IndianCurrencyFormatter.formatPaise(customerSummary.totalOutstandingPaise),
                            style = MaterialTheme.typography.headlineMedium,
                            color = CreditFlowColors.BeigeOnDark
                        )
                    }
                }

                // Transaction Selection (explicitly required when multiple exist)
                LedgerCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (unpaidTransactions.size > 1) {
                                "Select Credit Transaction Being Paid *"
                            } else {
                                "Credit Transaction"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = CreditFlowColors.DarkNavy
                        )

                        unpaidTransactions.forEach { tx ->
                            val isSelected = uiState.selectedTransactionId == tx.id
                            Surface(
                                onClick = { onSelectTransaction(tx) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) CreditFlowColors.SecondarySurface else CreditFlowColors.MainBackground,
                                border = BorderStroke(
                                    if (isSelected) 2.dp else 1.dp,
                                    if (isSelected) CreditFlowColors.DeepNavy else CreditFlowColors.BorderSand
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("select_payment_tx_${tx.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = isSelected,
                                        onClick = { onSelectTransaction(tx) },
                                        colors = RadioButtonDefaults.colors(
                                            selectedColor = CreditFlowColors.DeepNavy,
                                            unselectedColor = CreditFlowColors.MutedText
                                        )
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = tx.referenceCode,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = CreditFlowColors.DarkNavy
                                            )
                                            TransactionStatusBadge(status = tx.status)
                                        }
                                        Text(
                                            text = "Orig: ${IndianCurrencyFormatter.formatPaise(tx.originalAmountPaise)} • Paid: ${IndianCurrencyFormatter.formatPaise(tx.totalPaidPaise)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CreditFlowColors.MutedText
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "Due: ${DateFormatter.formatEpochDay(tx.currentDueDateEpochDay)}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = CreditFlowColors.Charcoal
                                            )
                                            Text(
                                                text = "Bal: ${IndianCurrencyFormatter.formatPaise(tx.remainingBalancePaise)}",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = CreditFlowColors.OverdueRed
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Payment Input Form
                LedgerCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Payment Details",
                                style = MaterialTheme.typography.titleMedium,
                                color = CreditFlowColors.DarkNavy
                            )
                            if (selectedTx != null) {
                                OutlinedButton(
                                    onClick = { onFillFullBalance(selectedTx.remainingBalancePaise) },
                                    border = BorderStroke(1.dp, CreditFlowColors.SuccessGreen),
                                    modifier = Modifier.testTag("fill_full_balance_button")
                                ) {
                                    Text(
                                        text = "Full: ${IndianCurrencyFormatter.formatPaise(selectedTx.remainingBalancePaise)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = CreditFlowColors.SuccessGreen
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = uiState.amountInput,
                            onValueChange = onAmountChange,
                            label = { Text("Amount Received (₹) *") },
                            prefix = {
                                Text(
                                    text = "₹ ",
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = CreditFlowColors.SuccessGreen
                                )
                            },
                            textStyle = MaterialTheme.typography.headlineLarge.copy(
                                fontWeight = FontWeight.Bold,
                                color = CreditFlowColors.DarkNavy
                            ),
                            isError = exceedsBalance,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            colors = CreditFlowTextFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("payment_amount_input")
                        )

                        if (exceedsBalance) {
                            selectedTx?.let { tx ->
                                Text(
                                    text = "Cannot exceed ${IndianCurrencyFormatter.formatPaise(tx.remainingBalancePaise)} remaining on ${tx.referenceCode}.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CreditFlowColors.OverdueRed
                                )
                            }
                        }

                        DateSelectorBox(
                            label = "Payment Date",
                            formattedDate = DateFormatter.formatEpochDay(uiState.paymentDateEpochDay),
                            onClick = { showPaymentDatePicker = true },
                            modifier = Modifier.fillMaxWidth().testTag("payment_date_button")
                        )

                        OutlinedTextField(
                            value = uiState.notes,
                            onValueChange = onNotesChange,
                            label = { Text("Payment Notes (Optional)") },
                            placeholder = { Text("e.g., Cash at counter, UPI ref...") },
                            singleLine = true,
                            colors = CreditFlowTextFieldColors(),
                            modifier = Modifier.fillMaxWidth().testTag("payment_notes_input")
                        )
                    }
                }

                // Live Calculation Breakdown Card
                if (selectedTx != null) {
                    LedgerCard(
                        containerColor = CreditFlowColors.ElevatedBeige,
                        borderColor = CreditFlowColors.DeepNavy.copy(alpha = 0.4f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("payment_live_calculation_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "LIVE BALANCE CALCULATION (${selectedTx.referenceCode})",
                                style = MaterialTheme.typography.labelMedium,
                                color = CreditFlowColors.DarkNavy
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Previous Outstanding", style = MaterialTheme.typography.bodyMedium, color = CreditFlowColors.Charcoal)
                                Text(
                                    IndianCurrencyFormatter.formatPaise(previousOutstanding),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = CreditFlowColors.Charcoal
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("− Payment Received", style = MaterialTheme.typography.bodyMedium, color = CreditFlowColors.SuccessGreen)
                                Text(
                                    "− ${IndianCurrencyFormatter.formatPaise(enteredPaise)}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = CreditFlowColors.SuccessGreen
                                )
                            }
                            HorizontalDivider(color = CreditFlowColors.BorderSand)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "= Remaining Balance",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CreditFlowColors.DarkNavy
                                )
                                Text(
                                    text = if (exceedsBalance) "Invalid" else IndianCurrencyFormatter.formatPaise(remainingAfter),
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                    color = when {
                                        exceedsBalance -> CreditFlowColors.OverdueRed
                                        remainingAfter == 0L && enteredPaise > 0L -> CreditFlowColors.SuccessGreen
                                        else -> CreditFlowColors.DarkNavy
                                    },
                                    modifier = Modifier.testTag("payment_live_remaining")
                                )
                            }
                        }
                    }

                    // Remaining Payment & Optional Revised Due Date
                    if (!exceedsBalance && enteredPaise > 0L && remainingAfter > 0L) {
                        LedgerCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Remaining Payment: ${IndianCurrencyFormatter.formatPaise(remainingAfter)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CreditFlowColors.DarkOrange
                                )
                                Text(
                                    text = "Current Due Date: ${DateFormatter.formatEpochDay(selectedTx.currentDueDateEpochDay)} (Original: ${DateFormatter.formatEpochDay(selectedTx.originalDueDateEpochDay)})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CreditFlowColors.MutedText
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Set Revised Due Date",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = CreditFlowColors.Charcoal
                                    )
                                    Switch(
                                        checked = uiState.reviseDueDateEnabled,
                                        onCheckedChange = { enabled ->
                                            onToggleReviseDueDate(enabled, selectedTx.currentDueDateEpochDay)
                                        },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = CreditFlowColors.BeigeOnDark,
                                            checkedTrackColor = CreditFlowColors.DeepNavy,
                                            uncheckedThumbColor = CreditFlowColors.Charcoal,
                                            uncheckedTrackColor = CreditFlowColors.SecondarySurface
                                        ),
                                        modifier = Modifier.testTag("revise_due_date_switch")
                                    )
                                }
                                if (uiState.reviseDueDateEnabled) {
                                    DateSelectorBox(
                                        label = "Revised Due Date (Original date stays in history)",
                                        formattedDate = DateFormatter.formatEpochDay(
                                            uiState.revisedDueDateEpochDay ?: selectedTx.currentDueDateEpochDay
                                        ),
                                        onClick = { showRevisedDuePicker = true },
                                        modifier = Modifier.fillMaxWidth().testTag("revised_due_date_button")
                                    )
                                }
                            }
                        }
                    }
                }

                if (uiState.errorMessage != null) {
                    Surface(
                        color = CreditFlowColors.LightRed,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CreditFlowColors.OverdueRed),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("record_payment_error")
                    ) {
                        Text(
                            text = uiState.errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = CreditFlowColors.DarkRed,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Button(
                    onClick = { onConfirmPayment(selectedTx) },
                    enabled = !uiState.isSaving && selectedTx != null && enteredPaise > 0L && !exceedsBalance,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CreditFlowColors.SuccessGreen,
                        contentColor = CreditFlowColors.BeigeOnDark,
                        disabledContainerColor = CreditFlowColors.SecondarySurface,
                        disabledContentColor = CreditFlowColors.MutedText
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("confirm_payment_button")
                ) {
                    if (uiState.isSaving) {
                        CircularProgressIndicator(
                            color = CreditFlowColors.BeigeOnDark,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(22.dp)
                        )
                    } else {
                        Text("Confirm Payment", style = MaterialTheme.typography.titleMedium)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showPaymentDatePicker) {
        NoWhiteDatePickerDialog(
            initialEpochDay = uiState.paymentDateEpochDay,
            title = "Select Payment Date",
            onDateSelected = onPaymentDateChange,
            onDismiss = { showPaymentDatePicker = false }
        )
    }

    if (showRevisedDuePicker && selectedTx != null) {
        NoWhiteDatePickerDialog(
            initialEpochDay = uiState.revisedDueDateEpochDay ?: selectedTx.currentDueDateEpochDay,
            title = "Select Revised Due Date",
            onDateSelected = onRevisedDueDateChange,
            onDismiss = { showRevisedDuePicker = false }
        )
    }
}

@Composable
private fun PaymentSuccessView(
    result: PaymentRecordingResult,
    onViewCustomer: () -> Unit,
    onDone: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LedgerCard(
            borderColor = CreditFlowColors.SuccessGreen,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("payment_success_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = CreditFlowColors.SuccessGreen,
                    modifier = Modifier.size(56.dp)
                )
                Text(
                    text = if (result.customerMovedToCompleted) {
                        "Account Fully Settled!"
                    } else if (result.transactionFullyPaid) {
                        "${result.transactionReference} Fully Paid!"
                    } else {
                        "Payment Recorded!"
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    color = CreditFlowColors.DarkNavy
                )
                Text(
                    text = "${IndianCurrencyFormatter.formatPaise(result.amountPaidPaise)} received from ${result.customerName}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CreditFlowColors.Charcoal
                )

                Surface(
                    color = if (result.transactionFullyPaid) CreditFlowColors.LightGreen else CreditFlowColors.MainBackground,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "${result.transactionReference} Remaining: ${IndianCurrencyFormatter.formatPaise(result.transactionRemainingAfterPaise)}",
                            style = MaterialTheme.typography.titleSmall,
                            color = CreditFlowColors.DeepCharcoal
                        )
                        Text(
                            text = if (result.customerMovedToCompleted) {
                                "All credits for ${result.customerName} are now settled. Moved to Completed."
                            } else {
                                "${result.customerName} remains in Pending until all transactions reach ₹0."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = CreditFlowColors.MutedText
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = onViewCustomer,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CreditFlowColors.DeepNavy,
                        contentColor = CreditFlowColors.BeigeOnDark
                    ),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("View Customer Account")
                }
                OutlinedButton(
                    onClick = onDone,
                    border = BorderStroke(1.dp, CreditFlowColors.BorderSand),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Done", color = CreditFlowColors.Charcoal)
                }
            }
        }
    }
}
