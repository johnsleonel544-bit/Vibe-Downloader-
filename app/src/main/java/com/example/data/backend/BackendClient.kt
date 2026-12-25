package com.example.data.backend

import com.example.core.UrlAnalyzer
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.sse.EventSource
import okhttp3.sse.EventSourceListener
import okhttp3.sse.EventSources
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.io.File
import java.util.concurrent.TimeUnit

data class BackendDiagnostics(
    val isConfigured: Boolean = false,
    val isOnline: Boolean = false,
    val baseUrl: String = "",
    val lastCheckedMs: Long = 0L,
    val serverVersion: String? = null,
    val ytdlpVersion: String? = null,
    val ffmpegVersion: String? = null,
    val denoVersion: String? = null,
    val supportedAudioFormats: List<String> = emptyList(),
    val supportedVideoFormats: List<String> = emptyList(),
    val error: String? = null,
)

class BackendClient {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    @Volatile
    private var currentBaseUrl: String = ""

    @Volatile
    private var currentToken: String = ""

    @Volatile
    private var cachedService: VybeApiService? = null

    private val _diagnostics = MutableStateFlow(BackendDiagnostics())
    val diagnostics: StateFlow<BackendDiagnostics> = _diagnostics.asStateFlow()

    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(90, TimeUnit.SECONDS)
        .addInterceptor(Interceptor { chain ->
            val token = currentToken
            val req = if (token.isNotBlank()) {
                chain.request().newBuilder()
                    .header("Authorization", "Bearer $token")
                    .build()
            } else {
                chain.request()
            }
            chain.proceed(req)
        })
        .build()

    fun configure(baseUrl: String, token: String) {
        val normalized = baseUrl.trim().trimEnd('/')
        if (normalized == currentBaseUrl && token == currentToken) return
        currentBaseUrl = normalized
        currentToken = token.trim()
        cachedService = null
        if (normalized.isEmpty()) {
            _diagnostics.value = BackendDiagnostics(isConfigured = false, isOnline = false)
        } else if (!UrlAnalyzer.isValidBackendUrl(normalized)) {
            _diagnostics.value = BackendDiagnostics(
                isConfigured = true,
                isOnline = false,
                baseUrl = normalized,
                error = "Backend URL must use HTTPS (or HTTP only for localhost / 10.0.2.2).",
            )
        } else {
            _diagnostics.value = BackendDiagnostics(
                isConfigured = true,
                isOnline = false,
                baseUrl = normalized,
            )
        }
    }

    fun isConfiguredAndValid(): Boolean = UrlAnalyzer.isValidBackendUrl(currentBaseUrl)

    fun isOnline(): Boolean = _diagnostics.value.isOnline

    fun getService(): VybeApiService? {
        if (!isConfiguredAndValid()) return null
        cachedService?.let { return it }
        return synchronized(this) {
            cachedService ?: runCatching {
                val base = if (currentBaseUrl.endsWith('/')) currentBaseUrl else "$currentBaseUrl/"
                Retrofit.Builder()
                    .baseUrl(base)
                    .client(okHttpClient)
                    .addConverterFactory(MoshiConverterFactory.create(moshi))
                    .build()
                    .create(VybeApiService::class.java)
            }.getOrNull()?.also { cachedService = it }
        }
    }

    fun resolveArtifactUrl(artifactPath: String): String {
        if (artifactPath.startsWith("https://", true) || artifactPath.startsWith("http://", true)) {
            return artifactPath
        }
        val cleanBase = currentBaseUrl.trimEnd('/')
        val cleanPath = if (artifactPath.startsWith('/')) artifactPath else "/$artifactPath"
        return "$cleanBase$cleanPath"
    }

    suspend fun checkHealth(): BackendDiagnostics {
        if (currentBaseUrl.isBlank()) {
            return BackendDiagnostics(isConfigured = false, isOnline = false).also { _diagnostics.value = it }
        }
        if (!isConfiguredAndValid()) {
            return BackendDiagnostics(
                isConfigured = true,
                isOnline = false,
                baseUrl = currentBaseUrl,
                lastCheckedMs = System.currentTimeMillis(),
                error = "Use HTTPS for remote backends (HTTP allowed only for localhost / 10.0.2.2).",
            ).also { _diagnostics.value = it }
        }
        val service = getService()
            ?: return BackendDiagnostics(
                isConfigured = true,
                isOnline = false,
                baseUrl = currentBaseUrl,
                lastCheckedMs = System.currentTimeMillis(),
                error = "Invalid backend URL format.",
            ).also { _diagnostics.value = it }

        return try {
            val health = service.getHealth()
            val engines = runCatching { service.getEngines() }.getOrNull()
            BackendDiagnostics(
                isConfigured = true,
                isOnline = health.status.equals("ok", ignoreCase = true),
                baseUrl = currentBaseUrl,
                lastCheckedMs = System.currentTimeMillis(),
                serverVersion = health.version,
                ytdlpVersion = engines?.ytdlpVersion ?: health.ytdlpVersion,
                ffmpegVersion = engines?.ffmpegVersion ?: health.ffmpegVersion,
                denoVersion = engines?.denoVersion ?: health.denoVersion,
                supportedAudioFormats = engines?.audioFormats.orEmpty(),
                supportedVideoFormats = engines?.videoFormats.orEmpty(),
                error = null,
            )
        } catch (e: Exception) {
            BackendDiagnostics(
                isConfigured = true,
                isOnline = false,
                baseUrl = currentBaseUrl,
                lastCheckedMs = System.currentTimeMillis(),
                error = e.message ?: "Unable to connect to backend.",
            )
        }.also { _diagnostics.value = it }
    }

    suspend fun uploadConversion(
        file: File,
        outputFormat: String,
        audioBitrateKbps: Int,
        sampleRateHz: Int,
        resolution: String?,
    ): ConversionJobDto {
        val service = getService() ?: error("Cloud backend is not configured.")
        val part = MultipartBody.Part.createFormData(
            "file",
            file.name,
            file.asRequestBody("application/octet-stream".toMediaType()),
        )
        val textPlain = "text/plain".toMediaType()
        return service.createConversion(
            file = part,
            outputFormat = outputFormat.toRequestBody(textPlain),
            audioBitrateKbps = audioBitrateKbps.toString().toRequestBody(textPlain),
            sampleRateHz = sampleRateHz.toString().toRequestBody(textPlain),
            resolution = resolution?.toRequestBody(textPlain),
        )
    }

    fun subscribeDownloadEvents(
        remoteJobId: String,
        onEvent: (DownloadJobDto) -> Unit,
        onFailure: (Throwable?) -> Unit,
    ): EventSource? {
        if (!isConfiguredAndValid()) return null
        val url = "$currentBaseUrl/api/v1/downloads/$remoteJobId/events"
        val request = Request.Builder().url(url).build()
        val adapter = moshi.adapter(DownloadJobDto::class.java)
        return EventSources.createFactory(okHttpClient).newEventSource(
            request,
            object : EventSourceListener() {
                override fun onEvent(
                    eventSource: EventSource,
                    id: String?,
                    type: String?,
                    data: String,
                ) {
                    runCatching { adapter.fromJson(data) }.getOrNull()?.let(onEvent)
                }

                override fun onFailure(
                    eventSource: EventSource,
                    t: Throwable?,
                    response: Response?,
                ) {
                    onFailure(t)
                }
            },
        )
    }
}
