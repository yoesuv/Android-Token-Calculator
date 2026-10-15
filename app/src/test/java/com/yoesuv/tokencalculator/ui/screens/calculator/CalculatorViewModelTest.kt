package com.yoesuv.tokencalculator.ui.screens.calculator

import androidx.lifecycle.ViewModel
import com.yoesuv.tokencalculator.domain.PLACEHOLDER_CATALOG
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
        assertEquals("15.000.000", state.balanceText)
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
        vm.onBalanceTextChanged("99.000")
        vm.onCurrencyChanged("USD")
        val s = vm.uiState.value
        assertEquals("99.000", s.balanceText)
        assertEquals("USD", s.currency)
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
        vm.onDraftMixChanged(UsageMix(10, 80, 10))
        vm.onOpenUsageSheet()
        assertEquals(UsageMix(10, 80, 10), vm.uiState.value.draftUsageMix)
    }

    @Test
    fun `applying commits the draft and closes the sheet`() {
        val vm = newVm()
        vm.onOpenUsageSheet()
        vm.onDraftMixChanged(UsageMix(20, 70, 10))
        vm.onApplyMix()
        val s = vm.uiState.value
        assertFalse(s.isUsageSheetOpen)
        assertEquals(UsageMix(20, 70, 10), s.usageMix)
        assertNull(s.draftUsageMix)
    }

    @Test
    fun `dismissing the sheet discards the draft`() {
        val vm = newVm()
        vm.onOpenUsageSheet()
        vm.onDraftMixChanged(UsageMix(20, 70, 10))
        vm.onUsageSheetDismissed()
        val s = vm.uiState.value
        assertFalse(s.isUsageSheetOpen)
        assertNull(s.draftUsageMix)
        assertEquals(UsageMix.DEFAULT, s.usageMix)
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
