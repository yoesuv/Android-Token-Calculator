package com.yoesuv.tokencalculator.ui.screens.addmodels

import com.yoesuv.tokencalculator.domain.PLACEHOLDER_CATALOG
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class AddModelsViewModelTest {

    @Test
    fun `initial state preselects the first two catalog models`() {
        val vm = AddModelsViewModel()
        val s = vm.uiState.value
        assertEquals("", s.searchQuery)
        assertEquals(
            listOf(PLACEHOLDER_CATALOG.first().id, PLACEHOLDER_CATALOG[1].id),
            s.selectedModelIds,
        )
        assertNull(s.detailsModelId)
    }

    @Test
    fun `toggle selects and deselects models`() {
        val vm = AddModelsViewModel()
        val third = PLACEHOLDER_CATALOG[2].id
        vm.onToggleSelect(third)
        assertEquals(3, vm.uiState.value.selectedModelIds.size)
        vm.onToggleSelect(third)
        assertEquals(2, vm.uiState.value.selectedModelIds.size)
    }

    @Test
    fun `the five model limit is enforced`() {
        val vm = AddModelsViewModel()
        val extra = PLACEHOLDER_CATALOG.drop(2).map { it.id }
        extra.forEach { vm.onToggleSelect(it) }
        assertEquals(AddModelsViewModel.MAX_SELECTED, vm.uiState.value.selectedModelIds.size)
    }

    @Test
    fun `selection preserves slot order`() {
        val vm = AddModelsViewModel()
        val ids = PLACEHOLDER_CATALOG.drop(2).map { it.id }
        ids.asReversed().forEach { vm.onToggleSelect(it) }
        assertEquals(AddModelsViewModel.MAX_SELECTED, vm.uiState.value.selectedModelIds.size)
        // Slot order: the original two slots come first, then additions in the order made.
        assertEquals(
            listOf(PLACEHOLDER_CATALOG.first().id, PLACEHOLDER_CATALOG[1].id) + ids.reversed().take(3),
            vm.uiState.value.selectedModelIds,
        )
    }

    @Test
    fun `search query is kept in state`() {
        val vm = AddModelsViewModel()
        vm.onSearchQueryChanged("GPT")
        assertEquals("GPT", vm.uiState.value.searchQuery)
    }

    @Test
    fun `details open and close`() {
        val vm = AddModelsViewModel()
        vm.onOpenDetails("model-d")
        assertEquals("model-d", vm.uiState.value.detailsModelId)
        vm.onDetailsDismissed()
        assertNull(vm.uiState.value.detailsModelId)
    }

    @Test
    fun `catalog exposes the placeholder models`() {
        assertFalse(AddModelsViewModel().catalog.isEmpty())
    }
}
