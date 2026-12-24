package com.anon.hubplay.reader

import android.graphics.Bitmap
import android.os.Bundle
import android.util.LruCache
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.anon.hubplay.HubPlayApp
import com.anon.hubplay.ui.theme.HubPlayTheme
import com.anon.hubplay.ui.theme.HubTextMuted
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

data class ReaderUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val title: String = "",
    val pageCount: Int = 0,
    val initialPage: Int = 0,
    val mediaId: String = ""
)

class ReaderActivity : ComponentActivity() {

    companion object {
        const val EXTRA_MEDIA_ID = "media_id"
    }

    private val repo get() = (application as HubPlayApp).repository
    private var uiState by mutableStateOf(ReaderUiState())
    private var source: PageSource? = null
    private var lastPage: Int = 0
    private var mediaId: String = ""

    private val pageCache: LruCache<String, Bitmap> by lazy {
        val maxBytes = (Runtime.getRuntime().maxMemory() / 6).toInt().coerceAtLeast(16 * 1024 * 1024)
        object : LruCache<String, Bitmap>(maxBytes) {
            override fun sizeOf(key: String, value: Bitmap): Int =
                value.allocationByteCount.coerceAtLeast(1)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        mediaId = intent.getStringExtra(EXTRA_MEDIA_ID).orEmpty()
        if (mediaId.isEmpty()) {
            finish()
            return
        }
        uiState = uiState.copy(mediaId = mediaId)
        setContent {
            HubPlayTheme {
                ReaderContent(
                    state = uiState,
                    loadPage = { index, width -> loadPage(index, width) },
                    onPageChanged = { page -> onPageChanged(page) },
                    onRetry = { openReader() },
                    onBack = { finish() }
                )
            }
        }
        openReader()
    }

    private fun openReader() {
        lifecycleScope.launch {
            uiState = uiState.copy(loading = true, error = null)
            runCatching { source?.close() }
            source = null
            pageCache.evictAll()
            val item = repo.getItem(mediaId)
            if (item == null) {
                uiState = uiState.copy(
                    loading = false,
                    error = "Item não encontrado na biblioteca. Reescaneie a pasta na aba Biblioteca."
                )
                return@launch
            }
            val saved = repo.getProgress(mediaId)
            try {
                val opened = PageSources.open(this@ReaderActivity, item)
                source = opened
                val start = (saved?.page ?: 0).coerceIn(0, (opened.pageCount - 1).coerceAtLeast(0))
                lastPage = start
                uiState = uiState.copy(
                    loading = false,
                    error = null,
                    title = item.title,
                    pageCount = opened.pageCount,
                    initialPage = start
                )
            } catch (e: Exception) {
                uiState = uiState.copy(
                    loading = false,
                    error = e.message ?: "Não foi possível abrir o arquivo. Pode estar corrompido ou a pasta foi removida."
                )
            }
        }
    }

    private suspend fun loadPage(index: Int, targetWidth: Int): Result<Bitmap> = withContext(Dispatchers.IO) {
        val bucket = (targetWidth / 100).coerceAtLeast(1)
        val key = "$index:$bucket"
        val cached = pageCache.get(key)
        if (cached != null && !cached.isRecycled) {
            return@withContext Result.success(cached)
        }
        val src = source ?: return@withContext Result.failure(Exception("Leitor fechado."))
        try {
            val bitmap = src.loadPage(index, targetWidth)
            pageCache.put(key, bitmap)
            Result.success(bitmap)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun onPageChanged(page: Int) {
        lastPage = page
        val count = uiState.pageCount
        if (count <= 0) return
        lifecycleScope.launch(Dispatchers.IO) {
            repo.saveReaderProgress(mediaId, page, count)
        }
    }

    override fun onPause() {
        super.onPause()
        val count = uiState.pageCount
        if (count > 0) {
            val page = lastPage
            val id = mediaId
            CoroutineScope(Dispatchers.IO).launch { repo.saveReaderProgress(id, page, count) }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        runCatching { source?.close() }
        source = null
        pageCache.evictAll()
    }
}

@Composable
private fun ReaderContent(
    state: ReaderUiState,
    loadPage: suspend (Int, Int) -> Result<Bitmap>,
    onPageChanged: (Int) -> Unit,
    onRetry: () -> Unit,
    onBack: () -> Unit
) {
    when {
        state.loading -> Box(
            modifier = Modifier.fillMaxSize().background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(12.dp))
                Text("Abrindo leitor...", color = HubTextMuted)
            }
        }
        state.error != null -> Box(
            modifier = Modifier.fillMaxSize().background(Color.Black).padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Não foi possível abrir",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = state.error,
                    style = MaterialTheme.typography.bodyMedium,
                    color = HubTextMuted
                )
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextButton(onClick = onBack) { Text("Voltar") }
                    Button(onClick = onRetry) { Text("Tentar novamente") }
                }
            }
        }
        else -> ReaderReady(
            state = state,
            loadPage = loadPage,
            onPageChanged = onPageChanged,
            onBack = onBack
        )
    }
}

