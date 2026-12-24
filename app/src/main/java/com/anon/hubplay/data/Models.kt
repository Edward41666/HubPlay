package com.anon.hubplay.data

enum class MediaCategory(val label: String) {
    MOVIES("Filmes"),
    SERIES("Séries"),
    ANIME("Anime"),
    MANGA("Mangá/Manhwa");

    companion object {
        fun from(raw: String?): MediaCategory =
            entries.firstOrNull { it.name == raw } ?: MOVIES
    }
}

enum class MediaKind {
    VIDEO, CBZ, ZIP, PDF, IMAGE_FOLDER;

    companion object {
        fun from(raw: String?): MediaKind =
            entries.firstOrNull { it.name == raw } ?: VIDEO
    }
}
