package com.anon.hubplay.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LibraryDao {
    @Query("SELECT * FROM library_folders ORDER BY addedAt ASC")
    fun observeFolders(): Flow<List<LibraryFolderEntity>>

    @Query("SELECT * FROM library_folders ORDER BY addedAt ASC")
    suspend fun getFolders(): List<LibraryFolderEntity>

    @Query("SELECT * FROM library_folders WHERE uri = :uri LIMIT 1")
    suspend fun getFolder(uri: String): LibraryFolderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFolder(folder: LibraryFolderEntity)

    @Query("DELETE FROM library_folders WHERE uri = :uri")
    suspend fun deleteFolder(uri: String)

    @Query("SELECT * FROM media_items ORDER BY title COLLATE NOCASE ASC")
    fun observeItems(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE id = :id LIMIT 1")
    suspend fun getItem(id: String): MediaItemEntity?

    @Query("SELECT * FROM media_items WHERE folderUri = :folderUri")
    suspend fun getItemsInFolder(folderUri: String): List<MediaItemEntity>

    @Query("SELECT * FROM media_items WHERE groupTitle = :groupTitle AND category = :category")
    suspend fun getGroupItems(groupTitle: String, category: String): List<MediaItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItems(items: List<MediaItemEntity>)

    @Query("DELETE FROM media_items WHERE folderUri = :folderUri")
    suspend fun deleteItemsInFolder(folderUri: String)

    @Query("DELETE FROM media_items WHERE id = :id")
    suspend fun deleteItem(id: String)

    @Query("UPDATE media_items SET favorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: String, favorite: Boolean)

    @Query("UPDATE media_items SET favorite = :favorite WHERE groupTitle = :groupTitle AND category = :category")
    suspend fun setFavoriteGroup(groupTitle: String, category: String, favorite: Boolean)
}

@Dao
interface ProgressDao {
    @Query("SELECT * FROM progress")
    fun observeAll(): Flow<List<ProgressEntity>>

    @Query("SELECT * FROM progress WHERE mediaId = :mediaId LIMIT 1")
    suspend fun get(mediaId: String): ProgressEntity?

    @Query("SELECT * FROM progress WHERE mediaId = :mediaId LIMIT 1")
    fun observe(mediaId: String): Flow<ProgressEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(progress: ProgressEntity)

    @Query("DELETE FROM progress WHERE mediaId = :mediaId")
    suspend fun delete(mediaId: String)

    @Query("DELETE FROM progress WHERE mediaId IN (SELECT id FROM media_items WHERE folderUri = :folderUri)")
    suspend fun deleteForFolder(folderUri: String)
}

@Dao
interface ShortcutDao {
    @Query("SELECT * FROM shortcuts ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<ShortcutEntity>>

    @Query("SELECT * FROM shortcuts ORDER BY createdAt ASC")
    suspend fun getAll(): List<ShortcutEntity>

    @Query("SELECT COUNT(*) FROM shortcuts")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(shortcuts: List<ShortcutEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(shortcut: ShortcutEntity)

    @Query("DELETE FROM shortcuts WHERE id = :id")
    suspend fun delete(id: String)
}
