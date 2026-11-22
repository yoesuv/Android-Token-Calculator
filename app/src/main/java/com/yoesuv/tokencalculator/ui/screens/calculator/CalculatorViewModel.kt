package com.yoesuv.tokencalculator.ui.screens.calculator

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yoesuv.tokencalculator.domain.ExchangeRates
import com.yoesuv.tokencalculator.domain.Fx
import com.yoesuv.tokencalculator.domain.UsageMix
import com.yoesuv.tokencalculator.domain.UsageMixEditor
import com.yoesuv.tokencalculator.domain.convertBalance
import com.yoesuv.tokencalculator.domain.currencyConfig
import com.yoesuv.tokencalculator.domain.defaultBalanceFor
import com.yoesuv.tokencalculator.domain.formatBalanceForDisplay
import com.yoesuv.tokencalculator.domain.isSupportedCurrency
import com.yoesuv.tokencalculator.domain.makeFx
import com.yoesuv.tokencalculator.domain.maxSafeBalance
import com.yoesuv.tokencalculator.domain.sanitizeBalanceInput
import com.yoesuv.tokencalculator.ui.ModelSelectionStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** App bar currencies (Part 06: [IDR ▾] + theme + overflow). */
val CURRENCIES = listOf("USD", "IDR")

const val DEFAULT_CURRENCY = "IDR"

/**
 * Calculator state — balance entry/currency/usage mix are screen-local
 * (Vite keeps them in Workspace state); the selection/catalog/FX live in
 * the shared [ModelSelectionStore] so the picker shares one truth (Part 04).
 */
data class CalculatorUiState(
    val currency: String = DEFAULT_CURRENCY,
    val balanceInput: String? = null,
    val balanceInputCurrency: String = DEFAULT_CURRENCY,
    val rates: ExchangeRates = emptyMap(),
    val isBalanceFocused: Boolean = false,
    val usageMix: UsageMix = UsageMix.DEFAULT,
    val draftUsageMix: UsageMix? = null,
    val isUsageSheetOpen: Boolean = false,
    val isAboutSheetOpen: Boolean = false,
    val detailsModelId: String? = null,
)

/**
 * Calculator logic (Vite `Workspace` component state).
 *
 * Persistence seams are injected so unit tests construct the ViewModel with
 * no-op lambdas (NO UNIT TEST rule: tests exercise real behavior with the
 * same API).
 */
