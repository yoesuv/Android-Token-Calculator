package com.yoesuv.tokencalculator.navigation

import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

sealed class AppDestination(val route: String) {
    data object Calculator : AppDestination("calculator")
    data object AddModels : AppDestination("models/add")
    data object ModelDetails : AppDestination("models/{modelId}")
    data object NotFound : AppDestination("not-found")

    companion object {
        const val MODEL_ID_ARGUMENT = "modelId"
        private val modelIdPattern = Regex("[A-Za-z0-9][A-Za-z0-9._-]{0,99}")

        fun modelDetailsRoute(modelId: String): String = "models/${URI(null, null, modelId, null).rawPath}"

        fun isValidModelId(modelId: String?): Boolean =
            modelId != null && modelIdPattern.matches(modelId)
    }
}

/** Resolves external app-entry URIs; all unrecognized paths safely land on Not found. */
object InitialTargetResolver {
    private const val SCHEME = "token-calculator"

    fun resolve(value: String?): String {
        if (value == null) return AppDestination.Calculator.route
        val uri = runCatching { URI(value) }.getOrNull() ?: return AppDestination.NotFound.route
        if (uri.scheme != SCHEME || uri.rawQuery != null || uri.rawFragment != null || uri.rawUserInfo != null || uri.port != -1) {
            return AppDestination.NotFound.route
        }
        val path = buildList {
            uri.host?.takeIf(String::isNotBlank)?.let(::add)
            uri.rawPath.orEmpty().split('/').filter(String::isNotBlank).forEach { segment ->
                add(runCatching { URLDecoder.decode(segment, "UTF-8") }.getOrElse { return AppDestination.NotFound.route })
            }
        }
        return when {
            path == listOf("calculator") -> AppDestination.Calculator.route
            path == listOf("models", "add") -> AppDestination.AddModels.route
            path.size == 2 && path[0] == "models" &&
                AppDestination.isValidModelId(path[1]) -> AppDestination.modelDetailsRoute(path[1])
            else -> AppDestination.NotFound.route
        }
    }
}
