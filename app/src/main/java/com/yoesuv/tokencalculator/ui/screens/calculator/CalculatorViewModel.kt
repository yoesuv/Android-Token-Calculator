package com.yoesuv.tokencalculator.ui.screens.calculator

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yoesuv.tokencalculator.domain.CatalogModel
import com.yoesuv.tokencalculator.domain.ExchangeRates
import com.yoesuv.tokencalculator.domain.PLACEHOLDER_CATALOG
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Active display currency before the persisted preference resolves. */
const val DEFAULT_CURRENCY = "IDR"

/**
 * Calculator screen UI state (Part 00 "State and architecture notes"):
 * selected models, balance, currency, committed + draft usage mix,
 * loading/error states, and open-sheet flags. Exposed immutable; events are
 * sent to the ViewModel. No NavController here — navigation callbacks are
 * passed in from the navigation layer.
 *
 * Part 03 balance model (mirrors the Vite `Workspace`):
 * - [balanceInput] is the amount the user typed, stored **with the currency
 *   it was entered in**. `null` = the placeholder the user never touched.
 * - [currency] is the active *display* currency, persisted via DataStore.
 * - The display amount is derived ([balanceDisplayText]/[balanceSymbol]):
 *   an untouched placeholder re-derives as ≈ USD 1 at the rate in use, and a
 *   typed value is converted for display only — the stored original survives
 *   a currency round trip instead of accumulating the destination currency's
 *   rounding on every switch.
 */
data class CalculatorUiState(
    /** Active display currency (persisted; [DEFAULT_CURRENCY] until the store emits). */
    val currency: String = DEFAULT_CURRENCY,
    /** Typed balance in the currency it was entered in; null = untouched placeholder. */
    val balanceInput: String? = null,
    /** Currency [balanceInput] was entered in (kept for display conversion). */
    val balanceInputCurrency: String = DEFAULT_CURRENCY,
    /** The active display currency bundled with the rates it converts through. */
    val rates: ExchangeRates = emptyMap(),
    /** Whether the balance field is focused (raw digits vs. grouped display). */
    val isBalanceFocused: Boolean = false,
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
) {
    /** The active display currency + catalog FX table, resolved once per state. */
    val fx = makeFx(currency, rates)

    /**
     * Resolved display balance (Vite `balanceFor`): the placeholder means
     * "≈ USD 1" at the active rate, and typed values are converted for
     * display only — through USD, rounded to the destination fraction digits.
     */
    val balanceDisplayText: String
        get() = when (val input = balanceInput) {
            null -> defaultBalanceFor(fx)
            else ->
                if (input == balanceInputCurrency) input
                else convertBalance(input, makeFx(balanceInputCurrency, rates), fx)
        }

    /**
     * The value the field renders: the display-currency amount while focused
     * (raw digits so the cursor behaves — Vite passes the resolved
     * [balanceDisplayText] into the input), the grouped locale display
     * otherwise (Vite `formatBalanceForDisplay`).
     */
    val balanceInputText: String
        get() = if (isBalanceFocused) balanceDisplayText
        else formatBalanceForDisplay(balanceDisplayText, currency)

    /** The visual symbol prefix of the balance field (separate from the digits). */
    val balanceSymbol: String
        get() = currencyConfig(currency).symbol

    /** Parsed balance in the display currency for the coverage math. */
    val balanceNumber: Double
        get() = balanceDisplayText.toDoubleOrNull() ?: 0.0

    /** The Vite `balanceOutOfRange` guard: the amount exceeds the safe ceiling. */
    val isBalanceOutOfRange: Boolean
        get() = balanceNumber > maxSafeBalance(currency)
}

