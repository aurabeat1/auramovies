package com.auramovies.app.features.player

import auramovies.composeapp.generated.resources.Res
import auramovies.composeapp.generated.resources.player_error_source_invalid_content
import auramovies.composeapp.generated.resources.player_error_stream_blocked
import auramovies.composeapp.generated.resources.player_error_stream_expired
import auramovies.composeapp.generated.resources.player_error_stream_rate_limited
import auramovies.composeapp.generated.resources.player_error_stream_removed
import auramovies.composeapp.generated.resources.player_error_stream_unavailable
import auramovies.composeapp.generated.resources.player_error_unsupported_format
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString

/** A plain-language reason for an HTTP status, shown with the technical error. */
internal fun httpStatusExplanation(code: Int): StringResource? = when (code) {
    401, 410 -> Res.string.player_error_stream_expired
    404 -> Res.string.player_error_stream_removed
    429 -> Res.string.player_error_stream_rate_limited
    in 500..599 -> Res.string.player_error_stream_unavailable
    in 400..499 -> Res.string.player_error_stream_blocked
    else -> null
}

internal suspend fun httpStatusExplanationText(code: Int): String =
    httpStatusExplanation(code)?.let { getString(it) }.orEmpty()

/** The reason shown above an mpv error that carries no HTTP status. */
internal suspend fun mpvNonHttpExplanationText(fileError: String?, logLine: String?): String {
    val raw = when (mpvNonHttpExplanationKind(fileError, logLine)) {
        MpvNonHttpExplanationKind.InvalidContent ->
            getString(Res.string.player_error_source_invalid_content, "")
        MpvNonHttpExplanationKind.UnsupportedFormat ->
            getString(Res.string.player_error_unsupported_format, "")
        MpvNonHttpExplanationKind.OpenFailed ->
            getString(Res.string.player_error_stream_unavailable)
    }
    return raw.trim().removeSuffix("[]").trim()
}
