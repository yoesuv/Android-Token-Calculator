package com.yoesuv.tokencalculator.ui.screens.calculator

import androidx.lifecycle.ViewModel
import com.yoesuv.tokencalculator.domain.PLACEHOLDER_CATALOG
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
    fun `initial state carries defaults and the placeholder selection`() {
        val state = newVm().uiState.value
        assertEquals("IDR", state.currency)
        // Untouched placeholder: ≈ USD 1 at the fallback rate (17920 IDR).
        assertEquals(
            defaultBalanceFor(makeFx("IDR", emptyMap())),
            state.balanceDisplayText,
        )
        assertNull(state.balanceInput)
        assertEquals("Rp", state.balanceSymbol)
        assertEquals(
            listOf(PLACEHOLDER_CATALOG.first().id, PLACEHOLDER_CATALOG[1].id),
            state.selectedModels.map { it.id },
        )
        assertEquals(UsageMix.DEFAULT, state.usageMix)
        assertFalse(state.isUsageSheetOpen)
        assertNull(state.detailsModelId)
        assertFalse(state.isLoading)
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
    fun `removing a model filters it out`() {
        val vm = newVm()
        val firstId = vm.uiState.value.selectedModels.first().id
        vm.onRemoveModel(firstId)
        assertFalse(vm.uiState.value.selectedModels.any { it.id == firstId })
    }

    @Test
    fun `opening the usage sheet seeds the draft from the committed mix`() {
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
    fun `loading and error transitions`() = runTest {
        val vm = newVm()
        vm.onLoadingChanged(true)
        assertTrue(vm.uiState.first().isLoading)
        vm.onError("boom")
        val s = vm.uiState.first()
        assertFalse(s.isLoading)
        assertEquals("boom", s.errorMessage)
    }

    @Test
    fun `retry clears the error and settles loading`() = runTest {
        val vm = newVm()
        vm.onError("boom")
        vm.onRetry()
        // Placeholder load runs synchronously on the Unconfined main dispatcher.
        val s = vm.uiState.first()
        assertFalse(s.isLoading)
        assertNull(s.errorMessage)
    }
}
