package com.anon.hubplay.player

import android.app.PictureInPictureParams
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Rational
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.anon.hubplay.HubPlayApp
import com.anon.hubplay.data.MediaItemEntity
import com.anon.hubplay.library.NaturalOrder
import com.anon.hubplay.library.formatDuration
import com.anon.hubplay.library.resolveTreeDocument
import com.anon.hubplay.ui.theme.HubDanger
import com.anon.hubplay.ui.theme.HubPlayTheme
import com.anon.hubplay.ui.theme.HubTextMuted
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.roundToInt

class PlayerActivity : ComponentActivity() {

    companion object {
        const val EXTRA_MEDIA_ID = "media_id"
        const val EXTRA_URL = "url"
        const val EXTRA_TITLE = "title"
        const val EXTRA_SUBTITLE = "subtitle"
        private const val REMOTE_ID = "catalog:remote"
    }

    data class TrackOption(
        val group: Tracks.Group,
        val index: Int,
        val label: String,
        val selected: Boolean,
        val uid: String
    )

    data class PlayerScreenState(
        val loading: Boolean = true,
        val playing: Boolean = false,
        val title: String = "",
        val subtitle: String = "",
        val positionMs: Long = 0L,
        val durationMs: Long = 0L,
        val bufferedMs: Long = 0L,
        val speed: Float = 1f,
        val audioTracks: List<TrackOption> = emptyList(),
        val textTracks: List<TrackOption> = emptyList(),
        val textDisabled: Boolean = true,
        val hasNext: Boolean = false,
        val nextTitle: String? = null,
        val errorTitle: String? = null,
        val errorMessage: String? = null,
        val errorDetail: String? = null,
        val resumeNotice: String? = null,
        val controlsVisible: Boolean = true,
        val ended: Boolean = false,
        val resizeMode: Int = AspectRatioFrameLayout.RESIZE_MODE_FIT
    )

    private data class ExternalSub(val uri: Uri, val mime: String, val label: String)

    private val repo get() = (application as HubPlayApp).repository
    private var exo: ExoPlayer? = null
    private var currentItem: MediaItemEntity? = null
    private var nextItem: MediaItemEntity? = null
    private var ui by mutableStateOf(PlayerScreenState())
    private var mediaId: String = ""
    private var remoteUrl: String? = null
    private var remoteTitle: String = ""
    private var remoteSubtitle: String = ""
    private val audioManager: AudioManager by lazy { getSystemService(AudioManager::class.java) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
        volumeControlStream = AudioManager.STREAM_MUSIC

        mediaId = intent.getStringExtra(EXTRA_MEDIA_ID).orEmpty()
        remoteUrl = intent.getStringExtra(EXTRA_URL)?.takeIf { it.isNotBlank() }
        remoteTitle = intent.getStringExtra(EXTRA_TITLE).orEmpty()
        remoteSubtitle = intent.getStringExtra(EXTRA_SUBTITLE).orEmpty()
        if (mediaId.isEmpty() && remoteUrl == null) {
            finish()
            return
        }

        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .build(),
                true
            )
            .setHandleAudioBecomingNoisy(true)
            .build()
        exo = player
        player.addListener(playerListener)

        setContent {
            HubPlayTheme {
                PlayerContent(
                    state = ui,
                    player = player,
                    onBack = { finish() },
                    onTogglePlay = { togglePlay() },
                    onSeek = { seekTo(it) },
                    onSpeed = { setSpeed(it) },
                    onSelectAudio = { selectAudio(it) },
                    onSelectText = { selectText(it) },
                    onNext = { playNext() },
                    onPip = { enterPip() },
                    onCycleResize = { cycleResize() },
                    onRetry = { retry() },
                    onToggleControls = { ui = ui.copy(controlsVisible = !ui.controlsVisible) },
                    onClearNotice = { ui = ui.copy(resumeNotice = null) },
                    onTick = { tick() },
                    onSaveProgress = { saveProgressNow() },
                    getBrightness = { currentBrightness() },
                    setBrightness = { setBrightness(it) },
                    getVolume = { currentVolume() },
                    setVolume = { setVolume(it) }
                )
            }
        }

