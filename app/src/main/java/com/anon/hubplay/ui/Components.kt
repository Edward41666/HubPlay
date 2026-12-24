package com.anon.hubplay.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.anon.hubplay.data.MediaCategory
import com.anon.hubplay.data.MediaItemEntity
import com.anon.hubplay.data.ProgressEntity
import com.anon.hubplay.library.LibraryEntry
import com.anon.hubplay.library.entryProgress
import com.anon.hubplay.library.formatDuration
import com.anon.hubplay.library.kindLabel
import com.anon.hubplay.library.progressFraction
import com.anon.hubplay.ui.theme.HubPrimary
import com.anon.hubplay.ui.theme.HubTextMuted

fun categoryColor(category: MediaCategory): Color = when (category) {
    MediaCategory.MOVIES -> Color(0xFF3F7BFF)
    MediaCategory.SERIES -> Color(0xFF9B6BFF)
    MediaCategory.ANIME -> Color(0xFFFF7A59)
    MediaCategory.MANGA -> Color(0xFF2FC7A3)
}

fun categoryIcon(category: MediaCategory): ImageVector = when (category) {
    MediaCategory.MOVIES -> Icons.Default.Movie
    MediaCategory.SERIES -> Icons.Default.Tv
    MediaCategory.ANIME -> Icons.Default.PlayArrow
    MediaCategory.MANGA -> Icons.Default.MenuBook
}

@Composable
fun CoverArt(
    coverUri: String?,
    category: MediaCategory,
    modifier: Modifier = Modifier
) {
    var failed by remember(coverUri) { mutableStateOf(false) }
    Box(
        modifier = modifier.background(
            Brush.linearGradient(
                listOf(categoryColor(category).copy(alpha = 0.92f), Color(0xFF0E141B))
            )
        ),
        contentAlignment = Alignment.Center
    ) {
        if (!coverUri.isNullOrBlank() && !failed) {
            AsyncImage(
                model = coverUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                onError = { failed = true },
                modifier = Modifier.matchParentSize()
            )
        }
        if (coverUri.isNullOrBlank() || failed) {
            Icon(
                imageVector = categoryIcon(category),
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.size(40.dp)
            )
        }
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.35f))
                    )
                )
        )
    }
}

fun entrySubtitle(entry: LibraryEntry): String {
    if (entry.isGroup) {
        return if (entry.items.size == 1) entry.items.first().let {
            if (it.episode > 0) "T${it.season} E${it.episode}" else it.title
        } else {
            "${entry.items.size} episódios"
        }
    }
    val item = entry.primaryItem
    return when (entry.category) {
        MediaCategory.MANGA -> {
            if (item.pageCount > 0) "${item.kindLabel()} · ${item.pageCount} págs"
            else item.kindLabel()
        }
        else -> "Filme"
    }
}

@Composable
fun EntryCard(
    entry: LibraryEntry,
    progressMap: Map<String, ProgressEntity>,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progress = entryProgress(entry, progressMap)
    val fraction = progressFraction(entry, progress)
    Column(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.68f)
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onClick)
        ) {
            CoverArt(
                coverUri = entry.primaryItem.coverUri,
                category = entry.category,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.5f))
            ) {
                IconButton(onClick = onToggleFavorite, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = if (entry.favorite) Icons.Default.Star else Icons.Default.StarBorder,
                        contentDescription = if (entry.favorite) "Remover dos favoritos" else "Adicionar aos favoritos",
                        tint = if (entry.favorite) HubPrimary else Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            if (fraction > 0f) {
                LinearProgressIndicator(
                    progress = { fraction },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(4.dp),
                    color = HubPrimary,
                    trackColor = Color.White.copy(alpha = 0.25f)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = entry.title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = entrySubtitle(entry),
            style = MaterialTheme.typography.bodySmall,
            color = HubTextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun SectionHeader(title: String, trailing: String? = null, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground
        )
        if (trailing != null) {
            Text(
                text = trailing,
                style = MaterialTheme.typography.labelMedium,
                color = HubTextMuted
            )
        }
    }
}

@Composable
fun ContinueCard(
    title: String,
    subtitle: String,
    fraction: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.width(230.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = HubTextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { fraction.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(4.dp),
                color = HubPrimary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }
    }
}

fun videoSubtitle(item: MediaItemEntity, progress: ProgressEntity?): String {
    return if (progress != null && progress.positionMs > 0) {
        val total = if (progress.durationMs > 0) " de ${formatDuration(progress.durationMs)}" else ""
        "${formatDuration(progress.positionMs)}$total"
    } else {
        if (item.episode > 0) "T${item.season} E${item.episode}" else "Assistir"
    }
}
