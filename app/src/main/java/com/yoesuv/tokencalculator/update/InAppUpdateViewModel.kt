package com.yoesuv.tokencalculator.update

import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.yoesuv.tokencalculator.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class InAppUpdateStage { IDLE, AVAILABLE, DOWNLOADING, DOWNLOADED, FAILED }

data class InAppUpdateUiState(
    val stage: InAppUpdateStage = InAppUpdateStage.IDLE,
    /** Download percent (0..100), `null` while the size is still unknown. */
    val progress: Int? = null,
    val appUpdateInfo: AppUpdateInfo? = null,
    val dialogVisible: Boolean = false,
)

/**
 * Flexible in-app update flow: check once per launch (after the splash), let
 * the user accept Play's update dialog, track the background download, then
 * offer a restart. Disabled in debug builds and a no-op when the app was not
 * installed from Google Play.
 */
class InAppUpdateViewModel(
    private val manager: InAppUpdateManager,
    private val enabled: Boolean = !BuildConfig.DEBUG,
) : ViewModel() {

    private val _state = MutableStateFlow(InAppUpdateUiState())
    val state: StateFlow<InAppUpdateUiState> = _state.asStateFlow()

    private var checked = false

    /** Startup trigger: runs at most once per ViewModel (i.e. per app launch). */
    fun checkForUpdateOnStartup() {
        if (!enabled || checked) return
        checked = true
        viewModelScope.launch { checkNow() }
    }

    private suspend fun checkNow() {
        val info = manager.fetchUpdate() ?: return
        when {
            info.downloaded -> {
                manager.startListening(::onProgress)
                _state.value = InAppUpdateUiState(
                    stage = InAppUpdateStage.DOWNLOADED,
                    progress = 100,
                    dialogVisible = true,
                )
            }
            info.downloading -> {
                manager.startListening(::onProgress)
                _state.value = InAppUpdateUiState(
                    stage = InAppUpdateStage.DOWNLOADING,
                    dialogVisible = true,
                )
            }
            info.available -> {
                manager.startListening(::onProgress)
                _state.value = InAppUpdateUiState(
                    stage = InAppUpdateStage.AVAILABLE,
                    appUpdateInfo = info.appUpdateInfo,
                    dialogVisible = true,
                )
            }
        }
    }

    /** Terminal reset: back to IDLE and unsubscribe from Play install events. */
    private fun reset() {
        manager.stopListening()
        _state.value = InAppUpdateUiState()
    }

    /** Launch Play's own confirmation dialog; returns false if it could not start. */
    fun startUpdateFlow(
        launcher: ActivityResultLauncher<IntentSenderRequest>,
    ): Boolean {
        val info = _state.value.appUpdateInfo ?: return false
        if (!manager.startUpdateFlow(info, launcher)) {
            reset()
            return false
        }
        return true
    }

    /** Result of Play's own update confirmation dialog. */
    fun onUpdateFlowResult(accepted: Boolean) {
        if (!accepted) {
            if (_state.value.stage == InAppUpdateStage.AVAILABLE) {
                reset()
            }
            return
        }
        _state.update {
            if (it.stage == InAppUpdateStage.AVAILABLE) {
                it.copy(stage = InAppUpdateStage.DOWNLOADING, progress = null, dialogVisible = true)
            } else {
                it
            }
        }
    }

    private fun onProgress(progress: UpdateProgress) {
        when (progress.status) {
            UpdateInstallStatus.DOWNLOADING -> _state.update {
                it.copy(
                    stage = InAppUpdateStage.DOWNLOADING,
                    progress = downloadPercent(progress.bytesDownloaded, progress.totalBytes),
                )
            }
            UpdateInstallStatus.DOWNLOADED -> _state.update {
                it.copy(
                    stage = InAppUpdateStage.DOWNLOADED,
                    progress = 100,
                    dialogVisible = true,
                )
            }
            UpdateInstallStatus.FAILED -> _state.update {
                it.copy(stage = InAppUpdateStage.FAILED, dialogVisible = true)
            }
            UpdateInstallStatus.CANCELED -> reset()
            UpdateInstallStatus.OTHER -> Unit
        }
    }

    /** "Later" on the available prompt or the restart prompt. */
    fun onLater() {
        if (_state.value.stage == InAppUpdateStage.AVAILABLE) {
            reset()
        } else {
            _state.update { it.copy(dialogVisible = false) }
        }
    }

    /** Hide the progress dialog; the download keeps running in the background. */
    fun onHideDownload() {
        _state.update { it.copy(dialogVisible = false) }
    }

    fun onRestart() {
        viewModelScope.launch { manager.completeUpdate() }
    }

    fun onDismissFailure() {
        reset()
    }

    fun onRetry() {
        reset()
        viewModelScope.launch { checkNow() }
    }

    override fun onCleared() {
        manager.stopListening()
    }
}

internal fun downloadPercent(downloaded: Long, total: Long): Int? =
    if (total <= 0L) null else ((downloaded * 100L) / total).toInt().coerceIn(0, 100)
