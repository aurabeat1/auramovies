package com.auramovies.app.features.streams

import com.auramovies.app.core.network.createApiHttpClient
import com.auramovies.app.core.time.EpisodeReleaseDatePlatform
import io.ktor.client.request.get
import io.ktor.client.request.head
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.HttpHeaders
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs
import kotlin.math.roundToInt

data class NetworkSpeedResult(
    val downloadMbps: Double,
    val latencyMs: Long,
    val recommendedQuality: StreamQualityTarget,
    val measuredAtEpochMs: Long,
    val isLatencyOnlyFallback: Boolean = false,
)

data class ServerProbeResult(
    val url: String,
    val reachable: Boolean,
    val statusCode: Int,
    val latencyMs: Long,
)

data class SmartStreamSelectionResult(
    val rankedStreams: List<StreamItem>,
    val diagnosedSpeed: NetworkSpeedResult?,
    val effectiveQuality: StreamQualityTarget,
    val probedServerCount: Int,
)

object SmartStreamSpeedDiagnoser {
    private const val SPEED_TEST_URL = "https://speed.cloudflare.com/__down?bytes=262144"
    private const val LATENCY_FALLBACK_URL = "https://www.gstatic.com/generate_204"
    private const val SPEED_CACHE_TTL_MS = 600_000L
    private const val SPEED_TEST_TIMEOUT_MS = 2_000L
    private const val SERVER_PROBE_TIMEOUT_MS = 1_500L
    private const val MAX_PROBE_CANDIDATES = 5
    private const val MAX_CONCURRENT_PROBES = 5

    private val Regex4K = Regex("""\b(2160p|4k|uhd)\b""", RegexOption.IGNORE_CASE)
    private val Regex1080p = Regex("""\b(1080p|fhd|full[\s._-]?hd)\b""", RegexOption.IGNORE_CASE)
    private val Regex720p = Regex("""\b(720p|hdrip|hd[\s._-]?tv)\b""", RegexOption.IGNORE_CASE)
    private val Regex480p = Regex("""\b(480p|360p|sd|dvdrip)\b""", RegexOption.IGNORE_CASE)
    private val RegexBadRelease = Regex("""\b(cam|hdcam|ts|hdts|telesync|telecine|screener|scr|workprint)\b""", RegexOption.IGNORE_CASE)

    private val httpClient by lazy { createApiHttpClient() }

    private val _lastSpeedResult = MutableStateFlow<NetworkSpeedResult?>(null)
    val lastSpeedResult: StateFlow<NetworkSpeedResult?> = _lastSpeedResult.asStateFlow()

    private val _isDiagnosing = MutableStateFlow(false)
    val isDiagnosing: StateFlow<Boolean> = _isDiagnosing.asStateFlow()

    fun recommendedQualityForMbps(downloadMbps: Double): StreamQualityTarget = when {
        downloadMbps >= 25.0 -> StreamQualityTarget.UHD_4K
        downloadMbps >= 8.0 -> StreamQualityTarget.FHD_1080P
        downloadMbps >= 3.0 -> StreamQualityTarget.HD_720P
        else -> StreamQualityTarget.SD_480P
    }

    fun detectStreamQuality(stream: StreamItem): StreamQualityTarget {
        val text = buildString {
            append(stream.name.orEmpty()).append(' ')
            append(stream.title.orEmpty()).append(' ')
            append(stream.streamLabel).append(' ')
            append(stream.description.orEmpty()).append(' ')
            append(stream.behaviorHints.filename.orEmpty()).append(' ')
            append(stream.url.orEmpty())
        }
        return when {
            Regex4K.containsMatchIn(text) -> StreamQualityTarget.UHD_4K
            Regex1080p.containsMatchIn(text) -> StreamQualityTarget.FHD_1080P
            Regex720p.containsMatchIn(text) -> StreamQualityTarget.HD_720P
            Regex480p.containsMatchIn(text) -> StreamQualityTarget.SD_480P
            else -> StreamQualityTarget.FHD_1080P
        }
    }

    fun isLowQualityRelease(stream: StreamItem): Boolean {
        val text = "${stream.name.orEmpty()} ${stream.title.orEmpty()} ${stream.description.orEmpty()} ${stream.behaviorHints.filename.orEmpty()}"
        return RegexBadRelease.containsMatchIn(text)
    }

