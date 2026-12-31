// Smart network speed diagnosis and server latency ranking, ported from
// Android TV's TvSmartStreamSpeedDiagnoser.kt for parity across TV platforms.

export const STREAM_QUALITY_TARGET = {
  AUTO: { id: "AUTO", resolutionRank: 0, label: "Auto" },
  UHD_4K: { id: "UHD_4K", resolutionRank: 2160, label: "4K UHD" },
  FHD_1080P: { id: "FHD_1080P", resolutionRank: 1080, label: "1080p" },
  HD_720P: { id: "HD_720P", resolutionRank: 720, label: "720p" },
  SD_480P: { id: "SD_480P", resolutionRank: 480, label: "480p" }
};

const SPEED_TEST_URL = "https://speed.cloudflare.com/__down?bytes=262144";
const LATENCY_FALLBACK_URL = "https://www.gstatic.com/generate_204";
const SPEED_CACHE_TTL_MS = 600_000;
const SPEED_TEST_TIMEOUT_MS = 5_000;
const LATENCY_TIMEOUT_MS = 3_000;
const SERVER_PROBE_TIMEOUT_MS = 1_500;
const MAX_PROBE_CANDIDATES = 5;
const MAX_CONCURRENT_PROBES = 5;
const MIN_SAMPLE_BYTES = 32_768;
const MAX_SAMPLE_BYTES = 262_144;

const REGEX_4K = /\b(2160p|4k|uhd)\b/i;
const REGEX_1080P = /\b(1080p|fhd|full[\s._-]?hd)\b/i;
const REGEX_720P = /\b(720p|hdrip|hd[\s._-]?tv)\b/i;
const REGEX_480P = /\b(480p|360p|sd|dvdrip)\b/i;
const REGEX_BAD_RELEASE = /\b(cam|hdcam|ts|hdts|telesync|telecine|screener|scr|workprint)\b/i;
const REGEX_HEVC = /(?:^|[^a-z0-9])(hevc|h\.?265|x265|hev1|hvc1)(?=$|[^a-z0-9])/i;
const REGEX_H264 = /(?:^|[^a-z0-9])(h\.?264|x264|avc1?|web-dl|webrip)(?=$|[^a-z0-9])/i;

let cachedHevcSupport = null;

export function isHevcStream(stream = {}) {
  return REGEX_HEVC.test(`${streamText(stream)} ${getStreamUrl(stream)}`);
}

export function canDecodeHevc() {
  if (cachedHevcSupport !== null) return cachedHevcSupport;
  if (typeof document === "undefined" || typeof document.createElement !== "function") {
    cachedHevcSupport = true;
    return true;
  }
  try {
    const video = document.createElement("video");
    const result =
      video?.canPlayType?.('video/mp4; codecs="hvc1.1.6.L93.B0,mp4a.40.2"') ||
      video?.canPlayType?.('video/mp4; codecs="hev1.2.4.L153.B0,mp4a.40.2"') ||
      "";
    cachedHevcSupport = result === "probably" || result === "maybe";
  } catch (_) {
    cachedHevcSupport = true;
  }
  return cachedHevcSupport;
}

const AUDIO_LANGUAGE_REGEX = {
  hi: /\b(hindi|hin|dual[\s._-]?audio|multi[\s._-]?audio)\b/i,
  en: /\b(english|eng)\b/i,
  ta: /\b(tamil|tam)\b/i,
  te: /\b(telugu|tel)\b/i,
  ml: /\b(malayalam|mal)\b/i,
  kn: /\b(kannada|kan)\b/i,
  pa: /\b(punjabi|pun)\b/i,
  bn: /\b(bengali|ben|bangla)\b/i,
  mr: /\b(marathi|mar)\b/i
};

let lastSpeedResult = null;
let isDiagnosing = false;
const listeners = new Set();

function notifyListeners() {
  const snapshot = { lastSpeedResult, isDiagnosing };
  listeners.forEach((listener) => {
    try {
      listener(snapshot);
    } catch (_) {
      // Listener errors must never interrupt diagnostics.
    }
  });
}

function escapeRegex(value) {
  return String(value || "").replace(/[.*+?^${}()|[\]\\]/g, "\\$&");
}

