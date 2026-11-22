package com.yoesuv.tokencalculator.ui.components

import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yoesuv.tokencalculator.R
import com.yoesuv.tokencalculator.ui.theme.TokenCalculatorTheme
import com.yoesuv.tokencalculator.ui.theme.MonoLabel
import com.yoesuv.tokencalculator.ui.theme.MonoSmall
import com.yoesuv.tokencalculator.ui.theme.mutedForeground
import com.yoesuv.tokencalculator.ui.theme.panel
import com.yoesuv.tokencalculator.ui.theme.subtleBorder
import com.yoesuv.tokencalculator.ui.theme.subtleForeground

private val DisclaimerShape = RoundedCornerShape(16.dp)

/** Max width of the sheet content on Medium/Expanded windows (tablets, foldables). */
private val MaxContentWidth = 560.dp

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
        AboutSheetContent(versionName = versionName, onDismiss = onDismiss)
    }
}

/**
 * Sheet body, split out of [AboutSheet] so it can be previewed across form
 * factors (Step 1) without hosting a modal sheet in a preview.
 */
@Composable
private fun AboutSheetContent(
    versionName: String,
    onDismiss: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                // On Medium/Expanded widths (tablets, unfolded foldables) cap the
                // content column so lines stay readable instead of stretching
                // edge-to-edge; centered, it reads as a dialog-width pane.
                .widthIn(max = MaxContentWidth)
                .align(Alignment.Center)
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
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.close),
                    )
                }
            }
            HorizontalDivider(
                modifier = Modifier.padding(top = 4.dp, bottom = 16.dp),
                color = MaterialTheme.colorScheme.subtleBorder,
            )
            Text(
                stringResource(R.string.about_blurb),
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(16.dp))
            DisclaimerCard(
                title = stringResource(R.string.about_disclaimer_title),
                body = stringResource(R.string.about_disclaimer),
            )
            Spacer(Modifier.height(16.dp))
            Text(
                stringResource(R.string.about_version, versionName).uppercase(),
                style = MonoSmall,
                color = MaterialTheme.colorScheme.subtleForeground,
                modifier = Modifier.padding(bottom = 12.dp),
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AboutLinkButton(
                    label = stringResource(R.string.about_link_github),
                    url = stringResource(R.string.about_link_github_url),
                    iconRes = R.drawable.ic_github,
                )
                AboutLinkButton(
                    label = stringResource(R.string.about_link_x),
                    url = stringResource(R.string.about_link_x_url),
                    iconRes = R.drawable.ic_social_twitter,
                )
                AboutLinkButton(
                    label = stringResource(R.string.about_link_coffee),
                    url = stringResource(R.string.about_link_coffee_url),
                    iconRes = R.drawable.ic_cup_of_coffee,
                )
                AboutLinkButton(
                    label = stringResource(R.string.about_link_web),
                    url = stringResource(R.string.about_link_web_url),
                    iconRes = R.drawable.ic_web,
                )
            }
        }
    }
}

/**
 * Tinted note for the data-accuracy warning, so the caveat is read as a
 * warning rather than as part of the intro paragraph.
 */
@Composable
private fun DisclaimerCard(title: String, body: String) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = DisclaimerShape,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        ),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                imageVector = Icons.Outlined.Warning,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.size(12.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(4.dp))
                Text(body, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/**
 * Tonal link button with a brand icon and a visible text label. The label is
 * the accessible name, so the icon is decorative. Filled tonal buttons meet
 * the 48dp touch target and read as tappable.
 */
@Composable
private fun AboutLinkButton(label: String, url: String, iconRes: Int) {
    val context = LocalContext.current
    val noBrowserMessage = stringResource(R.string.about_no_browser)
    FilledTonalButton(
        onClick = {
            try {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse(url)),
                )
            } catch (_: ActivityNotFoundException) {
                // Only a missing browser is expected; other runtime failures
                // should surface instead of being silently swallowed.
                Toast.makeText(
                    context,
                    noBrowserMessage,
                    Toast.LENGTH_LONG,
                ).show()
            }
        },
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.size(8.dp))
        Text(label, style = MaterialTheme.typography.labelLarge)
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
                imageVector = Icons.Outlined.Info,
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

// ---------------------------------------------------------------------------
// Form-factor previews (Step 1): phone portrait, landscape phone, and tablet.
// The 560.dp content cap only engages on the tablet width.
// ---------------------------------------------------------------------------

@Preview(name = "About — phone portrait", widthDp = 412, heightDp = 720, showBackground = true)
@Composable
private fun AboutSheetPhonePreview() {
    TokenCalculatorTheme {
        Surface(color = MaterialTheme.colorScheme.panel) {
            AboutSheetContent(versionName = "1.2.3", onDismiss = {})
        }
    }
}

@Preview(name = "About — landscape", widthDp = 720, heightDp = 400, showBackground = true)
@Composable
private fun AboutSheetLandscapePreview() {
    TokenCalculatorTheme {
        Surface(color = MaterialTheme.colorScheme.panel) {
            AboutSheetContent(versionName = "1.2.3", onDismiss = {})
        }
    }
}

@Preview(name = "About — tablet", widthDp = 840, heightDp = 640, showBackground = true)
@Preview(
    name = "About — tablet dark",
    widthDp = 840,
    heightDp = 640,
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun AboutSheetTabletPreview() {
    TokenCalculatorTheme {
        Surface(color = MaterialTheme.colorScheme.panel) {
            AboutSheetContent(versionName = "1.2.3", onDismiss = {})
        }
    }
}
