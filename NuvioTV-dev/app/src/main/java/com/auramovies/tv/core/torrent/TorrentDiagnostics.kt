package com.auramovies.tv.core.torrent

import com.nuvio.engine.NuvioEngineStats as AuramoviesEngineStats
import com.nuvio.engine.NuvioStreamStats as AuramoviesStreamStats

internal const val TorrentDiagnosticTag = "AuramoviesP2PDiag"

internal fun diagnosticId(value: String?): String =
    value?.trim()?.take(12)?.ifBlank { "none" } ?: "none"

internal fun diagnosticMessage(value: String?): String =
    value?.replace('\n', ' ')?.replace('\r', ' ')?.take(160) ?: "none"

internal fun AuramoviesEngineStats.diagnosticSummary(): String =
    "http=$activeHttpRequests pendingReads=$pendingPieceReads " +
        "peers=$connectedPeers seeds=$connectedSeeds known=$knownPeers " +
        "downloading=$downloadingPeers downBps=$downloadRateBytesPerSecond " +
        "upBps=$uploadRateBytesPerSecond payloadDown=$totalPayloadDownloadBytes " +
        "activeTorrents=$activeTorrents activeStreams=$activeStreams " +
        "diskUsed=$diskCacheUsedBytes diskProtected=$diskCacheProtectedBytes"

internal fun AuramoviesStreamStats?.diagnosticSummary(): String =
    if (this == null) {
        "route=none"
    } else {
        "contiguous=$contiguousReadyBytes verified=$verifiedFileBytes delivered=$deliveredBytes " +
            "demands=$activeDemands scheduledPieces=$scheduledPieces blockingPieces=$blockingPieces"
    }