    suspend fun diagnoseNetworkSpeed(forceRefresh: Boolean = false): NetworkSpeedResult? {
        val cached = _lastSpeedResult.value
        val now = EpisodeReleaseDatePlatform.nowEpochMs()
        if (!forceRefresh && cached != null && (now - cached.measuredAtEpochMs) < SPEED_CACHE_TTL_MS) {
            return cached
        }

        _isDiagnosing.value = true
        return try {
            val result = measureDownloadSpeed(now) ?: measureLatencyFallback(now)
            if (result != null) {
                _lastSpeedResult.value = result
            }
            result
        } finally {
            _isDiagnosing.value = false
        }
    }

    private suspend fun measureDownloadSpeed(nowEpochMs: Long): NetworkSpeedResult? =
        withTimeoutOrNull(SPEED_TEST_TIMEOUT_MS) {
            runCatching {
                val startedAt = EpisodeReleaseDatePlatform.nowEpochMs()
                val response = httpClient.get(SPEED_TEST_URL) {
                    header(HttpHeaders.CacheControl, "no-store")
                }
                val ttfbMs = (EpisodeReleaseDatePlatform.nowEpochMs() - startedAt).coerceAtLeast(1L)
                if (response.status.value !in 200..299) return@runCatching null

                val channel = response.bodyAsChannel()
                val buffer = ByteArray(16 * 1024)
                var totalBytes = 0L
                val downloadStartedAt = EpisodeReleaseDatePlatform.nowEpochMs()
                while (totalBytes < 262_144L) {
                    val read = channel.readAvailable(buffer, 0, buffer.size)
                    if (read <= 0) break
                    totalBytes += read
                }
                val elapsedMs = (EpisodeReleaseDatePlatform.nowEpochMs() - downloadStartedAt).coerceAtLeast(1L)
                if (totalBytes < 32_768L) return@runCatching null

                val mbps = ((totalBytes * 8.0) / 1_000_000.0) / (elapsedMs / 1000.0)
                val roundedMbps = (mbps * 10.0).roundToInt() / 10.0
                NetworkSpeedResult(
                    downloadMbps = roundedMbps,
                    latencyMs = ttfbMs,
                    recommendedQuality = recommendedQualityForMbps(roundedMbps),
                    measuredAtEpochMs = nowEpochMs,
                    isLatencyOnlyFallback = false,
                )
            }.getOrNull()
        }

    private suspend fun measureLatencyFallback(nowEpochMs: Long): NetworkSpeedResult? =
        withTimeoutOrNull(1_500L) {
            runCatching {
                val startedAt = EpisodeReleaseDatePlatform.nowEpochMs()
                val response = httpClient.get(LATENCY_FALLBACK_URL)
                val latencyMs = (EpisodeReleaseDatePlatform.nowEpochMs() - startedAt).coerceAtLeast(1L)
                if (response.status.value !in 100..399) return@runCatching null
                val estimatedMbps = when {
                    latencyMs <= 60L -> 30.0
                    latencyMs <= 120L -> 15.0
                    latencyMs <= 250L -> 6.0
                    else -> 2.5
                }
                NetworkSpeedResult(
                    downloadMbps = estimatedMbps,
                    latencyMs = latencyMs,
                    recommendedQuality = recommendedQualityForMbps(estimatedMbps),
                    measuredAtEpochMs = nowEpochMs,
                    isLatencyOnlyFallback = true,
                )
            }.getOrNull()
        }

