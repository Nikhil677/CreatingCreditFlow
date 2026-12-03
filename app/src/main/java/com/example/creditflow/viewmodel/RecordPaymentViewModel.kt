package com.example.creditflow.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.creditflow.data.repository.CreditFlowRepository
import com.example.creditflow.data.repository.PaymentRecordingResult
import com.example.creditflow.domain.FinancialCalculator
import com.example.creditflow.domain.model.CreditTransactionSummary
import com.example.creditflow.domain.model.ValidationResult
import com.example.creditflow.util.DateFormatter
import com.example.creditflow.util.IndianCurrencyFormatter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RecordPaymentUiState(
    val selectedTransactionId: Long? = null,
    val amountInput: String = "",
    val paymentDateEpochDay: Long = DateFormatter.todayEpochDay(),
    val notes: String = "",
    val reviseDueDateEnabled: Boolean = false,
    val revisedDueDateEpochDay: Long? = null,
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val result: PaymentRecordingResult? = null
) {
    val parsedAmountPaise: Long?
        get() = IndianCurrencyFormatter.parseRupeesToPaise(amountInput)
}

class RecordPaymentViewModel(
    private val repository: CreditFlowRepository,
    preselectedTransactionId: Long? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        RecordPaymentUiState(selectedTransactionId = preselectedTransactionId)
    )
    val uiState: StateFlow<RecordPaymentUiState> = _uiState.asStateFlow()

    fun autoSelectIfSingle(unpaidTransactions: List<CreditTransactionSummary>) {
        val current = _uiState.value
        if (current.selectedTransactionId == null && unpaidTransactions.size == 1) {
            val only = unpaidTransactions.first()
            _uiState.update {
                it.copy(
                    selectedTransactionId = only.id,
                    revisedDueDateEpochDay = only.currentDueDateEpochDay
                )
            }
        } else if (current.selectedTransactionId != null && current.revisedDueDateEpochDay == null) {
            val match = unpaidTransactions.firstOrNull { it.id == current.selectedTransactionId }
            if (match != null) {
                _uiState.update { it.copy(revisedDueDateEpochDay = match.currentDueDateEpochDay) }
            }
        }
    }

    fun selectTransaction(tx: CreditTransactionSummary) {
        _uiState.update {
            it.copy(
                selectedTransactionId = tx.id,
                revisedDueDateEpochDay = tx.currentDueDateEpochDay,
                reviseDueDateEnabled = false,
                errorMessage = null
            )
        }
    }

    fun updateAmountInput(raw: String) {
        val sanitized = IndianCurrencyFormatter.sanitizeMoneyInput(raw)
        _uiState.update { it.copy(amountInput = sanitized, errorMessage = null) }
    }

    fun fillFullBalance(remainingPaise: Long) {
        _uiState.update {
            it.copy(
                amountInput = IndianCurrencyFormatter.toPlainInputString(remainingPaise),
                reviseDueDateEnabled = false,
                errorMessage = null
            )
        }
    }

    fun updatePaymentDate(epochDay: Long) {
        _uiState.update { it.copy(paymentDateEpochDay = epochDay, errorMessage = null) }
    }

    fun updateNotes(notes: String) {
        _uiState.update { it.copy(notes = notes.take(200)) }
    }

    fun toggleReviseDueDate(enabled: Boolean, currentDueDate: Long) {
        _uiState.update {
            it.copy(
                reviseDueDateEnabled = enabled,
                revisedDueDateEpochDay = it.revisedDueDateEpochDay ?: currentDueDate
            )
        }
    }

    fun updateRevisedDueDate(epochDay: Long) {
        _uiState.update {
            it.copy(
                reviseDueDateEnabled = true,
                revisedDueDateEpochDay = epochDay,
                errorMessage = null
            )
        }
    }

    fun submitPayment(selectedTransaction: CreditTransactionSummary?) {
        val state = _uiState.value
        if (state.isSaving) return

        if (selectedTransaction == null) {
            _uiState.update { it.copy(errorMessage = "Please select which credit transaction is being paid.") }
            return
        }

        val amountPaise = state.parsedAmountPaise
        val validation = FinancialCalculator.validatePaymentAmount(
            paymentAmountPaise = amountPaise,
            transactionRemainingPaise = selectedTransaction.remainingBalancePaise
        )
        if (validation is ValidationResult.Invalid || amountPaise == null) {
            _uiState.update {
                it.copy(
                    errorMessage = (validation as? ValidationResult.Invalid)?.message
                        ?: "Enter a valid payment amount."
                )
            }
            return
        }

        val remainingAfter = selectedTransaction.remainingBalancePaise - amountPaise
        val effectiveRevisedDueDate = if (remainingAfter > 0L && state.reviseDueDateEnabled) {
            state.revisedDueDateEpochDay
        } else {
            null
        }

        _uiState.update { it.copy(isSaving = true, errorMessage = null) }

        viewModelScope.launch {
            repository.recordPayment(
                creditTransactionId = selectedTransaction.id,
                amountPaise = amountPaise,
                paymentDateEpochDay = state.paymentDateEpochDay,
                notes = state.notes,
                revisedDueDateEpochDay = effectiveRevisedDueDate
            ).onSuccess { recorded ->
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        result = recorded,
                        errorMessage = null
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = err.message ?: "Could not record payment."
                    )
                }
            }
        }
    }

    companion object {
        fun factory(
            repository: CreditFlowRepository,
            preselectedTransactionId: Long?
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return RecordPaymentViewModel(repository, preselectedTransactionId) as T
            }
        }
    }
}
