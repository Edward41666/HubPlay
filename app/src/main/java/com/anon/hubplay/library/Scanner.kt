package com.anon.hubplay.library

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.anon.hubplay.data.LibraryFolderEntity
import com.anon.hubplay.data.MediaCategory
import com.anon.hubplay.data.MediaItemEntity
import com.anon.hubplay.data.MediaKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.security.MessageDigest

/**
 * Percorre pastas escolhidas via SAF e transforma arquivos em itens da biblioteca.
 * Classifica por contexto de pasta (Anime, Séries, Filmes, Mangá/Manhwa) e por tipo de arquivo.
 */
object Scanner {

    data class ScanOutcome(
        val items: List<MediaItemEntity>,
        val warnings: List<String>
    )

    private val VIDEO_EXTS = setOf("mp4", "mkv", "webm", "m4v", "mov", "ts", "3gp", "avi")
    private val COMIC_EXTS = setOf("cbz", "zip")
    private val IMAGE_EXTS = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp")

    private val ANIME_TOKENS = setOf("anime", "animes", "animacao", "animacoes")
    private val MANGA_TOKENS = setOf(
        "manga", "mangas", "manhwa", "manhwas", "manhua", "manhuas",
        "quadrinhos", "quadrinho", "hq", "hqs", "comic", "comics", "leitura"
    )
    private val SERIES_TOKENS = setOf("serie", "series", "temporada", "temporadas", "tv", "novela", "novelas")
    private val MOVIE_TOKENS = setOf("filme", "filmes", "movie", "movies", "cinema")
    private val GENERIC_TOKENS = setOf(
        "download", "downloads", "media", "midia", "videos", "video", "armazenamento",
        "storage", "sdcard", "arquivos", "documentos", "document", "hubplay",
        "biblioteca", "library", "obras", "conteudo", "conteudos"
    )
    private val SEASON_FOLDER = Regex("""(?i)^(temporada|season|temp|t)\s*\d+$|^s\d+$""")

    private fun categoryTokens(category: MediaCategory): Set<String> = when (category) {
        MediaCategory.ANIME -> ANIME_TOKENS
        MediaCategory.MANGA -> MANGA_TOKENS
        MediaCategory.SERIES -> SERIES_TOKENS
        MediaCategory.MOVIES -> MOVIE_TOKENS
    }

    private fun extOf(name: String): String = name.substringAfterLast('.', "").lowercase()

    private fun isSeasonFolder(name: String): Boolean {
        val norm = EpisodeParser.normalize(name)
        return SEASON_FOLDER.matches(norm)
    }

    private fun isCategoryFolder(name: String): Boolean {
        val norm = EpisodeParser.normalize(name)
        return ANIME_TOKENS.contains(norm) || MANGA_TOKENS.contains(norm) ||
            SERIES_TOKENS.contains(norm) || MOVIE_TOKENS.contains(norm)
    }

    private fun isGenericFolder(name: String): Boolean {
        val norm = EpisodeParser.normalize(name)
        return GENERIC_TOKENS.contains(norm)
    }

    private fun categoryFromSegments(segments: List<String>): MediaCategory? {
        for (seg in segments.asReversed()) {
            val norm = EpisodeParser.normalize(seg)
            if (ANIME_TOKENS.contains(norm)) return MediaCategory.ANIME
            if (MANGA_TOKENS.contains(norm)) return MediaCategory.MANGA
            if (MOVIE_TOKENS.contains(norm)) return MediaCategory.MOVIES
            if (SERIES_TOKENS.contains(norm)) return MediaCategory.SERIES
        }
        return null
    }

    private fun deriveShowTitle(displaySegments: List<String>, fallback: String): String {
        val candidate = displaySegments.asReversed().firstOrNull { seg ->
            !isSeasonFolder(seg) && !isCategoryFolder(seg) && !isGenericFolder(seg) && !seg.startsWith(".")
        }
        val cleaned = candidate?.let { EpisodeParser.cleanTitle(it) }
        if (!cleaned.isNullOrBlank()) return cleaned
        val fallbackCleaned = EpisodeParser.cleanTitle(fallback)
        return fallbackCleaned.ifBlank { fallback }
    }

