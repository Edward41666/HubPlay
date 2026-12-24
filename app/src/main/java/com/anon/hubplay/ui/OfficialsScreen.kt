package com.anon.hubplay.ui

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.anon.hubplay.data.ShortcutEntity
import com.anon.hubplay.officials.WebViewActivity
import com.anon.hubplay.ui.theme.HubTextMuted
import kotlinx.coroutines.launch

@Composable
fun OfficialsScreen() {
    val context = LocalContext.current
    val repo = remember { (context.applicationContext as HubPlayApp).repository }
    val scope = rememberCoroutineScope()
    val shortcuts by repo.shortcuts.collectAsStateWithLifecycle(initialValue = emptyList())

    var showAdd by remember { mutableStateOf(false) }
    var newTitle by remember { mutableStateOf("") }
    var newUrl by remember { mutableStateOf("") }
    var addError by remember { mutableStateOf<String?>(null) }
    var toDelete by remember { mutableStateOf<ShortcutEntity?>(null) }

    LaunchedEffect(Unit) {
        repo.ensureShortcutsSeeded()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "off_header") {
            Column {
                Text(
                    text = "Oficiais",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Atalhos para Pluto TV, Crunchyroll, MANGA Plus, WEBTOON e canais oficiais no YouTube. Os domínios oficiais abrem no WebView com tela cheia e mídia protegida (Widevine); sites que bloqueiam WebView ou links externos abrem em Custom Tabs.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = HubTextMuted
                )
                Spacer(Modifier.height(12.dp))
                Button(onClick = {
                    newTitle = ""
                    newUrl = ""
                    addError = null
                    showAdd = true
                }) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Adicionar atalho")
                }
            }
        }

        if (shortcuts.isEmpty()) {
            item(key = "off_empty") {
                Text(
                    text = "Nenhum atalho. Toque em \"Adicionar atalho\" ou aguarde o carregamento dos padrões.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = HubTextMuted
                )
            }
        }

        items(shortcuts, key = { it.id }) { shortcut ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        context.startActivity(
                            Intent(context, WebViewActivity::class.java)
                                .putExtra(WebViewActivity.EXTRA_URL, shortcut.url)
                                .putExtra(WebViewActivity.EXTRA_TITLE, shortcut.title)
                        )
                    },
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Public,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = shortcut.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = Uri.parse(shortcut.url).host ?: shortcut.url,
                            style = MaterialTheme.typography.bodySmall,
                            color = HubTextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = { toDelete = shortcut }) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Remover atalho",
                            tint = HubTextMuted
                        )
                    }
                }
            }
        }
    }

    if (showAdd) {
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Novo atalho") },
            text = {
                Column {
                    OutlinedTextField(
                        value = newTitle,
                        onValueChange = { newTitle = it },
                        label = { Text("Título") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = newUrl,
                        onValueChange = { newUrl = it },
                        label = { Text("URL (https://...)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    addError?.let { error ->
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = error,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        val result = repo.addShortcut(newTitle, newUrl)
                        if (result.isSuccess) {
                            showAdd = false
                        } else {
                            addError = result.exceptionOrNull()?.message ?: "Não foi possível adicionar."
                        }
                    }
                }) { Text("Adicionar") }
            },
            dismissButton = {
                TextButton(onClick = { showAdd = false }) { Text("Cancelar") }
            }
        )
    }

    toDelete?.let { shortcut ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Remover atalho?") },
            text = { Text("Remover \"${shortcut.title}\" da lista de atalhos?") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch { repo.deleteShortcut(shortcut.id) }
                    toDelete = null
                }) { Text("Remover") }
            },
            dismissButton = {
                TextButton(onClick = { toDelete = null }) { Text("Cancelar") }
            }
        )
    }
}