function getStreamUrl(stream) {
  const candidate = String(stream?.url || stream?.raw?.url || "").trim();
  return candidate || "";
}

function isDirectDebridStream(stream) {
  const state = String(stream?.debridCacheStatus?.state || "")
    .trim()
    .toUpperCase();
  return state === "CACHED" || Boolean(stream?.isDirectDebrid);
}

function streamText(stream) {
  return [
    stream?.name,
    stream?.title,
    stream?.description,
    stream?.behaviorHints?.filename,
    stream?.raw?.behaviorHints?.filename
  ]
    .map((part) => String(part || ""))
    .join(" ");
}

function isHttpUrl(url) {
  return /^https?:\/\//i.test(String(url || "").trim());
}

async function fetchWithTimeout(fetchImpl, url, options = {}, timeoutMs = SPEED_TEST_TIMEOUT_MS) {
  const hasAbort = typeof AbortController === "function";
  const controller = hasAbort ? new AbortController() : null;
  const timer = controller ? setTimeout(() => controller.abort(), timeoutMs) : null;
  try {
    return await fetchImpl(url, {
      ...options,
      ...(controller ? { signal: controller.signal } : {})
    });
  } finally {
    if (timer) clearTimeout(timer);
  }
}

export function recommendedQualityForMbps(downloadMbps) {
  const speed = Number(downloadMbps) || 0;
  if (speed >= 25.0) return STREAM_QUALITY_TARGET.UHD_4K;
  if (speed >= 8.0) return STREAM_QUALITY_TARGET.FHD_1080P;
  if (speed >= 3.0) return STREAM_QUALITY_TARGET.HD_720P;
  return STREAM_QUALITY_TARGET.SD_480P;
}

export function detectStreamQuality(stream = {}) {
  const text = `${streamText(stream)} ${getStreamUrl(stream)}`;
  if (REGEX_4K.test(text)) return STREAM_QUALITY_TARGET.UHD_4K;
  if (REGEX_1080P.test(text)) return STREAM_QUALITY_TARGET.FHD_1080P;
  if (REGEX_720P.test(text)) return STREAM_QUALITY_TARGET.HD_720P;
  if (REGEX_480P.test(text)) return STREAM_QUALITY_TARGET.SD_480P;
  return STREAM_QUALITY_TARGET.FHD_1080P;
}

export function isLowQualityRelease(stream = {}) {
  return REGEX_BAD_RELEASE.test(streamText(stream));
}

export function matchesPreferredAudio(stream = {}, preferredAudioLanguage = "hi") {
  const code = String(preferredAudioLanguage || "")
    .trim()
    .toLowerCase();
  if (!code || code === "default" || code === "device" || code === "original") {
    return false;
  }
  const text = streamText(stream);
  const regex = AUDIO_LANGUAGE_REGEX[code] || new RegExp(`\\b${escapeRegex(code)}\\b`, "i");
  return regex.test(text);
}

export function rankCandidates(
  candidates = [],
  targetQuality = STREAM_QUALITY_TARGET.FHD_1080P,
  probesByUrl = new Map(),
  preferredAudioLanguage = "hi",
  { hevcSupported = canDecodeHevc() } = {}
) {
  const list = Array.isArray(candidates) ? candidates.filter(Boolean) : [];
  const targetRank =
    Number(targetQuality?.resolutionRank) > 0
      ? Number(targetQuality.resolutionRank)
      : STREAM_QUALITY_TARGET.FHD_1080P.resolutionRank;

  const getProbe = (url) => {
    if (!url || !probesByUrl) return null;
    if (probesByUrl instanceof Map) return probesByUrl.get(url) || null;
    return probesByUrl[url] || null;
  };

  return list
    .map((stream, index) => {
      let score = 0;
      const url = getStreamUrl(stream);
      if (url) score += 200;
      if (isDirectDebridStream(stream)) score += 120;
      if (stream?.serverTarget) score += 100;

      const detected = detectStreamQuality(stream);
      const diff = detected.resolutionRank - targetRank;
      if (diff === 0) {
        score += 150;
      } else if (diff < 0) {
        score += Math.max(20, 120 - Math.abs(diff) * 0.06);
      } else {
        score += Math.max(-40, 60 - diff * 0.05);
      }

      if (isLowQualityRelease(stream)) score -= 300;
      if (!hevcSupported && isHevcStream(stream)) score -= 400;
      if (!hevcSupported && REGEX_H264.test(streamText(stream))) score += 60;
      if (matchesPreferredAudio(stream, preferredAudioLanguage)) score += 110;

      const probe = getProbe(url);
      if (probe) {
        if (!probe.reachable) {
          score -= 500;
        } else {
          const latencyBonus = Math.min(140, Math.max(0, 140 - probe.latencyMs / 15));
          score += latencyBonus;
        }
      }

      return { stream, score: score - index * 0.01 };
    })
    .sort((left, right) => right.score - left.score)
    .map((entry) => entry.stream);
}

