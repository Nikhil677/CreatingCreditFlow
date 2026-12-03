package com.example.creditflow.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.creditflow.data.local.AttachmentStorageManager
import com.example.creditflow.data.repository.CreditCreationResult
import com.example.creditflow.data.repository.CreditFlowRepository
import com.example.creditflow.domain.FinancialCalculator
import com.example.creditflow.domain.model.ValidationResult
import com.example.creditflow.util.DateFormatter
import com.example.creditflow.util.IndianCurrencyFormatter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class CustomerSelectionMode {
    EXISTING,
    NEW
}

data class NewCreditUiState(
    val mode: CustomerSelectionMode = CustomerSelectionMode.EXISTING,
    val selectedCustomerId: Long? = null,
    val customerSearchQuery: String = "",
    val newCustomerName: String = "",
    val newCustomerPhone: String = "",
    val amountInput: String = "",
    val creditDateEpochDay: Long = DateFormatter.todayEpochDay(),
    val dueDateEpochDay: Long = DateFormatter.todayEpochDay() + 15L,
    val notes: String = "",
    val selectedPhotoUris: List<Uri> = emptyList(),
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val savedResult: CreditCreationResult? = null
) {
    val parsedAmountPaise: Long?
        get() = IndianCurrencyFormatter.parseRupeesToPaise(amountInput)
}

class NewCreditViewModel(
    private val repository: CreditFlowRepository,
    private val attachmentStorageManager: AttachmentStorageManager,
    preselectedCustomerId: Long? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        NewCreditUiState(
            mode = if (preselectedCustomerId != null) CustomerSelectionMode.EXISTING else CustomerSelectionMode.EXISTING,
            selectedCustomerId = preselectedCustomerId
        )
    )
    val uiState: StateFlow<NewCreditUiState> = _uiState.asStateFlow()

    fun setMode(mode: CustomerSelectionMode) {
        _uiState.update {
            it.copy(
                mode = mode,
                errorMessage = null
            )
        }
    }

    fun selectExistingCustomer(customerId: Long) {
        _uiState.update {
            it.copy(
                mode = CustomerSelectionMode.EXISTING,
                selectedCustomerId = customerId,
                errorMessage = null
            )
        }
    }

    fun updateCustomerSearch(query: String) {
        _uiState.update { it.copy(customerSearchQuery = query) }
    }

    fun updateNewCustomerName(name: String) {
        _uiState.update { it.copy(newCustomerName = name, errorMessage = null) }
    }

    fun updateNewCustomerPhone(phone: String) {
        val cleaned = phone.filter { it.isDigit() || it == ' ' || it == '+' || it == '-' }.take(18)
        _uiState.update { it.copy(newCustomerPhone = cleaned) }
    }

    fun updateAmountInput(raw: String) {
        val sanitized = IndianCurrencyFormatter.sanitizeMoneyInput(raw)
        _uiState.update { it.copy(amountInput = sanitized, errorMessage = null) }
    }

    fun updateDueDate(epochDay: Long) {
        _uiState.update { it.copy(dueDateEpochDay = epochDay, errorMessage = null) }
    }

    fun updateNotes(notes: String) {
        _uiState.update { it.copy(notes = notes.take(240)) }
    }

    fun addPhotoUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        _uiState.update { current ->
            val combined = (current.selectedPhotoUris + uris).distinct().take(8)
            current.copy(selectedPhotoUris = combined)
        }
    }

    fun removePhotoUri(uri: Uri) {
        _uiState.update { current ->
            current.copy(selectedPhotoUris = current.selectedPhotoUris.filterNot { it == uri })
        }
    }

    fun resetForAnotherCredit(keepCustomerId: Long? = null) {
        _uiState.value = NewCreditUiState(
            mode = if (keepCustomerId != null) CustomerSelectionMode.EXISTING else CustomerSelectionMode.EXISTING,
            selectedCustomerId = keepCustomerId
        )
    }

    fun saveCredit() {
        val state = _uiState.value
        if (state.isSaving) return

        // Validate customer selection
        if (state.mode == CustomerSelectionMode.EXISTING && state.selectedCustomerId == null) {
            _uiState.update { it.copy(errorMessage = "Please select an existing customer or switch to Add New Customer.") }
            return
        }
        if (state.mode == CustomerSelectionMode.NEW) {
            val nameValidation = FinancialCalculator.validateCustomerName(state.newCustomerName)
            if (nameValidation is ValidationResult.Invalid) {
                _uiState.update { it.copy(errorMessage = nameValidation.message) }
                return
            }
        }

        val amountPaise = state.parsedAmountPaise
        val amountValidation = FinancialCalculator.validateNewCreditAmount(amountPaise)
        if (amountValidation is ValidationResult.Invalid || amountPaise == null) {
            _uiState.update {
                it.copy(
                    errorMessage = (amountValidation as? ValidationResult.Invalid)?.message
                        ?: "Enter a valid credit amount greater than ₹0."
                )
            }
            return
        }

        _uiState.update { it.copy(isSaving = true, errorMessage = null) }

        viewModelScope.launch {
            val savedPaths = if (state.selectedPhotoUris.isNotEmpty()) {
                attachmentStorageManager.copyUrisToAppStorage(state.selectedPhotoUris)
            } else {
                emptyList()
            }

            val result = repository.createCredit(
                existingCustomerId = if (state.mode == CustomerSelectionMode.EXISTING) state.selectedCustomerId else null,
                newCustomerName = if (state.mode == CustomerSelectionMode.NEW) state.newCustomerName else null,
                newCustomerPhone = if (state.mode == CustomerSelectionMode.NEW) state.newCustomerPhone else null,
                amountPaise = amountPaise,
                creditDateEpochDay = state.creditDateEpochDay,
                dueDateEpochDay = state.dueDateEpochDay,
                notes = state.notes,
                attachmentPaths = savedPaths
            )

            result.onSuccess { creation ->
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        savedResult = creation,
                        errorMessage = null
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = err.message ?: "Could not save credit transaction."
                    )
                }
            }
        }
    }

    companion object {
        fun factory(
            repository: CreditFlowRepository,
            attachmentStorageManager: AttachmentStorageManager,
            preselectedCustomerId: Long?
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return NewCreditViewModel(
                    repository = repository,
                    attachmentStorageManager = attachmentStorageManager,
                    preselectedCustomerId = preselectedCustomerId
                ) as T
            }
        }
    }
}