private enum class ReaderMode { PAGE, WEBTOON }

@Composable
private fun ReaderReady(
    state: ReaderUiState,
    loadPage: suspend (Int, Int) -> Result<Bitmap>,
    onPageChanged: (Int) -> Unit,
    onBack: () -> Unit
) {
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val screenWidthDp = configuration.screenWidthDp
    val screenWidthPx = with(density) { screenWidthDp.dp.toPx().toInt() }.coerceAtLeast(480)

    var mode by rememberSaveable { mutableStateOf(ReaderMode.PAGE.name) }
    var rtl by rememberSaveable { mutableStateOf(true) }
    var zoom by rememberSaveable { mutableFloatStateOf(1f) }
    var controlsVisible by remember { mutableStateOf(true) }
    var currentPage by rememberSaveable { mutableIntStateOf(state.initialPage) }
    var seekRequest by remember { mutableStateOf<Int?>(null) }
    var sliderPage by remember { mutableStateOf<Float?>(null) }

    fun reportPage(page: Int) {
        val clamped = page.coerceIn(0, (state.pageCount - 1).coerceAtLeast(0))
        if (clamped != currentPage) currentPage = clamped
        onPageChanged(clamped)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) {
                detectTapGestures(onTap = { controlsVisible = !controlsVisible })
            }
    ) {
        if (state.pageCount <= 0) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Arquivo sem páginas.", color = HubTextMuted)
            }
        } else if (mode == ReaderMode.PAGE.name) {
            PagePager(
                pageCount = state.pageCount,
                initialPage = currentPage,
                rtl = rtl,
                targetWidth = screenWidthPx,
                loadPage = loadPage,
                seekRequest = seekRequest,
                onSeekHandled = { seekRequest = null },
                onPageChanged = { reportPage(it) },
                onToggleControls = { controlsVisible = !controlsVisible }
            )
        } else {
            WebtoonViewer(
                pageCount = state.pageCount,
                initialPage = currentPage,
                zoom = zoom,
                screenWidthDp = screenWidthDp,
                screenWidthPx = screenWidthPx,
                loadPage = loadPage,
                seekRequest = seekRequest,
                onSeekHandled = { seekRequest = null },
                onPageChanged = { reportPage(it) }
            )
        }

        if (controlsVisible) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Black.copy(alpha = 0.82f), Color.Transparent)
                        )
                    )
                    .statusBarsPadding()
                    .padding(4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar", tint = Color.White)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = state.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Página ${currentPage + 1} de ${state.pageCount}",
                            style = MaterialTheme.typography.labelSmall,
                            color = HubTextMuted
                        )
                    }
                    IconButton(onClick = {
                        mode = if (mode == ReaderMode.PAGE.name) ReaderMode.WEBTOON.name else ReaderMode.PAGE.name
                    }) {
                        Icon(
                            imageVector = if (mode == ReaderMode.PAGE.name) Icons.Default.ViewAgenda else Icons.Default.MenuBook,
                            contentDescription = if (mode == ReaderMode.PAGE.name) "Modo webtoon" else "Modo página",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (mode == ReaderMode.PAGE.name) {
                        IconButton(onClick = { rtl = !rtl }) {
                            Icon(
                                imageVector = Icons.Default.SwapHoriz,
                                contentDescription = if (rtl) "Direção direita para esquerda" else "Direção esquerda para direita",
                                tint = if (rtl) MaterialTheme.colorScheme.primary else Color.White
                            )
                        }
                    }
                }
                if (mode == ReaderMode.WEBTOON.name) {
                    Row(
                        modifier = Modifier.padding(start = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(onClick = { zoom = (zoom - 0.25f).coerceAtLeast(1f) }) {
                            Icon(Icons.Default.ZoomOut, contentDescription = "Diminuir zoom", tint = Color.White)
                        }
                        Text(
                            text = "${(zoom * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                        IconButton(onClick = { zoom = (zoom + 0.25f).coerceAtMost(2.5f) }) {
                            Icon(Icons.Default.ZoomIn, contentDescription = "Aumentar zoom", tint = Color.White)
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                        )
                    )
                    .navigationBarsPadding()
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (state.pageCount > 1) {
                    val sliderValue = (sliderPage ?: currentPage.toFloat())
                        .coerceIn(0f, (state.pageCount - 1).toFloat())
                    Slider(
                        value = sliderValue,
                        onValueChange = { sliderPage = it },
                        onValueChangeFinished = {
                            val target = (sliderPage ?: currentPage.toFloat())
                                .roundToInt()
                                .coerceIn(0, state.pageCount - 1)
                            sliderPage = null
                            seekRequest = target
                        },
                        valueRange = 0f..(state.pageCount - 1).toFloat(),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
                    )
                }
                Text(
                    text = if (mode == ReaderMode.PAGE.name) {
                        if (rtl) "Página · direita → esquerda" else "Página · esquerda → direita"
                    } else {
                        "Webtoon vertical"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = HubTextMuted
                )
            }
        }
    }
}