    suspend fun selectBestAndFastestStream(
        candidates: List<StreamItem>,
        preferredQuality: StreamQualityTarget,
        speedDiagnosisEnabled: Boolean,
        probeServersEnabled: Boolean,
        preferredAudioLanguage: String = "hi",
    ): SmartStreamSelectionResult {
        if (candidates.isEmpty()) {
            return SmartStreamSelectionResult(
                rankedStreams = emptyList(),
                diagnosedSpeed = _lastSpeedResult.value,
                effectiveQuality = preferredQuality.takeIf { it != StreamQualityTarget.AUTO } ?: StreamQualityTarget.FHD_1080P,
                probedServerCount = 0,
            )
        }

        val shouldMeasureSpeed = speedDiagnosisEnabled && preferredQuality == StreamQualityTarget.AUTO
        val initialQuality = preferredQuality.takeIf { it != StreamQualityTarget.AUTO }
            ?: _lastSpeedResult.value?.recommendedQuality
            ?: StreamQualityTarget.FHD_1080P

        val initialRanked = rankCandidates(
            candidates = candidates,
            targetQuality = initialQuality,
            probesByUrl = emptyMap(),
            preferredAudioLanguage = preferredAudioLanguage,
        )

        val urlsToProbe = if (probeServersEnabled) {
            initialRanked
                .mapNotNull { it.playableDirectUrl }
                .filter { it.startsWith("http://", ignoreCase = true) || it.startsWith("https://", ignoreCase = true) }
                .distinct()
                .take(MAX_PROBE_CANDIDATES)
        } else {
            emptyList()
        }

        // Run network speed diagnosis and server reachability probes in parallel so auto-play
        // never blocks sequentially on a slow speed test before probing streams.
        val (speedResult, probes) = coroutineScope {
            val speedDeferred = async {
                if (shouldMeasureSpeed) diagnoseNetworkSpeed(forceRefresh = false) else _lastSpeedResult.value
            }
            val probesDeferred = async {
                if (urlsToProbe.isNotEmpty()) probeServerUrls(urlsToProbe, initialRanked) else emptyMap()
            }
            speedDeferred.await() to probesDeferred.await()
        }

        val effectiveQuality = when {
            preferredQuality != StreamQualityTarget.AUTO -> preferredQuality
            speedResult != null -> speedResult.recommendedQuality
            else -> StreamQualityTarget.FHD_1080P
        }

        val finalRanked = if (probes.isEmpty() && effectiveQuality == initialQuality) {
            initialRanked
        } else {
            rankCandidates(
                candidates = candidates,
                targetQuality = effectiveQuality,
                probesByUrl = probes,
                preferredAudioLanguage = preferredAudioLanguage,
            )
        }

        return SmartStreamSelectionResult(
            rankedStreams = finalRanked,
            diagnosedSpeed = speedResult,
            effectiveQuality = effectiveQuality,
            probedServerCount = probes.size,
        )
    }

    private suspend fun probeServerUrls(
        urls: List<String>,
        candidates: List<StreamItem>,
    ): Map<String, ServerProbeResult> = coroutineScope {
        val semaphore = Semaphore(MAX_CONCURRENT_PROBES)
        val headersByUrl = candidates
            .mapNotNull { item ->
                val url = item.playableDirectUrl ?: return@mapNotNull null
                url to (item.behaviorHints.proxyHeaders?.request.orEmpty())
            }
            .toMap()

        urls.map { url ->
            async {
                semaphore.withPermit {
                    url to probeSingleServer(url, headersByUrl[url].orEmpty())
                }
            }
        }.awaitAll().toMap()
    }

    private suspend fun probeSingleServer(
        url: String,
        requestHeaders: Map<String, String>,
    ): ServerProbeResult {
        val result = withTimeoutOrNull(SERVER_PROBE_TIMEOUT_MS) {
            runCatching {
                val startedAt = EpisodeReleaseDatePlatform.nowEpochMs()
                val response = httpClient.head(url) {
                    requestHeaders.forEach { (k, v) -> header(k, v) }
                }
                val elapsed = (EpisodeReleaseDatePlatform.nowEpochMs() - startedAt).coerceAtLeast(1L)
                val code = response.status.value
                // Some CDNs reject HEAD with 405/403 but allow GET Range requests.
                if (code == 405 || code == 403 || code == 400) {
                    val rangeStart = EpisodeReleaseDatePlatform.nowEpochMs()
                    val getResp = httpClient.get(url) {
                        header(HttpHeaders.Range, "bytes=0-1023")
                        requestHeaders.forEach { (k, v) -> header(k, v) }
                    }
                    val getElapsed = (EpisodeReleaseDatePlatform.nowEpochMs() - rangeStart).coerceAtLeast(1L)
                    val getCode = getResp.status.value
                    ServerProbeResult(
                        url = url,
                        reachable = getCode in 200..399,
                        statusCode = getCode,
                        latencyMs = getElapsed,
                    )
                } else {
                    ServerProbeResult(
                        url = url,
                        reachable = code in 200..399,
                        statusCode = code,
                        latencyMs = elapsed,
                    )
                }
            }.getOrNull()
        }
        return result ?: ServerProbeResult(
            url = url,
            reachable = false,
            statusCode = 0,
            latencyMs = SERVER_PROBE_TIMEOUT_MS,
        )
    }

