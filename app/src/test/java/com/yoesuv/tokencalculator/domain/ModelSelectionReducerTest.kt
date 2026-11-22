package com.yoesuv.tokencalculator.domain

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Reducer invariants around the default primary model. `FillDefault` is the
 * one branch that writes an id the user did not pick, so it is also the one
 * that can introduce a stray id — every case here is about that boundary.
 */
class ModelSelectionReducerTest {

    private val catalog = setOf("m1", "m2", "m3")

    /** The state `ModelSelectionStore.runFetch` builds: Prune first, then Fill. */
    private fun loadState(ids: List<String> = emptyList()): SelectionState =
        ModelSelectionReducer.reduce(
            SelectionState(ids = ids),
            SelectionAction.Prune(catalog),
        )

    private fun fill(state: SelectionState, id: String): SelectionState =
        ModelSelectionReducer.reduce(state, SelectionAction.FillDefault(id))

    @Test
    fun `fill after prune selects the primary`() {
        val state = fill(loadState(), "m1")
        assertEquals(listOf("m1"), state.ids)
    }

    @Test
    fun `fill does not overwrite an existing selection`() {
        val state = fill(loadState(listOf("m3")), "m1")
        assertEquals(listOf("m3"), state.ids)
    }

    @Test
    fun `fill with an id outside the catalog is ignored`() {
        // A primary handed over from a superseded response: it would be
        // invisible in selectedModels while still consuming a slot.
        val state = fill(loadState(), "gone")
        assertEquals(emptyList<String>(), state.ids)
    }

    @Test
    fun `fill with an id outside the catalog keeps the state untouched`() {
        val before = loadState()
        assertEquals(before, fill(before, "gone"))
    }

    @Test
    fun `prune sets catalogIds so the fill guard has something to check`() {
        // Guards the ordering contract: if runFetch ever called FillDefault
        // before Prune, catalogIds would be empty and the fill would be
        // silently skipped.
        val state = loadState()
        assertEquals(catalog, state.catalogIds)
        assertEquals(listOf("m1"), fill(state, "m1").ids)
    }

    @Test
    fun `prune drops ids the reloaded catalog no longer contains`() {
        val state = ModelSelectionReducer.reduce(
            SelectionState(ids = listOf("m1", "gone")),
            SelectionAction.Prune(catalog),
        )
        assertEquals(listOf("m1"), state.ids)
    }

    @Test
    fun `prune that frees a slot stands the limit notice down`() {
        // Pruning frees slots exactly like a deselect, so a notice raised at
        // the limit must not survive a catalog reload that removed a pick.
        val atLimit = SelectionState(ids = listOf("m1", "gone"), alerts = 2)
        val state = ModelSelectionReducer.reduce(atLimit, SelectionAction.Prune(catalog))
        assertEquals(listOf("m1"), state.ids)
        assertEquals(0, state.alerts)
    }

    @Test
    fun `prune that drops nothing keeps the limit notice`() {
        // Nothing was freed, so the user is still at the limit and the notice
        // is still accurate.
        val atLimit = SelectionState(ids = listOf("m1"), alerts = 2)
        val state = ModelSelectionReducer.reduce(atLimit, SelectionAction.Prune(catalog))
        assertEquals(listOf("m1"), state.ids)
        assertEquals(2, state.alerts)
    }
}
