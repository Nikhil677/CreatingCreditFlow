package com.example.creditflow.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
data object HomeRoute

@Serializable
data object PendingRoute

@Serializable
data object CompletedRoute

@Serializable
data object HistoryRoute

@Serializable
data class NewCreditRoute(val preselectedCustomerId: Long? = null)

@Serializable
data class CustomerDetailsRoute(val customerId: Long)

@Serializable
data class RecordPaymentRoute(
    val customerId: Long,
    val preselectedTransactionId: Long? = null
)

@Serializable
data object SettingsRoute
