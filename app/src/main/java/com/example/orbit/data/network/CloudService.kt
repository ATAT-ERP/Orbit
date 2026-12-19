package com.example.orbit.data.network

import com.example.orbit.data.model.CloudFileDto
import com.example.orbit.data.model.DownloadUrlDto
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

interface CloudService {
    // q busca en el nombre y el nombre original; null no se envía
    @GET("cloud/files/")
    suspend fun getFiles(
        @Query("company_id") companyId: String,
        @Query("q") query: String?
    ): Response<List<CloudFileDto>>

    @GET("cloud/files/{id}/download/")
    suspend fun getDownloadUrl(@Path("id") fileId: String): Response<DownloadUrlDto>

    // name nulo no se envía y NexusBack usa el nombre del archivo
    @Multipart
    @POST("cloud/files/")
    suspend fun uploadFile(
        @Part("company_id") companyId: RequestBody,
        @Part file: MultipartBody.Part,
        @Part("name") name: RequestBody?
    ): Response<CloudFileDto>
}