class CalculatorViewModel(
    private val readPersistedRates: suspend () -> ExchangeRates = { emptyMap() },
    private val persistRates: suspend (ExchangeRates) -> Unit = {},
    private val readCurrency: suspend () -> String? = { null },
    private val setCurrency: suspend (String) -> Unit = {},
) : ViewModel() {

    private val _uiState = MutableStateFlow(CalculatorUiState())
    val uiState: StateFlow<CalculatorUiState> = _uiState.asStateFlow()

    /** Attached by the screen so intents can reach the shared store. */
    private var store: ModelSelectionStore? = null

    /** Attach the shared selection store (called from the screen's composition). */
    fun attachStore(selectionStore: ModelSelectionStore) {
        store = selectionStore
    }

    init {
        viewModelScope.launch {
            // Seams are guarded: a corrupt preferences file or an evicted disk
            // throws IOException, and an unguarded launch would take the whole
            // viewModelScope down with it (and crash the app on Android). A
            // failed read just keeps the in-memory defaults.
            val persisted = persistenceSeam<ExchangeRates>(emptyMap()) { readPersistedRates() }
            if (persisted.isNotEmpty()) {
                _uiState.update { it.copy(rates = persisted) }
            }
        }
        viewModelScope.launch {
            val code = persistenceSeam<String?>(null) { readCurrency() }
            if (code != null && isSupportedCurrency(code)) {
                _uiState.update { it.copy(currency = code) }
            }
        }
    }

    /**
     * Runs a storage seam, degrading to [fallback] when it fails.
     *
     * Cancellation is rethrown so structured concurrency still sees it; every
     * other failure is a storage problem the screen can survive (defaults are
     * already on screen). A failed write keeps the in-memory value, exactly
     * like [com.yoesuv.tokencalculator.data.ExchangeRateStore]. No logging here:
     * the unit-test runtime has no `android.util.Log` implementation, and the
     * stores already describe their own failures at the data layer.
     */
    private suspend fun <T> persistenceSeam(fallback: T, block: suspend () -> T): T =
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            fallback
        }

    // -- balance ---------------------------------------------------------

    fun onBalanceTextChanged(text: String) {
        _uiState.update { current ->
            val sanitized = sanitizeBalanceInput(text, current.currency)
            // The skip exists so re-emitting the *same* committed input does not
            // churn state (the field writes back its own formatted text on every
            // recomposition). It must not compare against the untouched
            // placeholder: `balanceInput` is null until the first keystroke, and
            // typing exactly the default amount ("15000" over a placeholder of
            // the same value) used to be swallowed, leaving the field
            // uncommitted — a later currency switch then discarded the typed
            // amount instead of converting it.
            val committed = current.balanceInput
            if (committed != null && sanitized == committed) return@update current
            current.copy(
                balanceInput = sanitized,
                balanceInputCurrency = current.currency,
            )
        }
    }

    fun onBalanceFocusChanged(focused: Boolean) {
        _uiState.update { it.copy(isBalanceFocused = focused) }
    }

    // -- currency --------------------------------------------------------

    fun onCurrencyChanged(currency: String) {
        if (!isSupportedCurrency(currency)) return
        // Persist only a real change: re-selecting the active currency used to
        // fire a DataStore write on every tap (and the write raced the in-memory
        // state for no benefit).
        val changed = _uiState.value.currency != currency
        _uiState.update { current ->
            if (current.currency == currency) current else current.copy(currency = currency)
        }
        if (!changed) return
        viewModelScope.launch { persistenceSeam(Unit) { setCurrency(currency) } }
    }

    /** Part 04: catalog FX land here; empty table never wipes a cached rate. */
    fun onCatalogRatesLoaded(rates: ExchangeRates) {
        if (rates.isEmpty()) return
        _uiState.update { it.copy(rates = rates) }
        viewModelScope.launch { persistenceSeam(Unit) { persistRates(rates) } }
    }

    // -- selection (forwarded to the shared store) -----------------------

    fun onRemoveModel(modelId: String) {
        store?.removeModel(modelId)
    }

    fun onRetry() {
        store?.retry()
    }

    // -- usage mix -------------------------------------------------------

    fun onOpenUsageSheet() {
        _uiState.update { current ->
            if (current.isUsageSheetOpen) return@update current
            val editor = UsageMixEditor(initialMix = current.usageMix)
            _mixEditor = editor
            current.copy(
                isUsageSheetOpen = true,
                draftUsageMix = editor.mix,
            )
        }
    }

    fun onUsageSliderChanged(key: UsageMixEditor.Key, value: Int) {
        val editor = _mixEditor ?: return
        editor.changeMix(key, value)
        _uiState.update { it.copy(draftUsageMix = editor.mix) }
    }

    fun onUsageSliderFinished() {
        _mixEditor?.finishChange()
    }

    fun onResetUsageMix() {
        val editor = _mixEditor ?: return
        editor.reset()
        _uiState.update { it.copy(draftUsageMix = editor.mix) }
    }

    fun onApplyMix() {
        _uiState.update { current ->
            val committed = _mixEditor?.mix ?: current.usageMix
            current.copy(
                usageMix = committed,
                isUsageSheetOpen = false,
                draftUsageMix = null,
            )
        }
        _mixEditor = null
    }

    fun onUsageSheetDismissed() {
        _uiState.update {
            it.copy(isUsageSheetOpen = false, draftUsageMix = null)
        }
        _mixEditor = null
    }

    // -- sheets ----------------------------------------------------------

    fun onOpenAbout() {
        _uiState.update { it.copy(isAboutSheetOpen = true) }
    }

    fun onAboutDismissed() {
        _uiState.update { it.copy(isAboutSheetOpen = false) }
    }

    fun onOpenModelDetails(modelId: String?) {
        _uiState.update { it.copy(detailsModelId = modelId) }
    }

    fun onModelDetailsDismissed() {
        _uiState.update { it.copy(detailsModelId = null) }
    }

    private var _mixEditor: UsageMixEditor? = null
}

/** Display-currency derived values (Vite `balanceFor` etc.). */
val CalculatorUiState.fx: Fx
    get() = makeFx(currency, rates)

val CalculatorUiState.balanceDisplayText: String
    get() {
        val input = balanceInput
        return if (input == null) {
            defaultBalanceFor(fx)
        } else {
            convertBalance(
                input,
                makeFx(balanceInputCurrency, rates),
                fx,
            )
        }
    }

val CalculatorUiState.balanceInputText: String
    get() = if (isBalanceFocused) {
        balanceDisplayText
    } else {
        formatBalanceForDisplay(balanceDisplayText, currency)
    }

val CalculatorUiState.balanceSymbol: String
    get() = currencyConfig(currency).symbol

val CalculatorUiState.balanceNumber: Double
    get() = balanceDisplayText.toDoubleOrNull() ?: 0.0

val CalculatorUiState.isBalanceOutOfRange: Boolean
    get() = balanceNumber > maxSafeBalance(currency)
