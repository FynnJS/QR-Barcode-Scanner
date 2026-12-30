package com.gamingfynn.qrbarcodescanner.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.gamingfynn.qrbarcodescanner.BuildConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

data class UpdateInfo(
    val versionName: String,
    val downloadUrl: String,
    val releaseNotes: String = "",
    val releaseNotesDe: String? = null,
    val releaseNotesEn: String? = null
) {
    fun localizedReleaseNotes(languageCode: String): String {
        val localized = if (languageCode.equals("de", ignoreCase = true)) {
            releaseNotesDe
        } else {
            releaseNotesEn
        }
        return localized?.takeIf { it.isNotBlank() } ?: releaseNotes
    }
}

sealed class UpdateInstallResult {
    data object InstallerStarted : UpdateInstallResult()
    data object InstallPermissionRequired : UpdateInstallResult()
    data object InstallPermissionSettingsFailed : UpdateInstallResult()
    data object DownloadFailed : UpdateInstallResult()
    data object NoApkBody : UpdateInstallResult()
    data object InstallFailed : UpdateInstallResult()
}

@Singleton
class UpdateManager @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    private val client = OkHttpClient()

    suspend fun checkForUpdates(currentVersionName: String): UpdateInfo? {
        return withContext(Dispatchers.IO) {
            try {
                val url = "https://api.github.com/repos/${BuildConfig.UPDATE_REPO_OWNER}/${BuildConfig.UPDATE_REPO_NAME}/releases/latest"
                val request = Request.Builder()
                    .url(url)
                    .header("Accept", "application/vnd.github+json")
                    .build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@withContext null
                    val responseBody = response.body?.string() ?: return@withContext null
                    parseUpdateResponse(responseBody, currentVersionName)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
        }
    }

    suspend fun downloadAndInstallApk(url: String): UpdateInstallResult {
        return withContext(Dispatchers.IO) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                    !context.packageManager.canRequestPackageInstalls()
                ) {
                    return@withContext if (openInstallPermissionSettings()) {
                        UpdateInstallResult.InstallPermissionRequired
                    } else {
                        UpdateInstallResult.InstallPermissionSettingsFailed
                    }
                }

                val request = Request.Builder().url(url).build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@withContext UpdateInstallResult.DownloadFailed

                    val body = response.body ?: return@withContext UpdateInstallResult.NoApkBody

                    val file = File(context.cacheDir, UPDATE_APK_FILE_NAME)
                    file.outputStream().use { output ->
                        body.byteStream().use { input ->
                            input.copyTo(output)
                        }
                    }

                    installApk(file)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                UpdateInstallResult.DownloadFailed
            }
        }
    }

    private fun parseUpdateResponse(responseBody: String, currentVersionName: String): UpdateInfo? {
        val json = JSONObject(responseBody)
        val latestVersion = normalizeVersionTag(json.getString("tag_name"))
        if (!isNewerVersion(currentVersionName, latestVersion)) return null
        val assets = json.optJSONArray("assets") ?: return null
        val downloadUrl = (0 until assets.length())
            .asSequence()
            .map { assets.getJSONObject(it) }
            .firstOrNull { it.optString("name").endsWith(".apk", ignoreCase = true) }
            ?.optString("browser_download_url")
            ?.takeIf { it.isNotBlank() }
            ?: return null
        val releaseNotes = json.optString("body", "")
        val localizedNotes = parseLocalizedReleaseNotes(releaseNotes)
        return UpdateInfo(latestVersion, downloadUrl, releaseNotes, localizedNotes["de"], localizedNotes["en"])
    }

    private fun installApk(file: File): UpdateInstallResult {
        return try {
            val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            context.startActivity(intent)
            UpdateInstallResult.InstallerStarted
        } catch (e: Exception) {
            UpdateInstallResult.InstallFailed
        }
    }

    private fun openInstallPermissionSettings(): Boolean {
        return try {
            val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            false
        }
    }

    private companion object {
        const val UPDATE_APK_FILE_NAME = "update.apk"
    }
}
