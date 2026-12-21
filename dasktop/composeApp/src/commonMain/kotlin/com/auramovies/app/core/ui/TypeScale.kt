package com.auramovies.app.core.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight

data class AuramoviesTypeScale(
    val labelXs: TextStyle,
    val labelSm: TextStyle,
    val bodySm: TextStyle,
    val bodyMd: TextStyle,
    val bodyLg: TextStyle,
    val titleSm: TextStyle,
    val titleMd: TextStyle,
    val titleLg: TextStyle,
    val displaySm: TextStyle,
    val displayMd: TextStyle,
)

internal val LocalAuramoviesTypeScale = staticCompositionLocalOf {
    AuramoviesTypeScale(
        labelXs = TextStyle(fontSize = AuramoviesTokens.Type.labelXs, lineHeight = AuramoviesTokens.LineHeight.labelXs, fontWeight = FontWeight.Medium),
        labelSm = TextStyle(fontSize = AuramoviesTokens.Type.labelSm, lineHeight = AuramoviesTokens.LineHeight.labelSm, fontWeight = FontWeight.Medium),
        bodySm = TextStyle(fontSize = AuramoviesTokens.Type.bodySm, lineHeight = AuramoviesTokens.LineHeight.bodySm, fontWeight = FontWeight.Normal),
        bodyMd = TextStyle(fontSize = AuramoviesTokens.Type.bodyMd, lineHeight = AuramoviesTokens.LineHeight.bodyMd, fontWeight = FontWeight.Normal),
        bodyLg = TextStyle(fontSize = AuramoviesTokens.Type.bodyLg, lineHeight = AuramoviesTokens.LineHeight.bodyLg, fontWeight = FontWeight.Medium),
        titleSm = TextStyle(fontSize = AuramoviesTokens.Type.titleSm, lineHeight = AuramoviesTokens.LineHeight.titleSm, fontWeight = FontWeight.Bold),
        titleMd = TextStyle(fontSize = AuramoviesTokens.Type.titleMd, lineHeight = AuramoviesTokens.LineHeight.titleMd, fontWeight = FontWeight.Bold),
        titleLg = TextStyle(fontSize = AuramoviesTokens.Type.titleLg, lineHeight = AuramoviesTokens.LineHeight.titleLg, fontWeight = FontWeight.Bold),
        displaySm = TextStyle(fontSize = AuramoviesTokens.Type.displaySm, lineHeight = AuramoviesTokens.LineHeight.displaySm, fontWeight = FontWeight.ExtraBold),
        displayMd = TextStyle(fontSize = AuramoviesTokens.Type.displayMd, lineHeight = AuramoviesTokens.LineHeight.displayMd, fontWeight = FontWeight.ExtraBold),
    )
}

val MaterialTheme.auramoviesTypeScale: AuramoviesTypeScale
    @Composable
    get() = LocalAuramoviesTypeScale.current
