package com.example.data.backend

import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path

interface VybeApiService {
    @GET("api/v1/health")
    suspend fun getHealth(): HealthResponse

    @GET("api/v1/engines")
    suspend fun getEngines(): EnginesResponse

    @POST("api/v1/media/inspect")
    suspend fun inspectMedia(@Body request: InspectRequest): InspectResponse

    @POST("api/v1/media/search")
    suspend fun searchMedia(@Body request: SearchRequest): SearchResponse

    @GET("api/v1/media/{id}/formats")
    suspend fun getFormats(@Path("id") id: String): List<FormatDto>

    @POST("api/v1/downloads")
    suspend fun createDownload(@Body request: CreateDownloadRequest): DownloadJobDto

    @GET("api/v1/downloads")
    suspend fun listDownloads(): List<DownloadJobDto>

    @GET("api/v1/downloads/{id}")
    suspend fun getDownload(@Path("id") id: String): DownloadJobDto

    @POST("api/v1/downloads/{id}/pause")
    suspend fun pauseDownload(@Path("id") id: String): DownloadJobDto

    @POST("api/v1/downloads/{id}/resume")
    suspend fun resumeDownload(@Path("id") id: String): DownloadJobDto

    @POST("api/v1/downloads/{id}/cancel")
    suspend fun cancelDownload(@Path("id") id: String): DownloadJobDto

    @Multipart
    @POST("api/v1/conversions")
    suspend fun createConversion(
        @Part file: MultipartBody.Part,
        @Part("output_format") outputFormat: RequestBody,
        @Part("audio_bitrate_kbps") audioBitrateKbps: RequestBody,
        @Part("sample_rate_hz") sampleRateHz: RequestBody,
        @Part("resolution") resolution: RequestBody?,
    ): ConversionJobDto

    @GET("api/v1/conversions/{id}")
    suspend fun getConversion(@Path("id") id: String): ConversionJobDto

    @POST("api/v1/conversions/{id}/cancel")
    suspend fun cancelConversion(@Path("id") id: String): ConversionJobDto
}
