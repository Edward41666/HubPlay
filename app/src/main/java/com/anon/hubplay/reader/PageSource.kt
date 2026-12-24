package com.anon.hubplay.reader

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.anon.hubplay.data.MediaItemEntity
import com.anon.hubplay.data.MediaKind
import com.anon.hubplay.library.NaturalOrder
import com.anon.hubplay.library.resolveTreeDocument
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipFile

interface PageSource : AutoCloseable {
    val pageCount: Int
    suspend fun loadPage(index: Int, targetWidth: Int): Bitmap
}

object PageSources {
    private val IMAGE_EXTS = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp")

    suspend fun open(context: Context, item: MediaItemEntity): PageSource = withContext(Dispatchers.IO) {
        when (item.kindEnum) {
            MediaKind.CBZ, MediaKind.ZIP -> ZipPageSource(context, item)
            MediaKind.PDF -> PdfPageSource(context, item)
            MediaKind.IMAGE_FOLDER -> ImageFolderPageSource(context, item)
            MediaKind.VIDEO -> throw IOException("Este item é um vídeo, não um mangá.")
        }
    }

    internal fun isImageName(name: String): Boolean {
        val clean = name.substringAfterLast('/')
        if (clean.startsWith(".")) return false
        return clean.substringAfterLast('.', "").lowercase() in IMAGE_EXTS
    }

    internal fun decodeSampled(openStream: () -> InputStream, targetWidth: Int): Bitmap {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        openStream().use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw IOException("Imagem inválida ou corrompida.")
        }
        val reqWidth = targetWidth.coerceAtLeast(320)
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= reqWidth) sample *= 2
        val maxPixels = 8_000_000L
        while ((bounds.outWidth / sample).toLong() * (bounds.outHeight / sample).toLong() > maxPixels) {
            sample *= 2
        }
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return openStream().use { BitmapFactory.decodeStream(it, null, options) }
            ?: throw IOException("Falha ao decodificar a imagem.")
    }
}

class ImageFolderPageSource(
    private val context: Context,
    item: MediaItemEntity
) : PageSource {
    private val uris: List<Uri>

    init {
        val dir = try {
            resolveTreeDocument(context, item.folderUri, item.relativePath)
        } catch (e: SecurityException) {
            throw IOException("Sem permissão para acessar a pasta de imagens. Re-adicione a pasta na Biblioteca.")
        } ?: throw IOException("Pasta de imagens indisponível. Verifique a pasta na Biblioteca.")
        val files = try {
            dir.listFiles()
        } catch (e: SecurityException) {
            throw IOException("Sem permissão para acessar a pasta de imagens. Re-adicione a pasta na Biblioteca.")
        }.filter { it.isFile && it.name != null && PageSources.isImageName(it.name!!) }
            .sortedWith(compareBy(NaturalOrder) { it.name ?: "" })
        if (files.isEmpty()) throw IOException("A pasta não contém imagens.")
        uris = files.map { it.uri }
    }

    override val pageCount: Int = uris.size

    override suspend fun loadPage(index: Int, targetWidth: Int): Bitmap = withContext(Dispatchers.IO) {
        val uri = uris[index]
        PageSources.decodeSampled({
            context.contentResolver.openInputStream(uri)
                ?: throw IOException("Não foi possível abrir a página ${index + 1}.")
        }, targetWidth)
    }

    override fun close() = Unit
}

class ZipPageSource(
    private val context: Context,
    item: MediaItemEntity
) : PageSource {
    private val lock = Any()
    private val zipFile: ZipFile
    private val entries: List<ZipEntry>

    init {
        if (item.uri.isEmpty()) throw IOException("Arquivo não informado.")
        val cacheDir = File(context.cacheDir, "comics").apply { mkdirs() }
        val cached = File(cacheDir, "${item.id}.zip")
        if (!cached.exists() || cached.length() == 0L) {
            val temp = File(cacheDir, "${item.id}.tmp")
            try {
                context.contentResolver.openInputStream(Uri.parse(item.uri))?.use { input ->
                    temp.outputStream().use { output -> input.copyTo(output) }
                } ?: throw IOException("Arquivo não encontrado ou permissão revogada.")
                if (cached.exists()) cached.delete()
                if (!temp.renameTo(cached)) throw IOException("Não foi possível preparar o arquivo.")
            } catch (e: SecurityException) {
                temp.delete()
                throw IOException("Sem permissão para acessar o arquivo. Re-adicione a pasta na Biblioteca.")
            } catch (e: IOException) {
                temp.delete()
                throw e
            }
        }
        zipFile = try {
            ZipFile(cached)
        } catch (e: Exception) {
            cached.delete()
            throw IOException("Arquivo ZIP/CBZ corrompido ou inválido: ${e.message ?: "erro ao abrir"}")
        }
        val list = mutableListOf<ZipEntry>()
        val enumeration = zipFile.entries()
        while (enumeration.hasMoreElements()) {
            val entry = enumeration.nextElement()
            if (entry.isDirectory) continue
            if (entry.name.startsWith("__MACOSX/")) continue
            if (!PageSources.isImageName(entry.name)) continue
            list.add(entry)
        }
        entries = list.sortedWith(compareBy(NaturalOrder) { it.name })
        if (entries.isEmpty()) {
            zipFile.close()
            throw IOException("O arquivo ZIP/CBZ não contém imagens.")
        }
    }

    override val pageCount: Int = entries.size

    override suspend fun loadPage(index: Int, targetWidth: Int): Bitmap = withContext(Dispatchers.IO) {
        val entry = entries[index]
        synchronized(lock) {
            PageSources.decodeSampled({
                zipFile.getInputStream(entry) ?: throw IOException("Falha ao ler a página ${index + 1}.")
            }, targetWidth)
        }
    }

    override fun close() {
        runCatching { zipFile.close() }
    }
}

