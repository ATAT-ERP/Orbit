package com.example.orbit.data.repository

import com.example.orbit.data.model.CloudFileDto
import com.example.orbit.data.model.DownloadUrlDto
import com.example.orbit.data.network.CloudService
import com.example.orbit.data.network.NetworkResult
import com.example.orbit.data.network.safeApiCall
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody

class CloudRepository(private val cloudService: CloudService) {

    suspend fun getFiles(companyId: String, query: String? = null): NetworkResult<List<CloudFileDto>> {
        return safeApiCall { cloudService.getFiles(companyId, query) }
    }

    suspend fun getDownloadUrl(fileId: String): NetworkResult<DownloadUrlDto> {
        return safeApiCall { cloudService.getDownloadUrl(fileId) }
    }

    suspend fun uploadFile(
        companyId: String,
        fileName: String,
        mimeType: String,
        content: ByteArray,
        name: String?
    ): NetworkResult<CloudFileDto> {
        val textType = "text/plain".toMediaType()
        val filePart = MultipartBody.Part.createFormData(
            "file",
            fileName,
            content.toRequestBody(mimeType.toMediaType())
        )
        return safeApiCall {
            cloudService.uploadFile(
                companyId = companyId.toRequestBody(textType),
                file = filePart,
                name = name?.toRequestBody(textType)
            )
        }
    }
}