package com.auramovies.tv.ui.components

import com.auramovies.tv.ui.theme.AuramoviesTheme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items

@Composable
fun StreamsSkeletonList(
    modifier: Modifier = Modifier,
    showAddonLogo: Boolean = true,
    itemCount: Int = 6
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(AuramoviesTheme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(AuramoviesTheme.spacing.md),
        contentPadding = PaddingValues(vertical = AuramoviesTheme.spacing.sm)
    ) {
        items(itemCount) {
            StreamCardSkeleton(showAddonLogo = showAddonLogo, shimmerBrush = rememberShimmerBrush())
        }
    }
}

@Composable
fun StreamCardSkeleton(
    modifier: Modifier = Modifier,
    showAddonLogo: Boolean = true,
    shimmerBrush: Brush = rememberShimmerBrush()
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AuramoviesTheme.radii.xl))
            .background(AuramoviesTheme.colors.BackgroundElevated)
            .padding(AuramoviesTheme.spacing.lg)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AuramoviesTheme.spacing.lg),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(AuramoviesTheme.spacing.sm)
            ) {
                SkeletonBar(width = 180.dp, height = AuramoviesTheme.spacing.lg, brush = shimmerBrush, cornerRadius = 10.dp)
                SkeletonBar(width = 140.dp, height = AuramoviesTheme.spacing.md, brush = shimmerBrush, cornerRadius = 10.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(AuramoviesTheme.spacing.sm)) {
                    SkeletonBar(width = 64.dp, height = AuramoviesTheme.spacing.lg, brush = shimmerBrush, cornerRadius = 10.dp)
                    SkeletonBar(width = 52.dp, height = AuramoviesTheme.spacing.lg, brush = shimmerBrush, cornerRadius = 10.dp)
                }
            }

            if (showAddonLogo) {
                Column(
                    horizontalAlignment = Alignment.End
                ) {
                    Box(
                        modifier = Modifier
                            .size(AuramoviesTheme.spacing.xxl)
                            .clip(RoundedCornerShape(AuramoviesTheme.radii.sm))
                            .background(shimmerBrush)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    SkeletonBar(width = 64.dp, height = 10.dp, brush = shimmerBrush, cornerRadius = AuramoviesTheme.spacing.sm)
                }
            }
        }
    }
}

@Composable
fun MetaDetailsSkeleton(backdropAware: Boolean = false) {
    val shimmer = rememberSkeletonShimmer(backdropAware = backdropAware)
    val episodeCardColor = if (backdropAware) {
        AuramoviesTheme.colors.BackgroundCard.copy(alpha = 0.40f)
    } else {
        AuramoviesTheme.colors.BackgroundCard
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (backdropAware) Color.Transparent else AuramoviesTheme.colors.Background)
    ) {
        if (backdropAware) {
            BackdropLoadingScrim()
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                MetaHeroSkeleton(shimmer = shimmer)
            }

            item {
                SeasonTabsSkeleton(shimmer = shimmer)
            }

            item {
                EpisodesRowSkeleton(
                    shimmer = shimmer,
                    cardColor = episodeCardColor
                )
            }

            item {
                CastSectionSkeleton(shimmer = shimmer)
            }

            item {
                CompanyLogosSkeleton(titleWidth = 140.dp, shimmer = shimmer)
            }

            item {
                CompanyLogosSkeleton(titleWidth = 110.dp, shimmer = shimmer)
            }
        }
    }
}

@Composable
private fun BackdropLoadingScrim() {
    val backgroundColor = AuramoviesTheme.colors.Background

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor.copy(alpha = 0.20f))
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        backgroundColor.copy(alpha = 0.96f),
                        backgroundColor.copy(alpha = 0.84f),
                        backgroundColor.copy(alpha = 0.56f),
                        Color.Transparent
                    )
                )
            )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        backgroundColor.copy(alpha = 0.08f),
                        Color.Transparent,
                        backgroundColor.copy(alpha = 0.90f)
                    )
                )
            )
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(540.dp)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        backgroundColor.copy(alpha = 0.12f),
                        Color.Transparent,
                        backgroundColor.copy(alpha = 0.42f)
                    )
                )
            )
    )
}