@Composable
private fun PagePager(
    pageCount: Int,
    initialPage: Int,
    rtl: Boolean,
    targetWidth: Int,
    loadPage: suspend (Int, Int) -> Result<Bitmap>,
    seekRequest: Int?,
    onSeekHandled: () -> Unit,
    onPageChanged: (Int) -> Unit,
    onToggleControls: () -> Unit
) {
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { pageCount })
    var zoomed by remember { mutableStateOf(false) }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.collect { page ->
            zoomed = false
            onPageChanged(page)
        }
    }

    LaunchedEffect(seekRequest) {
        val target = seekRequest
        if (target != null) {
            pagerState.scrollToPage(target.coerceIn(0, (pageCount - 1).coerceAtLeast(0)))
            onSeekHandled()
        }
    }

    HorizontalPager(
        state = pagerState,
        reverseLayout = rtl,
        beyondViewportPageCount = 1,
        userScrollEnabled = !zoomed,
        modifier = Modifier.fillMaxSize(),
        key = { it }
    ) { index ->
        ZoomablePage(
            index = index,
            targetWidth = targetWidth,
            active = index == pagerState.currentPage,
            loadPage = loadPage,
            onZoomChanged = { zoomed = it },
            onToggleControls = onToggleControls
        )
    }
}

