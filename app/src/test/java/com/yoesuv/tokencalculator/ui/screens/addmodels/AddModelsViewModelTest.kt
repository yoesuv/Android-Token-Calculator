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
