package com.yoesuv.tokencalculator.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import com.yoesuv.tokencalculator.domain.CurrencyConfig
import com.yoesuv.tokencalculator.ui.theme.MonoLabel
import com.yoesuv.tokencalculator.ui.theme.mutedForeground
import com.yoesuv.tokencalculator.ui.theme.subtleForeground
import com.yoesuv.tokencalculator.ui.theme.subtleBorder

/**
 * Top-bar action widgets for the calculator, extracted from the screen so the
 * adaptive bar can swap presentations without touching screen state.
 *
 * All of them are stateless apart from their own popup visibility; they report
 * intent through callbacks and read the selected currency from the caller.
 */

/** One segmented currency chip — same look as the old FilterChip, radio semantics. */
@Composable
fun CurrencySegment(
    currency: CurrencyConfig,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    TextButton(
        onClick = onClick,
        modifier = modifier
            .clip(CircleShape)
            .border(1.dp, colors.subtleBorder, CircleShape)
            .solidFocusRing(shape = CircleShape, padding = 0.dp)
            // Radio semantics only — the TextButton's own onClick is the single
            // click source. Chaining .selectable(onClick = onClick) here would
            // add a second handler for the same action.
            .semantics {
                stateDescription = currency.displayName
                this.selected = selected
                role = Role.RadioButton
            },
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
        colors = ButtonDefaults.textButtonColors(
            contentColor = if (selected) colors.primary else colors.mutedForeground,
        ),
    ) {
        Text(text = currency.code, style = MonoLabel)
    }
}

/** Segmented currency control — only used when every entry fits ([TopBarTier.Rich]/[TopBarTier.Labeled]). */
@Composable
fun CurrencySegments(
    selectedCode: String,
    onCurrencyChanged: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CURRENCIES.forEach { currency ->
            CurrencySegment(
                currency = currency,
                selected = selectedCode == currency.code,
                onClick = { onCurrencyChanged(currency.code) },
            )
        }
    }
}

/**
 * Single-select currency menu: one compact trigger, N entries. Scales past the
 * two currencies in `CURRENCIES` today and announces radio semantics, which the
 * old FilterChip row could not.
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
            CURRENCIES.forEach { currency ->
                val isSelected = currency.code == selectedCode
                DropdownMenuItem(
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(Modifier.size(16.dp)) {
                                if (isSelected) {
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
                    onClick = {
                        expanded = false
                        onCurrencyChanged(currency.code)
                    },
                    modifier = Modifier
                        .semantics {
                            stateDescription = currency.displayName
                            selected = isSelected
                            role = Role.RadioButton
                        },
                )
            }
        }
    }
}

/**
 * Icon-only theme toggle. [darkTheme] is the current mode; the label and
 * semantics advertise the mode it switches TO, matching [ThemeTogglePill].
 */
@Composable
fun ThemeToggleIcon(
    darkTheme: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val action = stringResource(
        if (darkTheme) R.string.theme_switch_to_light else R.string.theme_switch_to_dark,
    )
    IconButton(
        onClick = onToggle,
        modifier = modifier.semantics { contentDescription = action },
    ) {
        Icon(
            imageVector = if (darkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
            contentDescription = null,
            tint = colors.mutedForeground,
        )
    }
}

/** Icon-only About trigger; same target as [AboutTriggerPill]. */
@Composable
fun AboutIcon(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val label = stringResource(R.string.about)
    IconButton(
        onClick = onClick,
        modifier = modifier.semantics { contentDescription = label },
    ) {
        Icon(
            imageVector = Icons.Filled.Info,
            contentDescription = null,
            tint = colors.mutedForeground,
        )
    }
}

/**
 * Last-resort overflow for narrow windows: keeps theme and About reachable when
 * neither icon button fits beside the title. Every collapsed action keeps its
 * label here, so nothing becomes icon-only *and* undiscoverable.
 */
@Composable
fun TopBarOverflowMenu(
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val more = stringResource(R.string.more_actions)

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