@Composable
private fun ZoomablePage(
    index: Int,
    targetWidth: Int,
    active: Boolean,
    loadPage: suspend (Int, Int) -> Result<Bitmap>,
    onZoomChanged: (Boolean) -> Unit,
    onToggleControls: () -> Unit
) {
    var scale by remember(index) { mutableFloatStateOf(1f) }
    var offset by remember(index) { mutableStateOf(Offset.Zero) }

    LaunchedEffect(active) {
        if (!active) {
            scale = 1f
            offset = Offset.Zero
            onZoomChanged(false)
        }
    }

    DisposableEffect(index) {
        onDispose { onZoomChanged(false) }
    }

    val pageResult by produceState<Result<Bitmap>?>(initialValue = null, index, targetWidth) {
        value = loadPage(index, targetWidth)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationX = offset.x
                translationY = offset.y
            }
            .pointerInput(index) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    while (true) {
                        val event = awaitPointerEvent()
                        val pressed = event.changes.count { it.pressed }
                        if (pressed == 0) break
                        if (pressed >= 2 || scale > 1.001f) {
                            val zoomChange = event.calculateZoom()
                            val panChange = event.calculatePan()
                            if (zoomChange != 1f || panChange != Offset.Zero) {
                                val newScale = (scale * zoomChange).coerceIn(1f, 4f)
                                scale = newScale
                                offset = if (newScale > 1.001f) offset + panChange else Offset.Zero
                                onZoomChanged(newScale > 1.001f)
                                event.changes.forEach { it.consume() }
                            }
                        }
                    }
                }
            }
            .pointerInput(index) {
                detectTapGestures(
                    onTap = { onToggleControls() },
                    onDoubleTap = {
                        if (scale > 1.001f) {
                            scale = 1f
                            offset = Offset.Zero
                            onZoomChanged(false)
                        } else {
                            scale = 2f
                            onZoomChanged(true)
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        when (val result = pageResult) {
            null -> CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            else -> {
                val bitmap = result.getOrNull()
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "Página ${index + 1}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Text(
                            text = "Erro na página ${index + 1}",
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = result.exceptionOrNull()?.message ?: "Falha ao carregar a página.",
                            color = HubTextMuted,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WebtoonViewer(
    pageCount: Int,
    initialPage: Int,
    zoom: Float,
    screenWidthDp: Int,
    screenWidthPx: Int,
    loadPage: suspend (Int, Int) -> Result<Bitmap>,
    seekRequest: Int?,
    onSeekHandled: () -> Unit,
    onPageChanged: (Int) -> Unit
) {
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialPage.coerceIn(0, (pageCount - 1).coerceAtLeast(0)))
    val hScroll = rememberScrollState()
    val density = LocalDensity.current

    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex }.collect { page ->
            onPageChanged(page)
        }
    }

    LaunchedEffect(seekRequest) {
        val target = seekRequest
        if (target != null) {
            listState.scrollToItem(target.coerceIn(0, (pageCount - 1).coerceAtLeast(0)))
            onSeekHandled()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .horizontalScroll(hScroll)
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .width(with(density) { (screenWidthDp * zoom).dp })
                .fillMaxHeight()
                .align(Alignment.TopStart)
        ) {
            items(count = pageCount, key = { it }) { index ->
                WebtoonPage(
                    index = index,
                    targetWidth = (screenWidthPx * zoom).toInt().coerceAtLeast(480),
                    loadPage = loadPage
                )
            }
        }
    }
}

@Composable
private fun WebtoonPage(
    index: Int,
    targetWidth: Int,
    loadPage: suspend (Int, Int) -> Result<Bitmap>
) {
    val pageResult by produceState<Result<Bitmap>?>(initialValue = null, index, targetWidth) {
        value = loadPage(index, targetWidth)
    }
    val result = pageResult
    when {
        result == null -> Box(
            modifier = Modifier.fillMaxWidth().height(320.dp),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
        result.isSuccess -> {
            val bitmap = result.getOrThrow()
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Página ${index + 1}",
                contentScale = ContentScale.FillWidth,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(bitmap.width.toFloat() / bitmap.height.coerceAtLeast(1).toFloat())
            )
        }
        else -> Box(
            modifier = Modifier.fillMaxWidth().height(200.dp).padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Erro na página ${index + 1}: ${result.exceptionOrNull()?.message ?: "falha ao carregar"}",
                color = Color.White,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
