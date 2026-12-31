import assert from "node:assert/strict";
import test from "node:test";
import {
  STREAM_QUALITY_TARGET,
  SmartStreamSpeedDiagnoser,
  detectStreamQuality,
  diagnoseNetworkSpeed,
  formatSpeedResultSummary,
  isLowQualityRelease,
  isHevcStream,
  matchesPreferredAudio,
  rankCandidates,
  rankFastestServers,
  recommendedQualityForMbps
} from "./smartStreamSpeedDiagnoser.js";

test("recommendedQualityForMbps maps speed tiers identically to Android TV", () => {
  assert.equal(recommendedQualityForMbps(50), STREAM_QUALITY_TARGET.UHD_4K);
  assert.equal(recommendedQualityForMbps(25), STREAM_QUALITY_TARGET.UHD_4K);
  assert.equal(recommendedQualityForMbps(12), STREAM_QUALITY_TARGET.FHD_1080P);
  assert.equal(recommendedQualityForMbps(8), STREAM_QUALITY_TARGET.FHD_1080P);
  assert.equal(recommendedQualityForMbps(4.5), STREAM_QUALITY_TARGET.HD_720P);
  assert.equal(recommendedQualityForMbps(1.2), STREAM_QUALITY_TARGET.SD_480P);
});

test("detectStreamQuality and isLowQualityRelease classify streams accurately", () => {
  assert.equal(
    detectStreamQuality({ title: "Movie.2026.2160p.WEB-DL.mkv" }),
    STREAM_QUALITY_TARGET.UHD_4K
  );
  assert.equal(
    detectStreamQuality({ name: "1080p FHD Stream" }),
    STREAM_QUALITY_TARGET.FHD_1080P
  );
  assert.equal(detectStreamQuality({ description: "720p HDRip" }), STREAM_QUALITY_TARGET.HD_720P);
  assert.equal(detectStreamQuality({ title: "480p DVDRip" }), STREAM_QUALITY_TARGET.SD_480P);
  assert.equal(detectStreamQuality({ title: "Unknown Stream" }), STREAM_QUALITY_TARGET.FHD_1080P);

  assert.equal(isLowQualityRelease({ title: "Movie.2026.HDCAM.mkv" }), true);
  assert.equal(isLowQualityRelease({ title: "Movie.2026.1080p.WEB-DL.mkv" }), false);
});

test("matchesPreferredAudio detects supported Indian and global language tags", () => {
  assert.equal(matchesPreferredAudio({ title: "Movie Hindi Dubbed 1080p" }, "hi"), true);
  assert.equal(matchesPreferredAudio({ title: "Movie Dual Audio 1080p" }, "hi"), true);
  assert.equal(matchesPreferredAudio({ title: "Movie English 1080p" }, "en"), true);
  assert.equal(matchesPreferredAudio({ title: "Movie Tamil 1080p" }, "ta"), true);
  assert.equal(matchesPreferredAudio({ title: "Movie English 1080p" }, "hi"), false);
  assert.equal(matchesPreferredAudio({ title: "Movie Hindi 1080p" }, "default"), false);
});

test("rankCandidates prioritizes playable, target quality, preferred audio, and fast reachable probes", () => {
  const cam = {
    url: "https://a.example/cam.mkv",
    title: "Movie 1080p HDCAM Hindi"
  };
  const slow4k = {
    url: "https://b.example/4k.mkv",
    title: "Movie 2160p WEB-DL English"
  };
  const fast1080Hi = {
    url: "https://c.example/1080.mkv",
    title: "Movie 1080p WEB-DL Hindi",
    debridCacheStatus: { state: "CACHED" }
  };
  const dead1080Hi = {
    url: "https://d.example/dead.mkv",
    title: "Movie 1080p WEB-DL Hindi",
    debridCacheStatus: { state: "CACHED" }
  };

  const probes = new Map([
    ["https://a.example/cam.mkv", { reachable: true, statusCode: 200, latencyMs: 50 }],
    ["https://b.example/4k.mkv", { reachable: true, statusCode: 200, latencyMs: 900 }],
    ["https://c.example/1080.mkv", { reachable: true, statusCode: 200, latencyMs: 45 }],
    ["https://d.example/dead.mkv", { reachable: false, statusCode: 503, latencyMs: 1500 }]
  ]);

  const ranked = rankCandidates(
    [cam, dead1080Hi, slow4k, fast1080Hi],
    STREAM_QUALITY_TARGET.FHD_1080P,
    probes,
    "hi"
  );
  assert.equal(ranked[0], fast1080Hi);
  assert.equal(ranked[ranked.length - 1], dead1080Hi);
});

