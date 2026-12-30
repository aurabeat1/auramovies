package com.auramovies.tv.data.mapper

import com.auramovies.tv.data.remote.dto.MetaPreviewDto
import com.auramovies.tv.domain.model.ContentType
import com.auramovies.tv.domain.model.MetaPreview
import com.auramovies.tv.domain.model.PosterShape

fun MetaPreviewDto.toDomainOrNull(catalogType: String, sourceAddonBaseUrl: String? = null): MetaPreview? {
    val resolvedId = id?.takeIf { it.isNotBlank() } ?: return null
    val resolvedName = name?.takeIf { it.isNotBlank() } ?: return null
    val resolvedType = type?.takeIf { it.isNotBlank() } ?: catalogType
    val cleanedRawPoster = poster?.trim()?.takeIf { it.isNotEmpty() }?.let { url ->
        if (url.startsWith("http://", ignoreCase = true)) "https://" + url.substring(7) else url
    }
    val resolvedPoster = cleanedRawPoster
        ?: if (resolvedId.startsWith("tt", ignoreCase = true) && resolvedId.length > 2 && resolvedId[2].isDigit()) {
            "https://images.metahub.space/poster/small/$resolvedId/img"
        } else {
            null
        }
    return MetaPreview(
        id = resolvedId,
        type = ContentType.fromString(resolvedType),
        rawType = resolvedType,
        name = resolvedName,
        poster = resolvedPoster,
        posterShape = PosterShape.fromString(posterShape),
        background = background,
        logo = logo,
        description = description,
        releaseInfo = releaseInfo,
        imdbRating = imdbRating?.toFloatOrNull(),
        genres = genres ?: emptyList(),
        runtime = runtime,
        status = status?.trim()?.takeIf { it.isNotBlank() },
        released = released,
        country = country,
        imdbId = imdbId,
        slug = slug,
        landscapePoster = landscapePoster,
        rawPosterUrl = rawPosterUrl?.trim()?.takeIf { it.isNotEmpty() } ?: cleanedRawPoster,
        director = coerceStringList(director),
        writer = coerceStringList(writer).ifEmpty { coerceStringList(writers) },
        links = links?.mapNotNull { it.toDomain() } ?: emptyList(),
        behaviorHints = mapBehaviorHints(behaviorHints),
        trailers = mapTrailers(trailers, trailerStreams),
        trailerYtIds = collectTrailerYtIds(trailers, trailerStreams),
        trailerUrls = collectTrailerUrls(trailers, trailerStreams),
        sourceAddonBaseUrl = sourceAddonBaseUrl
    )
}
