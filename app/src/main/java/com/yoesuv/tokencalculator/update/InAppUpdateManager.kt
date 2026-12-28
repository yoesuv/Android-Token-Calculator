package com.yoesuv.tokencalculator.update

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.install.InstallState
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import com.google.android.play.core.ktx.requestAppUpdateInfo
import com.google.android.play.core.ktx.requestCompleteUpdate
import kotlinx.coroutines.CancellationException

/** Snapshot of what Google Play knows about an update for this install. */
data class UpdateInfo(
    val available: Boolean,
    val downloaded: Boolean,
    val appUpdateInfo: AppUpdateInfo?,
)

enum class UpdateInstallStatus { DOWNLOADING, DOWNLOADED, FAILED, CANCELED, OTHER }

data class UpdateProgress(
    val status: UpdateInstallStatus,
    val bytesDownloaded: Long = 0L,
    val totalBytes: Long = 0L,
    val errorCode: Int? = null,
)

/**
 * Thin seam over Play Core's in-app update API so [InAppUpdateViewModel] stays
 * unit-testable without a Play Store connection.
 */
interface InAppUpdateManager {
    suspend fun fetchUpdate(): UpdateInfo?
    fun startListening(onProgress: (UpdateProgress) -> Unit)
    fun stopListening()
    fun startUpdateFlow(
        activity: Activity,
        info: AppUpdateInfo,
        launcher: ActivityResultLauncher<IntentSenderRequest>,
    ): Boolean
    suspend fun completeUpdate()
}

/**
 * Play Core flexible in-app update wrapper (app-update-ktx 2.1.0).
 *
 * Only builds installed by the Play Store can update in-app: on sideloaded
 * APKs every Play Core task fails, so [fetchUpdate] returns `null` and
 * [completeUpdate] is a logged no-op instead of crashing the app.
 */
class PlayInAppUpdateManager(context: Context) : InAppUpdateManager {

    private val appContext = context.applicationContext
    private val manager by lazy { AppUpdateManagerFactory.create(appContext) }
    private var listener: InstallStateUpdatedListener? = null

    override suspend fun fetchUpdate(): UpdateInfo? = try {
        val info = manager.requestAppUpdateInfo()
        UpdateInfo(
            available = info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE &&
                info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE),
            downloaded = info.installStatus() == InstallStatus.DOWNLOADED,
            appUpdateInfo = info,
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "In-app update check unavailable", e)
        null
    }

    override fun startListening(onProgress: (UpdateProgress) -> Unit) {
        stopListening()
        val newListener = InstallStateUpdatedListener { state -> onProgress(state.toProgress()) }
        listener = newListener
        manager.registerListener(newListener)
    }

    override fun startUpdateFlow(
        activity: Activity,
        info: AppUpdateInfo,
        launcher: ActivityResultLauncher<IntentSenderRequest>,
    ): Boolean = try {
        manager.startUpdateFlowForResult(
            info,
            launcher,
            AppUpdateOptions.newBuilder(AppUpdateType.FLEXIBLE).build(),
        )
    } catch (e: Exception) {
        Log.w(TAG, "Starting update flow failed", e)
        false
    }

    override fun stopListening() {
        listener?.let { manager.unregisterListener(it) }
        listener = null
    }

    override suspend fun completeUpdate() {
        try {
            manager.requestCompleteUpdate()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Completing update failed", e)
        }
    }
}

private const val TAG = "InAppUpdateManager"

private fun InstallState.toProgress(): UpdateProgress = UpdateProgress(
    status = when (installStatus()) {
        InstallStatus.DOWNLOADING -> UpdateInstallStatus.DOWNLOADING
        InstallStatus.DOWNLOADED -> UpdateInstallStatus.DOWNLOADED
        InstallStatus.FAILED -> UpdateInstallStatus.FAILED
        InstallStatus.CANCELED -> UpdateInstallStatus.CANCELED
        else -> UpdateInstallStatus.OTHER
    },
    bytesDownloaded = bytesDownloaded(),
    totalBytes = totalBytesToDownload(),
    errorCode = if (installStatus() == InstallStatus.FAILED) installErrorCode() else null,
)
