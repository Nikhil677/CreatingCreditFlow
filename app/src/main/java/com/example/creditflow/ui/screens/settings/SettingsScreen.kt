package com.example.creditflow.ui.screens.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.creditflow.BuildConfig
import com.example.creditflow.R
import com.example.creditflow.domain.model.CustomerSummary
import com.example.creditflow.domain.model.UserPreferences
import com.example.creditflow.ui.components.CreditFlowLogoMark
import com.example.creditflow.ui.components.CreditFlowTextFieldColors
import com.example.creditflow.ui.components.LedgerCard
import com.example.creditflow.ui.components.creditFlowFilterChipColors
import com.example.creditflow.ui.theme.CreditFlowColors
import com.example.creditflow.util.DateFormatter
import com.example.creditflow.util.IndianCurrencyFormatter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    hasSampleData: Boolean,
    archivedCustomers: List<CustomerSummary>,
    onBack: () -> Unit,
    onSaveShopName: (String) -> Unit,
    onDueSoonDaysChange: (Int) -> Unit,
    onRemindersEnabledChange: (Boolean) -> Unit,
    onUpcomingRemindersChange: (Boolean) -> Unit,
    onOverdueRemindersChange: (Boolean) -> Unit,
    onReminderTimeChange: (Int, Int) -> Unit,
    onTriggerReminderCheck: () -> Unit,
    onLoadSampleData: () -> Unit,
    onClearSampleData: () -> Unit,
    onRestoreCustomer: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var shopNameInput by remember(preferences.shopName) { mutableStateOf(preferences.shopName) }

    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
        if (granted) {
            onRemindersEnabledChange(true)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CreditFlowColors.MainBackground)
    ) {
        TopAppBar(
            title = {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineMedium,
                    color = CreditFlowColors.DarkNavy
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back")) {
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

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Shop Profile & Currency
            LedgerCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Shop & Currency",
                        style = MaterialTheme.typography.titleMedium,
                        color = CreditFlowColors.DarkNavy
                    )
                    OutlinedTextField(
                        value = shopNameInput,
                        onValueChange = { shopNameInput = it.take(48) },
                        label = { Text("Shop / Business Name (Optional)") },
                        placeholder = { Text("e.g., Shree Ganesh Kirana Store") },
                        singleLine = true,
                        colors = CreditFlowTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("settings_shop_name_input")
                    )
                    if (shopNameInput.trim() != preferences.shopName) {
                        Button(
                            onClick = { onSaveShopName(shopNameInput) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CreditFlowColors.DeepNavy,
                                contentColor = CreditFlowColors.BeigeOnDark
                            ),
                            modifier = Modifier.height(44.dp).testTag("settings_save_shop_name")
                        ) {
                            Text("Save Shop Name")
                        }
                    }

                    HorizontalDivider(color = CreditFlowColors.BorderSand)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Currency Display", style = MaterialTheme.typography.bodyMedium, color = CreditFlowColors.Charcoal)
                        Surface(
                            color = CreditFlowColors.SecondarySurface,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "INR (₹) • Indian Format",
                                style = MaterialTheme.typography.labelMedium,
                                color = CreditFlowColors.DarkNavy,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // Due-Soon Threshold
            LedgerCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Due-Soon Threshold",
                        style = MaterialTheme.typography.titleMedium,
                        color = CreditFlowColors.DarkNavy
                    )
                    Text(
                        text = "Mark pending credits as 'Due Soon' when the due date is within this many days.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CreditFlowColors.MutedText
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(1, 2, 3, 5, 7).forEach { days ->
                            val selected = preferences.dueSoonThresholdDays == days
                            FilterChip(
                                selected = selected,
                                onClick = { onDueSoonDaysChange(days) },
                                label = { Text("$days day${if (days == 1) "" else "s"}") },
                                leadingIcon = if (selected) {
                                    { Icon(Icons.Default.Check, null, Modifier.size(16.dp)) }
                                } else null,
                                colors = creditFlowFilterChipColors()
                            )
                        }
                    }
                }
            }

            // Local Collection Reminders
            LedgerCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.NotificationsActive, null, tint = CreditFlowColors.DeepNavy)
                        Text(
                            text = "Collection Reminders",
                            style = MaterialTheme.typography.titleMedium,
                            color = CreditFlowColors.DarkNavy
                        )
                    }

                    // Permission status pill
                    Surface(
                        color = if (hasNotificationPermission) CreditFlowColors.LightGreen else CreditFlowColors.LightOrange,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (hasNotificationPermission) {
                                    "Notification permission: Granted"
                                } else {
                                    "Notification permission: Not granted"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = CreditFlowColors.DeepCharcoal,
                                modifier = Modifier.weight(1f)
                            )
                            if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                OutlinedButton(
                                    onClick = {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    },
                                    border = BorderStroke(1.dp, CreditFlowColors.DarkNavy)
                                ) {
                                    Text("Allow", color = CreditFlowColors.DarkNavy)
                                }
                            }
                        }
                    }

                    SettingToggleRow(
                        title = "Enable Daily Reminders",
                        subtitle = "Scheduled locally with WorkManager. Exact timing may vary under battery saver.",
                        checked = preferences.remindersEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled && !hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onRemindersEnabledChange(enabled)
                            }
                        }
                    )

                    if (preferences.remindersEnabled) {
                        HorizontalDivider(color = CreditFlowColors.BorderSand)
                        SettingToggleRow(
                            title = "Upcoming Due-Date Alerts",
                            subtitle = "Notify when balances enter the due-soon window",
                            checked = preferences.upcomingRemindersEnabled,
                            onCheckedChange = onUpcomingRemindersChange
                        )
                        SettingToggleRow(
                            title = "Overdue Balance Alerts",
                            subtitle = "Notify when unpaid credits pass their due date",
                            checked = preferences.overdueRemindersEnabled,
                            onCheckedChange = onOverdueRemindersChange
                        )

                        Text(
                            text = "Preferred Reminder Time: ${DateFormatter.formatReminderTime(preferences.reminderHour, preferences.reminderMinute)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = CreditFlowColors.DarkNavy
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(9 to 0, 11 to 0, 14 to 0, 18 to 0, 20 to 0).forEach { (h, m) ->
                                val selected = preferences.reminderHour == h && preferences.reminderMinute == m
                                FilterChip(
                                    selected = selected,
                                    onClick = { onReminderTimeChange(h, m) },
                                    label = { Text(DateFormatter.formatReminderTime(h, m)) },
                                    colors = creditFlowFilterChipColors()
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = onTriggerReminderCheck,
                            border = BorderStroke(1.dp, CreditFlowColors.DeepNavy),
                            modifier = Modifier.fillMaxWidth().height(46.dp)
                        ) {
                            Text("Run Reminder Check Now", color = CreditFlowColors.DeepNavy)
                        }
                    }
                }
            }

            // Sample Data Management (strictly separated from real user records)
            LedgerCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Sample Data (Practice Ledger)",
                        style = MaterialTheme.typography.titleMedium,
                        color = CreditFlowColors.DarkNavy
                    )
                    Text(
                        text = "Sample records are tagged separately from your real shop accounts. Clearing sample data never removes real customer entries.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CreditFlowColors.MutedText
                    )
                    if (hasSampleData) {
                        Button(
                            onClick = onClearSampleData,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CreditFlowColors.OverdueRed,
                                contentColor = CreditFlowColors.BeigeOnDark
                            ),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_clear_sample_button")
                        ) {
                            Text("Clear Sample Data")
                        }
                    } else {
                        OutlinedButton(
                            onClick = onLoadSampleData,
                            border = BorderStroke(1.dp, CreditFlowColors.DeepNavy),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_load_sample_button")
                        ) {
                            Text("Load Sample Data", color = CreditFlowColors.DeepNavy)
                        }
                    }
                }
            }

            // Archived Customers Recovery
            if (archivedCustomers.isNotEmpty()) {
                LedgerCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Archived Customers (${archivedCustomers.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = CreditFlowColors.DarkNavy
                        )
                        archivedCustomers.forEach { summary ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(summary.customer.name, style = MaterialTheme.typography.titleSmall, color = CreditFlowColors.Charcoal)
                                    Text(
                                        "Outstanding: ${IndianCurrencyFormatter.formatPaise(summary.totalOutstandingPaise)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CreditFlowColors.MutedText
                                    )
                                }
                                OutlinedButton(
                                    onClick = { onRestoreCustomer(summary.customer.id) },
                                    border = BorderStroke(1.dp, CreditFlowColors.SuccessGreen)
                                ) {
                                    Icon(Icons.Default.Restore, null, Modifier.size(16.dp), tint = CreditFlowColors.SuccessGreen)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Restore", color = CreditFlowColors.SuccessGreen)
                                }
                            }
                        }
                    }
                }
            }

            // About CreditFlow
            LedgerCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CreditFlowLogoMark(size = 38.dp)
                        Column {
                            Text(
                                text = "About CreditFlow",
                                style = MaterialTheme.typography.titleMedium,
                                color = CreditFlowColors.DarkNavy
                            )
                            Text(
                                text = "Version ${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.bodySmall,
                                color = CreditFlowColors.MutedText
                            )
                        }
                    }
                    Text(
                        text = "Offline-first customer credit (udhaar), partial payment, due-date history, and bill-photo ledger built for Indian shopkeepers. All records stay stored privately on your device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CreditFlowColors.Charcoal
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = CreditFlowColors.Charcoal)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = CreditFlowColors.MutedText)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = CreditFlowColors.BeigeOnDark,
                checkedTrackColor = CreditFlowColors.DeepNavy,
                uncheckedThumbColor = CreditFlowColors.Charcoal,
                uncheckedTrackColor = CreditFlowColors.SecondarySurface
            )
        )
    }
}
