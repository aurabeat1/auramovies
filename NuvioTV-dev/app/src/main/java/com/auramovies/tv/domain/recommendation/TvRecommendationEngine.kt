package com.auramovies.tv.domain.recommendation

import com.auramovies.tv.domain.model.CatalogRow
import com.auramovies.tv.domain.model.ContentType
import com.auramovies.tv.domain.model.MetaPreview
import com.auramovies.tv.ui.screens.home.ContinueWatchingItem
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min

/**
 * Always-enabled, multi-signal Recommendation Engine for AuraMovies Android TV.
 *
 * - Processes the full viewing history passed in (zero arbitrary count or time cutoff).
 * - Uses genre similarity, franchise root matching (capped at <= 3 per franchise to prevent
 *   one franchise from dominating), title/description keyword similarity, IMDb rating,
 *   repeat-watch weighting, and a recency floor of 0.65 so older history stays influential.
 * - Enriches history items lacking genre metadata from the loaded catalog pool.
 * - Surfaces `Latest Releases (<year>)` and `Upcoming (Theatrical / TBA)` honestly from
 *   real catalog metadata in both Personalized Mode and Discovery Mode.
 */
object TvRecommendationEngine {
    const val ADDON_ID = "auramovies.recommendations"
    const val ADDON_NAME = "AuraMovies Recommendations"
    const val ADDON_BASE_URL = "local://recommendations"

    private const val MAX_ITEMS_PER_ROW = 24
    private const val MAX_PER_FRANCHISE = 3
    private const val DAY_MS = 86_400_000.0
    private val YEAR_REGEX = Regex("""^\d{4}""")

    private val STOP_WORDS = setOf(
        "the", "and", "for", "with", "from", "into", "that", "this", "their", "about",
        "part", "movie", "series", "story", "world", "after", "before", "over", "under",
        "when", "where", "which", "while", "your", "have", "been", "were", "will"
    )

    private val FRANCHISE_NOISE_REGEX = Regex(
        """\b(part|chapter|volume|vol|season|ii|iii|iv|v|\d+)\b"""
    )

    private data class NormalizedHistoryEntry(
        val id: String,
        val typeKey: String,
        val title: String,
        val genres: List<String>,
        val description: String,
        val lastWatchedMs: Long,
        val watchCount: Int = 1
    )

