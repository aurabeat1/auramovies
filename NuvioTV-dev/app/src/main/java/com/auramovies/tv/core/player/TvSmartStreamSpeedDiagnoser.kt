package com.auramovies.tv.core.player

import com.auramovies.tv.domain.model.Stream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.abs
import kotlin.math.roundToInt

enum class TvStreamQualityTarget(val resolutionRank: Int, val label: String) {
    AUTO(0, "Auto"),
    UHD_4K(2160, "4K UHD"),
    FHD_1080P(1080, "1080p"),
    HD_720P(720, "720p"),
    SD_480P(480, "480p"),
}

data class TvNetworkSpeedResult(
    val downloadMbps: Double,
    val latencyMs: Long,
    val recommendedQuality: TvStreamQualityTarget,
    val measuredAtEpochMs: Long,
    val isLatencyOnlyFallback: Boolean = false,
)

data class TvServerProbeResult(
    val url: String,
    val reachable: Boolean,
    val statusCode: Int,
    val latencyMs: Long,
)

object TvSmartStreamSpeedDiagnoser {
    private const val SPEED_TEST_URL = "https://speed.cloudflare.com/__down?bytes=1048576"
    private const val LATENCY_FALLBACK_URL = "https://www.gstatic.com/generate_204"
    private const val SPEED_CACHE_TTL_MS = 120_000L
    private const val SPEED_TEST_TIMEOUT_MS = 5_000
    private const val SERVER_PROBE_TIMEOUT_MS = 2_500
    private const val MAX_PROBE_CANDIDATES = 8
    private const val MAX_CONCURRENT_PROBES = 4

    private val Regex4K = Regex("""\b(2160p|4k|uhd)\b""", RegexOption.IGNORE_CASE)
    private val Regex1080p = Regex("""\b(1080p|fhd|full[\s._-]?hd)\b""", RegexOption.IGNORE_CASE)
    private val Regex720p = Regex("""\b(720p|hdrip|hd[\s._-]?tv)\b""", RegexOption.IGNORE_CASE)
    private val Regex480p = Regex("""\b(480p|360p|sd|dvdrip)\b""", RegexOption.IGNORE_CASE)
    private val RegexBadRelease = Regex("""\b(cam|hdcam|ts|hdts|telesync|telecine|screener|scr|workprint)\b""", RegexOption.IGNORE_CASE)

    private val _lastSpeedResult = MutableStateFlow<TvNetworkSpeedResult?>(null)
    val lastSpeedResult: StateFlow<TvNetworkSpeedResult?> = _lastSpeedResult.asStateFlow()

    private val _isDiagnosing = MutableStateFlow(false)
    val isDiagnosing: StateFlow<Boolean> = _isDiagnosing.asStateFlow()

    fun recommendedQualityForMbps(downloadMbps: Double): TvStreamQualityTarget = when {
        downloadMbps >= 25.0 -> TvStreamQualityTarget.UHD_4K
        downloadMbps >= 8.0 -> TvStreamQualityTarget.FHD_1080P
        downloadMbps >= 3.0 -> TvStreamQualityTarget.HD_720P
        else -> TvStreamQualityTarget.SD_480P
    }

    fun detectStreamQuality(stream: Stream): TvStreamQualityTarget {
        val text = buildString {
            append(stream.name.orEmpty()).append(' ')
            append(stream.title.orEmpty()).append(' ')
            append(stream.description.orEmpty()).append(' ')
            append(stream.behaviorHints?.filename.orEmpty()).append(' ')
            append(stream.getStreamUrl().orEmpty())
        }
        return when {
            Regex4K.containsMatchIn(text) -> TvStreamQualityTarget.UHD_4K
            Regex1080p.containsMatchIn(text) -> TvStreamQualityTarget.FHD_1080P
            Regex720p.containsMatchIn(text) -> TvStreamQualityTarget.HD_720P
            Regex480p.containsMatchIn(text) -> TvStreamQualityTarget.SD_480P
            else -> TvStreamQualityTarget.FHD_1080P
        }
    }

    fun isLowQualityRelease(stream: Stream): Boolean {
        val text = "${stream.name.orEmpty()} ${stream.title.orEmpty()} ${stream.description.orEmpty()} ${stream.behaviorHints?.filename.orEmpty()}"
        return RegexBadRelease.containsMatchIn(text)
    }

    suspend fun diagnoseNetworkSpeed(forceRefresh: Boolean = false): TvNetworkSpeedResult? =
        withContext(Dispatchers.IO) {
            val cached = _lastSpeedResult.value
            val now = System.currentTimeMillis()
            if (!forceRefresh && cached != null && (now - cached.measuredAtEpochMs) < SPEED_CACHE_TTL_MS) {
                return@withContext cached
            }
            _isDiagnosing.value = true
            try {
                val result = measureDownloadSpeed(now) ?: measureLatencyFallback(now)
                if (result != null) {
                    _lastSpeedResult.value = result
                }
                result
            } finally {
                _isDiagnosing.value = false
            }
        }