        lifecycleScope.launch {
            val remote = remoteUrl
            if (remote != null) openRemote(remote, remoteTitle, remoteSubtitle) else openMedia(mediaId)
        }
    }

    private val playerListener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            val player = exo ?: return
            when (playbackState) {
                Player.STATE_READY -> {
                    ui = ui.copy(
                        loading = false,
                        ended = false,
                        durationMs = player.duration.coerceAtLeast(0L)
                    )
                    updateTracks()
                }
                Player.STATE_ENDED -> {
                    ui = ui.copy(
                        playing = false,
                        positionMs = player.duration.coerceAtLeast(0L),
                        controlsVisible = true,
                        ended = true
                    )
                    val id = currentItem?.id
                    val dur = player.duration.coerceAtLeast(0L)
                    if (id != null && id != REMOTE_ID) {
                        CoroutineScope(Dispatchers.IO).launch {
                            repo.saveVideoProgress(id, dur, dur)
                        }
                    }
                }
                Player.STATE_BUFFERING -> {
                    if (ui.durationMs <= 0L) ui = ui.copy(loading = true)
                }
                Player.STATE_IDLE -> Unit
            }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            ui = ui.copy(
                playing = isPlaying,
                loading = if (isPlaying) false else ui.loading,
                ended = if (isPlaying) false else ui.ended
            )
            if (!isPlaying) saveProgressNow()
        }

        override fun onTracksChanged(tracks: Tracks) {
            updateTracks()
        }

        override fun onPlayerError(error: PlaybackException) {
            handleError(error)
        }
    }

    private fun subtitleFor(item: MediaItemEntity): String = when {
        item.episode > 0 -> "${item.groupTitle} · T${item.season} E${item.episode}"
        else -> item.groupTitle
    }

    private fun openRemote(url: String, title: String, subtitle: String) {
        val loaded = MediaItemEntity(
            id = REMOTE_ID,
            uri = url,
            title = title.ifBlank { "Vídeo" },
            groupTitle = subtitle,
            category = "MOVIES",
            kind = "VIDEO",
            folderUri = "",
            relativePath = ""
        )
        currentItem = loaded
        nextItem = null
        val keepSpeed = ui.speed
        val keepResize = ui.resizeMode
        ui = PlayerScreenState(
            title = loaded.title,
            subtitle = subtitle,
            loading = true,
            speed = keepSpeed,
            resizeMode = keepResize
        )
        val player = exo ?: return
        try {
            player.setMediaItem(buildMediaItem(loaded, emptyList()))
            player.setPlaybackSpeed(keepSpeed)
            player.prepare()
            player.playWhenReady = true
        } catch (e: Exception) {
            ui = ui.copy(
                loading = false,
                errorTitle = "Erro ao abrir o vídeo",
                errorMessage = e.message ?: "Não foi possível carregar o vídeo online.",
                errorDetail = e.javaClass.simpleName
            )
        }
    }

    private suspend fun openMedia(itemId: String) {
        val loaded = repo.getItem(itemId)
        if (loaded == null) {
            ui = ui.copy(
                loading = false,
                errorTitle = "Item não encontrado",
                errorMessage = "O arquivo não está mais na biblioteca. Reescaneie a pasta na aba Biblioteca."
            )
            return
        }
        currentItem = loaded
        nextItem = null
        val keepSpeed = ui.speed
        val keepResize = ui.resizeMode
        ui = PlayerScreenState(
            title = loaded.title,
            subtitle = subtitleFor(loaded),
            loading = true,
            speed = keepSpeed,
            resizeMode = keepResize
        )

        val subs = try {
            withContext(Dispatchers.IO) { findExternalSubtitles(loaded) }
        } catch (_: Exception) {
            emptyList()
        }
        val progress = repo.getProgress(itemId)
        val siblings = try {
            repo.getGroupItems(loaded.groupTitle, loaded.category)
                .sortedWith(
                    compareBy<MediaItemEntity>({ it.season }, { it.episode })
                        .thenBy(NaturalOrder) { it.title }
                )
        } catch (_: Exception) {
            emptyList()
        }
        val idx = siblings.indexOfFirst { it.id == loaded.id }
        val next = if (idx >= 0 && idx + 1 < siblings.size) siblings[idx + 1] else null
        nextItem = next
        ui = ui.copy(
            hasNext = next != null,
            nextTitle = next?.let { if (it.episode > 0) "T${it.season} E${it.episode}" else it.title }
        )

        val player = exo ?: return
        try {
            val media = buildMediaItem(loaded, subs)
            player.setMediaItem(media)
            val resumePos = if (progress != null && progress.positionMs > 5000L &&
                (progress.durationMs <= 0L || progress.positionMs < progress.durationMs - 5000L)
            ) progress.positionMs else 0L
            if (resumePos > 0L) player.seekTo(resumePos)
            player.setPlaybackSpeed(keepSpeed)
            player.prepare()
            player.playWhenReady = true
            if (resumePos > 0L) {
                ui = ui.copy(resumeNotice = "Retomando de ${formatDuration(resumePos)}")
            }
        } catch (e: SecurityException) {
            ui = ui.copy(
                loading = false,
                errorTitle = "Sem permissão",
                errorMessage = "A permissão da pasta foi revogada. Re-adicione a pasta na Biblioteca.",
                errorDetail = e.message
            )
        } catch (e: Exception) {
            ui = ui.copy(
                loading = false,
                errorTitle = "Erro ao abrir o vídeo",
                errorMessage = e.message ?: "Não foi possível preparar o arquivo.",
                errorDetail = e.javaClass.simpleName
            )
        }
    }

    private fun findExternalSubtitles(item: MediaItemEntity): List<ExternalSub> {
        val parentRel = item.relativePath.substringBeforeLast('/', "")
        val dir = resolveTreeDocument(this, item.folderUri, parentRel) ?: return emptyList()
        val baseName = item.relativePath.substringAfterLast('/').substringBeforeLast('.').lowercase()
        if (baseName.isEmpty()) return emptyList()
        val children = try {
            dir.listFiles()
        } catch (_: Exception) {
            return emptyList()
        }
        val result = mutableListOf<ExternalSub>()
        for (file in children) {
            if (!file.isFile) continue
            val name = file.name ?: continue
            val lower = name.lowercase()
            val ext = lower.substringAfterLast('.', "")
            if (ext !in setOf("srt", "ass", "ssa", "vtt")) continue
            val stem = lower.substringBeforeLast('.', lower)
            val matches = stem == baseName || stem.startsWith("$baseName.") ||
                stem.startsWith("${baseName}_") || stem.startsWith("$baseName ") ||
                stem.startsWith("${baseName}-") || stem.startsWith("$baseName(")
            if (!matches) continue
            val mime = when (ext) {
                "srt" -> MimeTypes.APPLICATION_SUBRIP
                "vtt" -> MimeTypes.TEXT_VTT
                else -> MimeTypes.TEXT_SSA
            }
            result.add(ExternalSub(file.uri, mime, "Externa: $name"))
        }
        return result.sortedWith(compareBy(NaturalOrder) { it.label })
    }

    private fun buildMediaItem(item: MediaItemEntity, subs: List<ExternalSub>): MediaItem {
        val configs = subs.map { sub ->
            MediaItem.SubtitleConfiguration.Builder(sub.uri)
                .setMimeType(sub.mime)
                .setLanguage("pt")
                .setLabel(sub.label)
                .build()
        }
        return MediaItem.Builder()
            .setUri(Uri.parse(item.uri))
            .setMediaId(item.id)
            .setSubtitleConfigurations(configs)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(item.title)
                    .setArtist(item.groupTitle)
                    .build()
            )
            .build()
    }

    private fun audioLabel(format: Format, index: Int): String {
        val lang = format.language?.lowercase().orEmpty()
        val langName = when {
            lang.startsWith("pt") -> "Português (dublado)"
            lang.startsWith("ja") -> "Japonês (original)"
            lang.startsWith("en") -> "Inglês"
            lang.startsWith("es") -> "Espanhol"
            lang.startsWith("fr") -> "Francês"
            lang.startsWith("de") -> "Alemão"
            lang.startsWith("ko") -> "Coreano"
            lang.startsWith("zh") -> "Chinês"
            lang.isNotBlank() -> lang.uppercase()
            else -> ""
        }
        val embedded = format.label?.takeIf { it.isNotBlank() }
        val parts = mutableListOf<String>()
        when {
            embedded != null && langName.isNotBlank() && !embedded.contains(langName.substringBefore(" ("), true) ->
                parts.add("$embedded · $langName")
            embedded != null -> parts.add(embedded)
            langName.isNotBlank() -> parts.add(langName)
            else -> parts.add("Áudio ${index + 1}")
        }
        format.codecs?.takeIf { it.isNotBlank() }?.let { parts.add(it) }
        format.channelCount.takeIf { it > 2 }?.let { parts.add("${it}ch") }
        return parts.joinToString(" · ")
    }

    private fun textLabel(format: Format, index: Int): String {
        val embedded = format.label?.takeIf { it.isNotBlank() }
        if (embedded != null) return embedded
        val lang = format.language?.lowercase().orEmpty()
        return when {
            lang.startsWith("pt") -> "Português"
            lang.startsWith("ja") -> "Japonês"
            lang.startsWith("en") -> "Inglês"
            lang.startsWith("es") -> "Espanhol"
            lang.isNotBlank() -> lang.uppercase()
            else -> "Legenda ${index + 1}"
        }
    }

    private fun updateTracks() {
        val player = exo ?: return
        val groups = player.currentTracks.groups
        val audio = mutableListOf<TrackOption>()
        val text = mutableListOf<TrackOption>()
        var anyTextSelected = false
        for (group in groups) {
            if (group.type == C.TRACK_TYPE_AUDIO) {
                for (i in 0 until group.length) {
                    if (!group.isTrackSupported(i)) continue
                    val format = group.getTrackFormat(i)
                    audio.add(
                        TrackOption(
                            group = group,
                            index = i,
                            label = audioLabel(format, audio.size),
                            selected = group.isTrackSelected(i),
                            uid = "${group.mediaTrackGroup.id}:$i"
                        )
                    )
                }
            } else if (group.type == C.TRACK_TYPE_TEXT) {
                for (i in 0 until group.length) {
                    val format = group.getTrackFormat(i)
                    val selected = group.isTrackSelected(i)
                    if (selected) anyTextSelected = true
                    text.add(
                        TrackOption(
                            group = group,
                            index = i,
                            label = textLabel(format, text.size),
                            selected = selected,
                            uid = "${group.mediaTrackGroup.id}:$i"
                        )
                    )
                }
            }
        }
        ui = ui.copy(audioTracks = audio, textTracks = text, textDisabled = !anyTextSelected)
    }

    private fun selectAudio(option: TrackOption) {
        val player = exo ?: return
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .setOverrideForType(TrackSelectionOverride(option.group.mediaTrackGroup, option.index))
            .build()
        updateTracks()
    }

    private fun selectText(option: TrackOption?) {
        val player = exo ?: return
        val builder = player.trackSelectionParameters.buildUpon()
        if (option == null) {
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            builder.clearOverridesOfType(C.TRACK_TYPE_TEXT)
        } else {
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            builder.setOverrideForType(TrackSelectionOverride(option.group.mediaTrackGroup, option.index))
        }
        player.trackSelectionParameters = builder.build()
        updateTracks()
    }

    private fun handleError(error: PlaybackException) {
        val (title, message) = when (error.errorCode) {
            PlaybackException.ERROR_CODE_DECODER_INIT_FAILED ->
                "Codec não suportado" to "O aparelho não conseguiu inicializar o decodificador de vídeo/áudio deste arquivo."
            PlaybackException.ERROR_CODE_DECODER_QUERY_FAILED ->
                "Codec não suportado" to "O aparelho não oferece decodificador compatível com o formato deste arquivo."
            PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED ->
                "Formato não suportado" to "Nenhum decodificador disponível para o codec usado neste arquivo."
            PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES ->
                "Formato acima do suportado" to "O codec/resolução deste arquivo excede o que o aparelho decodifica."
            PlaybackException.ERROR_CODE_DECODING_FAILED ->
                "Falha ao decodificar" to "O arquivo pode estar corrompido ou usar um codec incompatível com o aparelho."
            PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND ->
                "Arquivo não encontrado" to "A pasta foi removida ou o arquivo foi movido."
            PlaybackException.ERROR_CODE_IO_NO_PERMISSION ->
                "Sem permissão" to "A permissão da pasta foi revogada. Re-adicione a pasta na Biblioteca."
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ->
                "Sem conexão" to "Não foi possível acessar o servidor do vídeo. Verifique sua internet e tente novamente."
            PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS, PlaybackException.ERROR_CODE_IO_UNSPECIFIED ->
                "Erro ao ler o arquivo" to "Não foi possível ler o arquivo no armazenamento."
            else ->
                "Não foi possível reproduzir" to "O arquivo pode estar corrompido ou usar um formato não suportado."
        }
        val cause = error.cause?.message?.takeIf { it.isNotBlank() }
        val detail = buildString {
            append(error.errorCodeName)
            if (cause != null) append(" · ").append(cause)
        }
        exo?.pause()
        ui = ui.copy(
            loading = false,
            errorTitle = title,
            errorMessage = message,
            errorDetail = detail,
            playing = false
        )
    }

    private fun cycleResize() {
        val next = when (ui.resizeMode) {
            AspectRatioFrameLayout.RESIZE_MODE_FIT -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
            AspectRatioFrameLayout.RESIZE_MODE_ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_FILL
            else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
        }
        ui = ui.copy(resizeMode = next)
    }

    private fun togglePlay() {
        val player = exo ?: return
        if (player.playbackState == Player.STATE_ENDED) {
            player.seekTo(0L)
            ui = ui.copy(ended = false)
            player.play()
            return
        }
        if (player.isPlaying) player.pause() else player.play()
    }

    private fun seekTo(positionMs: Long) {
        val player = exo ?: return
        val duration = player.duration.takeIf { it > 0L } ?: ui.durationMs
        val target = if (duration > 0L) positionMs.coerceIn(0L, duration) else positionMs.coerceAtLeast(0L)
        player.seekTo(target)
        ui = ui.copy(positionMs = target)
    }

    private fun setSpeed(speed: Float) {
        ui = ui.copy(speed = speed)
        exo?.setPlaybackSpeed(speed)
    }

    private fun playNext() {
        val next = nextItem ?: return
        saveProgressNow()
        lifecycleScope.launch { openMedia(next.id) }
    }

    private fun retry() {
        val item = currentItem
        if (item != null && item.id == REMOTE_ID) {
            openRemote(item.uri, item.title, item.groupTitle)
            return
        }
        val id = item?.id ?: mediaId
        lifecycleScope.launch { openMedia(id) }
    }

    private fun tick() {
        val player = exo ?: return
        val position = player.currentPosition.coerceAtLeast(0L)
        val duration = player.duration.takeIf { it > 0L } ?: ui.durationMs
        val buffered = player.bufferedPosition.coerceAtLeast(0L)
        if (position != ui.positionMs || duration != ui.durationMs || buffered != ui.bufferedMs) {
            ui = ui.copy(positionMs = position, durationMs = duration, bufferedMs = buffered)
        }
    }

    private fun saveProgressNow() {
        val item = currentItem ?: return
        if (item.id == REMOTE_ID) return
        val player = exo ?: return
        val pos = player.currentPosition.coerceAtLeast(0L)
        val dur = player.duration.takeIf { it > 0L } ?: ui.durationMs
        CoroutineScope(Dispatchers.IO).launch {
            repo.saveVideoProgress(item.id, pos, dur)
        }
    }

    private fun currentBrightness(): Float {
        val attr = window.attributes.screenBrightness
        if (attr >= 0f) return attr.coerceIn(0.01f, 1f)
        return try {
            Settings.System.getInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS) / 255f
        } catch (_: Exception) {
            0.5f
        }.coerceIn(0.01f, 1f)
    }

    private fun setBrightness(level: Float) {
        val attrs = window.attributes
        attrs.screenBrightness = level.coerceIn(0.01f, 1f)
        window.attributes = attrs
    }

    private fun currentVolume(): Float {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        return audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / max
    }

    private fun setVolume(fraction: Float) {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        audioManager.setStreamVolume(
            AudioManager.STREAM_MUSIC,
            (fraction.coerceIn(0f, 1f) * max).roundToInt().coerceIn(0, max),
            0
        )
    }

    private fun enterPip() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        if (!packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)) return
        val player = exo ?: return
        val size = player.videoSize
        val ratio = if (size.width > 0 && size.height > 0) {
            val r = size.width.toFloat() / size.height.toFloat()
            when {
                r > 2.39f -> Rational(239, 100)
                r < 0.42f -> Rational(42, 100)
                else -> Rational(size.width, size.height)
            }
        } else {
            Rational(16, 9)
        }
        val params = PictureInPictureParams.Builder()
            .setAspectRatio(ratio)
            .build()
        try {
            enterPictureInPictureMode(params)
        } catch (_: IllegalStateException) {
        } catch (_: IllegalArgumentException) {
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (exo?.isPlaying == true && !isInPictureInPictureMode) {
            enterPip()
        }
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        ui = ui.copy(controlsVisible = !isInPictureInPictureMode)
    }

    override fun onStop() {
        super.onStop()
        if (!isInPictureInPictureMode) {
            saveProgressNow()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        val player = exo
        if (player != null) {
            val item = currentItem
            if (item != null && item.id != REMOTE_ID) {
                val pos = player.currentPosition.coerceAtLeast(0L)
                val dur = player.duration.takeIf { it > 0L } ?: ui.durationMs
                CoroutineScope(Dispatchers.IO).launch {
                    repo.saveVideoProgress(item.id, pos, dur)
                }
            }
            player.removeListener(playerListener)
            player.release()
        }
        exo = null
    }
}

