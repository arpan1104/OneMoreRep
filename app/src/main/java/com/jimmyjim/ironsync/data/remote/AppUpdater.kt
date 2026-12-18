package com.jimmyjim.ironsync.data.remote

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.jimmyjim.ironsync.BuildConfig
import com.jimmyjim.ironsync.notifications.AppNotifications
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

@Serializable
data class AppReleaseDto(
    val id: Int = 1,
    @SerialName("version_code") val versionCode: Int,
    @SerialName("version_name") val versionName: String,
    @SerialName("apk_url") val apkUrl: String,
    @SerialName("release_notes") val releaseNotes: String = "",
    @SerialName("is_mandatory") val isMandatory: Boolean = false,
    @SerialName("target_email") val targetEmail: String? = null
)

sealed interface AppUpdateState {
    data object Idle : AppUpdateState
    data object Checking : AppUpdateState
    data object UpToDate : AppUpdateState
    data class Available(val release: AppReleaseDto) : AppUpdateState
    data class Downloading(val release: AppReleaseDto, val progress: Float) : AppUpdateState
    data class ReadyToInstall(val release: AppReleaseDto, val apkFile: File) : AppUpdateState
    data class Error(val message: String) : AppUpdateState
}

class AppUpdater(
    private val context: Context,
    private val supabase: SupabaseClient?
) {
    private val mutex = Mutex()
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val _state = MutableStateFlow<AppUpdateState>(AppUpdateState.Idle)
    val state: StateFlow<AppUpdateState> = _state.asStateFlow()

    private var dismissedVersionCode: Int? = null

    fun shouldShowDialog(state: AppUpdateState): Boolean = when (state) {
        is AppUpdateState.Available -> state.release.isMandatory || state.release.versionCode != dismissedVersionCode
        is AppUpdateState.Downloading,
        is AppUpdateState.ReadyToInstall -> true
        else -> false
    }

    fun dismissPrompt() {
        val current = _state.value
        if (current is AppUpdateState.Available && !current.release.isMandatory) {
            dismissedVersionCode = current.release.versionCode
            _state.value = AppUpdateState.Idle
        }
    }

    suspend fun checkAndNotifyBackground() {
        checkForUpdate(manual = false, notifyTray = true)
    }

    suspend fun checkAnnouncementsAndNotify() {
        val client = supabase ?: return
        val currentUserId = runCatching { client.auth.currentUserOrNull()?.id }.getOrNull()
        runCatching {
            client.postgrest["app_notifications"]
                .select {
                    order("created_at", Order.DESCENDING)
                    limit(10)
                }
                .decodeList<AppNotificationDto>()
        }.onSuccess { items ->
            items.asReversed().forEach { item ->
                AppNotifications.notifyAnnouncement(context, item, currentUserId = currentUserId)
            }
        }
    }

    private suspend fun ensureValidSession(client: SupabaseClient) {
        runCatching { client.auth.awaitInitialization() }
        if (client.auth.currentAccessTokenOrNull().isNullOrBlank()) {
            runCatching { client.auth.refreshCurrentSession() }
        }
    }

    suspend fun fetchAdminTargetUsers(): Result<List<AdminTargetUserDto>> {
        val client = supabase ?: return Result.failure(IllegalStateException("Cloud not configured"))
        ensureValidSession(client)
        val first = runCatching {
            client.postgrest.rpc("admin_list_app_users").decodeList<AdminTargetUserDto>()
        }
        if (first.isSuccess) return first
        runCatching { client.auth.refreshCurrentSession() }
        return runCatching {
            client.postgrest.rpc("admin_list_app_users").decodeList<AdminTargetUserDto>()
        }
    }

    suspend fun fetchAdminDatabaseUsage(): Result<DatabaseUsageReportDto> {
        val client = supabase ?: return Result.failure(IllegalStateException("Cloud not configured"))
        ensureValidSession(client)
        val first = runCatching {
            client.postgrest.rpc("admin_database_usage_report").decodeAs<DatabaseUsageReportDto>()
        }
        if (first.isSuccess) return first
        runCatching { client.auth.refreshCurrentSession() }
        return runCatching {
            client.postgrest.rpc("admin_database_usage_report").decodeAs<DatabaseUsageReportDto>()
        }
    }

    suspend fun sendAdminAnnouncement(
        title: String,
        body: String,
        targetUserId: String? = null
    ): Result<Unit> {
        val client = supabase ?: return Result.failure(IllegalStateException("Cloud not configured"))
        val cleanTitle = title.trim()
        val cleanBody = body.trim()
        if (cleanTitle.isBlank() || cleanBody.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter both title and message"))
        }
        ensureValidSession(client)
        val dto = AppNotificationInsertDto(
            title = cleanTitle,
            body = cleanBody,
            targetUserId = targetUserId?.takeIf { it.isNotBlank() }
        )
        val first = runCatching {
            client.postgrest["app_notifications"].insert(dto)
            Unit
        }
        if (first.isSuccess) return first
        runCatching { client.auth.refreshCurrentSession() }
        return runCatching {
            client.postgrest["app_notifications"].insert(dto)
            Unit
        }
    }

    suspend fun deleteUserAccount(targetUserId: String): Result<Unit> {
        val client = supabase ?: return Result.failure(IllegalStateException("Cloud not configured"))
        val cleanTarget = targetUserId.trim()
        if (cleanTarget.isBlank()) {
            return Result.failure(IllegalArgumentException("Invalid target user"))
        }
        val baseUrl = BuildConfig.SUPABASE_URL.trimEnd('/')
        if (!baseUrl.startsWith("https://") || BuildConfig.SUPABASE_ANON_KEY.isBlank()) {
            return Result.failure(IllegalStateException("Cloud not configured"))
        }

        return withContext(Dispatchers.IO) {
            runCatching {
                ensureValidSession(client)
                val token = client.auth.currentAccessTokenOrNull()
                if (token.isNullOrBlank()) {
                    error("Sign in again to delete accounts")
                }

                val endpoint = "$baseUrl/functions/v1/admin-delete-user"
                val jsonPayload = buildJsonObject {
                    put("target_user_id", cleanTarget)
                }.toString()

                var attempt = executeDeleteUserRequest(endpoint, token, jsonPayload)
                if (attempt.first == 401 || attempt.first == 403) {
                    runCatching { client.auth.refreshCurrentSession() }
                    val refreshed = client.auth.currentAccessTokenOrNull()
                    if (!refreshed.isNullOrBlank() && refreshed != token) {
                        attempt = executeDeleteUserRequest(endpoint, refreshed, jsonPayload)
                    }
                }

                val (code, rawBody) = attempt
                if (code !in 200..299) {
                    val parsedMsg = runCatching {
                        val obj = Json.parseToJsonElement(rawBody).jsonObject
                        obj["error"]?.jsonPrimitive?.contentOrNull
                            ?: obj["message"]?.jsonPrimitive?.contentOrNull
                    }.getOrNull()
                    error(parsedMsg?.takeIf { it.isNotBlank() } ?: "Delete failed (HTTP $code)")
                }
            }
        }
    }

    private fun executeDeleteUserRequest(
        endpoint: String,
        accessToken: String,
        jsonPayload: String
    ): Pair<Int, String> {
        val body = jsonPayload.toRequestBody("application/json; charset=utf-8".toMediaType())
        val request = Request.Builder()
            .url(endpoint)
            .post(body)
            .addHeader("Authorization", "Bearer $accessToken")
            .addHeader("apikey", BuildConfig.SUPABASE_ANON_KEY)
            .addHeader("Content-Type", "application/json")
            .build()

        return httpClient.newCall(request).execute().use { response ->
            response.code to response.body.string()
        }
    }

    suspend fun checkForUpdate(manual: Boolean = false, notifyTray: Boolean = false) {
        val client = supabase ?: run {
            if (manual) _state.value = AppUpdateState.Error("Cloud sync is not configured")
            return
        }
        val current = _state.value
        if (current is AppUpdateState.Downloading || current is AppUpdateState.Checking) return

        mutex.withLock {
            if (manual) _state.value = AppUpdateState.Checking
            runCatching {
                client.postgrest["app_releases"]
                    .select {
                        order("version_code", Order.DESCENDING)
                        limit(1)
                    }
                    .decodeSingleOrNull<AppReleaseDto>()
            }.onSuccess { release ->
                if (release != null &&
                    release.versionCode > BuildConfig.VERSION_CODE &&
                    release.apkUrl.startsWith("https://")
                ) {
                    if (notifyTray || !manual) {
                        AppNotifications.notifyUpdateAvailable(context, release)
                    }
                    if (manual) dismissedVersionCode = null
                    val existing = File(File(context.cacheDir, "updates"), "update.apk")
                    if (!manual && dismissedVersionCode == release.versionCode && !release.isMandatory) {
                        _state.value = AppUpdateState.Idle
                    } else if (existing.exists() && existing.length() > 100_000L && _state.value is AppUpdateState.ReadyToInstall) {
                        _state.value = AppUpdateState.ReadyToInstall(release, existing)
                    } else {
                        _state.value = AppUpdateState.Available(release)
                    }
                } else {
                    cleanupCachedApk()
                    _state.value = if (manual) AppUpdateState.UpToDate else AppUpdateState.Idle
                }
            }.onFailure { err ->
                _state.value = if (manual) {
                    AppUpdateState.Error(err.message ?: "Unable to check for updates")
                } else {
                    AppUpdateState.Idle
                }
            }
        }
    }

    suspend fun downloadAndInstall(release: AppReleaseDto): Result<File> = mutex.withLock {
        _state.value = AppUpdateState.Downloading(release, 0f)
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
                val targetFile = File(updatesDir, "update.apk")
                val tempFile = File(updatesDir, "update.apk.part")
                if (tempFile.exists()) tempFile.delete()

                val request = Request.Builder().url(release.apkUrl).build()
                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        error("Download failed (HTTP ${response.code})")
                    }
                    val body = response.body ?: error("Empty update payload")
                    val totalBytes = body.contentLength()
                    body.byteStream().use { input ->
                        FileOutputStream(tempFile).use { output ->
                            val buffer = ByteArray(16 * 1024)
                            var downloaded = 0L
                            var lastEmit = 0L
                            while (true) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                downloaded += read
                                if (totalBytes > 0L) {
                                    val now = System.currentTimeMillis()
                                    if (now - lastEmit >= 80L || downloaded == totalBytes) {
                                        lastEmit = now
                                        val frac = (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                                        _state.value = AppUpdateState.Downloading(release, frac)
                                    }
                                }
                            }
                            output.flush()
                        }
                    }
                }
                if (targetFile.exists()) targetFile.delete()
                if (!tempFile.renameTo(targetFile)) {
                    tempFile.copyTo(targetFile, overwrite = true)
                    tempFile.delete()
                }
                targetFile
            }
        }

        result.onSuccess { apkFile ->
            _state.value = AppUpdateState.ReadyToInstall(release, apkFile)
        }.onFailure { err ->
            _state.value = AppUpdateState.Error(err.message ?: "Update download failed")
        }
        return result
    }

    fun launchInstall(apkFile: File): Boolean {
        if (!apkFile.exists()) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            val permIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(permIntent)
            return false
        }

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(installIntent)
        return true
    }

    private fun cleanupCachedApk() {
        runCatching {
            val updatesDir = File(context.cacheDir, "updates")
            if (updatesDir.exists()) {
                updatesDir.listFiles()?.forEach { it.delete() }
            }
        }
    }
}
