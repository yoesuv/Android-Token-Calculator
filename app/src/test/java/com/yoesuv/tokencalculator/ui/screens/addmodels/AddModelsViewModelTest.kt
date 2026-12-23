package com.yoesuv.tokencalculator.ui.screens.addmodels

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AddModelsViewModelTest {

    @Test
    fun `initial state has no query and no details open`() {
        val vm = AddModelsViewModel()
        val s = vm.uiState.value
        assertEquals("", s.searchQuery)
        assertNull(s.detailsModelId)
    }

    @Test
    fun `initial sort keeps the default provider-grouped order`() {
        val vm = AddModelsViewModel()
        assertEquals(ModelSort.NAME, vm.uiState.value.sort)
    }

    @Test
    fun `sort changes are kept in state`() {
        val vm = AddModelsViewModel()
        vm.onSortChanged(ModelSort.OLDEST)
        assertEquals(ModelSort.OLDEST, vm.uiState.value.sort)
        vm.onSortChanged(ModelSort.NAME)
        assertEquals(ModelSort.NAME, vm.uiState.value.sort)
    }

    @Test
    fun `search query is kept in state`() {
        val vm = AddModelsViewModel()
        vm.onSearchQueryChanged("GPT")
        assertEquals("GPT", vm.uiState.value.searchQuery)
    }

    @Test
    fun `toggle without a store is a safe no-op`() {
        val vm = AddModelsViewModel()
        vm.onToggleSelect("gpt-4o")
        assertNull(vm.uiState.value.detailsModelId) // unchanged, no crash
    }

    @Test
    fun `details open and close`() {
        val vm = AddModelsViewModel()
        vm.onOpenDetails("model-d")
        assertEquals("model-d", vm.uiState.value.detailsModelId)
        vm.onDetailsDismissed()
        assertNull(vm.uiState.value.detailsModelId)
    }
}