test("diagnoseNetworkSpeed measures speed, caches result, and falls back to latency", async () => {
  SmartStreamSpeedDiagnoser.resetCache();
  let t = 1000;
  const fakeNow = () => t;
  const fakeFetch = async () => {
    t += 50;
    return {
      status: 200,
      async arrayBuffer() {
        t += 100;
        return new ArrayBuffer(262_144);
      }
    };
  };

  const first = await diagnoseNetworkSpeed({ forceRefresh: true, fetchImpl: fakeFetch, nowFn: fakeNow });
  assert.ok(first);
  assert.equal(first.isLatencyOnlyFallback, false);
  assert.equal(first.recommendedQuality, STREAM_QUALITY_TARGET.FHD_1080P);
  assert.ok(formatSpeedResultSummary(first).includes("Mbps"));

  // Cached call should not re-fetch within TTL.
  let fetchCount = 0;
  const cached = await diagnoseNetworkSpeed({
    forceRefresh: false,
    fetchImpl: async () => {
      fetchCount += 1;
      throw new Error("should not run");
    },
    nowFn: () => 2000
  });
  assert.equal(fetchCount, 0);
  assert.equal(cached, first);

  // Latency fallback when speed endpoint fails.
  const fallback = await diagnoseNetworkSpeed({
    forceRefresh: true,
    fetchImpl: async (url) => {
      if (url.includes("cloudflare")) throw new Error("blocked");
      t += 40;
      return { status: 204 };
    },
    nowFn: fakeNow
  });
  assert.ok(fallback);
  assert.equal(fallback.isLatencyOnlyFallback, true);
  assert.equal(fallback.recommendedQuality, STREAM_QUALITY_TARGET.UHD_4K);
});

test("rankCandidates penalizes HEVC streams when device cannot decode HEVC", () => {
  const hevc4k = { url: "https://a.example/4k.mkv", title: "Movie 2160p HEVC x265 Hindi" };
  const h264 = { url: "https://b.example/1080.mp4", title: "Movie 1080p x264 Hindi" };
  assert.equal(isHevcStream(hevc4k), true);
  assert.equal(isHevcStream(h264), false);

  const ranked = rankCandidates(
    [hevc4k, h264],
    STREAM_QUALITY_TARGET.UHD_4K,
    new Map(),
    "hi",
    { hevcSupported: false }
  );
  assert.equal(ranked[0], h264);
});

test("rankFastestServers probes up to 5 candidates concurrently", async () => {
  SmartStreamSpeedDiagnoser.resetCache();
  const probedUrls = [];
  const streams = [
    { url: "https://slow.example/1.mkv", title: "1080p Movie" },
    { url: "https://fast.example/2.mkv", title: "1080p Movie" }
  ];
  const ranked = await rankFastestServers(streams, {
    skipSpeedDiagnosis: true,
    preferredAudioLanguage: "en",
    fetchImpl: async (url) => {
      probedUrls.push(url);
      return { status: 200 };
    },
    nowFn: (() => {
      let tick = 0;
      return () => {
        tick += 50;
        return tick;
      };
    })()
  });
  assert.equal(probedUrls.length, 2);
  assert.equal(ranked.length, 2);
});