@Composable
private fun MetaHeroSkeleton(shimmer: SkeletonShimmer) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(540.dp),
        verticalArrangement = Arrangement.Bottom
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = AuramoviesTheme.spacing.xxxl, end = AuramoviesTheme.spacing.xxxl, bottom = AuramoviesTheme.spacing.lg),
            verticalArrangement = Arrangement.Bottom
        ) {
            ShimmerBar(
                width = 0.4f,
                height = 100.dp,
                shimmer = shimmer,
                cornerRadius = AuramoviesTheme.spacing.md
            )

            Spacer(modifier = Modifier.height(AuramoviesTheme.spacing.lg))

            Row(
                horizontalArrangement = Arrangement.spacedBy(AuramoviesTheme.spacing.md),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ShimmerPill(width = 100.dp, height = AuramoviesTheme.spacing.xxxl, shimmer = shimmer)
                Box(
                    modifier = Modifier
                        .size(AuramoviesTheme.spacing.xxxl)
                        .clip(CircleShape)
                        .shimmerBackground(shimmer)
                )
            }

            Spacer(modifier = Modifier.height(AuramoviesTheme.spacing.lg))

            ShimmerBar(width = 0.5f, height = 14.dp, shimmer = shimmer, cornerRadius = 10.dp)
            Spacer(modifier = Modifier.height(10.dp))
            ShimmerBar(width = 0.6f, height = AuramoviesTheme.spacing.lg, shimmer = shimmer, cornerRadius = 10.dp)
            Spacer(modifier = Modifier.height(6.dp))
            ShimmerBar(width = 0.55f, height = AuramoviesTheme.spacing.lg, shimmer = shimmer, cornerRadius = 10.dp)

            Spacer(modifier = Modifier.height(AuramoviesTheme.spacing.md))

            Row(horizontalArrangement = Arrangement.spacedBy(AuramoviesTheme.spacing.md)) {
                ShimmerBar(width = 96.dp, height = 14.dp, shimmer = shimmer, cornerRadius = 10.dp)
                ShimmerBar(width = 72.dp, height = 14.dp, shimmer = shimmer, cornerRadius = 10.dp)
                ShimmerBar(width = 84.dp, height = 14.dp, shimmer = shimmer, cornerRadius = 10.dp)
                ShimmerBar(width = 64.dp, height = 14.dp, shimmer = shimmer, cornerRadius = 10.dp)
            }

            Spacer(modifier = Modifier.height(AuramoviesTheme.spacing.sm))

            Row(horizontalArrangement = Arrangement.spacedBy(AuramoviesTheme.spacing.md)) {
                ShimmerBar(width = 72.dp, height = AuramoviesTheme.spacing.md, shimmer = shimmer, cornerRadius = 10.dp)
                ShimmerBar(width = AuramoviesTheme.spacing.huge, height = AuramoviesTheme.spacing.md, shimmer = shimmer, cornerRadius = 10.dp)
            }
        }
    }
}

@Composable
private fun SeasonTabsSkeleton(shimmer: SkeletonShimmer) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = AuramoviesTheme.spacing.xxxl, vertical = AuramoviesTheme.spacing.xl),
        horizontalArrangement = Arrangement.spacedBy(AuramoviesTheme.spacing.md)
    ) {
        items(5) {
            ShimmerPill(width = 96.dp, height = 36.dp, shimmer = shimmer)
        }
    }
}

@Composable
private fun EpisodesRowSkeleton(
    shimmer: SkeletonShimmer,
    cardColor: Color
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = AuramoviesTheme.spacing.xxxl, vertical = AuramoviesTheme.spacing.lg),
        horizontalArrangement = Arrangement.spacedBy(AuramoviesTheme.spacing.lg)
    ) {
        items(5) {
            Column(
                modifier = Modifier
                    .width(280.dp)
                    .clip(RoundedCornerShape(AuramoviesTheme.radii.md))
                    .background(cardColor)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(158.dp)
                        .clip(RoundedCornerShape(topStart = AuramoviesTheme.spacing.md, topEnd = AuramoviesTheme.spacing.md))
                        .shimmerBackground(shimmer)
                )
                Column(modifier = Modifier.padding(AuramoviesTheme.spacing.md)) {
                    ShimmerBar(width = 160.dp, height = 14.dp, shimmer = shimmer, cornerRadius = 10.dp)
                    Spacer(modifier = Modifier.height(AuramoviesTheme.spacing.sm))
                    ShimmerBar(width = 120.dp, height = AuramoviesTheme.spacing.md, shimmer = shimmer, cornerRadius = 10.dp)
                }
            }
        }
    }
}

@Composable
private fun CastSectionSkeleton(shimmer: SkeletonShimmer) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 20.dp, bottom = AuramoviesTheme.spacing.sm)
    ) {
        Box(modifier = Modifier.padding(horizontal = AuramoviesTheme.spacing.xxxl)) {
            ShimmerBar(width = 120.dp, height = 20.dp, shimmer = shimmer, cornerRadius = 10.dp)
        }

        Spacer(modifier = Modifier.height(AuramoviesTheme.spacing.md))

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = AuramoviesTheme.spacing.xxxl, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(AuramoviesTheme.spacing.lg)
        ) {
            items(7) {
                Column(
                    modifier = Modifier.width(120.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .shimmerBackground(shimmer)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    ShimmerBar(width = 90.dp, height = AuramoviesTheme.spacing.md, shimmer = shimmer, cornerRadius = 10.dp)
                    Spacer(modifier = Modifier.height(6.dp))
                    ShimmerBar(width = 70.dp, height = 10.dp, shimmer = shimmer, cornerRadius = 10.dp)
                }
            }
        }
    }
}

