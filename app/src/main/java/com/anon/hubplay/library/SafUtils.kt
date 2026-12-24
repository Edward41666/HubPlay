package com.anon.hubplay.library

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile

/** Resolve a raiz da árvore SAF e desce pelos segmentos de um caminho relativo. */
fun resolveTreeDocument(context: Context, folderUri: String, relativePath: String): DocumentFile? {
    val root = DocumentFile.fromTreeUri(context, Uri.parse(folderUri)) ?: return null
    if (!root.exists() || !root.canRead()) return null
    var current: DocumentFile? = root
    val parts = relativePath.split('/').filter { it.isNotBlank() }
    for (part in parts) {
        current = current?.findFile(part) ?: return null
    }
    return current?.takeIf { it.exists() }
}