class CalculatorViewModel(
    /**
     * Injected persistence seams (DataStore-backed on device). No-op
     * defaults keep the ViewModel constructible without an Application in
     * unit tests; the screen supplies the real stores.
     */
    private val readPersistedRates: suspend () -> ExchangeRates = { emptyMap() },
    private val persistRates: suspend (ExchangeRates) -> Unit = {},
    private val readCurrency: suspend () -> String? = { null },
    private val setCurrency: suspend (String) -> Unit = {},
) : ViewModel() {
    private val _uiState = MutableStateFlow(CalculatorUiState())
    val uiState: StateFlow<CalculatorUiState> = _uiState.asStateFlow()

    /**
     * The Part 02 session editor, alive only while the usage sheet is open.
     * It owns the basis-snapshot redistribution state; [CalculatorUiState.draftUsageMix]
     * is its published mix for rendering.
     */
    private var mixEditor: UsageMixEditor? = null

    init {
        // Seed the FX table from the last successful catalog load (Vite
        // `readPersistedRates`); an empty result keeps the registry fallbacks.
        viewModelScope.launch {
            val cached = readPersistedRates()
            _uiState.update { it.copy(rates = cached) }
        }
        // Restore the persisted currency (Vite `getInitialCurrency`): the
        // stored code wins over the default; a slow store read applies as a
        // plain set, so it can only clobber a *different* in-session choice,
        // matching the Vite app which always starts from its saved value.
        viewModelScope.launch {
            readCurrency().let { code ->
                if (code == null || !isSupportedCurrency(code)) return@let
                _uiState.update { if (it.currency == code) it else it.copy(currency = code) }
            }
        }
    }

    /**
     * One keystroke/paste event (Vite `handleBalanceChange`). Sanitizes for
     * the **active display currency** — a pasted `1,000.00` (USD) or
     * `15.000` (IDR) is the app's own formatted output, so the locale's
     * separators are stripped and the result re-stored ungrouped — and stores
     * the result with that currency. A no-op event (focus round-trip with no
     * actual change) is dropped so the state never churns.
     */
    fun onBalanceTextChanged(text: String) {
        val current = _uiState.value
        val sanitized = sanitizeBalanceInput(text, current.currency)
        // No-op guard: the field's own recomposition (focus/blur, currency
        // switch) re-emits the displayed value — sanitize it back and drop the
        // event when it equals the stored amount, so state never churns.
        if (sanitized == (current.balanceInput ?: current.balanceDisplayText)) return
        _uiState.update {
            it.copy(
                balanceInput = sanitized,
                balanceInputCurrency = it.currency,
            )
        }
    }

    /**
     * Focus/blur of the balance field: while focused the field shows raw
     * digits (cursor behaves); on blur the grouped locale display returns.
     */
    fun onBalanceFocusChanged(focused: Boolean) {
        _uiState.update { it.copy(isBalanceFocused = focused) }
    }

    /**
     * Switch the active display currency and persist it (Vite
     * `switchCurrency` + the currency `useEffect`). The stored amount — and
     * the currency it was entered in — is left intact, so the derivation
     * re-converts from the same original each switch instead of feeding the
     * previous round's rounded value back in and compounding the loss. An
     * untouched placeholder re-derives as ≈ USD 1 in the new currency.
     */
    fun onCurrencyChanged(currency: String) {
        if (!isSupportedCurrency(currency)) return
        val current = _uiState.value
        if (currency == current.currency) return
        _uiState.update { it.copy(currency = currency) }
        viewModelScope.launch { setCurrency(currency) }
    }

    /**
     * Part 04 hook: the catalog response landed. A non-empty table replaces
     * the rates (and is persisted for the next visit); an empty one keeps
     * the cache so a catalog that publishes no `currency` field cannot wipe
     * a good cached rate. Re-deriving the untouched placeholder happens
     * automatically from the new state.
     */
    fun onCatalogRatesLoaded(rates: ExchangeRates) {
        if (rates.isEmpty()) return
        _uiState.update { it.copy(rates = rates) }
        viewModelScope.launch { persistRates(rates) }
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
}