async function measureDownloadSpeed(nowEpochMs, fetchImpl, nowFn) {
  try {
    const startedAt = nowFn();
    const response = await fetchWithTimeout(
      fetchImpl,
      SPEED_TEST_URL,
      { method: "GET", cache: "no-store" },
      SPEED_TEST_TIMEOUT_MS
    );
    const ttfbMs = Math.max(1, Math.round(nowFn() - startedAt));
    if (!response || response.status < 200 || response.status > 299) {
      return null;
    }

    const downloadStart = nowFn();
    let totalBytes = 0;
    if (typeof response.arrayBuffer === "function") {
      const buf = await response.arrayBuffer();
      totalBytes = Math.min(MAX_SAMPLE_BYTES, buf.byteLength || 0);
    } else if (response.body && typeof response.body.getReader === "function") {
      const reader = response.body.getReader();
      let streamDone = false;
      try {
        while (totalBytes < MAX_SAMPLE_BYTES) {
          const chunk = await reader.read();
          if (chunk.done) {
            streamDone = true;
            break;
          }
          totalBytes += chunk.value ? chunk.value.byteLength || chunk.value.length || 0 : 0;
        }
      } finally {
        if (!streamDone) {
          reader.cancel?.().catch?.(() => {});
        }
      }
    }

    const elapsedMs = Math.max(1, nowFn() - downloadStart);
    if (totalBytes < MIN_SAMPLE_BYTES) {
      return null;
    }

    const mbps = ((totalBytes * 8) / 1_000_000) / (elapsedMs / 1000);
    const downloadMbps = Math.round(mbps * 10) / 10;
    return {
      downloadMbps,
      latencyMs: ttfbMs,
      recommendedQuality: recommendedQualityForMbps(downloadMbps),
      measuredAtEpochMs: nowEpochMs,
      isLatencyOnlyFallback: false
    };
  } catch (_) {
    return null;
  }
}

async function measureLatencyFallback(nowEpochMs, fetchImpl, nowFn) {
  try {
    const startedAt = nowFn();
    const response = await fetchWithTimeout(
      fetchImpl,
      LATENCY_FALLBACK_URL,
      { method: "GET", cache: "no-store" },
      LATENCY_TIMEOUT_MS
    );
    const latencyMs = Math.max(1, Math.round(nowFn() - startedAt));
    if (!response || response.status < 100 || response.status > 399) {
      return null;
    }
    const estimatedMbps =
      latencyMs <= 60 ? 30.0 : latencyMs <= 120 ? 15.0 : latencyMs <= 250 ? 6.0 : 2.5;
    return {
      downloadMbps: estimatedMbps,
      latencyMs,
      recommendedQuality: recommendedQualityForMbps(estimatedMbps),
      measuredAtEpochMs: nowEpochMs,
      isLatencyOnlyFallback: true
    };
  } catch (_) {
    return null;
  }
}

async function probeSingle(url, fetchImpl, nowFn, timeoutMs = SERVER_PROBE_TIMEOUT_MS) {
  try {
    const startedAt = nowFn();
    const response = await fetchWithTimeout(
      fetchImpl,
      url,
      { method: "HEAD" },
      timeoutMs
    );
    const elapsedMs = Math.max(1, Math.round(nowFn() - startedAt));
    const statusCode = Number(response?.status || 0);
    return {
      url,
      reachable: statusCode >= 200 && statusCode <= 399,
      statusCode,
      latencyMs: elapsedMs
    };
  } catch (_) {
    return {
      url,
      reachable: false,
      statusCode: 0,
      latencyMs: timeoutMs
    };
  }
}

