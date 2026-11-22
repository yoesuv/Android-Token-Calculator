package com.yoesuv.tokencalculator.navigation

import java.net.URI

/**
 * Part 00: the app has exactly two content routes — Calculator and Add models.
 * Model details and usage composition are modal bottom sheets owned by the
 * screens, never routes. `not-found` only exists for invalid deep links.
 */
sealed class AppDestination(val route: String) {
    data object Calculator : AppDestination("calculator")
    data object AddModels : AppDestination("models/add")
    data object NotFound : AppDestination("not-found")

    companion object {
        private val modelIdPattern = Regex("[A-Za-z0-9][A-Za-z0-9._-]{0,99}")

        fun isValidModelId(modelId: String?): Boolean =
            modelId != null && modelIdPattern.matches(modelId)
    }
}

/** Result of resolving an app-entry URI: which route to show, and (for model deep links) which details sheet to open. */
data class InitialTarget(
    val route: String,
    val detailsModelId: String? = null,
) {
    companion object {
        fun ofRoute(route: String) = InitialTarget(route = route)
        fun calculatorWithDetails(modelId: String) =
            InitialTarget(route = AppDestination.Calculator.route, detailsModelId = modelId)
        fun addModels() = InitialTarget(route = AppDestination.AddModels.route)
        fun notFound() = InitialTarget(route = AppDestination.NotFound.route)
    }
}

/** Resolves external app-entry URIs; all unrecognized paths safely land on Not found. */
object InitialTargetResolver {
    private const val SCHEME = "token-calculator"

    fun resolve(value: String?): InitialTarget {
        if (value == null) return InitialTarget.ofRoute(AppDestination.Calculator.route)
        val uri = runCatching { URI(value) }.getOrNull() ?: return InitialTarget.notFound()
        if (uri.scheme != SCHEME || uri.rawQuery != null || uri.rawFragment != null || uri.rawUserInfo != null || uri.port != -1) {
            return InitialTarget.notFound()
        }
        // `uri.path` is the already percent-decoded path, so no manual decode
        // step here: URLDecoder speaks application/x-www-form-urlencoded and
        // would turn a literal `+` in a path segment (valid in a model id) into
        // a space, and its decode can throw on a stray `%`, forcing a
        // non-local return out of this lambda. Malformed escapes (`%zz`) are
        // rejected by the URI constructor above.
        val path = buildList {
            uri.host?.takeIf(String::isNotBlank)?.let(::add)
            uri.path.orEmpty().split('/').filterTo(this) { it.isNotBlank() }
        }
        return when {
            path == listOf("calculator") -> InitialTarget.ofRoute(AppDestination.Calculator.route)
            path == listOf("models", "add") -> InitialTarget.addModels()
            path.size == 2 && path[0] == "models" &&
                AppDestination.isValidModelId(path[1]) -> InitialTarget.calculatorWithDetails(path[1])
            else -> InitialTarget.notFound()
        }
    }
}
