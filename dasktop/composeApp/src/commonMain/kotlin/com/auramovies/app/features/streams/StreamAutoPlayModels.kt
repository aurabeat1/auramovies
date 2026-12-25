package com.auramovies.app.features.streams

enum class StreamAutoPlayMode {
    MANUAL,
    FIRST_STREAM,
    REGEX_MATCH,
    SMART_BEST_SERVER,
}

enum class StreamAutoPlaySource {
    ALL_SOURCES,
    INSTALLED_ADDONS_ONLY,
    ENABLED_PLUGINS_ONLY,
}

enum class StreamQualityTarget(val resolutionRank: Int) {
    AUTO(0),
    UHD_4K(2160),
    FHD_1080P(1080),
    HD_720P(720),
    SD_480P(480),
}
