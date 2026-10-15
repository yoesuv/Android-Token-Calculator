package com.yoesuv.tokencalculator.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.yoesuv.tokencalculator.ui.theme.MonoLabel
import com.yoesuv.tokencalculator.ui.theme.mutedForeground
import com.yoesuv.tokencalculator.ui.theme.subtleBorder

/**
 * Vite theme-toggle pill: 34dp tall, 1px subtle border, fully rounded, panel
 * background, DM Mono 10px uppercase. Shows "Dark" in light mode (with a moon
 * icon) and "Light" in dark mode (with a sun icon) — matches AppHeader.tsx.
 *
 * [darkTheme] is the *current* mode; the label advertises what the toggle
 * switches TO.
 */
@Composable
fun ThemeTogglePill(
    darkTheme: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    TextButton(
        onClick = onToggle,
        modifier = modifier
            .border(1.dp, colors.subtleBorder, CircleShape)
            .solidFocusRing(shape = CircleShape, padding = 0.dp),
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
        colors = ButtonDefaults.textButtonColors(contentColor = colors.mutedForeground),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = if (darkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = colors.mutedForeground,
            )
            Text(
                text = if (darkTheme) "LIGHT" else "DARK",
                style = MonoLabel,
            )
        }
    }
}
