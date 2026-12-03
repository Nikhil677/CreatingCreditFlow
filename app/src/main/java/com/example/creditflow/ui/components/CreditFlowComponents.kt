package com.example.creditflow.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.creditflow.R
import com.example.creditflow.domain.model.CustomerPaymentStatus
import com.example.creditflow.domain.model.TransactionStatus
import com.example.creditflow.ui.theme.CreditFlowColors
import java.io.File

/**
 * Custom geometric CreditFlow ledger mark drawn in approved Dark Navy, Beige, and Success Green.
 */
@Composable
fun CreditFlowLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 36.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(10.dp))
            .background(CreditFlowColors.DarkNavy)
            .border(1.dp, CreditFlowColors.MutedBlueBorder, RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size * 0.62f)) {
            val w = this.size.width
            val h = this.size.height
            // Ledger spine on left
            drawRoundRect(
                color = CreditFlowColors.BeigeOnDark,
                topLeft = Offset(0f, h * 0.08f),
                size = Size(w * 0.22f, h * 0.84f),
                cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
            )
            // Green settled bookmark strip at bottom
            drawRoundRect(
                color = CreditFlowColors.SuccessGreen,
                topLeft = Offset(w * 0.06f, h * 0.72f),
                size = Size(w * 0.36f, h * 0.14f),
                cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
            )
            // Stylized Rupee horizontal bars & flow stroke
            val strokeW = w * 0.11f
            drawLine(
                color = CreditFlowColors.BeigeOnDark,
                start = Offset(w * 0.36f, h * 0.16f),
                end = Offset(w * 0.96f, h * 0.16f),
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )
            drawLine(
                color = CreditFlowColors.BeigeOnDark,
                start = Offset(w * 0.36f, h * 0.38f),
                end = Offset(w * 0.90f, h * 0.38f),
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )
            drawLine(
                color = CreditFlowColors.BeigeOnDark,
                start = Offset(w * 0.44f, h * 0.56f),
                end = Offset(w * 0.86f, h * 0.90f),
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun StatusBadge(
    label: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = containerColor,
        border = BorderStroke(1.dp, contentColor.copy(alpha = 0.28f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = contentColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun CustomerStatusBadge(status: CustomerPaymentStatus, modifier: Modifier = Modifier) {
    val (bg, fg) = when (status) {
        CustomerPaymentStatus.OVERDUE -> CreditFlowColors.LightRed to CreditFlowColors.DarkRed
        CustomerPaymentStatus.DUE_SOON -> CreditFlowColors.LightOrange to CreditFlowColors.DarkOrange
        CustomerPaymentStatus.UPCOMING -> CreditFlowColors.SecondarySurface to CreditFlowColors.DeepNavy
        CustomerPaymentStatus.FULLY_PAID -> CreditFlowColors.LightGreen to CreditFlowColors.DarkGreen
    }
    StatusBadge(label = status.label, containerColor = bg, contentColor = fg, modifier = modifier)
}

@Composable
fun TransactionStatusBadge(status: TransactionStatus, modifier: Modifier = Modifier) {
    val (bg, fg) = when (status) {
        TransactionStatus.OVERDUE -> CreditFlowColors.LightRed to CreditFlowColors.DarkRed
        TransactionStatus.DUE_SOON -> CreditFlowColors.LightOrange to CreditFlowColors.DarkOrange
        TransactionStatus.UPCOMING -> CreditFlowColors.SecondarySurface to CreditFlowColors.DeepNavy
        TransactionStatus.FULLY_PAID -> CreditFlowColors.LightGreen to CreditFlowColors.DarkGreen
    }
    StatusBadge(label = status.label, containerColor = bg, contentColor = fg, modifier = modifier)
}

@Composable
fun PartiallyPaidBadge(modifier: Modifier = Modifier) {
    StatusBadge(
        label = stringResource(R.string.status_partially_paid),
        containerColor = CreditFlowColors.SoftNavyTint,
        contentColor = CreditFlowColors.DarkNavy,
        modifier = modifier
    )
}

@Composable
fun CreditFlowTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = CreditFlowColors.PrimarySurface,
    unfocusedContainerColor = CreditFlowColors.PrimarySurface,
    disabledContainerColor = CreditFlowColors.SecondarySurface,
    errorContainerColor = CreditFlowColors.PrimarySurface,
    focusedBorderColor = CreditFlowColors.DeepNavy,
    unfocusedBorderColor = CreditFlowColors.BorderSand,
    errorBorderColor = CreditFlowColors.OverdueRed,
    focusedTextColor = CreditFlowColors.Charcoal,
    unfocusedTextColor = CreditFlowColors.Charcoal,
    focusedLabelColor = CreditFlowColors.DeepNavy,
    unfocusedLabelColor = CreditFlowColors.MutedText,
    cursorColor = CreditFlowColors.DeepNavy,
    focusedPlaceholderColor = CreditFlowColors.MutedText,
    unfocusedPlaceholderColor = CreditFlowColors.MutedText
)

@Composable
fun CreditFlowSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    testTag: String = "search_input"
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag),
        placeholder = {
            Text(
                text = placeholder,
                style = MaterialTheme.typography.bodyMedium,
                color = CreditFlowColors.MutedText
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = CreditFlowColors.DeepNavy
            )
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.testTag("${testTag}_clear")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.cd_clear_search),
                        tint = CreditFlowColors.Charcoal
                    )
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        colors = CreditFlowTextFieldColors(),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = {})
    )
}