    internal fun matchesPreferredAudio(stream: StreamItem, preferredAudioLanguage: String): Boolean {
        val code = preferredAudioLanguage.trim().lowercase()
        if (code.isEmpty() || code == "default" || code == "device" || code == "original") return false
        val text = "${stream.name.orEmpty()} ${stream.title.orEmpty()} ${stream.description.orEmpty()} ${stream.behaviorHints.filename.orEmpty()}"
        val regex = when (code) {
            "hi" -> Regex("""\b(hindi|hin|dual[\s._-]?audio|multi[\s._-]?audio)\b""", RegexOption.IGNORE_CASE)
            "en" -> Regex("""\b(english|eng)\b""", RegexOption.IGNORE_CASE)
            "ta" -> Regex("""\b(tamil|tam)\b""", RegexOption.IGNORE_CASE)
            "te" -> Regex("""\b(telugu|tel)\b""", RegexOption.IGNORE_CASE)
            "ml" -> Regex("""\b(malayalam|mal)\b""", RegexOption.IGNORE_CASE)
            "kn" -> Regex("""\b(kannada|kan)\b""", RegexOption.IGNORE_CASE)
            "pa" -> Regex("""\b(punjabi|pun)\b""", RegexOption.IGNORE_CASE)
            "bn" -> Regex("""\b(bengali|ben|bangla)\b""", RegexOption.IGNORE_CASE)
            "mr" -> Regex("""\b(marathi|mar)\b""", RegexOption.IGNORE_CASE)
            "es" -> Regex("""\b(spanish|spa|latino|castellano)\b""", RegexOption.IGNORE_CASE)
            "fr" -> Regex("""\b(french|fra|fre|vff|truefrench)\b""", RegexOption.IGNORE_CASE)
            "de" -> Regex("""\b(german|ger|deu)\b""", RegexOption.IGNORE_CASE)
            "ja" -> Regex("""\b(japanese|jpn)\b""", RegexOption.IGNORE_CASE)
            "ko" -> Regex("""\b(korean|kor)\b""", RegexOption.IGNORE_CASE)
            else -> Regex("""\b${Regex.escape(code)}\b""", RegexOption.IGNORE_CASE)
        }
        return regex.containsMatchIn(text)
    }

    internal fun rankCandidates(
        candidates: List<StreamItem>,
        targetQuality: StreamQualityTarget,
        probesByUrl: Map<String, ServerProbeResult>,
        preferredAudioLanguage: String = "hi",
    ): List<StreamItem> {
        val targetRank = targetQuality.resolutionRank.takeIf { it > 0 } ?: StreamQualityTarget.FHD_1080P.resolutionRank
        return candidates
            .withIndex()
            .sortedByDescending { (originalIndex, stream) ->
                var score = 0.0

                // Prefer directly playable HTTP/HTTPS streams and cached debrid links.
                if (stream.playableDirectUrl != null) score += 200.0
                if (stream.isCachedDebridTorrentStream || stream.isDirectDebridStream) score += 120.0
                if (stream.serverTarget != null) score += 100.0

                // Quality fit score: exact match best, slightly lower next best, avoid exceeding target bandwidth.
                val detected = detectStreamQuality(stream)
                val diff = detected.resolutionRank - targetRank
                score += when {
                    diff == 0 -> 150.0
                    diff < 0 -> (120.0 - abs(diff) * 0.06).coerceAtLeast(20.0)
                    else -> (60.0 - diff * 0.05).coerceAtLeast(-40.0)
                }

                // Penalize CAM / TS / screener releases.
                if (isLowQualityRelease(stream)) score -= 300.0

                // Boost streams matching preferred audio language (default Hindi).
                if (matchesPreferredAudio(stream, preferredAudioLanguage)) score += 110.0

                // Apply real server latency probe results.
                val url = stream.playableDirectUrl
                val probe = url?.let { probesByUrl[it] }
                if (probe != null) {
                    if (!probe.reachable) {
                        score -= 500.0
                    } else {
                        // Faster server gets up to +140 points.
                        val latencyBonus = (140.0 - (probe.latencyMs / 15.0)).coerceIn(0.0, 140.0)
                        score += latencyBonus
                    }
                }

                // Subtle tie-breaker preserving original addon order.
                score - (originalIndex * 0.01)
            }
            .map { it.value }
    }
}
