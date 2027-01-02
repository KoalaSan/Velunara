package com.velunara.browser.download

import mozilla.components.concept.fetch.Client
import mozilla.components.concept.fetch.MutableHeaders
import mozilla.components.concept.fetch.Request
import mozilla.components.concept.fetch.Response
import okhttp3.OkHttpClient
import okhttp3.RequestBody
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okio.BufferedSink
import java.io.IOException

/**
 * Last-resort OkHttp transport for Android Components downloads, used only if
 * GeckoViewFetchClient cannot be created. It does NOT see Gecko's cookie jar, so it is
 * not suitable for authenticated downloads.
 *
 * This is deliberately synchronous: AbstractFetchDownloadService invokes
 * concept-fetch clients from its IO dispatcher and owns cancellation/state
 * transitions around the request.
 */
class VelunaraOkHttpFetchClient(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, java.util.concurrent.TimeUnit.SECONDS)
        .readTimeout(0, java.util.concurrent.TimeUnit.MILLISECONDS)
        .writeTimeout(0, java.util.concurrent.TimeUnit.MILLISECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .retryOnConnectionFailure(true)
        .build()
) : Client() {

    @Throws(IOException::class)
    override fun fetch(request: Request): Response {
        if (request.private) {
            throw IOException("VelunaraOkHttpFetchClient cannot be used for private requests")
        }
        val builder = okhttp3.Request.Builder().url(request.url)
        request.headers?.forEach { header -> builder.addHeader(header.name, header.value) }
        request.referrerUrl?.let { builder.header("Referer", it) }

        val method = request.method.name
        val body = request.body?.let { conceptBody ->
            object : RequestBody() {
                override fun contentType() = request.headers?.get("Content-Type")?.toMediaTypeOrNull()
                override fun writeTo(sink: BufferedSink) {
                    conceptBody.useStream { it.copyTo(sink.outputStream()) }
                }
            }
        }
        builder.method(method, body)

        val call = client.newCall(builder.build())
        val response = call.execute()
        val headers = MutableHeaders().also { mutable ->
            response.headers.forEach { (name, value) -> mutable.append(name, value) }
        }
        val responseBody = response.body
            ?: return Response(response.request.url.toString(), response.code, headers, Response.Body.empty())

        return Response(
            url = response.request.url.toString(),
            status = response.code,
            headers = headers,
            body = Response.Body(responseBody.byteStream(), response.header("Content-Type"))
        )
    }
}


/**
 * Per-URL extra request headers (Referer, Cookie, signed-URL headers, User-Agent) for downloads
 * started outside a Gecko page context, e.g. the media sniffer. DownloadState cannot carry
 * arbitrary headers, so [VelunaraMozillaFetchClient] injects them when the request is sent.
 */
/**
 * Wraps the real transport (Gecko's network stack, as in Firefox/Fenix) and applies headers
 * registered in [VelunaraDownloadHeaderRegistry]. All other behaviour (cookies, private mode,
 * redirects, proxy, tracking protection) is left to the wrapped client.
 */
