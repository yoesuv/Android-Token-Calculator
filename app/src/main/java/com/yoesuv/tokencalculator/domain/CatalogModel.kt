package com.yoesuv.tokencalculator.domain

import androidx.annotation.StringRes
import com.yoesuv.tokencalculator.R

/**
 * Placeholder model used to verify the foundation wiring (routing, sheets,
 * adaptive layout, ViewModel state). Parts 02-04 replace this with the real
 * catalog (Firestore API rows, pricing, FX) — keep this file free of pricing
 * or selection rules.
 */
data class CatalogModel(
    val id: String,
    val provider: String,
    val name: String,
    @StringRes val priceInputRes: Int = R.string.placeholder_price_unknown,
    @StringRes val priceOutputRes: Int = R.string.placeholder_price_unknown,
    val coverageRes: Int? = R.string.placeholder_coverage,
)

val PLACEHOLDER_CATALOG: List<CatalogModel> = listOf(
    CatalogModel(id = "model-a", provider = "Example AI", name = "Model A"),
    CatalogModel(id = "model-b", provider = "Example AI", name = "Model B"),
    CatalogModel(id = "model-c", provider = "Another Corp", name = "Model C"),
    CatalogModel(id = "model-d", provider = "Another Corp", name = "Model D"),
    CatalogModel(id = "model-e", provider = "Third Provider", name = "Model E"),
)