@Composable
private fun CompanyLogosSkeleton(
    titleWidth: Dp,
    shimmer: SkeletonShimmer
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 20.dp, bottom = AuramoviesTheme.spacing.sm)
    ) {
        Box(modifier = Modifier.padding(horizontal = AuramoviesTheme.spacing.xxxl)) {
            ShimmerBar(width = titleWidth, height = 20.dp, shimmer = shimmer, cornerRadius = 10.dp)
        }

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = AuramoviesTheme.spacing.xxxl, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(AuramoviesTheme.spacing.md)
        ) {
            items(6) {
                Box(
                    modifier = Modifier
                        .width(140.dp)
                        .height(AuramoviesTheme.spacing.huge)
                        .clip(RoundedCornerShape(AuramoviesTheme.radii.md))
                        .shimmerBackground(shimmer)
                )
            }
        }
    }
}

@Composable
fun SkeletonBar(
    width: Dp,
    height: Dp,
    brush: Brush,
    cornerRadius: Dp = AuramoviesTheme.spacing.sm
) {
    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .clip(RoundedCornerShape(cornerRadius))
            .background(brush)
    )
}

@Composable
fun SkeletonBar(
    width: Float,
    height: Dp,
    brush: Brush,
    cornerRadius: Dp = AuramoviesTheme.spacing.sm
) {
    Box(
        modifier = Modifier
            .fillMaxWidth(width)
            .height(height)
            .clip(RoundedCornerShape(cornerRadius))
            .background(brush)
    )
}

@Composable
fun SkeletonPill(
    width: Dp,
    height: Dp,
    brush: Brush
) {
    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .clip(RoundedCornerShape(AuramoviesTheme.spacing.xxl))
            .background(brush)
    )
}

@Composable
private fun skeletonShimmerColors(backdropAware: Boolean): List<Color> =
    if (backdropAware) {
        listOf(
            AuramoviesTheme.colors.TextPrimary.copy(alpha = 0.08f),
            AuramoviesTheme.colors.TextPrimary.copy(alpha = 0.20f),
            AuramoviesTheme.colors.TextPrimary.copy(alpha = 0.08f)
        )
    } else {
        listOf(
            AuramoviesTheme.colors.SurfaceVariant.copy(alpha = 0.30f),
            AuramoviesTheme.colors.SurfaceVariant.copy(alpha = 0.60f),
            AuramoviesTheme.colors.SurfaceVariant.copy(alpha = 0.30f)
        )
    }

@Stable
class SkeletonShimmer internal constructor(
    private val colors: List<Color>,
    private val translate: State<Float>
) {
    val brush: Brush by derivedStateOf {
        val offset = translate.value
        Brush.linearGradient(
            colors = colors,
            start = Offset(offset - 1000f, 0f),
            end = Offset(offset, 0f)
        )
    }
}

@Composable
fun rememberSkeletonShimmer(backdropAware: Boolean = false): SkeletonShimmer {
    val colors = skeletonShimmerColors(backdropAware)
    val transition = rememberInfiniteTransition(label = "shimmer")
    val translate = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing)
        ),
        label = "shimmer_translate"
    )
    return remember(colors, translate) { SkeletonShimmer(colors, translate) }
}

fun Modifier.shimmerBackground(shimmer: SkeletonShimmer): Modifier =
    drawBehind { drawRect(shimmer.brush) }

@Composable
private fun ShimmerBar(
    width: Dp,
    height: Dp,
    shimmer: SkeletonShimmer,
    cornerRadius: Dp = AuramoviesTheme.spacing.sm
) {
    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .clip(RoundedCornerShape(cornerRadius))
            .shimmerBackground(shimmer)
    )
}

@Composable
private fun ShimmerBar(
    width: Float,
    height: Dp,
    shimmer: SkeletonShimmer,
    cornerRadius: Dp = AuramoviesTheme.spacing.sm
) {
    Box(
        modifier = Modifier
            .fillMaxWidth(width)
            .height(height)
            .clip(RoundedCornerShape(cornerRadius))
            .shimmerBackground(shimmer)
    )
}

@Composable
private fun ShimmerPill(
    width: Dp,
    height: Dp,
    shimmer: SkeletonShimmer
) {
    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .clip(RoundedCornerShape(AuramoviesTheme.spacing.xxl))
            .shimmerBackground(shimmer)
    )
}

@Composable
fun rememberShimmerBrush(backdropAware: Boolean = false): Brush {
    val shimmerColors = skeletonShimmerColors(backdropAware)
    val transition = rememberInfiniteTransition(label = "shimmer")
    val translate by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing)
        ),
        label = "shimmer_translate"
    )

    return Brush.linearGradient(
        colors = shimmerColors,
        start = Offset(translate - 1000f, 0f),
        end = Offset(translate, 0f)
    )
}