private enum class DragMode { NONE, SEEK, BRIGHTNESS, VOLUME }

@Composable
private fun PlayerContent(
    state: PlayerActivity.PlayerScreenState,
    player: ExoPlayer,
    onBack: () -> Unit,
    onTogglePlay: () -> Unit,
    onSeek: (Long) -> Unit,
    onSpeed: (Float) -> Unit,
    onSelectAudio: (PlayerActivity.TrackOption) -> Unit,
    onSelectText: (PlayerActivity.TrackOption?) -> Unit,
    onNext: () -> Unit,
    onPip: () -> Unit,
    onCycleResize: () -> Unit,
    onRetry: () -> Unit,
    onToggleControls: () -> Unit,
    onClearNotice: () -> Unit,
    onTick: () -> Unit,
    onSaveProgress: () -> Unit,
    getBrightness: () -> Float,
    setBrightness: (Float) -> Unit,
    getVolume: () -> Float,
    setVolume: (Float) -> Unit
) {
    BackHandler(enabled = true) { onBack() }

    val currentState by rememberUpdatedState(state)
    val currentOnTogglePlay by rememberUpdatedState(onTogglePlay)
    val currentOnToggleControls by rememberUpdatedState(onToggleControls)
    val currentOnSeek by rememberUpdatedState(onSeek)
    val currentGetBrightness by rememberUpdatedState(getBrightness)
    val currentSetBrightness by rememberUpdatedState(setBrightness)
    val currentGetVolume by rememberUpdatedState(getVolume)
    val currentSetVolume by rememberUpdatedState(setVolume)

    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val widthPx = with(density) { configuration.screenWidthDp.dp.toPx() }.coerceAtLeast(1f)
    val heightPx = with(density) { configuration.screenHeightDp.dp.toPx() }.coerceAtLeast(1f)

    var dragMode by remember { mutableStateOf(DragMode.NONE) }
    var startX by remember { mutableFloatStateOf(0f) }
    var accumX by remember { mutableFloatStateOf(0f) }
    var accumY by remember { mutableFloatStateOf(0f) }
    var basePos by remember { mutableLongStateOf(0L) }
    var baseBrightness by remember { mutableFloatStateOf(0.5f) }
    var baseVolume by remember { mutableFloatStateOf(0.5f) }
    var hudText by remember { mutableStateOf<String?>(null) }
    var dialog by remember { mutableStateOf<String?>(null) }
    var sliderValue by remember { mutableStateOf<Float?>(null) }

    LaunchedEffect(player) {
        while (true) {
            onTick()
            delay(500L)
        }
    }

    LaunchedEffect(state.playing) {
        if (state.playing) {
            while (true) {
                delay(5000L)
                onSaveProgress()
            }
        }
    }

    LaunchedEffect(state.playing, state.controlsVisible) {
        if (state.playing && state.controlsVisible && state.errorTitle == null) {
            delay(4000L)
            onToggleControls()
        }
    }

    LaunchedEffect(state.resumeNotice) {
        if (state.resumeNotice != null) {
            delay(3000L)
            onClearNotice()
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    setShutterBackgroundColor(android.graphics.Color.BLACK)
                    this.player = player
                }
            },
            update = { view ->
                view.resizeMode = state.resizeMode
                if (view.player !== player) view.player = player
            },
            modifier = Modifier.fillMaxSize()
        )

        // Camada de gestos + controles
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { currentOnToggleControls() },
                        onDoubleTap = { currentOnTogglePlay() }
                    )
                }
                .pointerInput(widthPx, heightPx) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            startX = offset.x
                            accumX = 0f
                            accumY = 0f
                            basePos = currentState.positionMs
                            baseBrightness = currentGetBrightness()
                            baseVolume = currentGetVolume()
                            dragMode = DragMode.NONE
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            accumX += dragAmount.x
                            accumY += dragAmount.y
                            if (dragMode == DragMode.NONE) {
                                dragMode = if (abs(accumX) > abs(accumY)) {
                                    DragMode.SEEK
                                } else if (startX < widthPx / 2f) {
                                    DragMode.BRIGHTNESS
                                } else {
                                    DragMode.VOLUME
                                }
                            }
                            when (dragMode) {
                                DragMode.SEEK -> {
                                    val deltaMs = (accumX / widthPx * 120000f).toLong()
                                    val duration = currentState.durationMs.coerceAtLeast(0L)
                                    val target = (basePos + deltaMs).let { if (duration > 0L) it.coerceIn(0L, duration) else it.coerceAtLeast(0L) }
                                    val sign = if (deltaMs >= 0) "+" else "-"
                                    hudText = "$sign${formatDuration(abs(deltaMs))} → ${formatDuration(target)}"
                                }
                                DragMode.BRIGHTNESS -> {
                                    val level = (baseBrightness - accumY / heightPx).coerceIn(0.01f, 1f)
                                    currentSetBrightness(level)
                                    hudText = "Brilho ${(level * 100).roundToInt()}%"
                                }
                                DragMode.VOLUME -> {
                                    val level = (baseVolume - accumY / heightPx).coerceIn(0f, 1f)
                                    currentSetVolume(level)
                                    hudText = "Volume ${(level * 100).roundToInt()}%"
                                }
                                DragMode.NONE -> Unit
                            }
                        },
                        onDragEnd = {
                            if (dragMode == DragMode.SEEK) {
                                val deltaMs = (accumX / widthPx * 120000f).toLong()
                                val duration = currentState.durationMs.coerceAtLeast(0L)
                                val target = (basePos + deltaMs).let { if (duration > 0L) it.coerceIn(0L, duration) else it.coerceAtLeast(0L) }
                                currentOnSeek(target)
                            }
                            dragMode = DragMode.NONE
                            hudText = null
                        },
                        onDragCancel = {
                            dragMode = DragMode.NONE
                            hudText = null
                        }
                    )
                }
        ) {
            hudText?.let { text ->
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black.copy(alpha = 0.75f))
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(text, color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            }

            if (state.controlsVisible && state.errorTitle == null) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.8f), Color.Transparent)
                            )
                        )
                        .statusBarsPadding()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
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
                        if (state.subtitle.isNotBlank()) {
                            Text(
                                text = state.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = HubTextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(onClick = onCycleResize) {
                        Icon(
                            imageVector = Icons.Default.AspectRatio,
                            contentDescription = "Modo de exibição",
                            tint = if (state.resizeMode == AspectRatioFrameLayout.RESIZE_MODE_FIT) Color.White
                            else MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onPip) {
                        Icon(Icons.Default.PictureInPictureAlt, contentDescription = "Picture-in-Picture", tint = Color.White)
                    }
                    if (state.hasNext) {
                        IconButton(onClick = onNext) {
                            Icon(Icons.Default.SkipNext, contentDescription = "Próximo episódio", tint = Color.White)
                        }
                    }
                }

                if (state.ended) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.Black.copy(alpha = 0.62f))
                            .padding(horizontal = 22.dp, vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Fim",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        state.nextTitle?.let { next ->
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Próximo: $next",
                                style = MaterialTheme.typography.bodySmall,
                                color = HubTextMuted
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            TextButton(onClick = onTogglePlay) {
                                Text("Assistir de novo", color = Color.White)
                            }
                            if (state.hasNext) {
                                Button(onClick = onNext) {
                                    Text("Próximo episódio")
                                }
                            }
                        }
                    }
                } else if (state.loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    IconButton(
                        onClick = onTogglePlay,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.45f))
                    ) {
                        Icon(
                            imageVector = if (state.playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (state.playing) "Pausar" else "Reproduzir",
                            tint = Color.White,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f))
                            )
                        )
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    val duration = state.durationMs.coerceAtLeast(1L)
                    val shownPos = (sliderValue ?: state.positionMs.toFloat()).coerceIn(0f, duration.toFloat())
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = formatDuration(shownPos.toLong()),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                        Slider(
                            value = shownPos,
                            onValueChange = { sliderValue = it },
                            onValueChangeFinished = {
                                sliderValue?.let { onSeek(it.toLong()) }
                                sliderValue = null
                            },
                            valueRange = 0f..duration.toFloat(),
                            modifier = Modifier.weight(1f).padding(horizontal = 6.dp)
                        )
                        Text(
                            text = formatDuration(state.durationMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { dialog = "speed" }) {
                            Text("${state.speed}x", color = Color.White)
                        }
                        TextButton(onClick = { dialog = "audio" }) {
                            Text("Áudio (${state.audioTracks.size})", color = Color.White)
                        }
                        TextButton(onClick = { dialog = "subs" }) {
                            Text("Legendas (${state.textTracks.size})", color = Color.White)
                        }
                        if (state.hasNext) {
                            TextButton(onClick = onNext) {
                                Text("Próximo", color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }

            if (state.errorTitle != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.88f))
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = state.errorTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = state.errorMessage ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = HubTextMuted
                        )
                        state.errorDetail?.let { detail ->
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = detail,
                                style = MaterialTheme.typography.labelSmall,
                                color = HubDanger
                            )
                        }
                        Spacer(Modifier.height(18.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            TextButton(onClick = onBack) { Text("Voltar") }
                            TextButton(onClick = onRetry) { Text("Tentar novamente") }
                        }
                    }
                }
            }

            state.resumeNotice?.let { notice ->
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 150.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.Black.copy(alpha = 0.75f))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(notice, color = Color.White, style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        when (dialog) {
            "speed" -> AlertDialog(
                onDismissRequest = { dialog = null },
                title = { Text("Velocidade") },
                text = {
                    Column {
                        listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f).forEach { speed ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSpeed(speed)
                                        dialog = null
                                    }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = state.speed == speed, onClick = null)
                                Spacer(Modifier.width(8.dp))
                                Text("${speed}x")
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { dialog = null }) { Text("Fechar") } }
            )

            "audio" -> AlertDialog(
                onDismissRequest = { dialog = null },
                title = { Text("Faixa de áudio") },
                text = {
                    Column {
                        if (state.audioTracks.isEmpty()) {
                            Text("Nenhuma faixa de áudio detectada ainda.")
                        } else {
                            state.audioTracks.forEach { option ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onSelectAudio(option)
                                            dialog = null
                                        }
                                        .padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(selected = option.selected, onClick = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text(option.label, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { dialog = null }) { Text("Fechar") } }
            )

            "subs" -> AlertDialog(
                onDismissRequest = { dialog = null },
                title = { Text("Legendas") },
                text = {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectText(null)
                                    dialog = null
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = state.textDisabled, onClick = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Desligada")
                        }
                        state.textTracks.forEach { option ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSelectText(option)
                                        dialog = null
                                    }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = option.selected && !state.textDisabled, onClick = null)
                                Spacer(Modifier.width(8.dp))
                                Text(option.label, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        if (state.textTracks.isEmpty()) {
                            Text(
                                "Nenhuma legenda embutida ou externa encontrada.",
                                style = MaterialTheme.typography.bodySmall,
                                color = HubTextMuted
                            )
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { dialog = null }) { Text("Fechar") } }
            )
        }
    }
}
