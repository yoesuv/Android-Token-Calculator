package com.yoesuv.tokencalculator.domain

/**
 * Part 04 — slot-order selection state plus the limit notice, mutated only
 * through [ModelSelectionReducer] (the Vite `SelectionState` + reducer).
 */
data class SelectionState(
    /** Selected ids in slot order. Index 0 is the primary model. */
    val ids: List<String> = emptyList(),
    /**
     * Bumped on every blocked pick (0 = notice hidden). A counter rather than
     * a boolean so each rejected click restarts the auto-dismiss timer.
     */
    val alerts: Int = 0,
    /**
     * Ids present in the currently loaded catalog. Used to reject stray ids
     * (e.g. stale deep-link ids) that would otherwise be invisible in the
     * selection yet still consume a [CatalogContract.MAX_SELECTED] slot.
     */
    val catalogIds: Set<String> = emptySet(),
)

/** Pure selection actions (the Vite `SelectionAction` union). */
sealed interface SelectionAction {
    data class Toggle(val id: String) : SelectionAction
    data class AddFirstAvailable(val candidates: List<String>, val fallback: List<String>) : SelectionAction
    data class Remove(val id: String) : SelectionAction
    data class Prune(val allowed: Set<String>) : SelectionAction
    data class FillDefault(val id: String) : SelectionAction
    data object HideNotice : SelectionAction
}

/**
 * Pure selection machine. Every branch decides against the latest state, so
 * events batched before the state is read compose instead of each reading a
 * stale snapshot. The alert counter lives inside the state purely, so a bump
 * can never be double-applied — and no side effect runs here: the ViewModel
 * drives the auto-hide timer off `alerts`.
 */
object ModelSelectionReducer {
    fun reduce(state: SelectionState, action: SelectionAction): SelectionState = when (action) {
        is SelectionAction.Toggle -> when {
            action.id in state.ids ->
                // Deselecting frees a slot, so the limit notice stands down.
                state.copy(ids = state.ids - action.id, alerts = 0)
            action.id !in state.catalogIds ->
                // Ignore ids not in the current catalog — they would be
                // invisible in `selectedModels` but still consume a slot.
                state
            state.ids.size >= CatalogContract.MAX_SELECTED ->
                // Rejected pick: surface the notice instead of silently
                // ignoring it (the Vite `alerts + 1` branch).
                state.copy(alerts = state.alerts + 1)
            else -> state.copy(ids = state.ids + action.id)
        }

        is SelectionAction.AddFirstAvailable -> when {
            state.ids.size >= CatalogContract.MAX_SELECTED ->
                state.copy(alerts = state.alerts + 1)
            else -> {
                // Prefer the search-visible rows, then fall back to the whole
                // catalog, so a click never re-picks a selected model.
                fun firstFree(candidateIds: List<String>): String? =
                    candidateIds.firstOrNull { it in state.catalogIds && it !in state.ids }
                val nextId = firstFree(action.candidates) ?: firstFree(action.fallback)
                if (nextId == null) state else state.copy(ids = state.ids + nextId)
            }
        }

        is SelectionAction.Remove ->
            state.copy(ids = state.ids - action.id, alerts = 0)

        is SelectionAction.Prune -> {
            // Drop selections the (re)loaded catalog no longer contains, so
            // the limit check counts only models that are really compared.
            // A drop frees slots exactly like a deselect, so the limit notice
            // stands down too — otherwise a user who hit the limit keeps
            // staring at a notice that no longer applies.
            val pruned = if (state.ids.all { it in action.allowed }) {
                state.ids
            } else {
                state.ids.filter { it in action.allowed }
            }
            state.copy(
                ids = pruned,
                alerts = if (pruned.size != state.ids.size) 0 else state.alerts,
                catalogIds = action.allowed,
            )
        }

        is SelectionAction.FillDefault ->
            // First successful load pre-selects the primary; a selection
            // already made by an earlier load wins over re-filling it. The
            // catalog-membership check mirrors Toggle: a default handed over
            // from a superseded load must not become a stray id that is
            // invisible in `selectedModels` yet still consumes a slot.
            when {
                state.ids.isNotEmpty() -> state
                action.id !in state.catalogIds -> state
                else -> state.copy(ids = listOf(action.id))
            }

        SelectionAction.HideNotice -> state.copy(alerts = 0)
    }
}
