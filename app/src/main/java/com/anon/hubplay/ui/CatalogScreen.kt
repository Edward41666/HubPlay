package com.anon.hubplay.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.anon.hubplay.data.CATALOG_ITEMS
import com.anon.hubplay.data.CatalogItem
import com.anon.hubplay.data.CatalogMode
import com.anon.hubplay.data.MediaCategory
import com.anon.hubplay.ui.theme.HubPrimary
import com.anon.hubplay.ui.theme.HubTextMuted

@Composable
fun CatalogScreen(
    onPlayUrl: (url: String, title: String, subtitle: String) -> Unit,
    onOpenWeb: (url: String, title: String) -> Unit,
    onGoLibrary: () -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    var filterCategory by rememberSaveable { mutableStateOf<String?>(null) }

    val filtered = remember(query, filterCategory) {
        val q = query.trim()
        CATALOG_ITEMS.filter { item ->
            val catOk = filterCategory == null || item.category.name == filterCategory
            val queryOk = q.isEmpty() ||
                item.title.contains(q, ignoreCase = true) ||
                item.subtitle.contains(q, ignoreCase = true) ||
                item.description.contains(q, ignoreCase = true)
            catOk && queryOk
        }
    }
    val byCategory = remember(filtered) {
        MediaCategory.entries.associateWith { cat -> filtered.filter { it.category == cat } }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "cat_header") {
            Column {
                Text(
                    text = "Explorar",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Conteúdo grátis e legal já disponível: filmes em domínio público/Creative Commons, séries clássicas, anime e os leitores oficiais de mangá e manhwa. Tudo sem login.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = HubTextMuted
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("Buscar no catálogo...") },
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
                }
            }
        }

        item(key = "cat_library_card") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Também quer seus próprios arquivos? Adicione pastas na Biblioteca.",
                        style = MaterialTheme.typography.bodySmall,
                        color = HubTextMuted,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(10.dp))
                    Button(onClick = onGoLibrary) {
                        Text("Biblioteca")
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item(key = "cat_empty") {
                Text(
                    text = "Nada encontrado no catálogo com esse filtro.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = HubTextMuted
                )
            }
        }

        MediaCategory.entries.forEach { category ->
            val categoryItems = byCategory[category].orEmpty()
            if (categoryItems.isNotEmpty()) {
                item(key = "cat_sec_${category.name}") {
                    SectionHeader(category.label, trailing = "${categoryItems.size}")
                }
                item(key = "cat_row_${category.name}") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(categoryItems, key = { it.id }) { item ->
                            CatalogCard(
                                item = item,
                                onClick = {
                                    if (item.mode == CatalogMode.STREAM) {
                                        onPlayUrl(item.url, item.title, item.subtitle)
                                    } else {
                                        onOpenWeb(item.url, item.title)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CatalogCard(
    item: CatalogItem,
    onClick: () -> Unit
) {
    var coverFailed by remember(item.coverUrl) { mutableStateOf(false) }
    Column(modifier = Modifier.width(140.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.68f)
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onClick)
        ) {
            if (!item.coverUrl.isNullOrBlank() && !coverFailed) {
                AsyncImage(
                    model = item.coverUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    onError = { coverFailed = true },
                    modifier = Modifier.matchParentSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    categoryColor(item.category).copy(alpha = 0.92f),
                                    Color(0xFF0E141B)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = categoryIcon(item.category),
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(42.dp)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f))
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.62f))
                    .padding(horizontal = 6.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (item.mode == CatalogMode.STREAM) Icons.Default.PlayArrow else Icons.Default.OpenInNew,
                    contentDescription = null,
                    tint = HubPrimary,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(Modifier.width(3.dp))
                Text(
                    text = if (item.mode == CatalogMode.STREAM) "Assistir" else "Abrir",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White
                )
            }
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = item.title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = item.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = HubTextMuted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
