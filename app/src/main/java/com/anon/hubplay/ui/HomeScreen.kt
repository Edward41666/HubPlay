package com.anon.hubplay.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anon.hubplay.HubPlayApp
import com.anon.hubplay.data.MediaCategory
import com.anon.hubplay.data.MediaItemEntity
import com.anon.hubplay.data.ProgressEntity
import com.anon.hubplay.library.LibraryEntry
import com.anon.hubplay.library.buildLibraryEntries
import com.anon.hubplay.library.entryProgress
import com.anon.hubplay.library.formatDuration
import com.anon.hubplay.library.progressFraction
import com.anon.hubplay.ui.theme.HubPrimary
import com.anon.hubplay.ui.theme.HubTextMuted
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    onOpenEntry: (LibraryEntry) -> Unit,
    onOpenItem: (MediaItemEntity) -> Unit,
    onGoLibrary: () -> Unit,
    onGoCatalog: () -> Unit
) {
    val context = LocalContext.current
    val repo = remember { (context.applicationContext as HubPlayApp).repository }
    val scope = rememberCoroutineScope()

    val items by repo.items.collectAsStateWithLifecycle(initialValue = emptyList())
    val folders by repo.folders.collectAsStateWithLifecycle(initialValue = emptyList())
    val progressList by repo.progress.collectAsStateWithLifecycle(initialValue = emptyList())

    var query by rememberSaveable { mutableStateOf("") }

    val entries = remember(items) { buildLibraryEntries(items) }
    val progressMap = remember(progressList) { progressList.associateBy { it.mediaId } }

    val continueWatching = remember(items, progressMap) {
        items.mapNotNull { item ->
            if (!item.isVideo) return@mapNotNull null
            val p = progressMap[item.id] ?: return@mapNotNull null
            val finished = p.durationMs > 0 && p.positionMs >= p.durationMs - 2000
            if (p.updatedAt > 0 && p.positionMs > 0 && !finished) item to p else null
        }.sortedByDescending { it.second.updatedAt }.take(15)
    }
    val continueReading = remember(items, progressMap) {
        items.mapNotNull { item ->
            if (!item.isManga) return@mapNotNull null
            val p = progressMap[item.id] ?: return@mapNotNull null
            if (p.updatedAt > 0 && p.pageCount > 0) item to p else null
        }.sortedByDescending { it.second.updatedAt }.take(15)
    }
    val favorites = remember(entries) { entries.filter { it.favorite } }
    val byCategory = remember(entries) {
        MediaCategory.entries.associateWith { cat -> entries.filter { it.category == cat } }
    }
    val searchResults = remember(entries, query) {
        if (query.isBlank()) emptyList()
        else entries.filter { entry ->
            entry.title.contains(query.trim(), ignoreCase = true) ||
                entry.items.any { it.title.contains(query.trim(), ignoreCase = true) }
        }
    }

    fun toggleFavorite(entry: LibraryEntry) {
        scope.launch {
            if (entry.isGroup) {
                repo.setFavoriteGroup(entry.items.first().groupTitle, entry.category.name, !entry.favorite)
            } else {
                repo.setFavorite(entry.primaryItem.id, !entry.favorite)
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "header") {
            Column {
                Text(
                    text = "HubPlay",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = HubPrimary
                )
                Text(
                    text = "Filmes, séries, anime, mangá e manhwa na sua biblioteca local",
                    style = MaterialTheme.typography.bodyMedium,
                    color = HubTextMuted
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("Buscar na biblioteca...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    shape = RoundedCornerShape(14.dp)
                )
            }
        }

        if (query.isNotBlank()) {
            item(key = "search_header") {
                SectionHeader(
                    title = "Resultados para \"${query.trim()}\"",
                    trailing = "${searchResults.size} itens"
                )
            }
            if (searchResults.isEmpty()) {
                item(key = "search_empty") {
                    Text(
                        text = "Nada encontrado com esse nome.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = HubTextMuted
                    )
                }
            } else {
                items(searchResults, key = { "search:${it.key}" }) { entry ->
                    EntryRowCard(
                        entry = entry,
                        progressMap = progressMap,
                        onClick = { onOpenEntry(entry) },
                        onToggleFavorite = { toggleFavorite(entry) }
                    )
                }
            }
        } else {
            if (folders.isEmpty() && items.isEmpty()) {
                item(key = "empty") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(Modifier.padding(18.dp)) {
                            Text(
                                text = "Sua biblioteca está vazia",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Adicione pastas de Filmes, Séries, Anime e Mangá/Manhwa. O HubPlay organiza os arquivos e detecta episódios pelo nome (S01E02, Ep 02). Ou abra o catálogo com conteúdo grátis e legal já disponível.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = HubTextMuted
                            )
                            Spacer(Modifier.height(12.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = onGoCatalog,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Explorar catálogo grátis")
                                }
                                Button(
                                    onClick = onGoLibrary,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Adicionar minha pasta")
                                }
                            }
                        }
                    }
                }
            }

            if (folders.isNotEmpty() && items.isEmpty()) {
                item(key = "no_media") {
                    Text(
                        text = "As pastas foram adicionadas, mas nenhum arquivo compatível foi encontrado. Verifique se há MP4/MKV, CBZ/ZIP/PDF ou pastas de imagens.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = HubTextMuted
                    )
                }
            }

            if (continueWatching.isNotEmpty()) {
                item(key = "cw_header") {
                    SectionHeader("Continuar assistindo")
                }
                item(key = "cw_row") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(continueWatching, key = { "cw:${it.first.id}" }) { (item, p) ->
                            val title = if (item.categoryEnum == MediaCategory.SERIES || item.categoryEnum == MediaCategory.ANIME) {
                                if (item.episode > 0) "${item.groupTitle} · T${item.season} E${item.episode}"
                                else item.groupTitle
                            } else item.title
                            ContinueCard(
                                title = title,
                                subtitle = videoSubtitle(item, p),
                                fraction = if (p.durationMs > 0) p.positionMs.toFloat() / p.durationMs else 0f,
                                onClick = { onOpenItem(item) }
                            )
                        }
                    }
                }
            }

            if (continueReading.isNotEmpty()) {
                item(key = "cr_header") {
                    SectionHeader("Continuar lendo")
                }
                item(key = "cr_row") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(continueReading, key = { "cr:${it.first.id}" }) { (item, p) ->
                            ContinueCard(
                                title = item.title,
                                subtitle = "Página ${p.page + 1} de ${p.pageCount}",
                                fraction = (p.page + 1).toFloat() / p.pageCount.coerceAtLeast(1),
                                onClick = { onOpenItem(item) }
                            )
                        }
                    }
                }
            }

            if (favorites.isNotEmpty()) {
                item(key = "fav_header") {
                    SectionHeader("Favoritos", trailing = "${favorites.size}")
                }
                item(key = "fav_row") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(favorites, key = { "fav:${it.key}" }) { entry ->
                            EntryCard(
                                entry = entry,
                                progressMap = progressMap,
                                onClick = { onOpenEntry(entry) },
                                onToggleFavorite = { toggleFavorite(entry) },
                                modifier = Modifier.width(132.dp)
                            )
                        }
                    }
                }
            }

            if (items.isNotEmpty()) {
                item(key = "recent_header") {
                    SectionHeader("Na biblioteca", trailing = "${entries.size} títulos")
                }
                item(key = "recent_row") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(entries, key = { "rec:${it.key}" }) { entry ->
                            EntryCard(
                                entry = entry,
                                progressMap = progressMap,
                                onClick = { onOpenEntry(entry) },
                                onToggleFavorite = { toggleFavorite(entry) },
                                modifier = Modifier.width(132.dp)
                            )
                        }
                    }
                }
            }

            MediaCategory.entries.forEach { category ->
                val categoryEntries = byCategory[category].orEmpty()
                if (categoryEntries.isNotEmpty()) {
                    item(key = "cat_header_${category.name}") {
                        SectionHeader(category.label, trailing = "${categoryEntries.size}")
                    }
                    item(key = "cat_row_${category.name}") {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(categoryEntries, key = { "cat:${category.name}:${it.key}" }) { entry ->
                                EntryCard(
                                    entry = entry,
                                    progressMap = progressMap,
                                    onClick = { onOpenEntry(entry) },
                                    onToggleFavorite = { toggleFavorite(entry) },
                                    modifier = Modifier.width(132.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EntryRowCard(
    entry: LibraryEntry,
    progressMap: Map<String, ProgressEntity>,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CoverArt(
                coverUri = entry.primaryItem.coverUri,
                category = entry.category,
                modifier = Modifier
                    .width(54.dp)
                    .height(80.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = entry.category.label + " · " + entrySubtitle(entry),
                    style = MaterialTheme.typography.bodySmall,
                    color = HubTextMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val prog = entryProgress(entry, progressMap)
                if (prog != null && entry.category.name == "MANGA" && prog.pageCount > 0) {
                    val frac = progressFraction(entry, prog)
                    Text(
                        text = "Página ${prog.page + 1} de ${prog.pageCount}",
                        style = MaterialTheme.typography.labelSmall,
                        color = HubPrimary
                    )
                    Spacer(Modifier.height(4.dp))
                    androidx.compose.material3.LinearProgressIndicator(
                        progress = { frac },
                        modifier = Modifier.fillMaxWidth().height(3.dp),
                        color = HubPrimary
                    )
                } else if (prog != null && prog.positionMs > 0) {
                    Text(
                        text = "Retomar em ${formatDuration(prog.positionMs)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = HubPrimary
                    )
                }
            }
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (entry.favorite) Icons.Default.Star else Icons.Default.StarBorder,
                    contentDescription = "Favorito",
                    tint = if (entry.favorite) HubPrimary else HubTextMuted
                )
            }
        }
    }
}
