package com.yoesuv.tokencalculator.ui.screens.addmodels

import com.yoesuv.tokencalculator.domain.ApiTimestamp
import com.yoesuv.tokencalculator.domain.CatalogModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

/** Unit tests for [applyModelSort], the picker's pure sort seam. */
class ModelSortTest {

    private fun model(
        id: String,
        displayName: String = id,
        releasedSeconds: Double? = null,
    ): CatalogModel = CatalogModel(
        id = id,
        name = displayName,
        input = 1.0,
        output = 2.0,
        cache = null,
        context = 1_000_000.0,
        max = null,
        modalities = emptyList(),
        cutoff = null,
        released = releasedSeconds?.let { ApiTimestamp(it, 0.0) },
        displayName = displayName,
        fullName = "test/$id",
        provider = "test",
    )

    @Test
    fun `newest sorts by release date descending`() {
        val models = listOf(
            model("old", releasedSeconds = 1.715e9),
            model("newest", releasedSeconds = 1.764e9),
            model("middle", releasedSeconds = 1.750e9),
        )
        val ids = applyModelSort(models, ModelSort.NEWEST).map { it.id }
        assertEquals(listOf("newest", "middle", "old"), ids)
    }

    @Test
    fun `oldest sorts by release date ascending`() {
        val models = listOf(
            model("old", releasedSeconds = 1.715e9),
            model("newest", releasedSeconds = 1.764e9),
            model("middle", releasedSeconds = 1.750e9),
        )
        val ids = applyModelSort(models, ModelSort.OLDEST).map { it.id }
        assertEquals(listOf("old", "middle", "newest"), ids)
    }

    @Test
    fun `undated models sink to the bottom in newest mode`() {
        val models = listOf(
            model("undated-a"),
            model("dated", releasedSeconds = 1.750e9),
            model("undated-b"),
        )
        val ids = applyModelSort(models, ModelSort.NEWEST).map { it.id }
        assertEquals(listOf("dated", "undated-a", "undated-b"), ids)
    }

    @Test
    fun `undated models sink to the bottom in oldest mode too`() {
        val models = listOf(
            model("undated-a"),
            model("old", releasedSeconds = 1.715e9),
            model("undated-b"),
        )
        val ids = applyModelSort(models, ModelSort.OLDEST).map { it.id }
        assertEquals(listOf("old", "undated-a", "undated-b"), ids)
    }

    @Test
    fun `equal release dates tie-break on display name case-insensitively`() {
        val models = listOf(
            model("zeta", displayName = "Zeta", releasedSeconds = 1.750e9),
            model("alpha", displayName = "Alpha", releasedSeconds = 1.750e9),
        )
        val ids = applyModelSort(models, ModelSort.NEWEST).map { it.id }
        assertEquals(listOf("alpha", "zeta"), ids)
    }

    @Test
    fun `name mode returns the input untouched`() {
        val models = listOf(
            model("b", releasedSeconds = 2.0),
            model("a", releasedSeconds = 1.0),
        )
        // Same instance, not a reordered copy: NAME must preserve catalog
        // order — the provider-grouped layout depends on it.
        assertSame(models, applyModelSort(models, ModelSort.NAME))
    }

    @Test
    fun `sorting does not mutate the input list`() {
        val models = listOf(
            model("old", releasedSeconds = 1.0),
            model("new", releasedSeconds = 2.0),
        )
        applyModelSort(models, ModelSort.NEWEST)
        assertEquals(listOf("old", "new"), models.map { it.id })
    }
}
