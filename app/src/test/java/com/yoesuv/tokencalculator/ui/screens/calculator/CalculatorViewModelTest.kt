package com.yoesuv.tokencalculator.ui.screens.calculator

import com.yoesuv.tokencalculator.domain.UsageMix
import com.yoesuv.tokencalculator.domain.UsageMixEditor
import com.yoesuv.tokencalculator.domain.defaultBalanceFor
import com.yoesuv.tokencalculator.domain.makeFx
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CalculatorViewModelTest {

    @Before
    fun setupDispatchers() = Dispatchers.setMain(Dispatchers.Unconfined)

    @After
    fun clearDispatchers() = Dispatchers.resetMain()

    private fun newVm() = CalculatorViewModel()

    @Test
    fun `initial state carries defaults and an empty selection`() {
        val state = newVm().uiState.value
        assertEquals("IDR", state.currency)
        // Untouched placeholder: ≈ USD 1 at the fallback rate (17920 IDR).
        assertEquals(
            defaultBalanceFor(makeFx("IDR", emptyMap())),
            state.balanceDisplayText,
        )
        assertNull(state.balanceInput)
        assertEquals("Rp", state.balanceSymbol)
        assertEquals(UsageMix.DEFAULT, state.usageMix)
        assertFalse(state.isUsageSheetOpen)
        assertNull(state.detailsModelId)
    }

    @Test
    fun `balance text and currency update via events`() {
        val vm = newVm()
        vm.onBalanceTextChanged("99000")
        vm.onCurrencyChanged("USD")
        val s = vm.uiState.value
        // The stored amount survives a display-currency switch (display conversion only).
        assertEquals("99000", s.balanceInput)
        assertEquals("IDR", s.balanceInputCurrency)
        assertEquals("USD", s.currency)
        assertEquals("5.52", s.balanceDisplayText)
    }

    @Test
    fun `usage sheet flow`() {
        val vm = newVm()
        vm.onOpenUsageSheet()
        val s = vm.uiState.value
        assertTrue(s.isUsageSheetOpen)
        assertEquals(UsageMix.DEFAULT, s.draftUsageMix)
        // Opening twice must not clobber an edited draft.
        vm.onUsageSliderChanged(UsageMixEditor.Key.INPUT, 80)
        val afterEdit = vm.uiState.value.draftUsageMix
        assertNotNull(afterEdit)
        assertFalse(UsageMix.DEFAULT == afterEdit)
        vm.onOpenUsageSheet()
        assertEquals(afterEdit, vm.uiState.value.draftUsageMix)
    }

    @Test
    fun `slider events drive the draft through the editor`() {
        val vm = newVm()
        vm.onOpenUsageSheet()
        vm.onUsageSliderChanged(UsageMixEditor.Key.INPUT, 80)
        // Basis-snapshot rule: remainder 20 split 65:10 => round(20*65/75)=17 : 3.
        assertEquals(UsageMix(17, 80, 3), vm.uiState.value.draftUsageMix)
        vm.onUsageSliderFinished()
        vm.onUsageSliderChanged(UsageMixEditor.Key.OUTPUT, 5)
        // New basis is 17/80/3: remainder 95 split 17:80 => round(95*17/97)=17 : 78.
        assertEquals(UsageMix(17, 78, 5), vm.uiState.value.draftUsageMix)
    }

    @Test
    fun `applying commits the draft and closes the sheet`() {
        val vm = newVm()
        vm.onOpenUsageSheet()
        vm.onUsageSliderChanged(UsageMixEditor.Key.CACHE, 50)
        vm.onApplyMix()
        val s = vm.uiState.value
        assertFalse(s.isUsageSheetOpen)
        assertEquals(UsageMix(50, 36, 14), s.usageMix)
        assertNull(s.draftUsageMix)
    }

    @Test
    fun `dismissing the sheet discards the draft`() {
        val vm = newVm()
        vm.onOpenUsageSheet()
        vm.onUsageSliderChanged(UsageMixEditor.Key.CACHE, 50)
        vm.onUsageSheetDismissed()
        val s = vm.uiState.value
        assertFalse(s.isUsageSheetOpen)
        assertNull(s.draftUsageMix)
        assertEquals(UsageMix.DEFAULT, s.usageMix)
    }

    @Test
    fun `reset restores the draft to exactly 65-25-10`() {
        val vm = newVm()
        vm.onOpenUsageSheet()
        vm.onUsageSliderChanged(UsageMixEditor.Key.OUTPUT, 90)
        vm.onResetUsageMix()
        assertEquals(UsageMix.DEFAULT, vm.uiState.value.draftUsageMix)
    }

    @Test
    fun `slider events before opening the sheet are ignored`() {
        val vm = newVm()
        vm.onUsageSliderChanged(UsageMixEditor.Key.CACHE, 10)
        assertNull(vm.uiState.value.draftUsageMix)
        assertEquals(UsageMix.DEFAULT, vm.uiState.value.usageMix)
    }

    @Test
    fun `model details open and close`() {
        val vm = newVm()
        vm.onOpenModelDetails("model-c")
        assertEquals("model-c", vm.uiState.value.detailsModelId)
        vm.onModelDetailsDismissed()
        assertNull(vm.uiState.value.detailsModelId)
    }

    @Test
    fun `about sheet toggles`() {
        val vm = newVm()
        vm.onOpenAbout()
        assertTrue(vm.uiState.value.isAboutSheetOpen)
        vm.onAboutDismissed()
        assertFalse(vm.uiState.value.isAboutSheetOpen)
    }

    @Test
    fun `typing exactly the default amount commits real input`() {
        // Regression: the update used to be skipped when the sanitized text
        // equalled the untouched placeholder, leaving balanceInput null — a
        // later currency switch then discarded the typed amount.
        val vm = newVm()
        val default = vm.uiState.value.balanceDisplayText
        vm.onBalanceTextChanged(default)
        assertEquals(default, vm.uiState.value.balanceInput)
        // The committed amount now survives a currency switch (converted), so
        // the field is no longer a placeholder.
        vm.onCurrencyChanged("USD")
        assertNotNull(vm.uiState.value.balanceInput)
    }

    @Test
    fun `currency persist runs only on a real change`() = runTest {
        val writes = mutableListOf<String>()
        val vm = CalculatorViewModel(setCurrency = { writes += it })
        vm.onCurrencyChanged("USD")
        vm.onCurrencyChanged("USD") // re-select: no second write
        assertEquals(listOf("USD"), writes)
    }

    // -- persistence failure isolation (best-effort seams) -----------------

    @Test
    fun `a throwing rates read keeps the in-memory default table`() {
        val vm = CalculatorViewModel(
            readPersistedRates = { error("corrupt preferences") },
        )
        assertEquals(emptyMap<String, Double>(), vm.uiState.value.rates)
        // The screen still works: the amount is editable after the failure.
        vm.onBalanceTextChanged("42")
        assertEquals("42", vm.uiState.value.balanceInput)
    }

    @Test
    fun `a throwing currency read keeps the default currency`() {
        val vm = CalculatorViewModel(
            readCurrency = { error("disk evicted") },
        )
        assertEquals("IDR", vm.uiState.value.currency)
    }

    @Test
    fun `a throwing currency write does not undo the in-memory choice`() {
        val vm = CalculatorViewModel(
            setCurrency = { error("read-only storage") },
        )
        vm.onCurrencyChanged("USD")
        // The UI stays on the currency the user picked; only the cache missed.
        assertEquals("USD", vm.uiState.value.currency)
    }

    @Test
    fun `a throwing rates write keeps the fresh table`() {
        val vm = CalculatorViewModel(
            persistRates = { error("read-only storage") },
        )
        vm.onCatalogRatesLoaded(mapOf("IDR" to 17_920.0))
        assertEquals(mapOf("IDR" to 17_920.0), vm.uiState.value.rates)
    }
}
