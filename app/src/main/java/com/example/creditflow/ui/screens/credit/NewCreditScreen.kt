package com.example.creditflow.ui.screens.credit

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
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
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.creditflow.R
import com.example.creditflow.domain.model.CustomerSummary
import com.example.creditflow.ui.components.CreditFlowSearchBar
import com.example.creditflow.ui.components.CreditFlowTextFieldColors
import com.example.creditflow.ui.components.DateSelectorBox
import com.example.creditflow.ui.components.LedgerCard
import com.example.creditflow.ui.components.NoWhiteDatePickerDialog
import com.example.creditflow.ui.theme.CreditFlowColors
import com.example.creditflow.util.DateFormatter
import com.example.creditflow.util.IndianCurrencyFormatter
import com.example.creditflow.viewmodel.CustomerSelectionMode
import com.example.creditflow.viewmodel.NewCreditUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewCreditScreen(
    uiState: NewCreditUiState,
    existingCustomers: List<CustomerSummary>,
    onBack: () -> Unit,
    onModeChange: (CustomerSelectionMode) -> Unit,
    onSelectCustomer: (Long) -> Unit,
    onCustomerSearchChange: (String) -> Unit,
    onNewCustomerNameChange: (String) -> Unit,
    onNewCustomerPhoneChange: (String) -> Unit,
    onAmountChange: (String) -> Unit,
    onDueDateChange: (Long) -> Unit,
    onNotesChange: (String) -> Unit,
    onAddPhotos: (List<android.net.Uri>) -> Unit,
    onRemovePhoto: (android.net.Uri) -> Unit,
    onSaveCredit: () -> Unit,
    onViewCustomer: (Long) -> Unit,
    onAddAnotherCredit: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showDueDatePicker by remember { mutableStateOf(false) }

    val activeCustomers = remember(existingCustomers) {
        existingCustomers.filter { !it.customer.isArchived }
    }

    // Default to NEW customer mode automatically when no customers exist yet
    LaunchedEffect(activeCustomers.isEmpty()) {
        if (activeCustomers.isEmpty() && uiState.selectedCustomerId == null) {
            onModeChange(CustomerSelectionMode.NEW)
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 8)
    ) { uris ->
        if (uris.isNotEmpty()) {
            onAddPhotos(uris)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CreditFlowColors.MainBackground)
            .imePadding()
    ) {
        TopAppBar(
            title = {
                Text(
                    text = "New Credit",
                    style = MaterialTheme.typography.headlineMedium,
                    color = CreditFlowColors.DarkNavy
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("new_credit_back")) {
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

        val saved = uiState.savedResult
        if (saved != null) {
            NewCreditSuccessView(
                customerName = saved.customerName,
                referenceCode = saved.referenceCode,
                amountAddedPaise = uiState.parsedAmountPaise ?: 0L,
                newCustomerOutstandingPaise = saved.newCustomerTotalOutstandingPaise,
                onViewCustomer = { onViewCustomer(saved.customerId) },
                onAddAnother = onAddAnotherCredit,
                onDone = onBack
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Step 1: Customer Section
                LedgerCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "1. Customer",
                            style = MaterialTheme.typography.titleMedium,
                            color = CreditFlowColors.DarkNavy
                        )

                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            SegmentedButton(
                                selected = uiState.mode == CustomerSelectionMode.EXISTING,
                                onClick = { onModeChange(CustomerSelectionMode.EXISTING) },
                                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                                colors = SegmentedButtonDefaults.colors(
                                    activeContainerColor = CreditFlowColors.DeepNavy,
                                    activeContentColor = CreditFlowColors.BeigeOnDark,
                                    inactiveContainerColor = CreditFlowColors.MainBackground,
                                    inactiveContentColor = CreditFlowColors.Charcoal,
                                    activeBorderColor = CreditFlowColors.DeepNavy,
                                    inactiveBorderColor = CreditFlowColors.BorderSand
                                ),
                                icon = { Icon(Icons.Default.Person, null, Modifier.size(16.dp)) },
                                modifier = Modifier.testTag("new_credit_mode_existing")
                            ) {
                                Text("Existing")
                            }
                            SegmentedButton(
                                selected = uiState.mode == CustomerSelectionMode.NEW,
                                onClick = { onModeChange(CustomerSelectionMode.NEW) },
                                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                                colors = SegmentedButtonDefaults.colors(
                                    activeContainerColor = CreditFlowColors.DeepNavy,
                                    activeContentColor = CreditFlowColors.BeigeOnDark,
                                    inactiveContainerColor = CreditFlowColors.MainBackground,
                                    inactiveContentColor = CreditFlowColors.Charcoal,
                                    activeBorderColor = CreditFlowColors.DeepNavy,
                                    inactiveBorderColor = CreditFlowColors.BorderSand
                                ),
                                icon = { Icon(Icons.Default.PersonAdd, null, Modifier.size(16.dp)) },
                                modifier = Modifier.testTag("new_credit_mode_new")
                            ) {
                                Text("Add New")
                            }
                        }

                        if (uiState.mode == CustomerSelectionMode.EXISTING) {
                            if (activeCustomers.isEmpty()) {
                                Text(
                                    text = "No saved customers yet. Tap 'Add New' above to create your first customer.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CreditFlowColors.MutedText
                                )
                            } else {
                                CreditFlowSearchBar(
                                    query = uiState.customerSearchQuery,
                                    onQueryChange = onCustomerSearchChange,
                                    placeholder = "Search existing customer...",
                                    testTag = "new_credit_customer_search"
                                )

                                val query = uiState.customerSearchQuery.trim()
                                val matches = activeCustomers.filter {
                                    query.isEmpty() ||
                                        it.customer.name.contains(query, ignoreCase = true) ||
                                        (it.customer.phoneNumber?.contains(query, ignoreCase = true) == true)
                                }

                                if (matches.isEmpty()) {
                                    Text(
                                        text = "No customer found for \"$query\". Switch to 'Add New' to create one.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CreditFlowColors.MutedText
                                    )
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        matches.take(6).forEach { summary ->
                                            val isSelected = uiState.selectedCustomerId == summary.customer.id
                                            Surface(
                                                onClick = { onSelectCustomer(summary.customer.id) },
                                                shape = RoundedCornerShape(10.dp),
                                                color = if (isSelected) CreditFlowColors.DarkNavy else CreditFlowColors.MainBackground,
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (isSelected) CreditFlowColors.DarkNavy else CreditFlowColors.BorderSand
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("select_existing_customer_${summary.customer.id}")
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = summary.customer.name,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            color = if (isSelected) CreditFlowColors.BeigeOnDark else CreditFlowColors.Charcoal
                                                        )
                                                        val subtitle = buildString {
                                                            if (!summary.customer.phoneNumber.isNullOrBlank()) {
                                                                append(summary.customer.phoneNumber)
                                                                append(" • ")
                                                            }
                                                            append("Bal: ${IndianCurrencyFormatter.formatPaise(summary.totalOutstandingPaise)}")
                                                        }
                                                        Text(
                                                            text = subtitle,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = if (isSelected) CreditFlowColors.SoftBeigeOnDark else CreditFlowColors.MutedText
                                                        )
                                                    }
                                                    if (isSelected) {
                                                        Icon(
                                                            imageVector = Icons.Default.CheckCircle,
                                                            contentDescription = "Selected",
                                                            tint = CreditFlowColors.LightGreen,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            // Add New Customer Form
                            OutlinedTextField(
                                value = uiState.newCustomerName,
                                onValueChange = onNewCustomerNameChange,
                                label = { Text("Customer Name *") },
                                placeholder = { Text("e.g., Ramesh Kumar") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                                colors = CreditFlowTextFieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("new_customer_name_input")
                            )

                            val duplicateMatch = remember(uiState.newCustomerName, activeCustomers) {
                                val trimmed = uiState.newCustomerName.trim()
                                if (trimmed.length >= 2) {
                                    activeCustomers.firstOrNull {
                                        it.customer.name.equals(trimmed, ignoreCase = true)
                                    }
                                } else null
                            }
                            if (duplicateMatch != null) {
                                Surface(
                                    color = CreditFlowColors.LightOrange,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${duplicateMatch.customer.name} already exists. Saving will add a separate credit to their account without duplicating.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CreditFlowColors.DeepCharcoal,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = uiState.newCustomerPhone,
                                onValueChange = onNewCustomerPhoneChange,
                                label = { Text("Phone Number (Optional)") },
                                placeholder = { Text("e.g., 98201 44512") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                colors = CreditFlowTextFieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("new_customer_phone_input")
                            )
                        }
                    }
                }

                // Step 2: Credit Details
                LedgerCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "2. Credit Details",
                            style = MaterialTheme.typography.titleMedium,
                            color = CreditFlowColors.DarkNavy
                        )

                        OutlinedTextField(
                            value = uiState.amountInput,
                            onValueChange = onAmountChange,
                            label = { Text("Credit Amount (₹) *") },
                            prefix = {
                                Text(
                                    text = "₹ ",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = CreditFlowColors.DarkNavy
                                )
                            },
                            textStyle = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = CreditFlowColors.DarkNavy
                            ),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            colors = CreditFlowTextFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("new_credit_amount_input")
                        )

                        val formattedPreview = uiState.parsedAmountPaise?.takeIf { it > 0L }?.let {
                            IndianCurrencyFormatter.formatPaise(it)
                        }
                        if (formattedPreview != null) {
                            Text(
                                text = "Formatted amount: $formattedPreview",
                                style = MaterialTheme.typography.labelLarge,
                                color = CreditFlowColors.SuccessGreen
                            )
                        }

                        DateSelectorBox(
                            label = "Due Date *",
                            formattedDate = DateFormatter.formatEpochDay(uiState.dueDateEpochDay),
                            onClick = { showDueDatePicker = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("new_credit_due_date_button")
                        )

                        OutlinedTextField(
                            value = uiState.notes,
                            onValueChange = onNotesChange,
                            label = { Text("Notes / Bill Description (Optional)") },
                            placeholder = { Text("e.g., Grocery bill #214, cement bags...") },
                            minLines = 2,
                            maxLines = 3,
                            colors = CreditFlowTextFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("new_credit_notes_input")
                        )
                    }
                }

                // Step 3: Optional Bill Photographs
                LedgerCard(modifier = Modifier.fillMaxWidth()) {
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "3. Bill Photographs (Optional)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CreditFlowColors.DarkNavy
                                )
                                Text(
                                    text = "Attach handwritten bills or invoices safely in app storage.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CreditFlowColors.MutedText
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            border = BorderStroke(1.dp, CreditFlowColors.DeepNavy),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("new_credit_attach_photos_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddPhotoAlternate,
                                contentDescription = null,
                                tint = CreditFlowColors.DeepNavy
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (uiState.selectedPhotoUris.isEmpty()) {
                                    "Attach Bill Photos"
                                } else {
                                    "Add More Photos (${uiState.selectedPhotoUris.size}/8)"
                                },
                                color = CreditFlowColors.DeepNavy
                            )
                        }

                        if (uiState.selectedPhotoUris.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(uiState.selectedPhotoUris, key = { it.toString() }) { uri ->
                                    Box(modifier = Modifier.size(84.dp)) {
                                        AsyncImage(
                                            model = uri,
                                            contentDescription = stringResource(R.string.cd_bill_photo),
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(RoundedCornerShape(10.dp))
                                                .border(1.dp, CreditFlowColors.BorderSand, RoundedCornerShape(10.dp))
                                        )
                                        Surface(
                                            onClick = { onRemovePhoto(uri) },
                                            shape = CircleShape,
                                            color = CreditFlowColors.DarkNavy,
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(4.dp)
                                                .size(24.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Remove photo",
                                                    tint = CreditFlowColors.BeigeOnDark,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                    }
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
                            .testTag("new_credit_error_banner")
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
                    onClick = onSaveCredit,
                    enabled = !uiState.isSaving,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CreditFlowColors.DeepNavy,
                        contentColor = CreditFlowColors.BeigeOnDark
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("save_credit_button")
                ) {
                    if (uiState.isSaving) {
                        CircularProgressIndicator(
                            color = CreditFlowColors.BeigeOnDark,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(22.dp)
                        )
                    } else {
                        Text(
                            text = "Save Credit",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showDueDatePicker) {
        NoWhiteDatePickerDialog(
            initialEpochDay = uiState.dueDateEpochDay,
            title = "Select Due Date",
            onDateSelected = onDueDateChange,
            onDismiss = { showDueDatePicker = false }
        )
    }
}

@Composable
private fun NewCreditSuccessView(
    customerName: String,
    referenceCode: String,
    amountAddedPaise: Long,
    newCustomerOutstandingPaise: Long,
    onViewCustomer: () -> Unit,
    onAddAnother: () -> Unit,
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
            containerColor = CreditFlowColors.PrimarySurface,
            borderColor = CreditFlowColors.SuccessGreen,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("new_credit_success_card")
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
                    text = "Credit Recorded!",
                    style = MaterialTheme.typography.headlineMedium,
                    color = CreditFlowColors.DarkNavy
                )
                Text(
                    text = "$referenceCode added for $customerName",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CreditFlowColors.MutedText
                )
                HorizontalDivider(color = CreditFlowColors.BorderSand)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Credit Amount", style = MaterialTheme.typography.bodyMedium, color = CreditFlowColors.MutedText)
                    Text(
                        IndianCurrencyFormatter.formatPaise(amountAddedPaise),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = CreditFlowColors.DarkNavy
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Updated Total Outstanding", style = MaterialTheme.typography.bodyMedium, color = CreditFlowColors.MutedText)
                    Text(
                        IndianCurrencyFormatter.formatPaise(newCustomerOutstandingPaise),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = CreditFlowColors.OverdueRed
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = onViewCustomer,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CreditFlowColors.DeepNavy,
                        contentColor = CreditFlowColors.BeigeOnDark
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("new_credit_view_customer_button")
                ) {
                    Text("View Customer")
                }
                OutlinedButton(
                    onClick = onAddAnother,
                    border = BorderStroke(1.dp, CreditFlowColors.DeepNavy),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("new_credit_add_another_button")
                ) {
                    Text("Add Another Credit", color = CreditFlowColors.DeepNavy)
                }
                OutlinedButton(
                    onClick = onDone,
                    border = BorderStroke(1.dp, CreditFlowColors.BorderSand),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Back to Ledger", color = CreditFlowColors.Charcoal)
                }
            }
        }
    }
}
