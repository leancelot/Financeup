package com.leancelot.financeup.core.drive

import com.squareup.moshi.JsonClass
import okhttp3.MultipartBody
import okhttp3.ResponseBody
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class DriveFileListResponse(
  val files: List<DriveFileItem> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class DriveFileItem(
  val id: String,
  val name: String,
  val modifiedTime: String? = null,
)

interface DriveApiService {
  @GET("drive/v3/files")
  suspend fun findBackupFiles(
    @Header("Authorization") bearerToken: String,
    @Query("q") query: String = "name = 'financeup_backup.json' and trashed = false",
    @Query("spaces") spaces: String = "drive",
    @Query("fields") fields: String = "files(id,name,modifiedTime)",
    @Query("pageSize") pageSize: Int = 5,
  ): DriveFileListResponse

  @Multipart
  @POST("upload/drive/v3/files?uploadType=multipart")
  suspend fun createBackupFile(
    @Header("Authorization") bearerToken: String,
    @Part metadata: MultipartBody.Part,
    @Part media: MultipartBody.Part,
  ): DriveFileItem

  @Multipart
  @PATCH("upload/drive/v3/files/{fileId}?uploadType=multipart")
  suspend fun updateBackupFile(
    @Header("Authorization") bearerToken: String,
    @Path("fileId") fileId: String,
    @Part metadata: MultipartBody.Part,
    @Part media: MultipartBody.Part,
  ): DriveFileItem

  @DELETE("drive/v3/files/{fileId}")
  suspend fun deleteBackupFile(
    @Header("Authorization") bearerToken: String,
    @Path("fileId") fileId: String,
  )

  @GET("drive/v3/files/{fileId}?alt=media")
  suspend fun downloadBackupFile(
    @Header("Authorization") bearerToken: String,
    @Path("fileId") fileId: String,
  ): ResponseBody
}