    fun buildRecommendedRows(
        catalogRows: List<CatalogRow>,
        history: List<ContinueWatchingItem>,
        nowMs: Long = System.currentTimeMillis()
    ): List<CatalogRow> {
        val realRows = catalogRows.filterNot { it.addonId == ADDON_ID }
        if (realRows.isEmpty()) return emptyList()

        val poolMap = LinkedHashMap<String, MetaPreview>()
        val poolById = HashMap<String, MetaPreview>()
        for (row in realRows) {
            for (item in row.items) {
                val id = item.id.trim()
                if (id.isEmpty() || id.startsWith("__placeholder_")) continue
                val key = "${normalizeType(item.apiType)}:$id"
                if (key !in poolMap) {
                    poolMap[key] = item
                }
                if (id !in poolById) {
                    poolById[id] = item
                }
            }
        }
        val pool = poolMap.values.toList()
        if (pool.isEmpty()) return emptyList()

        val out = ArrayList<CatalogRow>(4)
        val normalizedHistory = normalizeHistory(history, poolById, nowMs)

        if (normalizedHistory.isNotEmpty()) {
            val watchedKeys = normalizedHistory.map { "${it.typeKey}:${it.id}" }.toHashSet()
            val genreScores = HashMap<String, Double>()
            val franchiseScores = HashMap<String, Double>()
            val keywordScores = HashMap<String, Double>()

            for (entry in normalizedHistory) {
                val ageDays = max(0.0, (nowMs - entry.lastWatchedMs) / DAY_MS)
                val recency = max(0.65, 1.0 - ageDays / 1800.0)
                val repeats = 1.0 + (ln(1.0 + max(0, entry.watchCount - 1).toDouble()) / ln(2.0)) * 0.85
                val weight = recency * repeats

                for (genre in entry.genres) {
                    val g = genre.trim().lowercase()
                    if (g.isNotEmpty()) {
                        genreScores[g] = (genreScores[g] ?: 0.0) + weight
                    }
                }
                val root = franchiseRoot(entry.title)
                if (root.length >= 3) {
                    franchiseScores[root] = (franchiseScores[root] ?: 0.0) + weight
                }
                for (kw in tokenize("${entry.title} ${entry.description}")) {
                    keywordScores[kw] = (keywordScores[kw] ?: 0.0) + weight * 0.45
                }
            }

            val scored = pool
                .asSequence()
                .filter { "${normalizeType(it.apiType)}:${it.id.trim()}" !in watchedKeys }
                .map { item ->
                    var score = 0.0
                    for (genre in item.genres) {
                        val g = genre.trim().lowercase()
                        if (g.isNotEmpty()) {
                            score += (genreScores[g] ?: 0.0) * 3.0
                        }
                    }
                    val root = franchiseRoot(item.name)
                    if (root.length >= 3) {
                        score += min(franchiseScores[root] ?: 0.0, 2.5) * 1.8
                    }
                    for (kw in tokenize("${item.name} ${item.description.orEmpty()}")) {
                        score += min(keywordScores[kw] ?: 0.0, 1.5) * 1.4
                    }
                    val rating = item.imdbRating?.toDouble() ?: 0.0
                    if (rating > 0.0) {
                        score += (rating / 10.0) * 1.1
                    }
                    item to score
                }
                .filter { (_, score) -> score > 0.25 }
                .sortedByDescending { (_, score) -> score }
                .toList()

            val franchiseCounts = HashMap<String, Int>()
            val recommended = ArrayList<MetaPreview>(MAX_ITEMS_PER_ROW)
            for ((item, _) in scored) {
                val root = franchiseRoot(item.name)
                if (root.length >= 3) {
                    val count = franchiseCounts[root] ?: 0
                    if (count >= MAX_PER_FRANCHISE) continue
                    franchiseCounts[root] = count + 1
                }
                recommended.add(item)
                if (recommended.size >= MAX_ITEMS_PER_ROW) break
            }

            if (recommended.isNotEmpty()) {
                out.add(
                    syntheticRow(
                        catalogId = "recommended-for-you",
                        catalogName = "Recommended For You",
                        items = recommended
                    )
                )
            }

            val anchor = normalizedHistory.maxByOrNull { it.lastWatchedMs }
            if (anchor != null && anchor.title.isNotBlank()) {
                val anchorGenres = anchor.genres.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toSet()
                val anchorRoot = franchiseRoot(anchor.title)
                val anchorKeywords = tokenize("${anchor.title} ${anchor.description}")

                val similar = pool
                    .asSequence()
                    .filter { it.id.trim() != anchor.id }
                    .filter { "${normalizeType(it.apiType)}:${it.id.trim()}" !in watchedKeys }
                    .mapNotNull { item ->
                        var score = 0.0
                        if (anchorGenres.isNotEmpty()) {
                            val overlap = item.genres.count { it.trim().lowercase() in anchorGenres }
                            score += overlap * 3.0
                        }
                        val itemRoot = franchiseRoot(item.name)
                        if (anchorRoot.length >= 3 && itemRoot == anchorRoot) {
                            score += 2.5
                        }
                        if (anchorKeywords.isNotEmpty()) {
                            val kwOverlap = tokenize("${item.name} ${item.description.orEmpty()}")
                                .count { it in anchorKeywords }
                            score += min(kwOverlap, 4) * 1.1
                        }
                        if (score <= 0.0) null else item to (score + (item.imdbRating?.toDouble() ?: 0.0) * 0.08)
                    }
                    .sortedByDescending { it.second }
                    .map { it.first }
                    .take(MAX_ITEMS_PER_ROW)
                    .toList()

                if (similar.size >= 3) {
                    out.add(
                        syntheticRow(
                            catalogId = "because-you-watched",
                            catalogName = "Because You Watched ${anchor.title}",
                            items = similar
                        )
                    )
                }
            }
        }

        // Latest Releases (<year>) & Upcoming (Theatrical / TBA) — honest metadata only
        val dated = pool
            .mapNotNull { item ->
                val key = releaseKey(item)
                if (key.isEmpty()) null else item to key
            }
            .sortedByDescending { it.second }

        val latestYear = dated.firstOrNull()?.second?.take(4).orEmpty()
        if (latestYear.length == 4) {
            val latestItems = dated
                .filter { it.second.startsWith(latestYear) }
                .map { it.first }
                .take(MAX_ITEMS_PER_ROW)
            if (latestItems.isNotEmpty()) {
                out.add(
                    syntheticRow(
                        catalogId = "latest-releases",
                        catalogName = "Latest Releases ($latestYear)",
                        items = latestItems
                    )
                )
            }

            val upcomingTba = pool
                .filter { item ->
                    item.released.isNullOrBlank() &&
                        item.releaseInfo.orEmpty().trim().take(4) == latestYear
                }
                .take(MAX_ITEMS_PER_ROW)
            if (upcomingTba.isNotEmpty()) {
                out.add(
                    syntheticRow(
                        catalogId = "upcoming-tba",
                        catalogName = "Upcoming (Theatrical / TBA)",
                        items = upcomingTba
                    )
                )
            }
        }

        return out
    }