    private fun measureDownloadSpeed(nowEpochMs: Long): TvNetworkSpeedResult? = runCatching {
        val startedAt = System.currentTimeMillis()
        val conn = (URL(SPEED_TEST_URL).openConnection() as HttpURLConnection).apply {
            connectTimeout = SPEED_TEST_TIMEOUT_MS
            readTimeout = SPEED_TEST_TIMEOUT_MS
            requestMethod = "GET"
            setRequestProperty("Cache-Control", "no-store")
        }
        try {
            val code = conn.responseCode
            val ttfbMs = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
            if (code !in 200..299) return null
            val buffer = ByteArray(16 * 1024)
            var totalBytes = 0L
            val downloadStart = System.currentTimeMillis()
            conn.inputStream.use { input ->
                while (totalBytes < 1_048_576L) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    totalBytes += read
                }
            }
            val elapsedMs = (System.currentTimeMillis() - downloadStart).coerceAtLeast(1L)
            if (totalBytes < 32_768L) return null
            val mbps = ((totalBytes * 8.0) / 1_000_000.0) / (elapsedMs / 1000.0)
            val roundedMbps = (mbps * 10.0).roundToInt() / 10.0
            TvNetworkSpeedResult(
                downloadMbps = roundedMbps,
                latencyMs = ttfbMs,
                recommendedQuality = recommendedQualityForMbps(roundedMbps),
                measuredAtEpochMs = nowEpochMs,
            )
        } finally {
            conn.disconnect()
        }
    }.getOrNull()

    private fun measureLatencyFallback(nowEpochMs: Long): TvNetworkSpeedResult? = runCatching {
        val startedAt = System.currentTimeMillis()
        val conn = (URL(LATENCY_FALLBACK_URL).openConnection() as HttpURLConnection).apply {
            connectTimeout = 3_000
            readTimeout = 3_000
            requestMethod = "GET"
        }
        try {
            val code = conn.responseCode
            val latencyMs = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
            if (code !in 100..399) return null
            val estimatedMbps = when {
                latencyMs <= 60L -> 30.0
                latencyMs <= 120L -> 15.0
                latencyMs <= 250L -> 6.0
                else -> 2.5
            }
            TvNetworkSpeedResult(
                downloadMbps = estimatedMbps,
                latencyMs = latencyMs,
                recommendedQuality = recommendedQualityForMbps(estimatedMbps),
                measuredAtEpochMs = nowEpochMs,
                isLatencyOnlyFallback = true,
            )
        } finally {
            conn.disconnect()
        }
    }.getOrNull()

    suspend fun rankFastestServers(
        candidates: List<Stream>,
        preferredAudioLanguage: String = "hi",
    ): List<Stream> {
        if (candidates.isEmpty()) return emptyList()
        val speed = diagnoseNetworkSpeed(forceRefresh = false)
        val targetQuality = speed?.recommendedQuality ?: TvStreamQualityTarget.FHD_1080P
        val preRanked = rankCandidates(candidates, targetQuality, emptyMap(), preferredAudioLanguage)
        val urls = preRanked
            .mapNotNull { it.getStreamUrl() }
            .filter { it.startsWith("http://", true) || it.startsWith("https://", true) }
            .distinct()
            .take(MAX_PROBE_CANDIDATES)
        if (urls.isEmpty()) return preRanked

        val probes = withContext(Dispatchers.IO) {
            coroutineScope {
                val sem = Semaphore(MAX_CONCURRENT_PROBES)
                urls.map { url ->
                    async { sem.withPermit { url to probeSingle(url) } }
                }.awaitAll().toMap()
            }
        }
        return rankCandidates(candidates, targetQuality, probes, preferredAudioLanguage)
    }

    private fun probeSingle(url: String): TvServerProbeResult = runCatching {
        val start = System.currentTimeMillis()
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = SERVER_PROBE_TIMEOUT_MS
            readTimeout = SERVER_PROBE_TIMEOUT_MS
            requestMethod = "HEAD"
        }
        try {
            val code = conn.responseCode
            val elapsed = (System.currentTimeMillis() - start).coerceAtLeast(1L)
            TvServerProbeResult(url, code in 200..399, code, elapsed)
        } finally {
            conn.disconnect()
        }
    }.getOrElse {
        TvServerProbeResult(url, false, 0, SERVER_PROBE_TIMEOUT_MS.toLong())
    }

    fun matchesPreferredAudio(stream: Stream, preferredAudioLanguage: String): Boolean {
        val code = preferredAudioLanguage.trim().lowercase()
        if (code.isEmpty() || code == "default" || code == "device" || code == "original") return false
        val text = "${stream.name.orEmpty()} ${stream.title.orEmpty()} ${stream.description.orEmpty()} ${stream.behaviorHints?.filename.orEmpty()}"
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
            else -> Regex("""\b${Regex.escape(code)}\b""", RegexOption.IGNORE_CASE)
        }
        return regex.containsMatchIn(text)
    }

    fun rankCandidates(
        candidates: List<Stream>,
        targetQuality: TvStreamQualityTarget,
        probesByUrl: Map<String, TvServerProbeResult>,
        preferredAudioLanguage: String = "hi",
    ): List<Stream> {
        val targetRank = targetQuality.resolutionRank.takeIf { it > 0 } ?: TvStreamQualityTarget.FHD_1080P.resolutionRank
        return candidates
            .withIndex()
            .sortedByDescending { (idx, stream) ->
                var score = 0.0
                if (stream.getStreamUrl() != null) score += 200.0
                if (stream.isDirectDebrid()) score += 120.0
                if (stream.serverTarget != null) score += 100.0

                val detected = detectStreamQuality(stream)
                val diff = detected.resolutionRank - targetRank
                score += when {
                    diff == 0 -> 150.0
                    diff < 0 -> (120.0 - abs(diff) * 0.06).coerceAtLeast(20.0)
                    else -> (60.0 - diff * 0.05).coerceAtLeast(-40.0)
                }

                if (isLowQualityRelease(stream)) score -= 300.0
                if (matchesPreferredAudio(stream, preferredAudioLanguage)) score += 110.0

                val probe = stream.getStreamUrl()?.let { probesByUrl[it] }
                if (probe != null) {
                    if (!probe.reachable) {
                        score -= 500.0
                    } else {
                        score += (140.0 - (probe.latencyMs / 15.0)).coerceIn(0.0, 140.0)
                    }
                }
                score - (idx * 0.01)
            }
            .map { it.value }
    }
}