class PdfPageSource(
    context: Context,
    item: MediaItemEntity
) : PageSource {
    private val lock = Any()
    private val renderer: PdfRenderer
    private val descriptor: ParcelFileDescriptor

    init {
        val pair = openPdf(context, item)
        renderer = pair.first
        descriptor = pair.second
        if (renderer.pageCount <= 0) {
            runCatching { renderer.close() }
            runCatching { descriptor.close() }
            throw IOException("O PDF não tem páginas.")
        }
    }

    override val pageCount: Int = renderer.pageCount

    override suspend fun loadPage(index: Int, targetWidth: Int): Bitmap = withContext(Dispatchers.IO) {
        synchronized(lock) {
            val page = try {
                renderer.openPage(index)
            } catch (e: Exception) {
                throw IOException("Não foi possível abrir a página ${index + 1} do PDF.")
            }
            try {
                val targetW = targetWidth.coerceAtLeast(480)
                val scale = targetW.toFloat() / page.width.toFloat()
                val width = (page.width.toFloat() * scale).coerceAtLeast(1f).toInt()
                val height = (page.height.toFloat() * scale).coerceAtLeast(1f).toInt()
                val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                bitmap.eraseColor(Color.WHITE)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                bitmap
            } finally {
                page.close()
            }
        }
    }

    override fun close() {
        runCatching { renderer.close() }
        runCatching { descriptor.close() }
    }

    companion object {
        private fun openPdf(context: Context, item: MediaItemEntity): Pair<PdfRenderer, ParcelFileDescriptor> {
            val uri = Uri.parse(item.uri)
            try {
                val pfd = context.contentResolver.openFileDescriptor(uri, "r")
                    ?: throw IOException("Arquivo não encontrado ou permissão revogada.")
                try {
                    return PdfRenderer(pfd) to pfd
                } catch (e: Exception) {
                    runCatching { pfd.close() }
                    throw e
                }
            } catch (e: SecurityException) {
                throw IOException("Sem permissão para acessar o PDF. Re-adicione a pasta na Biblioteca.")
            } catch (_: Exception) {
                // Provedores sem descritor seekable: copia para cache e tenta de novo.
            }
            val cacheDir = File(context.cacheDir, "pdfs").apply { mkdirs() }
            val cached = File(cacheDir, "${item.id}.pdf")
            if (!cached.exists() || cached.length() == 0L) {
                try {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        cached.outputStream().use { output -> input.copyTo(output) }
                    } ?: throw IOException("Arquivo não encontrado ou permissão revogada.")
                } catch (e: SecurityException) {
                    throw IOException("Sem permissão para acessar o PDF. Re-adicione a pasta na Biblioteca.")
                } catch (e: IOException) {
                    cached.delete()
                    throw e
                }
            }
            return try {
                val pfd = ParcelFileDescriptor.open(cached, ParcelFileDescriptor.MODE_READ_ONLY)
                try {
                    PdfRenderer(pfd) to pfd
                } catch (e: Exception) {
                    runCatching { pfd.close() }
                    cached.delete()
                    throw IOException("PDF corrompido ou protegido por senha: ${e.message ?: "erro ao abrir"}")
                }
            } catch (e: IOException) {
                throw e
            } catch (e: Exception) {
                cached.delete()
                throw IOException("PDF corrompido ou protegido por senha: ${e.message ?: "erro ao abrir"}")
            }
        }
    }
}
