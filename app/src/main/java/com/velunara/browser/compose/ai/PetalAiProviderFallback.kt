package com.velunara.browser.compose.ai

import android.content.Context
import androidx.preference.PreferenceManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow

/**
 * Manages automatic failover across configured AI providers.
 * If the primary provider encounters a network error, 429 rate limit, or 5xx server error,
 * it retries once with exponential backoff and then falls back to the next eligible provider,
 * notifying the caller which provider successfully fulfilled the request.
 */
object VelunaraAiProviderFallback {

    const val KEY_FALLBACK_ENABLED = "sp_ai_provider_fallback_enabled"

    fun isFallbackEnabled(context: Context): Boolean {
        val sp = PreferenceManager.getDefaultSharedPreferences(context)
        return sp.getBoolean(KEY_FALLBACK_ENABLED, true)
    }

    fun setFallbackEnabled(context: Context, enabled: Boolean) {
        val sp = PreferenceManager.getDefaultSharedPreferences(context)
        sp.edit().putBoolean(KEY_FALLBACK_ENABLED, enabled).apply()
    }

    /**
     * Returns an ordered list of candidate providers starting with [primary].
     * Enforces API key configuration, cloud consent for non-local providers, and optional vision support.
     */
    fun getCandidateProviders(
        context: Context,
        primary: AiProvider,
        requireVision: Boolean = false,
        thinkHarder: Boolean = false
    ): List<AiProvider> {
        val all = listOf(AiProvider.GEMINI, AiProvider.GROQ, AiProvider.CUSTOM, AiProvider.LOCAL_ON_DEVICE)
        val ordered = listOf(primary) + (all - primary)

        return ordered.filter { provider ->
            val configuredAndConsented = when (provider) {
                AiProvider.LOCAL_ON_DEVICE ->
                    com.velunara.browser.compose.ai.ondevice.VelunaraOnDeviceConfig.isSupported() &&
                        // Only offer on-device inference when a model file is actually installed,
                        // otherwise the request would fail with a "no model file" error.
                        com.velunara.browser.compose.ai.ondevice.VelunaraOnDeviceModelManager
                            .getModelFile(context) != null
                AiProvider.CUSTOM -> {
                    val isLocal = VelunaraAiResearchEngine.isCustomEndpointLocal(context)
                    val hasAuth = isLocal || VelunaraAiResearchEngine.getApiKey(context, provider).isNotBlank()
                    val hasConsent = isLocal || VelunaraAiResearchEngine.isCloudConsentAccepted(context)
                    hasAuth && hasConsent
                }
                AiProvider.GEMINI, AiProvider.GROQ ->
                    VelunaraAiResearchEngine.getApiKey(context, provider).isNotBlank() &&
                        VelunaraAiResearchEngine.isCloudConsentAccepted(context)
            }
            if (!configuredAndConsented) return@filter false
            if (!requireVision) return@filter true
            VelunaraAiResearchEngine.resolveModelForRequest(
                context = context,
                provider = provider,
                thinkHarder = thinkHarder,
                requireVision = true
            ) != null
        }
    }

    /**
     * True when at least one provider can actually run: an API key for a cloud provider,
     * a custom endpoint, or an on-device model file. Cloud consent is checked separately by
     * the consent prompt, so a configured but not-yet-consented provider still counts here.
     */
    fun hasAnyConfiguredProvider(context: Context): Boolean {
        if (com.velunara.browser.compose.ai.ondevice.VelunaraOnDeviceConfig.isSupported() &&
            com.velunara.browser.compose.ai.ondevice.VelunaraOnDeviceModelManager.getModelFile(context) != null
        ) return true
        if (VelunaraAiResearchEngine.isCustomEndpointLocal(context)) return true
        return AiProvider.entries.any { provider ->
            provider != AiProvider.LOCAL_ON_DEVICE &&
                VelunaraAiResearchEngine.getApiKey(context, provider).isNotBlank()
        }
    }

    data class StreamResult(
        val provider: AiProvider,
        val flow: Flow<String>,
        val wasFallback: Boolean = false,
        val failedProvider: AiProvider? = null
    )

    // Executes streaming chat with automatic one-retry backoff and multi-provider fallback.
    fun streamWithFallback(
        context: Context,
        messages: List<AiChatMessage>,
        initialProvider: AiProvider,
        initialModel: String,
        thinkHarder: Boolean = false
    ): Flow<Pair<String, AiProvider>> = flow {
        val hasImage = messages.any { msg -> msg.parts.any { it is AiMessagePart.Image } }

        if (!isFallbackEnabled(context)) {
            val model = VelunaraAiResearchEngine.resolveModelForRequest(
                context = context,
                provider = initialProvider,
                thinkHarder = thinkHarder,
                requireVision = hasImage,
                preferredModel = initialModel
            ) ?: throw AiBackendException.VisionUnsupportedException()
            val backend = AiBackendFactory.getBackend(context, initialProvider)
            backend.stream(messages, model).collect { chunk ->
                emit(Pair(chunk, initialProvider))
            }
            return@flow
        }

        val candidates = getCandidateProviders(
            context = context,
            primary = initialProvider,
            requireVision = hasImage,
            thinkHarder = thinkHarder
        )
        if (candidates.isEmpty()) {
            if (hasImage) {
                throw AiBackendException.VisionUnsupportedException()
            }
            throw AiBackendException.EmptyReplyException(
                context.getString(com.velunara.browser.R.string.ui_velunara_ai_no_provider_configured)
            )
        }

        var lastException: Throwable? = null

        for (provider in candidates) {
            val model = VelunaraAiResearchEngine.resolveModelForRequest(
                context = context,
                provider = provider,
                thinkHarder = thinkHarder,
                requireVision = hasImage,
                preferredModel = if (provider == initialProvider) initialModel else null
            ) ?: continue
            val backend = AiBackendFactory.getBackend(context, provider)

            var succeeded = false
            var attempt = 0
            val maxAttempts = 2

            while (attempt < maxAttempts && !succeeded) {
                attempt++
                try {
                    var receivedAnyChunk = false
                    backend.stream(messages, model).collect { chunk ->
                        receivedAnyChunk = true
                        emit(Pair(chunk, provider))
                    }
                    succeeded = true
                } catch (e: Exception) {
                    lastException = e
                    if (isRetryable(e) && attempt < maxAttempts) {
                        delay(600L) // Exponential backoff retry
                    } else {
                        break // Fall to next provider
                    }
                }
            }

            if (succeeded) {
                return@flow
            }
        }

        if (lastException != null) {
            throw lastException
        } else {
            throw AiBackendException.EmptyReplyException("No response received from any provider")
        }
    }

    private fun isRetryable(t: Throwable): Boolean {
        return t is AiBackendException.RateLimitException ||
                t is AiBackendException.ServerException ||
                t is AiBackendException.NetworkException
    }
}
