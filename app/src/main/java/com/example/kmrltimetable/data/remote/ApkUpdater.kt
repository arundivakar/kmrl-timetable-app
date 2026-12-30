package com.example.kmrltimetable.data.remote

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.coroutineContext

sealed interface ApkUpdateState {
    data object Idle : ApkUpdateState
    /** [percent] is null while the size is unknown. */
    data class Downloading(val percent: Int?) : ApkUpdateState
    data class Ready(val apk: File) : ApkUpdateState
    data class Failed(val message: String) : ApkUpdateState
}

/**
 * Downloads a release APK inside the app, checks it is a genuine newer build of this app, and hands it to
 * Android's installer. Android still asks the user to confirm, and keeps the app's data when updating.
 */
object ApkUpdater {
    private const val TAG = "ApkUpdater"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null

    private val _state = MutableStateFlow<ApkUpdateState>(ApkUpdateState.Idle)
    val state: StateFlow<ApkUpdateState> = _state

    /** False when a release has no APK attached and only its web page can be opened. */
    fun canDownload(url: String): Boolean = url.startsWith("https://") && url.endsWith(".apk", ignoreCase = true)

    fun start(context: Context, url: String) {
        if (job?.isActive == true) return
        val app = context.applicationContext
        _state.value = ApkUpdateState.Downloading(null)
        job = scope.launch {
            _state.value = try {
                val apk = download(app, url)
                val problem = findProblem(app, apk)
                if (problem == null) ApkUpdateState.Ready(apk) else {
                    apk.delete()
                    ApkUpdateState.Failed(problem)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Update download failed: ${e.message}")
                ApkUpdateState.Failed("Download failed. Check your internet connection and try again.")
            }
        }
    }

    fun cancel() {
        job?.cancel()
        job = null
        _state.value = ApkUpdateState.Idle
    }

    /** Frees the downloaded file once there is nothing left to install. */
    fun clearDownloads(context: Context) {
        if (job?.isActive == true) return
        updateDir(context).deleteRecursively()
        _state.value = ApkUpdateState.Idle
    }

    fun install(context: Context, apk: File) {
        try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", apk)
            context.startActivity(Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        } catch (e: Exception) {
            Log.w(TAG, "Could not open installer: ${e.message}")
            _state.value = ApkUpdateState.Failed("Could not open the installer. Use the browser download instead.")
        }
    }

    private fun updateDir(context: Context) = File(context.cacheDir, "updates")

    private suspend fun download(context: Context, url: String): File {
        val dir = updateDir(context).apply { deleteRecursively(); mkdirs() }
        val part = File(dir, "update.part")
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            setRequestProperty("User-Agent", "KMRL-Timetable-App")
        }
        try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) throw IOException("HTTP ${connection.responseCode}")
            val total = connection.contentLength.toLong()
            var done = 0L
            connection.inputStream.use { input ->
                part.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        coroutineContext.ensureActive()
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        done += read
                        if (total > 0) _state.value = ApkUpdateState.Downloading((done * 100 / total).toInt())
                    }
                }
            }
            if (total > 0 && done != total) throw IOException("Incomplete download: $done of $total bytes")
        } finally {
            connection.disconnect()
        }
        val apk = File(dir, "update.apk")
        if (!part.renameTo(apk)) throw IOException("Could not save the download")
        return apk
    }

    /**
     * A user-facing reason not to install [apk], or null if it is fine. Android enforces the same rules;
     * checking first gives a clear message instead of a bare "App not installed".
     */
    private fun findProblem(context: Context, apk: File): String? {
        val pm = context.packageManager
        val archive = pm.getPackageArchiveInfo(apk.path, signatureFlag)
            ?: return "The downloaded file is damaged. Please try again."
        val installed = pm.getPackageInfo(context.packageName, signatureFlag)
        if (archive.packageName != context.packageName) return "The downloaded file is not the KMRL app."
        if (PackageInfoCompat.getLongVersionCode(archive) <= PackageInfoCompat.getLongVersionCode(installed)) {
            return "This version is already installed."
        }
        // Some Android versions cannot read signatures from a file; the installer then has the final say
        val archiveSigners = signers(archive)
        val trusted = archiveSigners.isEmpty() || signers(installed).any { it in archiveSigners }
        return if (trusted) null else "The downloaded file is not signed by the KMRL app's publisher, so it was not installed."
    }

    @Suppress("DEPRECATION")
    private val signatureFlag: Int
        get() = if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES

    /** Certificates the package is signed with, including earlier ones it was properly rotated from. */
    @Suppress("DEPRECATION")
    private fun signers(info: PackageInfo): Set<String> {
        val signatures = if (Build.VERSION.SDK_INT >= 28) {
            info.signingInfo?.let { if (it.hasMultipleSigners()) it.apkContentsSigners else it.signingCertificateHistory }
        } else info.signatures
        return signatures.orEmpty().filterNotNull().map { it.toCharsString() }.toSet()
    }
}
