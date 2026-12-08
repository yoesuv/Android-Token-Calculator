package com.yoesuv.tokencalculator.data

import com.yoesuv.tokencalculator.domain.CatalogParseException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * Part 06 — the one JSON→plain-rows step shared by both catalog sources: the
 * live endpoint ([CatalogRepository]) and the bundled snapshot
 * ([BundledCatalogSource]). Keeping it in one place is what guarantees the
 * shipped `initial-model.json` is held to exactly the same contract
 * (`domain/CatalogModel.kt` → `buildCatalog`) as a network response — a second
 * parser would let the two drift until the fallback renders differently from
 * the live catalog.
 */

/** Message for a body that is not JSON, or is not a JSON array. */
internal const val SHAPE_MESSAGE = "The models API returned an unexpected response shape."

/**
 * Parse a catalog body into plain maps/lists the contract's validation
 * understands (the moral equivalent of `JSON.parse` on the wire body). A body
 * that is not JSON — or is not an array — fails with the shape message before
 * validation ever runs.
 */
internal fun parseCatalogRows(body: String): List<Any?> {
    val root = try {
        Json.parseToJsonElement(body)
    } catch (e: SerializationException) {
        // Chain the parser failure: the shape message is what the retry card
        // shows, but the report needs the offset/detail that says *why*.
        throw CatalogParseException(SHAPE_MESSAGE, e)
    }
    return root.toPlainAny() as? List<Any?>
        ?: throw CatalogParseException(SHAPE_MESSAGE)
}

/** JSON numbers become [Double], matching `JSON.parse`'s JS values. */
private fun JsonElement.toPlainAny(): Any? = when (this) {
    is JsonNull -> null
    is JsonPrimitive ->
        if (isString) content else content.toDoubleOrNull() ?: content
    is JsonArray -> map { it.toPlainAny() }
    is JsonObject -> entries.associate { it.key to it.value.toPlainAny() }
}
