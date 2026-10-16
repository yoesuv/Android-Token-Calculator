package com.yoesuv.tokencalculator.ui.screens.calculator

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yoesuv.tokencalculator.domain.CatalogModel
import com.yoesuv.tokencalculator.domain.PLACEHOLDER_CATALOG
import com.yoesuv.tokencalculator.domain.UsageMix
import com.yoesuv.tokencalculator.domain.UsageMixEditor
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

class CalculatorViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(CalculatorUiState())
    val uiState: StateFlow<CalculatorUiState> = _uiState.asStateFlow()

    /**
     * The Part 02 session editor, alive only while the usage sheet is open.
     * It owns the basis-snapshot redistribution state; [CalculatorUiState.draftUsageMix]
     * is its published mix for rendering.
     */
    private var mixEditor: UsageMixEditor? = null

    fun onBalanceTextChanged(text: String) {
        _uiState.update { it.copy(balanceText = text) }
    }

    fun onCurrencyChanged(currency: String) {
        _uiState.update { it.copy(currency = currency) }
    }

    fun onRemoveModel(modelId: String) {
        _uiState.update { it.copy(selectedModels = it.selectedModels.filterNot { m -> m.id == modelId }) }
    }

    /**
     * Opens the sheet and seeds a fresh draft from the **committed** mix
     * (not always the default). Opening while already open is a no-op so an
     * edited draft is never clobbered.
     */
    fun onOpenUsageSheet() {
        val current = _uiState.value
        if (current.isUsageSheetOpen) return
        val editor = UsageMixEditor(initialMix = current.usageMix)
        mixEditor = editor
        _uiState.update { it.copy(isUsageSheetOpen = true, draftUsageMix = editor.mix) }
    }

    /** One slider change event; the editor applies the basis-snapshot rule. */
    fun onUsageSliderChanged(key: UsageMixEditor.Key, value: Int) {
        val editor = mixEditor ?: return
        editor.changeMix(key, value)
        _uiState.update { it.copy(draftUsageMix = editor.mix) }
    }

    /** The user let go of a slider: the editor drops its basis. */
    fun onUsageSliderFinished() {
        mixEditor?.finishChange()
    }

    /** Reset restores exactly 65/25/10 in the draft. */
    fun onResetUsageMix() {
        val editor = mixEditor ?: return
        editor.reset()
        _uiState.update { it.copy(draftUsageMix = editor.mix) }
    }

    /** Commits the draft and closes the sheet. */
    fun onApplyMix() {
        val committed = mixEditor?.mix
        mixEditor = null
        _uiState.update { state ->
            state.copy(
                usageMix = committed ?: state.usageMix,
                draftUsageMix = null,
                isUsageSheetOpen = false,
            )
        }
    }

    /** Dismiss / system Back: discard the draft. */
    fun onUsageSheetDismissed() {
        mixEditor = null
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
