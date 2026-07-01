package com.gamingfynn.qrbarcodescanner.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import dagger.hilt.android.qualifiers.ApplicationContext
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
    data object DownloadFailed : UpdateInstallResult()
    data object NoApkBody : UpdateInstallResult()
    data class Failed(val message: String?) : UpdateInstallResult()
}

@Singleton
class UpdateManager @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    private val client = OkHttpClient()
    private val GITHUB_OWNER = "FynnJS"
    private val GITHUB_REPO = "QR-Barcode-Scanner"

    suspend fun checkForUpdates(currentVersionName: String): UpdateInfo? {
        return withContext(Dispatchers.IO) {
            try {
                val url = "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"
                val request = Request.Builder().url(url).build()
                val response = client.newCall(request).execute()
                if (!response.isSuccessful) return@withContext null

                val responseBody = response.body?.string() ?: return@withContext null
                val json = JSONObject(responseBody)
                
                val latestTag = json.getString("tag_name").trim()
                val latestVersion = latestTag.removePrefix("v").trim()
                val currentVersion = currentVersionName.trim()
                
                if (!isNewerVersion(currentVersion, latestVersion)) return@withContext null

                val assets = json.getJSONArray("assets")
                var downloadUrl: String? = null
                for (i in 0 until assets.length()) {
                    val asset = assets.getJSONObject(i)
                    if (asset.getString("name").endsWith(".apk")) {
                        downloadUrl = asset.getString("browser_download_url")
                        break
                    }
                }
                
                if (downloadUrl != null) {
                    val releaseNotes = json.optString("body", "")
                    val localizedNotes = parseLocalizedReleaseNotes(releaseNotes)
                    UpdateInfo(
                        versionName = latestVersion,
                        downloadUrl = downloadUrl,
                        releaseNotes = releaseNotes,
                        releaseNotesDe = localizedNotes["de"],
                        releaseNotesEn = localizedNotes["en"]
                    )
                } else null
            } catch (e: Exception) {
                e.printStackTrace()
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
                    openInstallPermissionSettings()
                    return@withContext UpdateInstallResult.InstallPermissionRequired
                }

                val request = Request.Builder().url(url).build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@withContext UpdateInstallResult.DownloadFailed

                    val body = response.body ?: return@withContext UpdateInstallResult.NoApkBody
                    
                    val file = File(context.cacheDir, "update.apk")
                    file.outputStream().use { output ->
                        body.byteStream().use { input ->
                            input.copyTo(output)
                        }
                    }
                    
                    installApk(file)
                    UpdateInstallResult.InstallerStarted
                }
            } catch (e: Exception) {
                e.printStackTrace()
                UpdateInstallResult.Failed(e.message)
            }
        }
    }

    private fun installApk(file: File) {
        try {
            // Use the correct authority as defined in AndroidManifest.xml
            val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun openInstallPermissionSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    private fun isNewerVersion(current: String, latest: String): Boolean {
        val currentParts = current.split(".").mapNotNull { it.toIntOrNull() }
        val latestParts = latest.split(".").mapNotNull { it.toIntOrNull() }
        
        val maxLength = maxOf(currentParts.size, latestParts.size)
        for (i in 0 until maxLength) {
            val curr = currentParts.getOrNull(i) ?: 0
            val late = latestParts.getOrNull(i) ?: 0
            if (late > curr) return true
            if (late < curr) return false
        }
        return false
    }

    private fun parseLocalizedReleaseNotes(body: String): Map<String, String> {
        if (body.isBlank()) return emptyMap()

        val lines = body.lines()
        val sections = linkedMapOf<String, MutableList<String>>()
        var currentLanguage: String? = null

        for (line in lines) {
            val normalized = line
                .trim()
                .trimStart('#')
                .trim()
                .lowercase()

            val detectedLanguage = when {
                normalized in setOf("de", "deutsch", "german", "changelog de", "anderungen", "aenderungen") -> "de"
                normalized in setOf("en", "english", "englisch", "changelog en", "changes") -> "en"
                normalized.startsWith("[de]") || normalized.startsWith("de:") -> "de"
                normalized.startsWith("[en]") || normalized.startsWith("en:") -> "en"
                else -> null
            }

            if (detectedLanguage != null) {
                currentLanguage = detectedLanguage
                sections.getOrPut(detectedLanguage) { mutableListOf() }
            } else if (currentLanguage != null) {
                sections.getOrPut(currentLanguage) { mutableListOf() }.add(line)
            }
        }

        return sections
            .mapValues { (_, value) -> value.joinToString("\n").trim() }
            .filterValues { it.isNotBlank() }
    }
}
