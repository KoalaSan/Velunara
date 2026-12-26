package com.velunara.browser.engine.velunara.blocking

import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URI

sealed interface VelunaraSubscriptionResult {
    data class Preview(val sourceUrl: String, val preview: VelunaraRulePreview) : VelunaraSubscriptionResult
    data class Error(val reason: String) : VelunaraSubscriptionResult
}

object VelunaraSubscriptionClient {
    fun fetch(sourceUrl: String): VelunaraSubscriptionResult {
        if (!VelunaraRuleValidator.isSafeHttpsUrl(sourceUrl)) {
            return VelunaraSubscriptionResult.Error("https-required")
        }
        val connection = runCatching {
            URI(sourceUrl).toURL().openConnection() as HttpURLConnection
        }.getOrElse { return VelunaraSubscriptionResult.Error("invalid-url") }
        return try {
            connection.instanceFollowRedirects = false
            connection.connectTimeout = VelunaraSubscriptionRules.CONNECT_TIMEOUT_MS
            connection.readTimeout = VelunaraSubscriptionRules.READ_TIMEOUT_MS
            connection.setRequestProperty("Accept", "text/plain")
            connection.setRequestProperty("User-Agent", "VelunaraBrowser-FilterStudio/1")
            val code = connection.responseCode
            if (code !in 200..299) return VelunaraSubscriptionResult.Error("http-$code")
            val contentLength = connection.contentLengthLong
            if (contentLength > VelunaraSubscriptionRules.MAX_BYTES) {
                return VelunaraSubscriptionResult.Error("size-limit")
            }
            val body = connection.inputStream.use { input ->
                val output = ByteArrayOutputStream()
                val buffer = ByteArray(8 * 1_024)
                var total = 0
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    if (total > VelunaraSubscriptionRules.MAX_BYTES) {
                        return VelunaraSubscriptionResult.Error("size-limit")
                    }
                    output.write(buffer, 0, count)
                }
                output.toString(Charsets.UTF_8.name())
            }
            VelunaraSubscriptionResult.Preview(
                sourceUrl,
                VelunaraSubscriptionRules.validatePreview(sourceUrl, body),
            )
        } catch (_: Exception) {
            VelunaraSubscriptionResult.Error("network")
        } finally {
            connection.disconnect()
        }
    }
}
