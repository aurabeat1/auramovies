package com.auramovies.app.features.streams

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SmartStreamSpeedDiagnoserTest {

    @Test
    fun mapsDownloadSpeedToQualityTarget() {
        assertEquals(StreamQualityTarget.UHD_4K, SmartStreamSpeedDiagnoser.recommendedQualityForMbps(35.0))
        assertEquals(StreamQualityTarget.UHD_4K, SmartStreamSpeedDiagnoser.recommendedQualityForMbps(25.0))
        assertEquals(StreamQualityTarget.FHD_1080P, SmartStreamSpeedDiagnoser.recommendedQualityForMbps(15.0))
        assertEquals(StreamQualityTarget.FHD_1080P, SmartStreamSpeedDiagnoser.recommendedQualityForMbps(8.0))
        assertEquals(StreamQualityTarget.HD_720P, SmartStreamSpeedDiagnoser.recommendedQualityForMbps(5.0))
        assertEquals(StreamQualityTarget.HD_720P, SmartStreamSpeedDiagnoser.recommendedQualityForMbps(3.0))
        assertEquals(StreamQualityTarget.SD_480P, SmartStreamSpeedDiagnoser.recommendedQualityForMbps(1.8))
    }

    @Test
    fun detectsStreamQualityFromMetadata() {
        assertEquals(
            StreamQualityTarget.UHD_4K,
            SmartStreamSpeedDiagnoser.detectStreamQuality(stream("4K UHD HDR", "https://example.com/a.mp4")),
        )
        assertEquals(
            StreamQualityTarget.FHD_1080P,
            SmartStreamSpeedDiagnoser.detectStreamQuality(stream("WEB-DL 1080p", "https://example.com/b.mp4")),
        )
        assertEquals(
            StreamQualityTarget.HD_720P,
            SmartStreamSpeedDiagnoser.detectStreamQuality(stream("Movie 720p", "https://example.com/c.mp4")),
        )
        assertEquals(
            StreamQualityTarget.SD_480P,
            SmartStreamSpeedDiagnoser.detectStreamQuality(stream("DVDRip 480p", "https://example.com/d.mp4")),
        )
    }

    @Test
    fun ranksFastestReachableMatchingServerFirst() {
        val slow = stream("Movie 1080p Slow", "https://slow.example.com/video.mp4")
        val fast = stream("Movie 1080p Fast", "https://fast.example.com/video.mp4")
        val dead = stream("Movie 1080p Dead", "https://dead.example.com/video.mp4")
        val cam = stream("Movie 1080p HDCAM", "https://cam.example.com/video.mp4")

        val probes = mapOf(
            "https://slow.example.com/video.mp4" to ServerProbeResult("https://slow.example.com/video.mp4", true, 200, 1200L),
            "https://fast.example.com/video.mp4" to ServerProbeResult("https://fast.example.com/video.mp4", true, 200, 80L),
            "https://dead.example.com/video.mp4" to ServerProbeResult("https://dead.example.com/video.mp4", false, 404, 150L),
            "https://cam.example.com/video.mp4" to ServerProbeResult("https://cam.example.com/video.mp4", true, 200, 40L),
        )

        val ranked = SmartStreamSpeedDiagnoser.rankCandidates(
            candidates = listOf(slow, dead, cam, fast),
            targetQuality = StreamQualityTarget.FHD_1080P,
            probesByUrl = probes,
        )

        assertEquals(fast.url, ranked.first().url)
        assertEquals(slow.url, ranked[1].url)
        assertFalse(SmartStreamSpeedDiagnoser.isLowQualityRelease(fast))
        assertTrue(SmartStreamSpeedDiagnoser.isLowQualityRelease(cam))
    }

    @Test
    fun smartAutoPlaySelectorReturnsAllAutoPlayableCandidates() {
        val a = stream("1080p A", "https://a.example.com/1.mp4")
        val b = stream("720p B", "https://b.example.com/2.mp4")
        val eval = StreamAutoPlaySelector.evaluateAutoPlayStream(
            streams = listOf(a, b),
            mode = StreamAutoPlayMode.SMART_BEST_SERVER,
            regexPattern = "",
            source = StreamAutoPlaySource.ALL_SOURCES,
            installedAddonNames = setOf("TestAddon"),
            selectedAddons = emptySet(),
            selectedPlugins = emptySet(),
        )
        assertEquals(2, eval.readyStreams.size)
        assertEquals(a, eval.stream)
    }

    private fun stream(label: String, url: String) = StreamItem(
        name = label,
        url = url,
        addonName = "TestAddon",
        addonId = "addon:test",
    )
}
