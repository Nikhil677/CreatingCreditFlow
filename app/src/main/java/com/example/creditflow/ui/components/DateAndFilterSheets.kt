package com.example.creditflow.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.creditflow.domain.FinancialCalculator
import com.example.creditflow.domain.model.DateRange
import com.example.creditflow.domain.model.DateRangePreset
import com.example.creditflow.domain.model.ValidationResult
import com.example.creditflow.ui.theme.CreditFlowColors
import com.example.creditflow.util.DateFormatter

/**
 * Strict no-white Material 3 DatePickerDialog styled exclusively with warm beige & deep navy.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoWhiteDatePickerDialog(
    initialEpochDay: Long,
    title: String,
    onDateSelected: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val pickerState = rememberDatePickerState(
        initialSelectedDateMillis = DateFormatter.epochDayToUtcMillis(initialEpochDay)
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        colors = DatePickerDefaults.colors(
            containerColor = CreditFlowColors.PrimarySurface
        ),
        confirmButton = {
            Button(
                onClick = {
                    val millis = pickerState.selectedDateMillis
                    if (millis != null) {
                        onDateSelected(DateFormatter.utcMillisToEpochDay(millis))
                    }
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = CreditFlowColors.DeepNavy,
                    contentColor = CreditFlowColors.BeigeOnDark
                )
            ) {
                Text("Select")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = CreditFlowColors.Charcoal)
            }
        }
    ) {
        DatePicker(
            state = pickerState,
            title = {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = CreditFlowColors.DarkNavy,
                    modifier = Modifier.padding(start = 24.dp, top = 16.dp)
                )
            },
            colors = DatePickerDefaults.colors(
                containerColor = CreditFlowColors.PrimarySurface,
                titleContentColor = CreditFlowColors.DarkNavy,
                headlineContentColor = CreditFlowColors.DarkNavy,
                weekdayContentColor = CreditFlowColors.MutedText,
                subheadContentColor = CreditFlowColors.Charcoal,
                navigationContentColor = CreditFlowColors.DarkNavy,
                yearContentColor = CreditFlowColors.Charcoal,
                currentYearContentColor = CreditFlowColors.DeepNavy,
                selectedYearContentColor = CreditFlowColors.BeigeOnDark,
                selectedYearContainerColor = CreditFlowColors.DeepNavy,
                dayContentColor = CreditFlowColors.Charcoal,
                selectedDayContentColor = CreditFlowColors.BeigeOnDark,
                selectedDayContainerColor = CreditFlowColors.DeepNavy,
                todayContentColor = CreditFlowColors.DeepNavy,
                todayDateBorderColor = CreditFlowColors.DeepNavy,
                dividerColor = CreditFlowColors.BorderSand
            )
        )
    }
}

/**
 * Reusable Screen 8 Date Range Selector Sheet with quick presets + custom Start/End dates
 * and strict validation ensuring End Date >= Start Date.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DateRangeSelectorSheet(
    initialRange: DateRange,
    onApply: (DateRange) -> Unit,
    onDismiss: () -> Unit,
    allowClear: Boolean = false,
    onClear: (() -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedPreset by remember(initialRange) { mutableStateOf(initialRange.preset) }
    var startDay by remember(initialRange) { mutableLongStateOf(initialRange.startEpochDay) }
    var endDay by remember(initialRange) { mutableLongStateOf(initialRange.endEpochDay) }
    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }

    val validation = FinancialCalculator.validateDateRange(startDay, endDay)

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
                text = "Select Date Range",
                style = MaterialTheme.typography.headlineMedium,
                color = CreditFlowColors.DarkNavy
            )
            Text(
                text = "Totals are calculated strictly using payment received dates.",
                style = MaterialTheme.typography.bodySmall,
                color = CreditFlowColors.MutedText
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DateRangePreset.entries.forEach { preset ->
                    val isSelected = selectedPreset == preset
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            selectedPreset = preset
                            if (preset != DateRangePreset.CUSTOM) {
                                val resolved = DateFormatter.resolvePresetRange(preset)
                                startDay = resolved.startEpochDay
                                endDay = resolved.endEpochDay
                            }
                        },
                        label = { Text(preset.label) },
                        leadingIcon = if (isSelected) {
                            {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else null,
                        colors = creditFlowFilterChipColors(),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = CreditFlowColors.BorderSand,
                            selectedBorderColor = CreditFlowColors.DeepNavy
                        )
                    )
                }
            }

            HorizontalDivider(color = CreditFlowColors.BorderSand)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DateSelectorBox(
                    label = "Start Date",
                    formattedDate = DateFormatter.formatEpochDay(startDay),
                    onClick = { showStartPicker = true },
                    modifier = Modifier.weight(1f).testTag("date_range_start_button")
                )
                DateSelectorBox(
                    label = "End Date",
                    formattedDate = DateFormatter.formatEpochDay(endDay),
                    onClick = { showEndPicker = true },
                    modifier = Modifier.weight(1f).testTag("date_range_end_button")
                )
            }

            if (validation is ValidationResult.Invalid) {
                Surface(
                    color = CreditFlowColors.LightRed,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = validation.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = CreditFlowColors.DarkRed,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (allowClear && onClear != null) {
                    OutlinedButton(
                        onClick = {
                            onClear()
                            onDismiss()
                        },
                        border = BorderStroke(1.dp, CreditFlowColors.BorderSand),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("Clear", color = CreditFlowColors.Charcoal)
                    }
                } else {
                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(1.dp, CreditFlowColors.BorderSand),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("Cancel", color = CreditFlowColors.Charcoal)
                    }
                }
                Button(
                    onClick = {
                        if (validation is ValidationResult.Valid) {
                            onApply(
                                DateRange(
                                    startEpochDay = startDay,
                                    endEpochDay = endDay,
                                    preset = selectedPreset
                                )
                            )
                            onDismiss()
                        }
                    },
                    enabled = validation is ValidationResult.Valid,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CreditFlowColors.DeepNavy,
                        contentColor = CreditFlowColors.BeigeOnDark,
                        disabledContainerColor = CreditFlowColors.SecondarySurface,
                        disabledContentColor = CreditFlowColors.MutedText
                    ),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("apply_date_range_button")
                ) {
                    Text("Apply")
                }
            }
        }
    }

    if (showStartPicker) {
        NoWhiteDatePickerDialog(
            initialEpochDay = startDay,
            title = "Select Start Date",
            onDateSelected = {
                startDay = it
                selectedPreset = DateRangePreset.CUSTOM
            },
            onDismiss = { showStartPicker = false }
        )
    }

    if (showEndPicker) {
        NoWhiteDatePickerDialog(
            initialEpochDay = endDay,
            title = "Select End Date",
            onDateSelected = {
                endDay = it
                selectedPreset = DateRangePreset.CUSTOM
            },
            onDismiss = { showEndPicker = false }
        )
    }
}

@Composable
fun DateSelectorBox(
    label: String,
    formattedDate: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = CreditFlowColors.MainBackground,
        border = BorderStroke(1.dp, CreditFlowColors.BorderSand)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = CreditFlowColors.MutedText
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.CalendarToday,
                    contentDescription = null,
                    tint = CreditFlowColors.DeepNavy,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = formattedDate,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = CreditFlowColors.Charcoal
                )
            }
        }
    }
}

@Composable
fun creditFlowFilterChipColors() = FilterChipDefaults.filterChipColors(
    containerColor = CreditFlowColors.MainBackground,
    labelColor = CreditFlowColors.Charcoal,
    iconColor = CreditFlowColors.DeepNavy,
    selectedContainerColor = CreditFlowColors.DeepNavy,
    selectedLabelColor = CreditFlowColors.BeigeOnDark,
    selectedLeadingIconColor = CreditFlowColors.BeigeOnDark
)
