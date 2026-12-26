package com.velunara.browser.engine.velunara

import com.velunara.browser.engine.velunara.blocking.VelunaraHostCanonicalizer
import com.velunara.browser.engine.velunara.blocking.PrivacyRequestSanitizer
import mozilla.components.lib.publicsuffixlist.PublicSuffixList
import kotlinx.coroutines.runBlocking

object SiteDomainRules {
    const val MAX_PER_PROFILE = 64

    @Volatile
    private var psl: PublicSuffixList? = null
    private val pslLock = Any()

    private fun getPsl(): PublicSuffixList? {
        psl?.let { return it }
        synchronized(pslLock) {
            psl?.let { return it }
            val ctx = try { com.velunara.browser.VelunaraApplication.instance } catch (_: Throwable) { null }
            if (ctx != null) {
                return PublicSuffixList(ctx).also { psl = it }
            }
        }
        return psl
    }

    fun domainForUrl(url: String?): String? {
        val safeUrl = url ?: return null
        return PrivacyRequestSanitizer.webHost(safeUrl)?.let(::normalizedDomain)
    }

    // Bounded cache: the PSL lookup uses runBlocking, so repeating it for every stored
    // domain on every navigation would stall the calling (often main) thread.
    private val domainCache = java.util.concurrent.ConcurrentHashMap<String, String>()
    private const val DOMAIN_CACHE_MAX = 512

    fun normalizedDomain(host: String?): String? {
        val normalizedHost = VelunaraHostCanonicalizer.canonicalHost(host) ?: return null
        domainCache[normalizedHost]?.let { return it }
        val pslInstance = getPsl() ?: return normalizedHost
        val resolved = try {
            runBlocking { pslInstance.getPublicSuffixPlusOne(normalizedHost).await() } ?: normalizedHost
        } catch (_: Throwable) {
            return normalizedHost
        }
        if (domainCache.size >= DOMAIN_CACHE_MAX) {
            // Evict one entry instead of clearing the whole cache. This keeps domain lookups
            // warm during a burst of navigations and avoids a synchronized cache-miss storm.
            domainCache.keys.firstOrNull()?.let(domainCache::remove)
        }
        domainCache[normalizedHost] = resolved
        return resolved
    }

    fun contains(url: String?, domains: Collection<String>): Boolean {
        val domain = domainForUrl(url) ?: return false
        return domains.any { normalizedDomain(it) == domain }
    }

    fun withState(
        current: Collection<String>,
        domain: String,
        enabled: Boolean,
        limit: Int = MAX_PER_PROFILE,
    ): Set<String> {
        val normalizedDomain = normalizedDomain(domain) ?: return current.toSet()
        val retained = current.asSequence()
            .mapNotNull(::normalizedDomain)
            .filterNot { it == normalizedDomain }
            .distinct()
        if (!enabled) return retained.toCollection(linkedSetOf())
        if (limit <= 0) return emptySet()
        return (retained.take(limit - 1) + sequenceOf(normalizedDomain))
            .toCollection(linkedSetOf())
    }
}
