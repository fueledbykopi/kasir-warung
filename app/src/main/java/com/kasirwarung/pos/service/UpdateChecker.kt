package com.kasirwarung.pos.service

import com.kasirwarung.pos.AppConfig
import com.kasirwarung.pos.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

data class AppUpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val changelog: String
)

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val info: AppUpdateInfo) : UpdateCheckResult
    data object UpToDate : UpdateCheckResult
    data object NotConfigured : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

/**
 * Pemeriksa pembaruan mandiri (self-hosted) opsional berbasis file JSON sederhana.
 * Tidak memblokir UI dan tidak pernah mengganggu mode 100% offline.
 */
object UpdateChecker {

    suspend fun checkForUpdate(
        url: String = AppConfig.UPDATE_JSON_URL,
        currentVersionCode: Int = BuildConfig.VERSION_CODE
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        val trimmedUrl = url.trim()
        if (trimmedUrl.isEmpty()) {
            return@withContext UpdateCheckResult.NotConfigured
        }

        var connection: HttpURLConnection? = null
        try {
            val endpoint = URL(trimmedUrl)
            connection = (endpoint.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5000
                readTimeout = 5000
                useCaches = false
                setRequestProperty("Accept", "application/json")
            }

            val code = connection.responseCode
            if (code !in 200..299) {
                return@withContext UpdateCheckResult.Error("Server mengembalikan kode $code")
            }

            val body = BufferedReader(InputStreamReader(connection.inputStream)).use { it.readText() }
            val info = parseUpdateJson(body)
                ?: return@withContext UpdateCheckResult.Error("Format version.json tidak valid")

            if (info.versionCode > currentVersionCode) {
                UpdateCheckResult.UpdateAvailable(info)
            } else {
                UpdateCheckResult.UpToDate
            }
        } catch (e: Exception) {
            UpdateCheckResult.Error("Tidak dapat mengecek update. Periksa koneksi internet Anda.")
        } finally {
            connection?.disconnect()
        }
    }

    /**
     * Mem-parsing format JSON:
     * {"versionCode": 2, "versionName": "1.1.0", "apkUrl": "https://...", "changelog": "..."}
     */
    fun parseUpdateJson(rawJson: String): AppUpdateInfo? {
        return try {
            val obj = JSONObject(rawJson)
            val versionCode = obj.optInt("versionCode", -1)
            val versionName = obj.optString("versionName", "").trim()
            val apkUrl = obj.optString("apkUrl", "").trim()
            val changelog = obj.optString("changelog", "").trim()

            if (versionCode <= 0 || versionName.isEmpty()) return null
            if (!apkUrl.startsWith("https://") && !apkUrl.startsWith("http://")) return null

            AppUpdateInfo(
                versionCode = versionCode,
                versionName = versionName,
                apkUrl = apkUrl,
                changelog = changelog.ifEmpty { "Pembaruan performa dan perbaikan bug." }
            )
        } catch (_: Exception) {
            null
        }
    }
}
