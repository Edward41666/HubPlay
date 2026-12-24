package com.anon.hubplay.ui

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anon.hubplay.HubPlayApp
import com.anon.hubplay.data.MediaCategory
import com.anon.hubplay.library.NaturalOrder
import com.anon.hubplay.library.formatDuration
import com.anon.hubplay.ui.theme.HubPrimary
import com.anon.hubplay.ui.theme.HubTextMuted
import kotlinx.coroutines.launch

@Composable
fun DetailScreen(
    groupTitle: String,
    categoryName: String,
    onBack: () -> Unit,
    onPlay: (String) -> Unit
) {
    val context = LocalContext.current
    val repo = remember { (context.applicationContext as HubPlayApp).repository }
    val scope = rememberCoroutineScope()

    val allItems by repo.items.collectAsStateWithLifecycle(initialValue = emptyList())
    val progressList by repo.progress.collectAsStateWithLifecycle(initialValue = emptyList())

    val category = MediaCategory.from(categoryName)
    val episodes = remember(allItems, groupTitle, categoryName) {
        allItems.filter { it.groupTitle == groupTitle && it.category == categoryName }
            .sortedWith(
                compareBy<com.anon.hubplay.data.MediaItemEntity>({ it.season }, { it.episode })
                    .thenBy(NaturalOrder) { it.title }
            )
    }
    val progressMap = remember(progressList) { progressList.associateBy { it.mediaId } }
    val favorite = episodes.any { it.favorite }
    val seasons = episodes.map { it.season }.distinct().sorted()

    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = groupTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (episodes.isNotEmpty()) {
                    Text(
                        text = "${category.label} · ${episodes.size} episódios · ${seasons.size} temporada(s)",
                        style = MaterialTheme.typography.bodySmall,
                        color = HubTextMuted
                    )
                }
            }
            IconButton(
                onClick = {
                    scope.launch {
                        repo.setFavoriteGroup(groupTitle, categoryName, !favorite)
                    }
                },
                enabled = episodes.isNotEmpty()
            ) {
                Icon(
                    imageVector = if (favorite) Icons.Default.Star else Icons.Default.StarBorder,
                    contentDescription = "Favorito",
                    tint = if (favorite) HubPrimary else HubTextMuted
                )
            }
        }

        if (episodes.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "Título não encontrado na biblioteca. Reescaneie a pasta na aba Biblioteca.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = HubTextMuted,
                    modifier = Modifier.padding(24.dp)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(episodes, key = { it.id }) { item ->
                    val progress = progressMap[item.id]
                    val fraction = if (progress != null && progress.durationMs > 0) {
                        (progress.positionMs.toFloat() / progress.durationMs).coerceIn(0f, 1f)
                    } else 0f
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPlay(item.id) },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier.width(64.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    if (item.episode > 0) {
                                        Column {
                                            Text(
                                                text = "T${item.season}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = HubTextMuted
                                            )
                                            Text(
                                                text = "E${item.episode}",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = HubPrimary
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.PlayArrow,
                                            contentDescription = null,
                                            tint = HubPrimary,
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = when {
                                            progress != null && progress.positionMs > 0 && (progress.durationMs <= 0 || progress.positionMs < progress.durationMs - 2000) ->
                                                "Retomar em ${formatDuration(progress.positionMs)}"
                                            progress != null && progress.durationMs > 0 && progress.positionMs >= progress.durationMs - 2000 ->
                                                "Assistido"
                                            else -> "Assistir"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (progress != null && progress.positionMs > 0) HubPrimary else HubTextMuted
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "Assistir",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (fraction > 0f) {
                                LinearProgressIndicator(
                                    progress = { fraction },
                                    modifier = Modifier.fillMaxWidth().height(3.dp),
                                    color = HubPrimary,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
