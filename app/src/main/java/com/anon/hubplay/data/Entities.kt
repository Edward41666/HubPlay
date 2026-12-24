package com.anon.hubplay.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "library_folders")
data class LibraryFolderEntity(
    @PrimaryKey val uri: String,
    val name: String,
    val addedAt: Long,
    val available: Boolean = true,
    val lastError: String? = null
)

@Entity(
    tableName = "media_items",
    indices = [
        Index("folderUri"),
        Index("groupTitle"),
        Index("category")
    ]
)
data class MediaItemEntity(
    @PrimaryKey val id: String,
    val uri: String,
    val title: String,
    val groupTitle: String,
    val category: String,
    val kind: String,
    val season: Int = 0,
    val episode: Int = 0,
    val pageCount: Int = 0,
    val folderUri: String,
    val relativePath: String,
    val favorite: Boolean = false,
    val addedAt: Long = 0L,
    val coverUri: String? = null
) {
    val categoryEnum: MediaCategory get() = MediaCategory.from(category)
    val kindEnum: MediaKind get() = MediaKind.from(kind)
    val isVideo: Boolean get() = kindEnum == MediaKind.VIDEO
    val isManga: Boolean get() = categoryEnum == MediaCategory.MANGA
}

@Entity(tableName = "progress")
data class ProgressEntity(
    @PrimaryKey val mediaId: String,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val page: Int = 0,
    val pageCount: Int = 0,
    val updatedAt: Long = 0L
)

@Entity(tableName = "shortcuts")
data class ShortcutEntity(
    @PrimaryKey val id: String,
    val title: String,
    val url: String,
    val builtIn: Boolean = false,
    val createdAt: Long = 0L
)
