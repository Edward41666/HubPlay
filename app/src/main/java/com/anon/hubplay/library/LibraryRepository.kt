package com.anon.hubplay.library

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.anon.hubplay.data.AppDatabase
import com.anon.hubplay.data.DEFAULT_SHORTCUTS
import com.anon.hubplay.data.LibraryFolderEntity
import com.anon.hubplay.data.MediaItemEntity
import com.anon.hubplay.data.Prefs
import com.anon.hubplay.data.ProgressEntity
import com.anon.hubplay.data.ShortcutEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.UUID

class LibraryRepository(
    private val context: Context,
    private val db: AppDatabase,
    private val prefs: Prefs
) {
    private val libraryDao = db.libraryDao()
    private val progressDao = db.progressDao()
    private val shortcutDao = db.shortcutDao()

    val items: Flow<List<MediaItemEntity>> = libraryDao.observeItems()
    val folders: Flow<List<LibraryFolderEntity>> = libraryDao.observeFolders()
    val progress: Flow<List<ProgressEntity>> = progressDao.observeAll()
    val shortcuts: Flow<List<ShortcutEntity>> = shortcutDao.observeAll()

    suspend fun addFolder(treeUri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            try {
                context.contentResolver.takePersistableUriPermission(
                    treeUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
                // Alguns provedores já mantêm a permissão; a leitura abaixo valida.
            }
            val doc = DocumentFile.fromTreeUri(context, treeUri)
            val name = doc?.name ?: treeUri.lastPathSegment ?: "Pasta"
            val existing = libraryDao.getFolder(treeUri.toString())
            val folder = LibraryFolderEntity(
                uri = treeUri.toString(),
                name = existing?.name ?: name,
                addedAt = existing?.addedAt ?: System.currentTimeMillis(),
                available = true,
                lastError = null
            )
            libraryDao.upsertFolder(folder)
            scanFolderInternal(folder)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun scanFolderInternal(folder: LibraryFolderEntity) {
        try {
            val outcome = Scanner.scan(context, folder)
            val existing = libraryDao.getItemsInFolder(folder.uri)
            val favMap = existing.associate { it.id to it.favorite }
            val merged = outcome.items.map { it.copy(favorite = favMap[it.id] ?: false) }
            libraryDao.deleteItemsInFolder(folder.uri)
            libraryDao.upsertItems(merged)
            libraryDao.upsertFolder(folder.copy(available = true, lastError = null))
        } catch (e: SecurityException) {
            libraryDao.deleteItemsInFolder(folder.uri)
            libraryDao.upsertFolder(
                folder.copy(
                    available = false,
                    lastError = "Permissão da pasta revogada. Re-adicione a pasta para liberar o acesso."
                )
            )
        } catch (e: Exception) {
            libraryDao.deleteItemsInFolder(folder.uri)
            libraryDao.upsertFolder(
                folder.copy(
                    available = false,
                    lastError = e.message ?: "Pasta removida ou inacessível."
                )
            )
        }
    }

    suspend fun rescanAll() {
        withContext(Dispatchers.IO) {
            libraryDao.getFolders().forEach { scanFolderInternal(it) }
        }
    }

    suspend fun rescanFolder(uri: String) {
        withContext(Dispatchers.IO) {
            libraryDao.getFolder(uri)?.let { scanFolderInternal(it) }
        }
    }

    suspend fun removeFolder(uri: String) {
        withContext(Dispatchers.IO) {
            progressDao.deleteForFolder(uri)
            libraryDao.deleteItemsInFolder(uri)
            libraryDao.deleteFolder(uri)
            try {
                context.contentResolver.releasePersistableUriPermission(
                    Uri.parse(uri),
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
            }
        }
    }

    suspend fun getItem(id: String): MediaItemEntity? = withContext(Dispatchers.IO) {
        libraryDao.getItem(id)
    }

    suspend fun getGroupItems(groupTitle: String, category: String): List<MediaItemEntity> =
        withContext(Dispatchers.IO) {
            libraryDao.getGroupItems(groupTitle, category)
        }

    suspend fun setFavorite(id: String, favorite: Boolean) {
        withContext(Dispatchers.IO) { libraryDao.setFavorite(id, favorite) }
    }

    suspend fun setFavoriteGroup(groupTitle: String, category: String, favorite: Boolean) {
        withContext(Dispatchers.IO) { libraryDao.setFavoriteGroup(groupTitle, category, favorite) }
    }

    suspend fun getProgress(id: String): ProgressEntity? = withContext(Dispatchers.IO) {
        progressDao.get(id)
    }

    suspend fun saveVideoProgress(mediaId: String, positionMs: Long, durationMs: Long) {
        withContext(Dispatchers.IO) {
            progressDao.upsert(
                ProgressEntity(
                    mediaId = mediaId,
                    positionMs = positionMs.coerceAtLeast(0L),
                    durationMs = durationMs.coerceAtLeast(0L),
                    page = 0,
                    pageCount = 0,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun saveReaderProgress(mediaId: String, page: Int, pageCount: Int) {
        withContext(Dispatchers.IO) {
            progressDao.upsert(
                ProgressEntity(
                    mediaId = mediaId,
                    positionMs = 0L,
                    durationMs = 0L,
                    page = page.coerceAtLeast(0),
                    pageCount = pageCount.coerceAtLeast(0),
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun ensureShortcutsSeeded() {
        withContext(Dispatchers.IO) {
            if (prefs.shortcutsSeeded) return@withContext
            if (shortcutDao.count() == 0) {
                val now = System.currentTimeMillis()
                val list = DEFAULT_SHORTCUTS.mapIndexed { index, def ->
                    ShortcutEntity(
                        id = UUID.nameUUIDFromBytes(def.url.toByteArray()).toString(),
                        title = def.title,
                        url = def.url,
                        builtIn = true,
                        createdAt = now + index
                    )
                }
                shortcutDao.insertAll(list)
            }
            prefs.shortcutsSeeded = true
        }
    }

    suspend fun addShortcut(title: String, rawUrl: String): Result<Unit> = withContext(Dispatchers.IO) {
        val cleanTitle = title.trim()
        var url = rawUrl.trim()
        if (cleanTitle.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Informe um título."))
        }
        if (url.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Informe uma URL."))
        }
        if (!url.startsWith("http://", ignoreCase = true) && !url.startsWith("https://", ignoreCase = true)) {
            url = "https://$url"
        }
        val parsed = Uri.parse(url)
        val host = parsed.host
        if (host.isNullOrBlank() || !host.contains('.')) {
            return@withContext Result.failure(
                IllegalArgumentException("URL inválida. Exemplo: https://www.site.com")
            )
        }
        shortcutDao.upsert(
            ShortcutEntity(
                id = UUID.randomUUID().toString(),
                title = cleanTitle,
                url = url,
                builtIn = false,
                createdAt = System.currentTimeMillis()
            )
        )
        Result.success(Unit)
    }

    suspend fun deleteShortcut(id: String) {
        withContext(Dispatchers.IO) { shortcutDao.delete(id) }
    }
}