    fun stableId(uri: String): String {
        val digest = MessageDigest.getInstance("SHA-1").digest(uri.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    suspend fun scan(context: Context, folder: LibraryFolderEntity): ScanOutcome =
        withContext(Dispatchers.IO) {
            val treeUri = Uri.parse(folder.uri)
            val persisted = context.contentResolver.persistedUriPermissions
            val hasPermission = persisted.any { it.uri == treeUri && it.isReadPermission }
            if (!hasPermission) {
                throw SecurityException("Permissão da pasta revogada.")
            }
            val root = DocumentFile.fromTreeUri(context, treeUri)
                ?: throw IOException("Pasta inválida ou indisponível.")
            if (!root.exists() || !root.canRead() || !root.isDirectory) {
                throw IOException("Pasta removida ou inacessível.")
            }

            val out = mutableListOf<MediaItemEntity>()
            val warnings = mutableListOf<String>()
            val rootName = root.name ?: folder.name
            walk(
                folder = folder,
                dir = root,
                treeSegments = emptyList(),
                displaySegments = listOf(rootName),
                out = out,
                warnings = warnings
            )
            ScanOutcome(out.distinctBy { it.id }, warnings)
        }

    private fun walk(
        folder: LibraryFolderEntity,
        dir: DocumentFile,
        treeSegments: List<String>,
        displaySegments: List<String>,
        out: MutableList<MediaItemEntity>,
        warnings: MutableList<String>
    ) {
        if (displaySegments.size > 10) return
        val children = try {
            dir.listFiles()
        } catch (e: SecurityException) {
            warnings.add("Sem permissão para ler ${displaySegments.lastOrNull() ?: "pasta"}")
            return
        } catch (e: Exception) {
            warnings.add("Falha ao ler ${displaySegments.lastOrNull() ?: "pasta"}: ${e.message ?: "erro desconhecido"}")
            return
        }

        val files = children.filter { it.isFile && !it.name.isNullOrBlank() && !it.name!!.startsWith(".") }
        val dirs = children.filter {
            it.isDirectory && !it.name.isNullOrBlank() &&
                !it.name!!.startsWith(".") && !it.name.equals("__MACOSX", ignoreCase = true)
        }

        val videos = files.filter { extOf(it.name!!) in VIDEO_EXTS }
        val comics = files.filter { extOf(it.name!!) in COMIC_EXTS }
        val pdfs = files.filter { extOf(it.name!!) == "pdf" }
        val images = files
            .filter { extOf(it.name!!) in IMAGE_EXTS }
            .sortedWith(compareBy(NaturalOrder) { it.name ?: "" })

        val categoryCtx = categoryFromSegments(displaySegments)
        val now = System.currentTimeMillis()

        // Pasta de imagens = um mangá/capítulo (páginas)
        if (images.size >= 2 && videos.isEmpty() && comics.isEmpty() && pdfs.isEmpty() && dirs.isEmpty()) {
            val dirName = dir.name ?: treeSegments.lastOrNull() ?: "Mangá"
            val title = EpisodeParser.cleanTitle(dirName).ifBlank { dirName }
            val rel = treeSegments.joinToString("/")
            out.add(
                MediaItemEntity(
                    id = stableId(dir.uri.toString()),
                    uri = dir.uri.toString(),
                    title = title,
                    groupTitle = title,
                    category = MediaCategory.MANGA.name,
                    kind = MediaKind.IMAGE_FOLDER.name,
                    pageCount = images.size,
                    folderUri = folder.uri,
                    relativePath = rel,
                    addedAt = now,
                    coverUri = images.first().uri.toString()
                )
            )
            return
        }

        for (file in videos) {
            val name = file.name!!
            val info = EpisodeParser.parse(name)
            val category = when {
                categoryCtx == MediaCategory.ANIME -> MediaCategory.ANIME
                categoryCtx == MediaCategory.SERIES -> MediaCategory.SERIES
                categoryCtx == MediaCategory.MOVIES -> MediaCategory.MOVIES
                info != null -> MediaCategory.SERIES
                else -> MediaCategory.MOVIES
            }
            val title = EpisodeParser.cleanTitle(name).ifBlank { name.substringBeforeLast('.') }
            val groupTitle = if (info != null) {
                EpisodeParser.showName(name) ?: deriveShowTitle(displaySegments, title)
            } else {
                title
            }
            out.add(
                MediaItemEntity(
                    id = stableId(file.uri.toString()),
                    uri = file.uri.toString(),
                    title = title,
                    groupTitle = groupTitle,
                    category = category.name,
                    kind = MediaKind.VIDEO.name,
                    season = info?.season ?: 0,
                    episode = info?.episode ?: 0,
                    folderUri = folder.uri,
                    relativePath = (treeSegments + name).joinToString("/"),
                    addedAt = now,
                    coverUri = file.uri.toString()
                )
            )
        }

        for (file in comics) {
            val name = file.name!!
            val title = EpisodeParser.cleanTitle(name).ifBlank { name.substringBeforeLast('.') }
            val kind = if (extOf(name) == "cbz") MediaKind.CBZ else MediaKind.ZIP
            out.add(
                MediaItemEntity(
                    id = stableId(file.uri.toString()),
                    uri = file.uri.toString(),
                    title = title,
                    groupTitle = title,
                    category = MediaCategory.MANGA.name,
                    kind = kind.name,
                    folderUri = folder.uri,
                    relativePath = (treeSegments + name).joinToString("/"),
                    addedAt = now
                )
            )
        }

        for (file in pdfs) {
            val name = file.name!!
            val title = EpisodeParser.cleanTitle(name).ifBlank { name.substringBeforeLast('.') }
            out.add(
                MediaItemEntity(
                    id = stableId(file.uri.toString()),
                    uri = file.uri.toString(),
                    title = title,
                    groupTitle = title,
                    category = MediaCategory.MANGA.name,
                    kind = MediaKind.PDF.name,
                    folderUri = folder.uri,
                    relativePath = (treeSegments + name).joinToString("/"),
                    addedAt = now
                )
            )
        }

        for (sub in dirs) {
            val name = sub.name ?: continue
            walk(
                folder = folder,
                dir = sub,
                treeSegments = treeSegments + name,
                displaySegments = displaySegments + name,
                out = out,
                warnings = warnings
            )
        }
    }
}
