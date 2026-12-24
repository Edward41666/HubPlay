package com.anon.hubplay.library

import com.anon.hubplay.data.MediaCategory
import com.anon.hubplay.data.MediaItemEntity
import com.anon.hubplay.data.MediaKind
import com.anon.hubplay.data.ProgressEntity

data class LibraryEntry(
    val key: String,
    val title: String,
    val category: MediaCategory,
    val items: List<MediaItemEntity>
) {
    val favorite: Boolean get() = items.any { it.favorite }
    val isGroup: Boolean get() = category == MediaCategory.SERIES || category == MediaCategory.ANIME
    val primaryItem: MediaItemEntity get() = items.first()
}

fun buildLibraryEntries(items: List<MediaItemEntity>): List<LibraryEntry> {
    val groups = LinkedHashMap<String, MutableList<MediaItemEntity>>()
    for (item in items) {
        val cat = item.categoryEnum
        val key = if (cat == MediaCategory.SERIES || cat == MediaCategory.ANIME) {
            "${item.category}:${item.groupTitle}"
        } else {
            "item:${item.id}"
        }
        groups.getOrPut(key) { mutableListOf() }.add(item)
    }
    return groups.map { (key, list) ->
        val sorted = list.sortedWith(
            compareBy<MediaItemEntity>({ it.season }, { it.episode })
                .thenBy(NaturalOrder) { it.title }
        )
        val first = sorted.first()
        LibraryEntry(
            key = key,
            title = first.groupTitle.ifBlank { first.title },
            category = first.categoryEnum,
            items = sorted
        )
    }.sortedWith(compareBy(NaturalOrder) { it.title })
}

fun MediaItemEntity.episodeTag(): String =
    if (episode > 0) "T${season} E$episode" else title

fun MediaItemEntity.kindLabel(): String = when (kindEnum) {
    MediaKind.VIDEO -> "Vídeo"
    MediaKind.CBZ -> "CBZ"
    MediaKind.ZIP -> "ZIP"
    MediaKind.PDF -> "PDF"
    MediaKind.IMAGE_FOLDER -> "Pasta de imagens"
}

fun entryProgress(entry: LibraryEntry, progressMap: Map<String, ProgressEntity>): ProgressEntity? =
    entry.items.mapNotNull { progressMap[it.id] }.maxByOrNull { it.updatedAt }

fun progressFraction(entry: LibraryEntry, progress: ProgressEntity?): Float {
    if (progress == null) return 0f
    return when {
        entry.category == MediaCategory.MANGA -> {
            if (progress.pageCount > 0) ((progress.page + 1).toFloat() / progress.pageCount).coerceIn(0f, 1f) else 0f
        }
        progress.durationMs > 0 -> (progress.positionMs.toFloat() / progress.durationMs).coerceIn(0f, 1f)
        else -> 0f
    }
}

fun formatDuration(ms: Long): String {
    val total = ms.coerceAtLeast(0L) / 1000L
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}
