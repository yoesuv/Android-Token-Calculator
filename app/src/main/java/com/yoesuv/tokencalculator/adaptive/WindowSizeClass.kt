package com.yoesuv.tokencalculator.adaptive

/**
 * Width classes per Part 00 (00-foundation.md):
 * Compact < 600 dp, Medium 600-839 dp, Expanded >= 840 dp.
 */
enum class WidthSizeClass { Compact, Medium, Expanded }

/**
 * Height classes per Part 00 (00-foundation.md):
 * Compact < 480 dp, Medium 480-899 dp, Expanded >= 900 dp.
 */
enum class HeightSizeClass { Compact, Medium, Expanded }

/** Width and height size class of the current window. */
data class WindowSizeClass(
    val widthSizeClass: WidthSizeClass,
    val heightSizeClass: HeightSizeClass,
) {
    companion object {
        const val WIDTH_MEDIUM_START_DP = 600
        const val WIDTH_EXPANDED_START_DP = 840
        const val HEIGHT_MEDIUM_START_DP = 480
        const val HEIGHT_EXPANDED_START_DP = 900

        fun fromDp(widthDp: Int, heightDp: Int): WindowSizeClass =
            WindowSizeClass(widthClass(widthDp), heightClass(heightDp))

        fun widthClass(widthDp: Int): WidthSizeClass =
            when {
                widthDp < WIDTH_MEDIUM_START_DP -> WidthSizeClass.Compact
                widthDp < WIDTH_EXPANDED_START_DP -> WidthSizeClass.Medium
                else -> WidthSizeClass.Expanded
            }

        fun heightClass(heightDp: Int): HeightSizeClass =
            when {
                heightDp < HEIGHT_MEDIUM_START_DP -> HeightSizeClass.Compact
                heightDp < HEIGHT_EXPANDED_START_DP -> HeightSizeClass.Medium
                else -> HeightSizeClass.Expanded
            }
    }
}