@Composable
fun LedgerCard(
    modifier: Modifier = Modifier,
    containerColor: Color = CreditFlowColors.PrimarySurface,
    borderColor: Color = CreditFlowColors.BorderSand,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    if (onClick != null) {
        Card(
            onClick = onClick,
            modifier = modifier,
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = containerColor),
            border = BorderStroke(1.dp, borderColor),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            content()
        }
    } else {
        Card(
            modifier = modifier,
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = containerColor),
            border = BorderStroke(1.dp, borderColor),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            content()
        }
    }
}

@Composable
fun QuickCallIconButton(
    phoneNumber: String?,
    onCall: () -> Unit,
    modifier: Modifier = Modifier
) {
    val enabled = !phoneNumber.isNullOrBlank()
    Surface(
        onClick = onCall,
        enabled = enabled,
        modifier = modifier.size(48.dp),
        shape = CircleShape,
        color = if (enabled) CreditFlowColors.SecondarySurface else CreditFlowColors.ElevatedBeige,
        border = BorderStroke(
            1.dp,
            if (enabled) CreditFlowColors.DeepNavy.copy(alpha = 0.35f) else CreditFlowColors.BorderSand
        )
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Default.Phone,
                contentDescription = stringResource(R.string.cd_call_customer),
                tint = if (enabled) CreditFlowColors.DeepNavy else CreditFlowColors.MutedText.copy(alpha = 0.45f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun EditCustomerDialog(
    initialName: String,
    initialPhone: String?,
    onDismiss: () -> Unit,
    onConfirm: (name: String, phone: String?) -> Unit
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    var phone by remember(initialPhone) { mutableStateOf(initialPhone.orEmpty()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CreditFlowColors.PrimarySurface,
        titleContentColor = CreditFlowColors.Charcoal,
        textContentColor = CreditFlowColors.Charcoal,
        title = {
            Text(
                text = "Edit Customer",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        errorText = null
                    },
                    label = { Text("Customer Name *") },
                    singleLine = true,
                    isError = errorText != null,
                    colors = CreditFlowTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("edit_customer_name_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { input ->
                        phone = input.filter { it.isDigit() || it == ' ' || it == '+' || it == '-' }.take(18)
                    },
                    label = { Text("Phone Number (Optional)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    colors = CreditFlowTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("edit_customer_phone_input")
                )
                if (errorText != null) {
                    Text(
                        text = errorText!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = CreditFlowColors.OverdueRed
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.length < 2) {
                        errorText = "Enter at least 2 characters for customer name."
                    } else {
                        onConfirm(trimmed, phone.trim().takeUnless { it.isEmpty() })
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = CreditFlowColors.DeepNavy,
                    contentColor = CreditFlowColors.BeigeOnDark
                ),
                modifier = Modifier.testTag("confirm_edit_customer_button")
            ) {
                Text("Save Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = CreditFlowColors.Charcoal)
            }
        }
    )
}

@Composable
fun ArchiveCustomerDialog(
    customerName: String,
    hasOutstanding: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CreditFlowColors.PrimarySurface,
        titleContentColor = CreditFlowColors.Charcoal,
        textContentColor = CreditFlowColors.Charcoal,
        title = {
            Text(
                text = "Archive $customerName?",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Archiving hides this customer from Pending and Completed lists without deleting any credits, payments, or bill photos.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CreditFlowColors.Charcoal
                )
                if (hasOutstanding) {
                    Surface(
                        color = CreditFlowColors.LightOrange,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "Note: This customer still has an unpaid balance. All records remain safely stored in History and can be restored from Settings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CreditFlowColors.DeepCharcoal,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CreditFlowColors.OverdueRed,
                    contentColor = CreditFlowColors.BeigeOnDark
                ),
                modifier = Modifier.testTag("confirm_archive_customer_button")
            ) {
                Text("Archive")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                border = BorderStroke(1.dp, CreditFlowColors.BorderSand)
            ) {
                Text("Cancel", color = CreditFlowColors.Charcoal)
            }
        }
    )
}

@Composable
fun BillPhotoViewerDialog(
    filePath: String,
    title: String,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CreditFlowColors.DeepCharcoal)
        ) {
            AsyncImage(
                model = File(filePath),
                contentDescription = stringResource(R.string.cd_bill_photo),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 64.dp, bottom = 24.dp, start = 16.dp, end = 16.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CreditFlowColors.DarkNavy)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .align(Alignment.TopCenter),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = CreditFlowColors.BeigeOnDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.cd_close),
                        tint = CreditFlowColors.BeigeOnDark
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyStatePanel(
    title: String,
    subtitle: String,
    primaryActionLabel: String? = null,
    onPrimaryAction: (() -> Unit)? = null,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    LedgerCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = CreditFlowColors.PrimarySurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = CreditFlowColors.DarkNavy
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = CreditFlowColors.MutedText
            )
            if (primaryActionLabel != null && onPrimaryAction != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = onPrimaryAction,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CreditFlowColors.DeepNavy,
                        contentColor = CreditFlowColors.BeigeOnDark
                    ),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text(primaryActionLabel)
                }
            }
            if (secondaryActionLabel != null && onSecondaryAction != null) {
                OutlinedButton(
                    onClick = onSecondaryAction,
                    border = BorderStroke(1.dp, CreditFlowColors.DeepNavy),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text(secondaryActionLabel, color = CreditFlowColors.DeepNavy)
                }
            }
        }
    }
}
