package com.auramovies.tv.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class AuramoviesRadiusTokens(
    val none: Dp,
    val xxs: Dp,
    val xs: Dp,
    val sm: Dp,
    val md: Dp,
    val lg: Dp,
    val xl: Dp,
    val xxl: Dp,
    val panel: Dp,
    val full: Dp
)

@Immutable
data class AuramoviesShapeTokens(
    val posterCard: Shape,
    val backdropCard: Shape,
    val collectionCard: Shape,
    val button: Shape,
    val iconButton: Shape,
    val chip: Shape,
    val badge: Shape,
    val dialog: Shape,
    val sidePanel: Shape,
    val sidebar: Shape,
    val navItem: Shape,
    val progress: Shape,
    val slider: Shape,
    val field: Shape,
    val menu: Shape,
    val circle: Shape
)

object AuramoviesRadii {
    val tokens = AuramoviesRadiusTokens(
        none = 0.dp,
        xxs = 2.dp,
        xs = 4.dp,
        sm = 8.dp,
        md = 12.dp,
        lg = 14.dp,
        xl = 16.dp,
        xxl = 20.dp,
        panel = 28.dp,
        full = 999.dp
    )
}

object AuramoviesShapes {
    val tokens = AuramoviesShapeTokens(
        posterCard = RoundedCornerShape(AuramoviesRadii.tokens.md),
        backdropCard = RoundedCornerShape(AuramoviesRadii.tokens.xl),
        collectionCard = RoundedCornerShape(AuramoviesRadii.tokens.xl),
        button = RoundedCornerShape(AuramoviesRadii.tokens.md),
        iconButton = RoundedCornerShape(AuramoviesRadii.tokens.md),
        chip = RoundedCornerShape(AuramoviesRadii.tokens.full),
        badge = RoundedCornerShape(AuramoviesRadii.tokens.xs),
        dialog = RoundedCornerShape(AuramoviesRadii.tokens.xl),
        sidePanel = RoundedCornerShape(AuramoviesRadii.tokens.xxl),
        sidebar = RoundedCornerShape(30.dp),
        navItem = RoundedCornerShape(AuramoviesRadii.tokens.full),
        progress = RoundedCornerShape(AuramoviesRadii.tokens.xxs),
        slider = RoundedCornerShape(AuramoviesRadii.tokens.full),
        field = RoundedCornerShape(AuramoviesRadii.tokens.md),
        menu = RoundedCornerShape(AuramoviesRadii.tokens.lg),
        circle = CircleShape
    )
}
