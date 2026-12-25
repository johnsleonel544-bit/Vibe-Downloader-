package com.example.data.engine

import com.example.core.EngineMode
import com.example.core.EngineType
import com.example.core.InputClassification
import com.example.core.VybeError
import com.example.data.backend.BackendClient

sealed interface RoutingDecision {
    data class Selected(
        val engine: EngineType,
        val explanation: String,
    ) : RoutingDecision

    data class Blocked(
        val error: VybeError,
    ) : RoutingDecision
}

class EngineRouter(
    private val localEngine: LocalMediaEngine,
    private val backendClient: BackendClient,
) {
    fun routeInspection(
        classification: InputClassification.ValidUrl,
        mode: EngineMode,
    ): RoutingDecision {
        val cloudReady = backendClient.isConfiguredAndValid() && backendClient.isOnline()

        if (classification.isDirectMedia) {
            return when (mode) {
                EngineMode.PREFER_CLOUD -> if (cloudReady) {
                    RoutingDecision.Selected(
                        EngineType.CLOUD_YTDLP,
                        "Cloud mode selected — inspecting via FastAPI backend.",
                    )
                } else {
                    RoutingDecision.Selected(
                        EngineType.LOCAL_DIRECT,
                        "Cloud backend offline — fell back to Local HTTP engine for direct media link.",
                    )
                }
                EngineMode.AUTOMATIC, EngineMode.PREFER_LOCAL -> RoutingDecision.Selected(
                    EngineType.LOCAL_DIRECT,
                    "Direct media link detected — using Local HTTP engine directly on device.",
                )
            }
        }

        // Platform / yt-dlp extraction requires the Cloud Engine (desktop yt-dlp is not bundled on Android)
        return when {
            cloudReady -> RoutingDecision.Selected(
                EngineType.CLOUD_YTDLP,
                "Routing ${classification.platform.displayName} link to Cloud yt-dlp engine.",
            )
            mode == EngineMode.PREFER_LOCAL -> RoutingDecision.Blocked(
                VybeError.BackendOffline(
                    "${classification.platform.displayName} extraction requires the Cloud yt-dlp engine (desktop yt-dlp is not embedded locally).",
                ),
            )
            !backendClient.isConfiguredAndValid() -> RoutingDecision.Blocked(
                VybeError.BackendOffline(
                    "Connect a VYBE Cloud FastAPI server to inspect ${classification.platform.displayName} URLs and playlists.",
                ),
            )
            else -> RoutingDecision.Blocked(
                VybeError.BackendOffline(
                    "Your configured backend (${backendClient.diagnostics.value.baseUrl}) is currently unreachable.",
                ),
            )
        }
    }

    fun routeConversion(
        targetFormat: String,
        mode: EngineMode,
    ): RoutingDecision {
        val localSupports = localEngine.supportsLocalConversion(targetFormat)
        val cloudReady = backendClient.isConfiguredAndValid() && backendClient.isOnline()

        return when (mode) {
            EngineMode.PREFER_LOCAL -> if (localSupports) {
                RoutingDecision.Selected(
                    EngineType.LOCAL_MEDIA_CODEC,
                    "Processing locally via Android MediaCodec / MediaMuxer.",
                )
            } else {
                RoutingDecision.Blocked(VybeError.MissingCodec(targetFormat.uppercase()))
            }

            EngineMode.PREFER_CLOUD -> if (cloudReady) {
                RoutingDecision.Selected(
                    EngineType.CLOUD_FFMPEG,
                    "Cloud mode selected — routing to FastAPI FFmpeg worker.",
                )
            } else if (localSupports) {
                RoutingDecision.Selected(
                    EngineType.LOCAL_MEDIA_CODEC,
                    "Cloud offline — falling back to on-device MediaCodec.",
                )
            } else {
                RoutingDecision.Blocked(VybeError.MissingCodec(targetFormat.uppercase()))
            }

            EngineMode.AUTOMATIC -> if (localSupports) {
                RoutingDecision.Selected(
                    EngineType.LOCAL_MEDIA_CODEC,
                    "Native codec available — converting locally on device for privacy and speed.",
                )
            } else if (cloudReady) {
                RoutingDecision.Selected(
                    EngineType.CLOUD_FFMPEG,
                    "${targetFormat.uppercase()} requires FFmpeg — routing to Cloud FFmpeg engine.",
                )
            } else {
                RoutingDecision.Blocked(VybeError.MissingCodec(targetFormat.uppercase()))
            }
        }
    }
}
