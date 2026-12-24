package com.anon.hubplay.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anon.hubplay.HubPlayApp
import com.anon.hubplay.data.MediaCategory
import com.anon.hubplay.data.MediaKind
import com.anon.hubplay.library.LibraryEntry
import com.anon.hubplay.library.buildLibraryEntries
import com.anon.hubplay.ui.theme.HubDanger
import com.anon.hubplay.ui.theme.HubTextMuted
import kotlinx.coroutines.launch

@Composable
fun LibraryScreen(onOpenEntry: (LibraryEntry) -> Unit) {
    val context = LocalContext.current
    val repo = remember { (context.applicationContext as HubPlayApp).repository }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val items by repo.items.collectAsStateWithLifecycle(initialValue = emptyList())
    val folders by repo.folders.collectAsStateWithLifecycle(initialValue = emptyList())
    val progressList by repo.progress.collectAsStateWithLifecycle(initialValue = emptyList())

    var query by rememberSaveable { mutableStateOf("") }
    var filterCategory by rememberSaveable { mutableStateOf<String?>(null) }
    var onlyFavorites by rememberSaveable { mutableStateOf(false) }
    var isScanning by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    val progressMap = remember(progressList) { progressList.associateBy { it.mediaId } }
    val entries = remember(items) { buildLibraryEntries(items) }

    val filtered = remember(entries, filterCategory, onlyFavorites, query) {
        val q = query.trim()
        entries.filter { entry ->
            val catOk = filterCategory == null || entry.category.name == filterCategory
            val favOk = !onlyFavorites || entry.favorite
            val queryOk = q.isEmpty() || entry.title.contains(q, ignoreCase = true) ||
                entry.items.any { it.title.contains(q, ignoreCase = true) }
            catOk && favOk && queryOk
        }
    }

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isScanning = true
                val result = repo.addFolder(uri)
                isScanning = false
                result.exceptionOrNull()?.let {
                    message = "Não foi possível adicionar a pasta: ${it.message ?: "erro desconhecido"}"
                }
            }
        }
    }

    fun pickFolder() {
        folderPicker.launch(null)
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

    LaunchedEffect(message) {
        val msg = message
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            message = null
        }
    }

    Box(Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 136.dp),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 104.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "lib_header") {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Biblioteca",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        if (isScanning) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                        IconButton(
                            onClick = {
                                scope.launch {
                                    isScanning = true
                                    repo.rescanAll()
                                    isScanning = false
                                    message = "Biblioteca atualizada."
                                }
                            },
                            enabled = !isScanning && folders.isNotEmpty()
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Reescanear pastas")
                        }
                        IconButton(onClick = { pickFolder() }, enabled = !isScanning) {
                            Icon(Icons.Default.Add, contentDescription = "Adicionar pasta")
                        }
                    }
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = { Text("Filtrar na biblioteca...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        shape = RoundedCornerShape(14.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = filterCategory == null,
                            onClick = { filterCategory = null },
                            label = { Text("Todos") }
                        )
                        MediaCategory.entries.forEach { category ->
                            FilterChip(
                                selected = filterCategory == category.name,
                                onClick = {
                                    filterCategory = if (filterCategory == category.name) null else category.name
                                },
                                label = { Text(category.label) }
                            )
                        }
                        FilterChip(
                            selected = onlyFavorites,
                            onClick = { onlyFavorites = !onlyFavorites },
                            label = { Text("Favoritos") }
                        )
                    }
                    if (folders.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            folders.forEach { folder ->
                                Card(
                                    modifier = Modifier.clickable {
                                        scope.launch {
                                            isScanning = true
                                            repo.rescanFolder(folder.uri)
                                            isScanning = false
                                        }
                                    },
                                    shape = RoundedCornerShape(20.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 12.dp, end = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = folder.name,
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.widthIn(max = 130.dp)
                                        )
                                        IconButton(
                                            onClick = {
                                                scope.launch {
                                                    repo.removeFolder(folder.uri)
                                                    message = "Pasta removida: ${folder.name}"
                                                }
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Remover pasta ${folder.name}",
                                                modifier = Modifier.size(16.dp),
                                                tint = HubTextMuted
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            val unavailable = folders.filter { !it.available }
            if (unavailable.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "unavailable_folders") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        unavailable.forEach { folder ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Column(Modifier.padding(12.dp)) {
                                    Text(
                                        text = "Pasta indisponível: ${folder.name}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = HubDanger,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = folder.lastError ?: "Pasta removida ou sem permissão.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = HubTextMuted
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TextButton(onClick = { pickFolder() }) { Text("Re-adicionar") }
                                        TextButton(onClick = {
                                            scope.launch {
                                                repo.removeFolder(folder.uri)
                                                message = "Pasta removida: ${folder.name}"
                                            }
                                        }) { Text("Remover") }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (folders.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "no_folders") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(Modifier.padding(18.dp)) {
                            Text(
                                text = "Adicione suas pastas",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Escolha uma ou mais pastas no aparelho. A permissão fica salva. O HubPlay separa Filmes, Séries, Anime e Mangá/Manhwa e reconhece episódios como S01E02 e \"Ep 02\".",
                                style = MaterialTheme.typography.bodyMedium,
                                color = HubTextMuted
                            )
                            Spacer(Modifier.height(12.dp))
                            Button(onClick = { pickFolder() }) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Adicionar pasta")
                            }
                        }
                    }
                }
            }

            if (folders.isNotEmpty() && items.isEmpty() && !isScanning) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "lib_empty") {
                    Text(
                        text = "Nenhum arquivo compatível encontrado nas pastas. São aceitos MP4, MKV, WEBM, CBZ, ZIP, PDF e pastas de imagens.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = HubTextMuted
                    )
                }
            }

            if (items.isNotEmpty() && filtered.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "filter_empty") {
                    Text(
                        text = "Nenhum item encontrado com esse filtro.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = HubTextMuted
                    )
                }
            }

            items(filtered, key = { it.key }) { entry ->
                EntryCard(
                    entry = entry,
                    progressMap = progressMap,
                    onClick = { onOpenEntry(entry) },
                    onToggleFavorite = { toggleFavorite(entry) }
                )
            }
        }

        FloatingActionButton(
            onClick = { pickFolder() },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) {
            Icon(Icons.Default.Add, contentDescription = "Adicionar pasta")
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 78.dp)
        )
    }
}
