package com.yoesuv.tokencalculator.ui.screens.calculator

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yoesuv.tokencalculator.domain.CatalogModel
import com.yoesuv.tokencalculator.domain.PLACEHOLDER_CATALOG
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Calculator screen UI state (Part 00 "State and architecture notes"):
 * selected models, balance input, currency, committed + draft usage mix,
 * loading/error states, and open-sheet flags. Exposed immutable; events are
 * sent to the ViewModel. No NavController here — navigation callbacks are
 * passed in from the navigation layer.
 */
data class CalculatorUiState(
    val currency: String = "IDR",
    val balanceText: String = "15.000.000",
    val selectedModels: List<CatalogModel> = listOf(
        PLACEHOLDER_CATALOG.first(),
        PLACEHOLDER_CATALOG[1],
    ),
    val usageMix: UsageMix = UsageMix.DEFAULT,
    val draftUsageMix: UsageMix? = null,
    val isUsageSheetOpen: Boolean = false,
    val isAboutSheetOpen: Boolean = false,
    val detailsModelId: String? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
)

/** Usage mix in percent; total is always 100 (Part 07 rules, domain logic later). */
data class UsageMix(
    val cachePercent: Int,
    val inputPercent: Int,
    val outputPercent: Int,
) {
    val totalPercent: Int get() = cachePercent + inputPercent + outputPercent

    companion object {
        val DEFAULT = UsageMix(cachePercent = 65, inputPercent = 25, outputPercent = 10)
    }
}

class CalculatorViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(CalculatorUiState())
    val uiState: StateFlow<CalculatorUiState> = _uiState.asStateFlow()

    fun onBalanceTextChanged(text: String) {
        _uiState.update { it.copy(balanceText = text) }
    }

    fun onCurrencyChanged(currency: String) {
        _uiState.update { it.copy(currency = currency) }
    }

    fun onRemoveModel(modelId: String) {
        _uiState.update { it.copy(selectedModels = it.selectedModels.filterNot { m -> m.id == modelId }) }
    }

    fun onOpenUsageSheet() {
        _uiState.update {
            if (it.isUsageSheetOpen) it else it.copy(isUsageSheetOpen = true, draftUsageMix = it.usageMix)
        }
    }

    fun onDraftMixChanged(mix: UsageMix) {
        _uiState.update { it.copy(draftUsageMix = mix) }
    }

    fun onApplyMix() {
        _uiState.update { state ->
            val draft = state.draftUsageMix ?: state.usageMix
            state.copy(usageMix = draft, draftUsageMix = null, isUsageSheetOpen = false)
        }
    }

    fun onUsageSheetDismissed() {
        // Discard the draft (Part 07).
        _uiState.update { it.copy(isUsageSheetOpen = false, draftUsageMix = null) }
    }

    fun onOpenAbout() {
        _uiState.update { it.copy(isAboutSheetOpen = true) }
    }

    fun onAboutDismissed() {
        _uiState.update { it.copy(isAboutSheetOpen = false) }
    }

    fun onOpenModelDetails(modelId: String) {
        _uiState.update { it.copy(detailsModelId = modelId) }
    }

    fun onModelDetailsDismissed() {
        _uiState.update { it.copy(detailsModelId = null) }
    }

    fun onReturnToCalculator() {
        _uiState.update { it.copy(detailsModelId = null) }
        // Real navigation is handled by the navigation layer via onReturnHome.
    }

    fun onLoadingChanged(isLoading: Boolean) {
        _uiState.update { it.copy(isLoading = isLoading, errorMessage = null) }
    }

    fun onError(message: String) {
        _uiState.update { it.copy(isLoading = false, errorMessage = message) }
    }

    fun onRetry() {
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        // Placeholder: real catalog load arrives with Part 04.
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = false) }
        }
    }

    companion object {
        const val DEFAULT_CURRENCY = "IDR"
        const val DEFAULT_BALANCE_TEXT = "15.000.000"
    }
}