export async function diagnoseNetworkSpeed({
  forceRefresh = false,
  fetchImpl = globalThis.fetch,
  nowFn = () => Date.now()
} = {}) {
  if (typeof fetchImpl !== "function") {
    return lastSpeedResult;
  }
  const now = nowFn();
  if (
    !forceRefresh &&
    lastSpeedResult &&
    now - lastSpeedResult.measuredAtEpochMs < SPEED_CACHE_TTL_MS
  ) {
    return lastSpeedResult;
  }
  isDiagnosing = true;
  notifyListeners();
  try {
    const result =
      (await measureDownloadSpeed(now, fetchImpl, nowFn)) ||
      (await measureLatencyFallback(now, fetchImpl, nowFn));
    if (result) {
      lastSpeedResult = result;
    }
    return result;
  } finally {
    isDiagnosing = false;
    notifyListeners();
  }
}

export async function rankFastestServers(
  candidates = [],
  {
    preferredAudioLanguage = "hi",
    fetchImpl = globalThis.fetch,
    nowFn = () => Date.now(),
    skipSpeedDiagnosis = false
  } = {}
) {
  const list = Array.isArray(candidates) ? candidates.filter(Boolean) : [];
  if (!list.length) return [];

  const speed = skipSpeedDiagnosis
    ? lastSpeedResult
    : await diagnoseNetworkSpeed({ forceRefresh: false, fetchImpl, nowFn });
  const targetQuality = speed?.recommendedQuality || STREAM_QUALITY_TARGET.FHD_1080P;
  const preRanked = rankCandidates(list, targetQuality, new Map(), preferredAudioLanguage);

  const uniqueUrls = [];
  const seen = new Set();
  for (const stream of preRanked) {
    const url = getStreamUrl(stream);
    if (url && isHttpUrl(url) && !seen.has(url)) {
      seen.add(url);
      uniqueUrls.push(url);
      if (uniqueUrls.length >= MAX_PROBE_CANDIDATES) break;
    }
  }
  if (!uniqueUrls.length || typeof fetchImpl !== "function") {
    return preRanked;
  }

  const probes = new Map();
  const batches = [];
  for (let i = 0; i < uniqueUrls.length; i += MAX_CONCURRENT_PROBES) {
    batches.push(uniqueUrls.slice(i, i + MAX_CONCURRENT_PROBES));
  }
  for (const batch of batches) {
    const results = await Promise.all(
      batch.map((url) => probeSingle(url, fetchImpl, nowFn, SERVER_PROBE_TIMEOUT_MS))
    );
    results.forEach((probe) => probes.set(probe.url, probe));
  }
  return rankCandidates(list, targetQuality, probes, preferredAudioLanguage);
}

export function formatSpeedResultSummary(result) {
  if (!result) return "Not measured";
  const prefix = result.isLatencyOnlyFallback ? "~" : "";
  const quality = result.recommendedQuality?.label || "Auto";
  return `${prefix}${result.downloadMbps} Mbps · ${result.latencyMs}ms · ${quality}`;
}

export const SmartStreamSpeedDiagnoser = {
  STREAM_QUALITY_TARGET,
  getLastSpeedResult: () => lastSpeedResult,
  isDiagnosing: () => isDiagnosing,
  subscribe(listener) {
    if (typeof listener !== "function") return () => {};
    listeners.add(listener);
    return () => listeners.delete(listener);
  },
  resetCache() {
    lastSpeedResult = null;
    isDiagnosing = false;
    notifyListeners();
  },
  recommendedQualityForMbps,
  detectStreamQuality,
  isLowQualityRelease,
  isHevcStream,
  canDecodeHevc,
  matchesPreferredAudio,
  rankCandidates,
  diagnoseNetworkSpeed,
  rankFastestServers,
  formatSpeedResultSummary
};
