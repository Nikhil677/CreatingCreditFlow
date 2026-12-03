package com.example.creditflow.ui.screens.customer

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.creditflow.R
import com.example.creditflow.domain.model.CreditTransactionSummary
import com.example.creditflow.domain.model.CustomerPaymentStatus
import com.example.creditflow.domain.model.CustomerSummary
import com.example.creditflow.ui.components.ArchiveCustomerDialog
import com.example.creditflow.ui.components.BillPhotoViewerDialog
import com.example.creditflow.ui.components.CustomerStatusBadge
import com.example.creditflow.ui.components.EditCustomerDialog
import com.example.creditflow.ui.components.EmptyStatePanel
import com.example.creditflow.ui.components.LedgerCard
import com.example.creditflow.ui.components.NoWhiteDatePickerDialog
import com.example.creditflow.ui.components.PartiallyPaidBadge
import com.example.creditflow.ui.components.TransactionStatusBadge
import com.example.creditflow.ui.theme.CreditFlowColors
import com.example.creditflow.util.DateFormatter
import com.example.creditflow.util.DialerHelper
import com.example.creditflow.util.IndianCurrencyFormatter
import java.io.File

private data class TimelinePaymentEntry(
    val paymentId: Long,
    val transactionRef: String,
    val paymentDateEpochDay: Long,
    val createdAt: Long,
    val amountPaise: Long,
    val remainingAfterPaise: Long,
    val notes: String?
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerDetailsScreen(
    customerSummary: CustomerSummary?,
    onBack: () -> Unit,
    onAddNewCredit: (Long) -> Unit,
    onUpdatePayment: (customerId: Long, transactionId: Long?) -> Unit,
    onEditCustomer: (customerId: Long, name: String, phone: String?) -> Unit,
    onArchiveCustomer: (Long) -> Unit,
    onRestoreCustomer: (Long) -> Unit,
    onReviseDueDate: (transactionId: Long, newDueDateEpochDay: Long) -> Unit,
    onAttachPhotos: (transactionId: Long, uris: List<android.net.Uri>) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var moreMenuExpanded by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showArchiveDialog by remember { mutableStateOf(false) }
    var revisingTransaction by remember { mutableStateOf<CreditTransactionSummary?>(null) }
    var photoTargetTransactionId by remember { mutableStateOf<Long?>(null) }
    var viewingPhoto by remember { mutableStateOf<Pair<String, String>?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 6)
    ) { uris ->
        val txId = photoTargetTransactionId
        if (txId != null && uris.isNotEmpty()) {
            onAttachPhotos(txId, uris)
        }
        photoTargetTransactionId = null
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CreditFlowColors.MainBackground)
    ) {
        TopAppBar(
            title = {
                Column {
                    Text(
                        text = customerSummary?.customer?.name ?: "Customer Details",
                        style = MaterialTheme.typography.headlineSmall,
                        color = CreditFlowColors.DarkNavy,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val phone = customerSummary?.customer?.phoneNumber
                    if (!phone.isNullOrBlank()) {
                        Text(
                            text = phone,
                            style = MaterialTheme.typography.bodySmall,
                            color = CreditFlowColors.MutedText
                        )
                    }
                }
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("customer_details_back")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = CreditFlowColors.DarkNavy
                    )
                }
            },
            actions = {
                if (customerSummary != null) {
                    if (!customerSummary.customer.phoneNumber.isNullOrBlank()) {
                        IconButton(
                            onClick = { DialerHelper.openDialer(context, customerSummary.customer.phoneNumber) },
                            modifier = Modifier.testTag("customer_details_header_call")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Phone,
                                contentDescription = stringResource(R.string.cd_call_customer),
                                tint = CreditFlowColors.DeepNavy
                            )
                        }
                    }
                    Box {
                        IconButton(
                            onClick = { moreMenuExpanded = true },
                            modifier = Modifier.testTag("customer_details_more")
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = stringResource(R.string.cd_more_options),
                                tint = CreditFlowColors.DarkNavy
                            )
                        }
                        DropdownMenu(
                            expanded = moreMenuExpanded,
                            onDismissRequest = { moreMenuExpanded = false },
                            containerColor = CreditFlowColors.PrimarySurface
                        ) {
                            DropdownMenuItem(
                                text = { Text("Edit Customer", color = CreditFlowColors.Charcoal) },
                                leadingIcon = { Icon(Icons.Default.Edit, null, tint = CreditFlowColors.DeepNavy) },
                                onClick = {
                                    moreMenuExpanded = false
                                    showEditDialog = true
                                }
                            )
                            if (customerSummary.customer.isArchived) {
                                DropdownMenuItem(
                                    text = { Text("Restore Customer", color = CreditFlowColors.SuccessGreen) },
                                    leadingIcon = { Icon(Icons.Default.Restore, null, tint = CreditFlowColors.SuccessGreen) },
                                    onClick = {
                                        moreMenuExpanded = false
                                        onRestoreCustomer(customerSummary.customer.id)
                                    }
                                )
                            } else {
                                DropdownMenuItem(
                                    text = { Text("Archive Customer", color = CreditFlowColors.OverdueRed) },
                                    leadingIcon = { Icon(Icons.Default.Archive, null, tint = CreditFlowColors.OverdueRed) },
                                    onClick = {
                                        moreMenuExpanded = false
                                        showArchiveDialog = true
                                    }
                                )
                            }
                        }
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = CreditFlowColors.MainBackground
            )
        )

        if (customerSummary == null) {
            Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                EmptyStatePanel(
                    title = "Customer Not Found",
                    subtitle = "This customer account could not be loaded.",
                    primaryActionLabel = "Go Back",
                    onPrimaryAction = onBack
                )
            }
        } else {
            // Compute chronological payment timeline with exact remaining balance after each payment
            val paymentTimeline = remember(customerSummary.transactions) {
                val entries = mutableListOf<TimelinePaymentEntry>()
                for (tx in customerSummary.transactions) {
                    var running = tx.originalAmountPaise
                    for (payment in tx.payments) {
                        running = (running - payment.amountPaise).coerceAtLeast(0L)
                        entries += TimelinePaymentEntry(
                            paymentId = payment.id,
                            transactionRef = tx.referenceCode,
                            paymentDateEpochDay = payment.paymentDateEpochDay,
                            createdAt = payment.createdAt,
                            amountPaise = payment.amountPaise,
                            remainingAfterPaise = running,
                            notes = payment.notes
                        )
                    }
                }
                entries.sortedWith(
                    compareByDescending<TimelinePaymentEntry> { it.paymentDateEpochDay }
                        .thenByDescending { it.createdAt }
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (customerSummary.customer.isArchived) {
                    item(key = "archived_banner") {
                        Surface(
                            color = CreditFlowColors.LightOrange,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Archived Account — All financial history is preserved.",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CreditFlowColors.DeepCharcoal,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedButton(
                                    onClick = { onRestoreCustomer(customerSummary.customer.id) },
                                    border = BorderStroke(1.dp, CreditFlowColors.DarkNavy)
                                ) {
                                    Text("Restore", color = CreditFlowColors.DarkNavy)
                                }
                            }
                        }
                    }
                }

                // Financial Summary Hero Card
                item(key = "customer_financial_summary") {
                    LedgerCard(
                        containerColor = CreditFlowColors.DarkNavy,
                        borderColor = CreditFlowColors.MutedBlueBorder,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "OUTSTANDING BALANCE",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CreditFlowColors.SoftBeigeOnDark
                                )
                                CustomerStatusBadge(status = customerSummary.status)
                            }

                            Text(
                                text = IndianCurrencyFormatter.formatPaise(customerSummary.totalOutstandingPaise),
                                style = MaterialTheme.typography.displayLarge,
                                color = if (customerSummary.status == CustomerPaymentStatus.OVERDUE) {
                                    CreditFlowColors.LightRed
                                } else {
                                    CreditFlowColors.BeigeOnDark
                                },
                                modifier = Modifier.testTag("customer_details_outstanding")
                            )

                            HorizontalDivider(color = CreditFlowColors.MutedBlueBorder)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("Total Credit Taken", style = MaterialTheme.typography.labelSmall, color = CreditFlowColors.SoftBeigeOnDark)
                                    Text(
                                        IndianCurrencyFormatter.formatPaise(customerSummary.totalCreditPaise),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = CreditFlowColors.BeigeOnDark
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Total Received", style = MaterialTheme.typography.labelSmall, color = CreditFlowColors.SoftBeigeOnDark)
                                    Text(
                                        IndianCurrencyFormatter.formatPaise(customerSummary.totalReceivedPaise),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = CreditFlowColors.LightGreen
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    val dateLabel = if (customerSummary.totalOutstandingPaise > 0L) "Next Due" else "Settled On"
                                    val dateVal = if (customerSummary.totalOutstandingPaise > 0L) {
                                        customerSummary.nextDueDateEpochDay?.let { DateFormatter.formatEpochDay(it) } ?: "—"
                                    } else {
                                        customerSummary.finalSettlementDateEpochDay?.let { DateFormatter.formatEpochDay(it) } ?: "—"
                                    }
                                    Text(dateLabel, style = MaterialTheme.typography.labelSmall, color = CreditFlowColors.SoftBeigeOnDark)
                                    Text(
                                        dateVal,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = CreditFlowColors.BeigeOnDark
                                    )
                                }
                            }
                        }
                    }
                }

                // Primary Actions Row: Add New Credit, Update Payment, Call
                item(key = "customer_primary_actions") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onAddNewCredit(customerSummary.customer.id) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CreditFlowColors.DeepNavy,
                                contentColor = CreditFlowColors.BeigeOnDark
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("customer_add_credit_button")
                        ) {
                            Icon(Icons.Default.Add, null, Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("New Credit", maxLines = 1)
                        }

                        Button(
                            onClick = { onUpdatePayment(customerSummary.customer.id, null) },
                            enabled = customerSummary.totalOutstandingPaise > 0L,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CreditFlowColors.SuccessGreen,
                                contentColor = CreditFlowColors.BeigeOnDark,
                                disabledContainerColor = CreditFlowColors.SecondarySurface,
                                disabledContentColor = CreditFlowColors.MutedText
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("customer_update_payment_button")
                        ) {
                            Icon(Icons.Default.Payments, null, Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Pay", maxLines = 1)
                        }

                        val hasPhone = !customerSummary.customer.phoneNumber.isNullOrBlank()
                        OutlinedButton(
                            onClick = { DialerHelper.openDialer(context, customerSummary.customer.phoneNumber) },
                            enabled = hasPhone,
                            border = BorderStroke(
                                1.dp,
                                if (hasPhone) CreditFlowColors.DeepNavy else CreditFlowColors.BorderSand
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier
                                .weight(0.75f)
                                .height(48.dp)
                                .testTag("customer_call_button")
                        ) {
                            Icon(
                                Icons.Default.Phone,
                                null,
                                tint = if (hasPhone) CreditFlowColors.DeepNavy else CreditFlowColors.MutedText,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                "Call",
                                color = if (hasPhone) CreditFlowColors.DeepNavy else CreditFlowColors.MutedText,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Credit Transactions List
                item(key = "transactions_section_header") {
                    Text(
                        text = "Credit Transactions (${customerSummary.transactions.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = CreditFlowColors.DarkNavy
                    )
                }

                items(
                    items = customerSummary.transactions,
                    key = { "tx_card_${it.id}" }
                ) { tx ->
                    ExpandableCreditTransactionCard(
                        tx = tx,
                        onPayThisTransaction = { onUpdatePayment(customerSummary.customer.id, tx.id) },
                        onReviseDueDate = { revisingTransaction = tx },
                        onAddBillPhoto = {
                            photoTargetTransactionId = tx.id
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onViewPhoto = { path ->
                            viewingPhoto = path to "${customerSummary.customer.name} • ${tx.referenceCode}"
                        }
                    )
                }

                // Payment Timeline Section
                item(key = "payment_timeline_header") {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Payment Timeline (${paymentTimeline.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = CreditFlowColors.DarkNavy
                    )
                }

                if (paymentTimeline.isEmpty()) {
                    item(key = "payment_timeline_empty") {
                        LedgerCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "No payments recorded yet for this customer.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = CreditFlowColors.MutedText,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(
                        items = paymentTimeline,
                        key = { "timeline_payment_${it.paymentId}" }
                    ) { entry ->
                        LedgerCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "${entry.transactionRef} • ${DateFormatter.formatEpochDay(entry.paymentDateEpochDay)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = CreditFlowColors.Charcoal
                                    )
                                    if (!entry.notes.isNullOrBlank()) {
                                        Text(
                                            text = entry.notes,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CreditFlowColors.MutedText
                                        )
                                    }
                                    Text(
                                        text = "Remaining after payment: ${IndianCurrencyFormatter.formatPaise(entry.remainingAfterPaise)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CreditFlowColors.MutedText
                                    )
                                }
                                Text(
                                    text = "+${IndianCurrencyFormatter.formatPaise(entry.amountPaise)}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = CreditFlowColors.SuccessGreen
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditDialog && customerSummary != null) {
        EditCustomerDialog(
            initialName = customerSummary.customer.name,
            initialPhone = customerSummary.customer.phoneNumber,
            onDismiss = { showEditDialog = false },
            onConfirm = { newName, newPhone ->
                onEditCustomer(customerSummary.customer.id, newName, newPhone)
                showEditDialog = false
            }
        )
    }

    if (showArchiveDialog && customerSummary != null) {
        ArchiveCustomerDialog(
            customerName = customerSummary.customer.name,
            hasOutstanding = customerSummary.totalOutstandingPaise > 0L,
            onDismiss = { showArchiveDialog = false },
            onConfirm = {
                onArchiveCustomer(customerSummary.customer.id)
                showArchiveDialog = false
            }
        )
    }

    revisingTransaction?.let { tx ->
        NoWhiteDatePickerDialog(
            initialEpochDay = tx.currentDueDateEpochDay,
            title = "Revise Due Date (${tx.referenceCode})",
            onDateSelected = { newDate ->
                onReviseDueDate(tx.id, newDate)
                revisingTransaction = null
            },
            onDismiss = { revisingTransaction = null }
        )
    }

    viewingPhoto?.let { (path, title) ->
        BillPhotoViewerDialog(
            filePath = path,
            title = title,
            onDismiss = { viewingPhoto = null }
        )
    }
}

@Composable
private fun ExpandableCreditTransactionCard(
    tx: CreditTransactionSummary,
    onPayThisTransaction: () -> Unit,
    onReviseDueDate: () -> Unit,
    onAddBillPhoto: () -> Unit,
    onViewPhoto: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    LedgerCard(
        onClick = { expanded = !expanded },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("transaction_card_${tx.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = tx.referenceCode,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = CreditFlowColors.DarkNavy
                    )
                    TransactionStatusBadge(status = tx.status)
                    if (tx.isPartiallyPaid) {
                        PartiallyPaidBadge()
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Collapse details" else "Expand details",
                    tint = CreditFlowColors.Charcoal
                )
            }

            // Monetary breakdown
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Original", style = MaterialTheme.typography.labelSmall, color = CreditFlowColors.MutedText)
                    Text(
                        IndianCurrencyFormatter.formatPaise(tx.originalAmountPaise),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = CreditFlowColors.Charcoal
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Received", style = MaterialTheme.typography.labelSmall, color = CreditFlowColors.MutedText)
                    Text(
                        IndianCurrencyFormatter.formatPaise(tx.totalPaidPaise),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = CreditFlowColors.SuccessGreen
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Remaining", style = MaterialTheme.typography.labelSmall, color = CreditFlowColors.MutedText)
                    Text(
                        IndianCurrencyFormatter.formatPaise(tx.remainingBalancePaise),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (tx.remainingBalancePaise > 0L) CreditFlowColors.OverdueRed else CreditFlowColors.SuccessGreen
                    )
                }
            }

            // Dates row
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Credit Date: ${DateFormatter.formatEpochDay(tx.creditDateEpochDay)} • Orig Due: ${DateFormatter.formatEpochDay(tx.originalDueDateEpochDay)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = CreditFlowColors.MutedText
                )
                if (tx.hasDueDateRevision) {
                    Text(
                        text = "Current Revised Due Date: ${DateFormatter.formatEpochDay(tx.currentDueDateEpochDay)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = CreditFlowColors.DarkOrange
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = CreditFlowColors.BorderSand)

                    if (!tx.notes.isNullOrBlank()) {
                        Text(
                            text = "Notes: ${tx.notes}",
                            style = MaterialTheme.typography.bodySmall,
                            color = CreditFlowColors.Charcoal
                        )
                    }

                    // Due Date Revisions History
                    if (tx.dueDateChanges.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Due-Date Revision History",
                                style = MaterialTheme.typography.labelLarge,
                                color = CreditFlowColors.DarkOrange
                            )
                            tx.dueDateChanges.forEach { change ->
                                Text(
                                    text = "• ${DateFormatter.formatEpochDay(change.previousDueDateEpochDay)} → ${DateFormatter.formatEpochDay(change.newDueDateEpochDay)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CreditFlowColors.Charcoal
                                )
                            }
                        }
                    }

                    // Transaction Payments
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Payments on ${tx.referenceCode} (${tx.payments.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = CreditFlowColors.DarkNavy
                        )
                        if (tx.payments.isEmpty()) {
                            Text(
                                text = "No payments recorded yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = CreditFlowColors.MutedText
                            )
                        } else {
                            tx.payments.forEach { payment ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = DateFormatter.formatEpochDay(payment.paymentDateEpochDay) +
                                            if (!payment.notes.isNullOrBlank()) " — ${payment.notes}" else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CreditFlowColors.Charcoal,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "+${IndianCurrencyFormatter.formatPaise(payment.amountPaise)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = CreditFlowColors.SuccessGreen
                                    )
                                }
                            }
                        }
                    }

                    // Bill Photographs
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Bill Photographs (${tx.attachments.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = CreditFlowColors.DarkNavy
                            )
                            OutlinedButton(
                                onClick = onAddBillPhoto,
                                border = BorderStroke(1.dp, CreditFlowColors.DeepNavy),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Default.AddPhotoAlternate, null, Modifier.size(16.dp), tint = CreditFlowColors.DeepNavy)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Attach", style = MaterialTheme.typography.labelSmall, color = CreditFlowColors.DeepNavy)
                            }
                        }

                        if (tx.attachments.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(tx.attachments, key = { it.id }) { attachment ->
                                    AsyncImage(
                                        model = File(attachment.filePath),
                                        contentDescription = stringResource(R.string.cd_bill_photo),
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(76.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .border(1.dp, CreditFlowColors.BorderSand, RoundedCornerShape(8.dp))
                                            .clickable { onViewPhoto(attachment.filePath) }
                                    )
                                }
                            }
                        }
                    }

                    // Action buttons for unpaid transactions
                    if (!tx.isFullyPaid) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onReviseDueDate,
                                border = BorderStroke(1.dp, CreditFlowColors.WarningOrange),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Default.EditCalendar, null, Modifier.size(16.dp), tint = CreditFlowColors.DarkOrange)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Revise Due", color = CreditFlowColors.DarkOrange, maxLines = 1)
                            }
                            Button(
                                onClick = onPayThisTransaction,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CreditFlowColors.SuccessGreen,
                                    contentColor = CreditFlowColors.BeigeOnDark
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("pay_tx_button_${tx.id}")
                            ) {
                                Text("Pay This Credit", maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}
