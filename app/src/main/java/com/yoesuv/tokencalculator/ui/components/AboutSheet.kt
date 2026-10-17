package com.yoesuv.tokencalculator.ui.components

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yoesuv.tokencalculator.R
import com.yoesuv.tokencalculator.ui.theme.MonoLabel
import com.yoesuv.tokencalculator.ui.theme.MonoSmall
import com.yoesuv.tokencalculator.ui.theme.mutedForeground
import com.yoesuv.tokencalculator.ui.theme.panel
import com.yoesuv.tokencalculator.ui.theme.subtleBorder
import com.yoesuv.tokencalculator.ui.theme.subtleForeground

/**
 * Compact, accessible "About" surface (Part 01): app + version info, the
 * source disclaimer, and project links. Does not affect calculations — pure
 * presentation over [onDismiss].
 *
 * Shown as an M3 modal bottom sheet (sheets, not routes — Part 00 rule).
 * System Back dismisses the sheet first (M3 default behavior).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutSheet(
    versionName: String,
    onDismiss: () -> Unit,
) {
    // skipPartiallyExpanded: open at full height so all links are visible without scrolling.
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    LaunchedEffect(Unit) { sheetState.expand() }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.panel,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.close),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(R.string.about_blurb),
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(R.string.about_disclaimer),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.subtleForeground,
            )
            Spacer(Modifier.height(16.dp))
            Text(
                stringResource(R.string.about_version, versionName).uppercase(),
                style = MonoSmall,
                color = MaterialTheme.colorScheme.subtleForeground,
                modifier = Modifier.padding(bottom = 20.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AboutLinkPill(
                    label = stringResource(R.string.about_link_github),
                    url = stringResource(R.string.about_link_github_url),
                )
                AboutLinkPill(
                    label = stringResource(R.string.about_link_x),
                    url = stringResource(R.string.about_link_x_url),
                )
                AboutLinkPill(
                    label = stringResource(R.string.about_link_coffee),
                    url = stringResource(R.string.about_link_coffee_url),
                )
            }
        }
    }
}

/**
 * Vite pill link: 1px subtle border, fully rounded, DM Mono 10px uppercase —
 * matches the About popover pills in the Vite app header.
 */
@Composable
private fun AboutLinkPill(label: String, url: String) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    TextButton(
        onClick = {
            runCatching {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse(url)),
                )
            }.onFailure {
                Toast.makeText(context, url, Toast.LENGTH_LONG).show()
            }
        },
        modifier = Modifier
            .clip(CircleShape)
            .border(1.dp, colors.subtleBorder, CircleShape)
            .solidFocusRing(shape = CircleShape, padding = 0.dp),
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
        colors = ButtonDefaults.textButtonColors(contentColor = colors.subtleForeground),
    ) {
        Text(label.uppercase(), style = MonoLabel)
    }
}

/**
 * Vite About trigger pill: info icon + "About", 1px subtle border, fully
 * rounded, DM Mono 10px uppercase — sits in the calculator top bar.
 */
@Composable
fun AboutTriggerPill(onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    TextButton(
        onClick = onClick,
        modifier = Modifier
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
                imageVector = Icons.Filled.Info,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = colors.mutedForeground,
            )
            Text(
                text = stringResource(R.string.about).uppercase(),
                style = MonoLabel,
            )
        }
    }
}
