package com.yoesuv.tokencalculator.ui.components

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.yoesuv.tokencalculator.R
import com.yoesuv.tokencalculator.domain.CURRENCIES
import com.yoesuv.tokencalculator.ui.theme.MonoLabel
import com.yoesuv.tokencalculator.ui.theme.Motion
import com.yoesuv.tokencalculator.ui.theme.mutedForeground
import com.yoesuv.tokencalculator.ui.theme.subtleBorder
import com.yoesuv.tokencalculator.ui.theme.subtleForeground

/**
 * Top-bar action widgets for the calculator, extracted from the screen so the
 * adaptive bar can swap presentations without touching screen state.
 *
 * All of them are stateless apart from their own popup visibility; they report
 * intent through callbacks and read the selected currency from the caller.
 *
 * The bar renders exactly two widgets — a currency trigger and a vertical
 * three-dot menu — at every width (see [TopBarTier]). Theme and About are menu
 * rows rather than icon buttons so that portrait phones are not crowded by a
 * four-widget cluster with no room left for the product name.
 */

/**
 * Single-select currency menu: one compact trigger, N entries. Scales past the
 * two currencies in `CURRENCIES` today and announces radio semantics.
 */
@Composable
fun CurrencyMenu(
    selectedCode: String,
    onCurrencyChanged: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val label = stringResource(R.string.currency_switcher)

    Box(modifier = modifier) {
        TextButton(
            onClick = { expanded = true },
            modifier = Modifier
                .border(1.dp, colors.subtleBorder, CircleShape)
                .solidFocusRing(shape = CircleShape, padding = 0.dp)
                .semantics { contentDescription = label },
            shape = CircleShape,
            contentPadding = PaddingValues(start = 12.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
            colors = ButtonDefaults.textButtonColors(contentColor = colors.mutedForeground),
        ) {
            Text(text = selectedCode, style = MonoLabel)
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Filled.ArrowDropDown,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = colors.mutedForeground,
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(colors.surface),
        ) {
            CurrencyRows(
                selectedCode = selectedCode,
                onCurrencySelected = {
                    expanded = false
                    onCurrencyChanged(it)
                },
            )
        }
    }
}

/**
 * The currency entries shared by [CurrencyMenu]'s popup and the overflow menu's
 * collapsed section. One renderer for both so the two menus can never drift
 * apart in labels, checkmarks or semantics.
 */
@Composable
private fun CurrencyRows(
    selectedCode: String,
    onCurrencySelected: (String) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.selectableGroup()) {
        CURRENCIES.forEach { currency ->
            val isSelected = currency.code == selectedCode
            DropdownMenuItem(
                text = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(Modifier.size(16.dp)) {
                            // The 16 dp box reserves the space, so the check can
                            // settle into place instead of popping in: scale from
                            // half size on the standard ease-out, out slightly
                            // faster. Compose honors the system animator duration
                            // scale, so animations-off users get a snap.
                            // Qualified: the row scope in this menu provides a
                            // RowScope.AnimatedVisibility overload that would
                            // otherwise win the implicit-receiver resolution.
                            androidx.compose.animation.AnimatedVisibility(
                                visible = isSelected,
                                enter = fadeIn(
                                    animationSpec = tween(
                                        durationMillis = Motion.FeedbackDuration,
                                        easing = Motion.EaseOut,
                                    ),
                                ) + scaleIn(
                                    initialScale = 0.5f,
                                    animationSpec = tween(
                                        durationMillis = Motion.FeedbackDuration,
                                        easing = Motion.EaseOut,
                                    ),
                                ),
                                exit = fadeOut(
                                    animationSpec = tween(durationMillis = 100),
                                ) + scaleOut(
                                    targetScale = 0.5f,
                                    animationSpec = tween(durationMillis = 100),
                                ),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = colors.primary,
                                )
                            }
                        }
                        Text(text = currency.code, style = MonoLabel)
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = currency.displayName,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.subtleForeground,
                        )
                    }
                },
                onClick = { onCurrencySelected(currency.code) },
                modifier = Modifier
                    .clip(CircleShape)
                    .semantics {
                        stateDescription = currency.displayName
                        selected = isSelected
                        role = Role.RadioButton
                    },
            )
        }
    }
}

/**
 * The bar's vertical three-dot menu.
 *
 * It always carries theme and About; every collapsed action keeps its label
 * here, so nothing becomes icon-only *and* undiscoverable. When the currency
 * trigger cannot fit beside the title ([TopBarTier.Collapsed]) the currency
 * entries are prepended to the same popup — a flat list, not a submenu — so the
 * switcher stays reachable without a second-level menu. Pass a null
 * [currencyCode] to leave them out.
 */
@Composable
fun TopBarOverflowMenu(
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier,
    currencyCode: String? = null,
    onCurrencyChanged: ((String) -> Unit)? = null,
) {
    var expanded by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val more = stringResource(R.string.more_actions)
    // Hoisted into locals so the null checks below smart-cast; checking a
    // derived Boolean instead would leave the parameters nullable inside.
    val collapsedCurrencyCode = currencyCode
    val onCollapsedCurrencyChanged = onCurrencyChanged

    Box(modifier = modifier) {
        IconButton(
            onClick = { expanded = true },
            modifier = Modifier.semantics { contentDescription = more },
        ) {
            Icon(
                imageVector = Icons.Filled.MoreVert,
                contentDescription = null,
                tint = colors.mutedForeground,
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(colors.surface),
        ) {
            if (collapsedCurrencyCode != null && onCollapsedCurrencyChanged != null) {
                CurrencyRows(
                    selectedCode = collapsedCurrencyCode,
                    onCurrencySelected = {
                        expanded = false
                        onCollapsedCurrencyChanged(it)
                    },
                )
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 4.dp),
                    color = colors.subtleBorder,
                )
            }
            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(
                            if (darkTheme) R.string.theme_switch_to_light
                            else R.string.theme_switch_to_dark,
                        ),
                        style = MonoLabel,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = if (darkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                        contentDescription = null,
                        tint = colors.mutedForeground,
                    )
                },
                onClick = {
                    expanded = false
                    onToggleTheme()
                },
            )
            DropdownMenuItem(
                text = { Text(text = stringResource(R.string.about), style = MonoLabel) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = null,
                        tint = colors.mutedForeground,
                    )
                },
                onClick = {
                    expanded = false
                    onOpenAbout()
                },
            )
        }
    }
}
