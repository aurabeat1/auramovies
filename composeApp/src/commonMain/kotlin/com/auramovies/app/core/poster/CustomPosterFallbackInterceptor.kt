package com.auramovies.app.core.poster

import coil3.intercept.Interceptor
import coil3.request.ImageResult
import coil3.request.ErrorResult

/**
 * Coil interceptor that detects failed custom poster loads and retries with the
 * original poster URL stored in [memoryCacheKeyExtras] under [FALLBACK_URL_KEY].
 */
class CustomPosterFallbackInterceptor : Interceptor {

    companion object {
        const val FALLBACK_URL_KEY = "custom_poster_fallback_url"
        private const val RETRY_STAGE_KEY = "poster_fallback_retry_stage"
    }

    override suspend fun intercept(chain: Interceptor.Chain): ImageResult {
        val request = chain.request
        val extras = request.memoryCacheKeyExtras
        val result = chain.proceed()

        if (result !is ErrorResult) return result

        val currentUrl = request.data as? String ?: return result

        // 1. Custom poster fallback to original addon poster URL
        val explicitFallback = extras[FALLBACK_URL_KEY]?.trim()?.takeIf { it.isNotEmpty() }
        if (explicitFallback != null && explicitFallback != currentUrl) {
            val nextUrl = if (explicitFallback.startsWith("http://", ignoreCase = true)) {
                "https://" + explicitFallback.substring(7)
            } else {
                explicitFallback
            }
            val fallbackRequest = request.newBuilder()
                .data(nextUrl)
                .memoryCacheKeyExtras(extras - FALLBACK_URL_KEY)
                .build()
            return chain.withRequest(fallbackRequest).proceed()
        }

        // 2. Loop-safe automatic fallback chain for broken HTTP / metahub poster URLs
        val tried = extras[RETRY_STAGE_KEY].orEmpty().split(',').filter { it.isNotEmpty() }.toSet()
        val (stage, nextUrl) = when {
            currentUrl.startsWith("http://", ignoreCase = true) && "https" !in tried ->
                "https" to ("https://" + currentUrl.substring(7))
            currentUrl.contains("images.metahub.space/poster/small/", ignoreCase = true) && "medium" !in tried ->
                "medium" to currentUrl.replace("/poster/small/", "/poster/medium/", ignoreCase = true)
            currentUrl.contains("images.metahub.space/poster/medium/", ignoreCase = true) && "live" !in tried ->
                "live" to currentUrl
                    .replace("images.metahub.space/poster/medium/", "live.metahub.space/poster/small/", ignoreCase = true)
            else -> return result
        }

        val nextTried = (tried + stage).joinToString(",")
        val retryRequest = request.newBuilder()
            .data(nextUrl)
            .memoryCacheKeyExtras(extras + (RETRY_STAGE_KEY to nextTried))
            .build()
        return chain.withRequest(retryRequest).proceed()
    }
}
