package com.yoesuv.tokencalculator.ui.screens.calculator

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import com.yoesuv.tokencalculator.domain.UsageMix
import com.yoesuv.tokencalculator.domain.UsageMixEditor
import com.yoesuv.tokencalculator.ui.theme.TokenCalculatorTheme
import org.junit.Rule
import org.junit.Test

/**
 * Regression for "invalid weight; must be greater than zero" in MixBar: a
 * slider reaching 100% leaves the other two shares at zero, and RowScope.weight
 * rejects a zero weight. Composition must succeed for every valid mix,
 * including all-zero and single-share mixes.
 */
class UsageCompositionContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun mixBar_composes_with_zero_shares() {
        val mixes = listOf(
            UsageMix(100, 0, 0),
            UsageMix(0, 100, 0),
            UsageMix(0, 0, 100),
            UsageMix(0, 0, 0),
            UsageMix(0, 50, 50),
            UsageMix.DEFAULT,
        )
        var draft by mutableStateOf(mixes.first())
        composeRule.setContent {
            TokenCalculatorTheme {
                UsageCompositionContent(
                    committed = UsageMix.DEFAULT,
                    draft = draft,
                    onSliderChanged = { _, _ -> },
                    onSliderFinished = {},
                    onReset = {},
                    onApply = {},
                    onDismiss = {},
                )
            }
        }
        // Recomposition with each mix exercises MixBar on the same composition,
        // just as dragging a slider does in the app.
        mixes.forEach { mix ->
            composeRule.runOnUiThread { draft = mix }
            composeRule.waitForIdle()
        }
    }

    @Test
    fun dragging_a_slider_to_100_does_not_crash() {
        val editor = UsageMixEditor(UsageMix.DEFAULT)
        var draft by mutableStateOf(editor.mix)
        composeRule.setContent {
            TokenCalculatorTheme {
                UsageCompositionContent(
                    committed = UsageMix.DEFAULT,
                    draft = draft,
                    onSliderChanged = { key, value ->
                        editor.changeMix(key, value)
                        draft = editor.mix
                    },
                    onSliderFinished = { editor.finishChange() },
                    onReset = {},
                    onApply = {},
                    onDismiss = {},
                )
            }
        }
        // Recompose the editor with each draft produced along the drag, as the
        // ViewModel does when onUsageSliderChanged updates draftUsageMix.
        for (value in 0..100) {
            composeRule.runOnUiThread {
                editor.changeMix(UsageMixEditor.Key.INPUT, value)
                draft = editor.mix
            }
            composeRule.waitForIdle()
        }
    }
}
