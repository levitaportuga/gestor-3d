package com.alex.gestor3d.data.remote

import com.alex.gestor3d.domain.model.BackupPayload
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URLEncoder

@Serializable
data class DriveFileMeta(
    val id: String,
    val name: String,
    val modifiedTime: String = ""
)

@Serializable
private data class DriveFileListResponse(
    val files: List<DriveFileMeta> = emptyList()
)

class DriveBackupService {
    private val client = OkHttpClient()
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    companion object {
        private const val PRIMARY_SYNC_FILE = "gestor3d_backup.json"
        private const val FILES_ENDPOINT = "https://www.googleapis.com/drive/v3/files"
        private const val UPLOAD_ENDPOINT = "https://www.googleapis.com/upload/drive/v3/files"
    }

    suspend fun listAppDataFiles(accessToken: String): Result<List<DriveFileMeta>> =
        withContext(Dispatchers.IO) {
            try {
                val query = URLEncoder.encode("trashed = false", "UTF-8")
                val url = "$FILES_ENDPOINT?spaces=appDataFolder&fields=files(id,name,modifiedTime)&orderBy=modifiedTime desc&q=$query"
                val request = Request.Builder()
                    .url(url)
                    .addHeader("Authorization", "Bearer $accessToken")
                    .get()
                    .build()

                client.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(IllegalStateException("HTTP ${response.code}: $body"))
                    }
                    val parsed = json.decodeFromString<DriveFileListResponse>(body)
                    Result.success(parsed.files)
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun downloadBackup(accessToken: String, fileId: String): Result<BackupPayload> =
        withContext(Dispatchers.IO) {
            try {
                val url = "$FILES_ENDPOINT/$fileId?alt=media"
                val request = Request.Builder()
                    .url(url)
                    .addHeader("Authorization", "Bearer $accessToken")
                    .get()
                    .build()

                client.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(IllegalStateException("HTTP ${response.code}: $body"))
                    }
                    val payload = json.decodeFromString<BackupPayload>(body)
                    Result.success(payload)
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun downloadPrimarySync(accessToken: String): Result<BackupPayload?> {
        val filesResult = listAppDataFiles(accessToken)
        if (filesResult.isFailure) return Result.failure(filesResult.exceptionOrNull()!!)
        val syncFile = filesResult.getOrNull()?.firstOrNull { it.name == PRIMARY_SYNC_FILE }
            ?: return Result.success(null)
        return downloadBackup(accessToken, syncFile.id)
    }

    suspend fun uploadPrimarySync(accessToken: String, payload: BackupPayload): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val filesResult = listAppDataFiles(accessToken)
                if (filesResult.isFailure) {
                    return@withContext Result.failure(filesResult.exceptionOrNull()!!)
                }
                val existingId = filesResult.getOrNull()?.firstOrNull { it.name == PRIMARY_SYNC_FILE }?.id
                val jsonBody = json.encodeToString(payload)

                if (existingId != null) {
                    val url = "$UPLOAD_ENDPOINT/$existingId?uploadType=media"
                    val request = Request.Builder()
                        .url(url)
                        .addHeader("Authorization", "Bearer $accessToken")
                        .patch(jsonBody.toRequestBody("application/json; charset=utf-8".toMediaType()))
                        .build()

                    client.newCall(request).execute().use { response ->
                        if (!response.isSuccessful) {
                            val err = response.body?.string().orEmpty()
                            return@withContext Result.failure(IllegalStateException("HTTP ${response.code}: $err"))
                        }
                    }
                    Result.success(Unit)
                } else {
                    uploadNewFile(accessToken, PRIMARY_SYNC_FILE, jsonBody)
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun createSnapshotBackup(accessToken: String, payload: BackupPayload, fileName: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val jsonBody = json.encodeToString(payload)
                uploadNewFile(accessToken, fileName, jsonBody)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private fun uploadNewFile(accessToken: String, fileName: String, contentJson: String): Result<Unit> {
        val metadataJson = """{"name":"$fileName","parents":["appDataFolder"]}"""
        val multipartBody = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addPart(
                metadataJson.toRequestBody("application/json; charset=utf-8".toMediaType())
            )
            .addPart(
                contentJson.toRequestBody("application/json; charset=utf-8".toMediaType())
            )
            .build()

        val request = Request.Builder()
            .url("$UPLOAD_ENDPOINT?uploadType=multipart")
            .addHeader("Authorization", "Bearer $accessToken")
            .post(multipartBody)
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                val err = response.body?.string().orEmpty()
                return Result.failure(IllegalStateException("HTTP ${response.code}: $err"))
            }
        }
        return Result.success(Unit)
    }
}
