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
                    RoutingDecision.Selected(EngineType.CLOUD_YTDLP, "")
                } else {
                    RoutingDecision.Selected(EngineType.LOCAL_DIRECT, "")
                }
                EngineMode.AUTOMATIC, EngineMode.PREFER_LOCAL -> RoutingDecision.Selected(
                    EngineType.LOCAL_DIRECT,
                    "",
                )
            }
        }

        return when {
            cloudReady -> RoutingDecision.Selected(EngineType.CLOUD_YTDLP, "")
            !backendClient.isConfiguredAndValid() -> RoutingDecision.Blocked(
                VybeError.BackendOffline("Service is unavailable right now. Please try again later."),
            )
            else -> RoutingDecision.Blocked(
                VybeError.BackendOffline("Service is waking up or unreachable. Please try again in a few seconds."),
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
                RoutingDecision.Selected(EngineType.LOCAL_MEDIA_CODEC, "")
            } else {
                RoutingDecision.Blocked(VybeError.MissingCodec(targetFormat.uppercase()))
            }

            EngineMode.PREFER_CLOUD -> if (cloudReady) {
                RoutingDecision.Selected(EngineType.CLOUD_FFMPEG, "")
            } else if (localSupports) {
                RoutingDecision.Selected(EngineType.LOCAL_MEDIA_CODEC, "")
            } else {
                RoutingDecision.Blocked(VybeError.MissingCodec(targetFormat.uppercase()))
            }

            EngineMode.AUTOMATIC -> if (localSupports) {
                RoutingDecision.Selected(EngineType.LOCAL_MEDIA_CODEC, "")
            } else if (cloudReady) {
                RoutingDecision.Selected(EngineType.CLOUD_FFMPEG, "")
            } else {
                RoutingDecision.Blocked(VybeError.MissingCodec(targetFormat.uppercase()))
            }
        }
    }
}
