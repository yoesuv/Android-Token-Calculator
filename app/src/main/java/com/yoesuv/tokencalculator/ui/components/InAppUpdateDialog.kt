package com.yoesuv.tokencalculator.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yoesuv.tokencalculator.R
import com.yoesuv.tokencalculator.ui.theme.MonoSmall
import com.yoesuv.tokencalculator.ui.theme.subtleForeground
import com.yoesuv.tokencalculator.update.InAppUpdateStage
import com.yoesuv.tokencalculator.update.InAppUpdateUiState
import kotlinx.coroutines.flow.StateFlow

/**
 * Material 3 dialogs for the flexible in-app update flow. Play Core shows its
 * own confirmation dialog for immediate updates, but flexible updates only
 * return an [android.content.IntentSender]; the prompt, progress, and restart
 * UI are ours to draw.
 */
@Composable
fun InAppUpdateDialog(
    stateFlow: StateFlow<InAppUpdateUiState>,
    onUpdate: () -> Unit,
    onLater: () -> Unit,
    onHideDownload: () -> Unit,
    onRestart: () -> Unit,
    onDismissFailure: () -> Unit,
    onRetry: () -> Unit,
) {
    val state by stateFlow.collectAsState()
    if (!state.dialogVisible) return

    when (state.stage) {
        InAppUpdateStage.AVAILABLE -> AlertDialog(
            onDismissRequest = onLater,
            title = { Text(stringResource(R.string.update_available_title)) },
            text = { Text(stringResource(R.string.update_available_message)) },
            confirmButton = {
                TextButton(onClick = onUpdate) {
                    Text(stringResource(R.string.update_now))
                }
            },
            dismissButton = {
                TextButton(onClick = onLater) {
                    Text(stringResource(R.string.update_later))
                }
            },
        )

        InAppUpdateStage.DOWNLOADING -> AlertDialog(
            onDismissRequest = onHideDownload,
            title = { Text(stringResource(R.string.update_downloading_title)) },
            text = {
                Column {
                    Text(stringResource(R.string.update_downloading_message))
                    Spacer(Modifier.height(12.dp))
                    val progress = state.progress
                    if (progress != null) {
                        LinearProgressIndicator(
                            progress = { progress / 100f },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.update_download_progress, progress),
                            style = MonoSmall,
                            color = MaterialTheme.colorScheme.subtleForeground,
                        )
                    } else {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onHideDownload) {
                    Text(stringResource(R.string.update_continue_in_background))
                }
            },
        )

        InAppUpdateStage.DOWNLOADED -> AlertDialog(
            onDismissRequest = onLater,
            title = { Text(stringResource(R.string.update_ready_title)) },
            text = { Text(stringResource(R.string.update_ready_message)) },
            confirmButton = {
                TextButton(onClick = onRestart) {
                    Text(stringResource(R.string.update_restart))
                }
            },
            dismissButton = {
                TextButton(onClick = onLater) {
                    Text(stringResource(R.string.update_later))
                }
            },
        )

        InAppUpdateStage.FAILED -> AlertDialog(
            onDismissRequest = onDismissFailure,
            title = { Text(stringResource(R.string.update_failed_title)) },
            text = { Text(stringResource(R.string.update_failed_message)) },
            confirmButton = {
                TextButton(onClick = onRetry) {
                    Text(stringResource(R.string.update_retry))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissFailure) {
                    Text(stringResource(R.string.update_later))
                }
            },
        )

        InAppUpdateStage.IDLE -> Unit
    }
}