    fun prependRecommendedRows(
        displayRows: List<CatalogRow>,
        history: List<ContinueWatchingItem>,
        nowMs: Long = System.currentTimeMillis()
    ): List<CatalogRow> {
        val realRows = displayRows.filterNot { it.addonId == ADDON_ID }
        val recommended = buildRecommendedRows(realRows, history, nowMs)
        return if (recommended.isEmpty()) realRows else recommended + realRows
    }

    private fun syntheticRow(
        catalogId: String,
        catalogName: String,
        items: List<MetaPreview>
    ): CatalogRow {
        val primaryType = items.firstOrNull()?.type ?: ContentType.MOVIE
        return CatalogRow(
            addonId = ADDON_ID,
            addonName = ADDON_NAME,
            addonBaseUrl = ADDON_BASE_URL,
            catalogId = catalogId,
            catalogName = catalogName,
            type = primaryType,
            rawType = primaryType.toApiString(),
            items = items,
            isLoading = false,
            hasMore = false,
            currentPage = 0,
            supportsSkip = false,
            skipStep = 0,
            nextSkip = 0
        )
    }

    private fun normalizeHistory(
        history: List<ContinueWatchingItem>,
        poolById: Map<String, MetaPreview>,
        nowMs: Long
    ): List<NormalizedHistoryEntry> {
        val byKey = LinkedHashMap<String, NormalizedHistoryEntry>()
        for (item in history) {
            val raw = when (item) {
                is ContinueWatchingItem.InProgress -> {
                    val p = item.progress
                    val id = p.contentId.trim()
                    if (id.isEmpty()) continue
                    val meta = poolById[id]
                    val genres = item.genres.ifEmpty { meta?.genres.orEmpty() }
                    val description = item.episodeDescription.orEmpty().ifBlank { meta?.description.orEmpty() }
                    NormalizedHistoryEntry(
                        id = id,
                        typeKey = normalizeType(p.contentType),
                        title = p.name.ifBlank { meta?.name.orEmpty() },
                        genres = genres,
                        description = description,
                        lastWatchedMs = if (p.lastWatched > 0L) p.lastWatched else nowMs
                    )
                }
                is ContinueWatchingItem.NextUp -> {
                    val info = item.info
                    val id = info.contentId.trim()
                    if (id.isEmpty()) continue
                    val meta = poolById[id]
                    val genres = info.genres.ifEmpty { meta?.genres.orEmpty() }
                    val description = info.episodeDescription.orEmpty().ifBlank { meta?.description.orEmpty() }
                    NormalizedHistoryEntry(
                        id = id,
                        typeKey = normalizeType(info.contentType),
                        title = info.name.ifBlank { meta?.name.orEmpty() },
                        genres = genres,
                        description = description,
                        lastWatchedMs = if (info.lastWatched > 0L) info.lastWatched else nowMs
                    )
                }
            }
            val dedupeKey = "${raw.typeKey}:${raw.id}"
            val existing = byKey[dedupeKey]
            if (existing == null) {
                byKey[dedupeKey] = raw
            } else {
                byKey[dedupeKey] = existing.copy(
                    title = existing.title.ifBlank { raw.title },
                    genres = existing.genres.ifEmpty { raw.genres },
                    description = existing.description.ifBlank { raw.description },
                    lastWatchedMs = max(existing.lastWatchedMs, raw.lastWatchedMs),
                    watchCount = existing.watchCount + 1
                )
            }
        }
        return byKey.values.toList()
    }

    private fun normalizeType(raw: String?): String {
        val value = raw.orEmpty().trim().lowercase()
        return if (value == "tv" || value == "series" || value == "show") "series" else "movie"
    }

    private fun releaseKey(item: MetaPreview): String {
        val released = item.released.orEmpty().trim()
        if (released.length >= 4 && YEAR_REGEX.containsMatchIn(released)) {
            return released.take(10)
        }
        val info = item.releaseInfo.orEmpty().trim()
        if (info.length >= 4 && YEAR_REGEX.containsMatchIn(info)) {
            return info.take(4)
        }
        return ""
    }

    private fun tokenize(text: String): Set<String> {
        if (text.isBlank()) return emptySet()
        val out = HashSet<String>()
        for (raw in text.lowercase().split(Regex("[^a-z0-9]+"))) {
            if (raw.length >= 4 && raw !in STOP_WORDS) {
                out.add(raw)
            }
        }
        return out
    }

    private fun franchiseRoot(title: String): String {
        if (title.isBlank()) return ""
        return title
            .lowercase()
            .split(':', '-', '\u2013', '\u2014')[0]
            .replace(FRANCHISE_NOISE_REGEX, "")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }
}