class VelunaraMozillaFetchClient(private val delegate: Client, private val context: android.content.Context) : Client() {
    // The self-updater has no browser cookies or auth. Keep the same Mozilla download service,
    // progress and persistence, but follow redirects explicitly without Gecko/OkHttp auto-redirects.
    private val updateTransport = VelunaraOkHttpFetchClient(
        OkHttpClient.Builder().connectTimeout(20, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
            .followRedirects(false).followSslRedirects(false).retryOnConnectionFailure(false).build()
    )
    private fun fetchOfficialUpdate(request: Request, staging: Boolean): Response {
        val repo = com.velunara.browser.util.VelunaraOfficialLinks.REPOSITORY_SLUG
        val original = request.url
        val policy = com.velunara.browser.unit.VelunaraReleasePolicy
        if (request.private || request.method.name !in setOf("GET", "HEAD")) throw IOException("Invalid updater request")
        val headers = MutableHeaders()
        request.headers?.forEach { h ->
            if (h.name.lowercase(java.util.Locale.ROOT) in setOf("range", "if-range", "if-match")) headers.append(h.name, h.value)
        }
        headers.append("Accept-Encoding", "identity")
        headers.append("User-Agent", "Velunara-Updater")
        var url = original
        repeat(6) {
            if (!policy.trustedTransferUrl(url, original, repo)) throw IOException("Untrusted update redirect")
            val response = updateTransport.fetch(Request(url = url, method = request.method, headers = headers))
            if (!policy.trustedTransferUrl(response.url, original, repo)) {
                response.body.close()
                throw IOException("Untrusted update response")
            }
            if (response.status !in setOf(301, 302, 303, 307, 308)) {
                if (!staging) return response
                // The shared writer/notification must not advertise unverified bytes as an APK,
                // even if GitHub's Content-Disposition specifies an .apk filename.
                val safe = MutableHeaders()
                response.headers.forEach { h ->
                    if (!h.name.equals("Content-Type", true) && !h.name.equals("Content-Disposition", true))
                        safe.append(h.name, h.value)
                }
                safe.append("Content-Type", "application/octet-stream")
                safe.append("Content-Disposition", "attachment; filename=Velunara_v_pending.update")
                return Response(url = original, status = response.status, headers = safe, body = response.body)
            }
            val location = response.headers.get("Location")
            response.body.close()
            url = java.net.URI(url).resolve(location ?: throw IOException("Missing update redirect")).toString()
        }
        throw IOException("Too many update redirects")
    }

    @Throws(IOException::class)
    override fun fetch(request: Request): Response {
        val manager = com.velunara.browser.unit.VelunaraUpdateManager
        val official = com.velunara.browser.unit.VelunaraReleasePolicy.isOfficialApkUrl(
            request.url, com.velunara.browser.util.VelunaraOfficialLinks.REPOSITORY_SLUG
        )
        if (manager.isActiveUpdateUrl(context, request.url)) {
            if (!manager.allowsUpdateTransfer(context, request.url)) throw IOException("Update lacks verified release metadata")
            return try {
                fetchOfficialUpdate(request, staging = true).also { response ->
                    if (response.status !in 200..299) {
                        VelunaraDownloadFailureLog.record(request.url, context.getString(com.velunara.browser.R.string.updater_network_failed))
                    }
                }
            } catch (e: IOException) {
                VelunaraDownloadFailureLog.record(request.url, context.getString(com.velunara.browser.R.string.updater_network_failed))
                throw e
            }
        }
        if (official && !request.private) return fetchOfficialUpdate(request, staging = false)
        val extra = VelunaraDownloadHeaderRegistry.headersFor(request.url, isPrivate = request.private)
        val response = if (extra.isEmpty()) {
            delegate.fetch(request)
        } else {
            val merged = MutableHeaders()
            request.headers?.forEach { header ->
                if (extra.keys.none { it.equals(header.name, ignoreCase = true) }) {
                    merged.append(header.name, header.value)
                }
            }
            extra.forEach { (name, value) -> merged.append(name, value) }
            delegate.fetch(request.copy(headers = merged))
        }
        recordExpectedChecksum(request, response)
        return response
    }

    // Remembers a server-provided hash so the finished file can be verified (in memory only).
    private fun recordExpectedChecksum(request: Request, response: Response) {
        try {
            if (response.status != 200 && response.status != 206) return
            val digest = response.headers.get("Digest")
            // Content-MD5 describes the message body, which is only the whole file for a 200.
            val md5 = if (response.status == 200) response.headers.get("Content-MD5") else null
            VelunaraChecksum.fromHeaders(digest, md5)?.let { VelunaraChecksumStore.recordExpected(request.url, it) }
        } catch (_: Throwable) {
        }
    }
}
