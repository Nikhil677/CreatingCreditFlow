package com.example.creditflow.ui.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.creditflow.CreditFlowApplication
import com.example.creditflow.R
import com.example.creditflow.ui.screens.completed.CompletedScreen
import com.example.creditflow.ui.screens.credit.NewCreditScreen
import com.example.creditflow.ui.screens.customer.CustomerDetailsScreen
import com.example.creditflow.ui.screens.dashboard.HomeScreen
import com.example.creditflow.ui.screens.history.HistoryScreen
import com.example.creditflow.ui.screens.payment.RecordPaymentScreen
import com.example.creditflow.ui.screens.pending.PendingScreen
import com.example.creditflow.ui.screens.settings.SettingsScreen
import com.example.creditflow.ui.theme.CreditFlowColors
import com.example.creditflow.viewmodel.LedgerViewModel
import com.example.creditflow.viewmodel.NewCreditViewModel
import com.example.creditflow.viewmodel.RecordPaymentViewModel

private data class PrimaryNavItem(
    val route: Any,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@Composable
fun CreditFlowApp(application: CreditFlowApplication) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val ledgerViewModel: LedgerViewModel = viewModel(
        factory = LedgerViewModel.factory(
            repository = application.repository,
            attachmentStorageManager = application.attachmentStorageManager
        )
    )
    val ledgerUiState by ledgerViewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(ledgerUiState.statusMessage) {
        val message = ledgerUiState.statusMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            ledgerViewModel.clearStatusMessage()
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val primaryDestinations = remember {
        listOf(
            PrimaryNavItem(
                route = HomeRoute,
                labelRes = R.string.nav_home,
                selectedIcon = Icons.Filled.Home,
                unselectedIcon = Icons.Outlined.Home,
                testTag = "nav_home"
            ),
            PrimaryNavItem(
                route = PendingRoute,
                labelRes = R.string.nav_pending,
                selectedIcon = Icons.Filled.Schedule,
                unselectedIcon = Icons.Outlined.Schedule,
                testTag = "nav_pending"
            ),
            PrimaryNavItem(
                route = CompletedRoute,
                labelRes = R.string.nav_completed,
                selectedIcon = Icons.Filled.CheckCircle,
                unselectedIcon = Icons.Outlined.CheckCircle,
                testTag = "nav_completed"
            ),
            PrimaryNavItem(
                route = HistoryRoute,
                labelRes = R.string.nav_history,
                selectedIcon = Icons.AutoMirrored.Filled.ReceiptLong,
                unselectedIcon = Icons.AutoMirrored.Outlined.ReceiptLong,
                testTag = "nav_history"
            )
        )
    }

    val isPrimaryDestination = currentDestination?.let { dest ->
        dest.hasRoute<HomeRoute>() ||
            dest.hasRoute<PendingRoute>() ||
            dest.hasRoute<CompletedRoute>() ||
            dest.hasRoute<HistoryRoute>()
    } ?: true

    fun navigateToTab(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = CreditFlowColors.MainBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = CreditFlowColors.DarkNavy,
                    contentColor = CreditFlowColors.BeigeOnDark,
                    actionColor = CreditFlowColors.LightGreen
                )
            }
        },
        floatingActionButton = {
            if (isPrimaryDestination) {
                ExtendedFloatingActionButton(
                    onClick = { navController.navigate(NewCreditRoute()) },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = {
                        Text(
                            text = stringResource(R.string.action_new_credit),
                            style = MaterialTheme.typography.labelLarge
                        )
                    },
                    containerColor = CreditFlowColors.DeepNavy,
                    contentColor = CreditFlowColors.BeigeOnDark,
                    modifier = Modifier.testTag("fab_new_credit")
                )
            }
        },
        bottomBar = {
            if (isPrimaryDestination) {
                androidx.compose.foundation.layout.Column {
                    HorizontalDivider(color = CreditFlowColors.BorderSand, thickness = 1.dp)
                    NavigationBar(
                        containerColor = CreditFlowColors.PrimarySurface,
                        contentColor = CreditFlowColors.Charcoal,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        primaryDestinations.forEach { item ->
                            val selected = when (item.route) {
                                HomeRoute -> currentDestination?.hasRoute<HomeRoute>() == true
                                PendingRoute -> currentDestination?.hasRoute<PendingRoute>() == true
                                CompletedRoute -> currentDestination?.hasRoute<CompletedRoute>() == true
                                HistoryRoute -> currentDestination?.hasRoute<HistoryRoute>() == true
                                else -> false
                            }
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(item.labelRes),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = CreditFlowColors.BeigeOnDark,
                                    selectedTextColor = CreditFlowColors.DarkNavy,
                                    indicatorColor = CreditFlowColors.DeepNavy,
                                    unselectedIconColor = CreditFlowColors.MutedText,
                                    unselectedTextColor = CreditFlowColors.MutedText
                                ),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = HomeRoute,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            composable<HomeRoute> {
                HomeScreen(
                    uiState = ledgerUiState,
                    onOpenSettings = { navController.navigate(SettingsRoute) },
                    onOpenPending = { navigateToTab(PendingRoute) },
                    onOpenNewCredit = { navController.navigate(NewCreditRoute()) },
                    onOpenCustomerDetails = { customerId ->
                        navController.navigate(CustomerDetailsRoute(customerId))
                    },
                    onDateRangeSelected = ledgerViewModel::updateDashboardDateRange,
                    onLoadSampleData = ledgerViewModel::loadSampleData
                )
            }

            composable<PendingRoute> {
                PendingScreen(
                    uiState = ledgerUiState,
                    onSearchChange = ledgerViewModel::updatePendingSearch,
                    onSortChange = ledgerViewModel::updatePendingSort,
                    onStatusFiltersChange = ledgerViewModel::updatePendingStatusFilters,
                    onClearFilters = ledgerViewModel::clearPendingFilters,
                    onOpenCustomerDetails = { customerId ->
                        navController.navigate(CustomerDetailsRoute(customerId))
                    },
                    onUpdatePayment = { customerId ->
                        navController.navigate(RecordPaymentRoute(customerId = customerId))
                    },
                    onAddNewCreditForCustomer = { customerId ->
                        navController.navigate(NewCreditRoute(preselectedCustomerId = customerId))
                    },
                    onOpenNewCredit = { navController.navigate(NewCreditRoute()) },
                    onEditCustomer = ledgerViewModel::updateCustomer,
                    onArchiveCustomer = ledgerViewModel::archiveCustomer
                )
            }

            composable<CompletedRoute> {
                CompletedScreen(
                    uiState = ledgerUiState,
                    onSearchChange = ledgerViewModel::updateCompletedSearch,
                    onOpenCustomerDetails = { customerId ->
                        navController.navigate(CustomerDetailsRoute(customerId))
                    }
                )
            }

            composable<HistoryRoute> {
                HistoryScreen(
                    uiState = ledgerUiState,
                    onSearchChange = ledgerViewModel::updateHistorySearch,
                    onUpdateFilter = ledgerViewModel::updateHistoryFilter,
                    onClearFilters = ledgerViewModel::clearHistoryFilters,
                    onOpenCustomerDetails = { customerId ->
                        navController.navigate(CustomerDetailsRoute(customerId))
                    }
                )
            }

            composable<NewCreditRoute> { backStackEntry ->
                val route = backStackEntry.toRoute<NewCreditRoute>()
                val newCreditViewModel: NewCreditViewModel = viewModel(
                    viewModelStoreOwner = backStackEntry,
                    factory = NewCreditViewModel.factory(
                        repository = application.repository,
                        attachmentStorageManager = application.attachmentStorageManager,
                        preselectedCustomerId = route.preselectedCustomerId
                    )
                )
                val newCreditState by newCreditViewModel.uiState.collectAsStateWithLifecycle()

                NewCreditScreen(
                    uiState = newCreditState,
                    existingCustomers = ledgerUiState.snapshot.customers,
                    onBack = { navController.popBackStack() },
                    onModeChange = newCreditViewModel::setMode,
                    onSelectCustomer = newCreditViewModel::selectExistingCustomer,
                    onCustomerSearchChange = newCreditViewModel::updateCustomerSearch,
                    onNewCustomerNameChange = newCreditViewModel::updateNewCustomerName,
                    onNewCustomerPhoneChange = newCreditViewModel::updateNewCustomerPhone,
                    onAmountChange = newCreditViewModel::updateAmountInput,
                    onDueDateChange = newCreditViewModel::updateDueDate,
                    onNotesChange = newCreditViewModel::updateNotes,
                    onAddPhotos = newCreditViewModel::addPhotoUris,
                    onRemovePhoto = newCreditViewModel::removePhotoUri,
                    onSaveCredit = newCreditViewModel::saveCredit,
                    onViewCustomer = { customerId ->
                        navController.navigate(CustomerDetailsRoute(customerId)) {
                            popUpTo<NewCreditRoute> { inclusive = true }
                        }
                    },
                    onAddAnotherCredit = {
                        newCreditViewModel.resetForAnotherCredit(
                            keepCustomerId = newCreditState.savedResult?.customerId
                        )
                    }
                )
            }

            composable<CustomerDetailsRoute> { backStackEntry ->
                val route = backStackEntry.toRoute<CustomerDetailsRoute>()
                val customerSummary = ledgerUiState.snapshot.customers
                    .firstOrNull { it.customer.id == route.customerId }

                CustomerDetailsScreen(
                    customerSummary = customerSummary,
                    onBack = { navController.popBackStack() },
                    onAddNewCredit = { customerId ->
                        navController.navigate(NewCreditRoute(preselectedCustomerId = customerId))
                    },
                    onUpdatePayment = { customerId, txId ->
                        navController.navigate(
                            RecordPaymentRoute(
                                customerId = customerId,
                                preselectedTransactionId = txId
                            )
                        )
                    },
                    onEditCustomer = ledgerViewModel::updateCustomer,
                    onArchiveCustomer = ledgerViewModel::archiveCustomer,
                    onRestoreCustomer = ledgerViewModel::restoreCustomer,
                    onReviseDueDate = ledgerViewModel::reviseDueDate,
                    onAttachPhotos = ledgerViewModel::attachPhotosToTransaction
                )
            }

            composable<RecordPaymentRoute> { backStackEntry ->
                val route = backStackEntry.toRoute<RecordPaymentRoute>()
                val recordPaymentViewModel: RecordPaymentViewModel = viewModel(
                    viewModelStoreOwner = backStackEntry,
                    factory = RecordPaymentViewModel.factory(
                        repository = application.repository,
                        preselectedTransactionId = route.preselectedTransactionId
                    )
                )
                val paymentUiState by recordPaymentViewModel.uiState.collectAsStateWithLifecycle()
                val customerSummary = ledgerUiState.snapshot.customers
                    .firstOrNull { it.customer.id == route.customerId }

                RecordPaymentScreen(
                    customerSummary = customerSummary,
                    uiState = paymentUiState,
                    onBack = { navController.popBackStack() },
                    onAutoSelectSingle = recordPaymentViewModel::autoSelectIfSingle,
                    onSelectTransaction = recordPaymentViewModel::selectTransaction,
                    onAmountChange = recordPaymentViewModel::updateAmountInput,
                    onFillFullBalance = recordPaymentViewModel::fillFullBalance,
                    onPaymentDateChange = recordPaymentViewModel::updatePaymentDate,
                    onNotesChange = recordPaymentViewModel::updateNotes,
                    onToggleReviseDueDate = recordPaymentViewModel::toggleReviseDueDate,
                    onRevisedDueDateChange = recordPaymentViewModel::updateRevisedDueDate,
                    onConfirmPayment = recordPaymentViewModel::submitPayment,
                    onViewCustomer = { customerId ->
                        navController.navigate(CustomerDetailsRoute(customerId)) {
                            popUpTo<RecordPaymentRoute> { inclusive = true }
                        }
                    }
                )
            }

            composable<SettingsRoute> {
                SettingsScreen(
                    preferences = ledgerUiState.snapshot.preferences,
                    hasSampleData = ledgerUiState.snapshot.hasSampleData,
                    archivedCustomers = ledgerUiState.snapshot.archivedCustomers,
                    onBack = { navController.popBackStack() },
                    onSaveShopName = ledgerViewModel::updateShopName,
                    onDueSoonDaysChange = ledgerViewModel::updateDueSoonThresholdDays,
                    onRemindersEnabledChange = ledgerViewModel::updateRemindersEnabled,
                    onUpcomingRemindersChange = ledgerViewModel::updateUpcomingRemindersEnabled,
                    onOverdueRemindersChange = ledgerViewModel::updateOverdueRemindersEnabled,
                    onReminderTimeChange = ledgerViewModel::updateReminderTime,
                    onTriggerReminderCheck = ledgerViewModel::triggerImmediateReminderCheck,
                    onLoadSampleData = ledgerViewModel::loadSampleData,
                    onClearSampleData = ledgerViewModel::clearSampleData,
                    onRestoreCustomer = ledgerViewModel::restoreCustomer
                )
            }
        }
    }
}
