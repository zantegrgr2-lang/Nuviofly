package casa.nuviofy.tv.ui.screens

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import casa.nuviofy.tv.data.PlaybackTarget
import casa.nuviofy.tv.data.StremioSubtitle
import casa.nuviofy.tv.data.SubtitleLanguages
import casa.nuviofy.tv.player.DownmixAudioProcessor
import casa.nuviofy.tv.player.GanhoAudioProcessor
import casa.nuviofy.tv.player.GanhoMath
import casa.nuviofy.tv.player.LiveWindowRecovery
import casa.nuviofy.tv.player.TipoMidia
import casa.nuviofy.tv.ui.components.OnScreenClockPill
import casa.nuviofy.tv.ui.components.PlasmaLoader
import casa.nuviofy.tv.ui.theme.ErrorCoral
import casa.nuviofy.tv.ui.theme.IceSecondary
import casa.nuviofy.tv.ui.theme.LiveEmerald
import casa.nuviofy.tv.ui.theme.LocalAppStrings
import casa.nuviofy.tv.ui.theme.ObsidianBg
import casa.nuviofy.tv.ui.theme.ObsidianOutlineSubtle
import casa.nuviofy.tv.ui.theme.ObsidianSurface
import casa.nuviofy.tv.ui.theme.ObsidianSurfaceVariant
import casa.nuviofy.tv.ui.theme.TextMuted
import casa.nuviofy.tv.ui.theme.TextPrimary
import casa.nuviofy.tv.ui.theme.TextSecondary
import casa.nuviofy.tv.ui.theme.localizedLanguageName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class PlayerSubtitleTrackOption(
    val group: Tracks.Group,
    val trackIndex: Int,
    val languageDisplay: String,
    val detailLabel: String,
    val rawLangCode: String?,
    val isSelected: Boolean,
    val isExternal: Boolean
)

private data class PlayerAudioTrackOption(
    val group: Tracks.Group,
    val trackIndex: Int,
    val languageDisplay: String,
    val detailLabel: String,
    val isSelected: Boolean
)

@OptIn(ExperimentalMaterial3Api::class)
@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    target: PlaybackTarget,
    initialVolumePct: Int,
    downmixToStereo: Boolean,
    reduceMotion: Boolean,
    showOnScreenClock: Boolean = true,
    onClose: (Long, Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val str = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    val gainProcessor = remember { GanhoAudioProcessor() }
    val downmixProcessor = remember { DownmixAudioProcessor().apply { ativo = downmixToStereo } }

    var volumePct by remember { mutableIntStateOf(initialVolumePct.coerceIn(0, 200)) }
    var isPlaying by remember { mutableStateOf(true) }
    var isBuffering by remember { mutableStateOf(true) }
    var controlsVisible by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var probedOnce by remember { mutableStateOf(false) }
    var showSubtitleSheet by remember { mutableStateOf(false) }
    var subtitleTrackOptions by remember { mutableStateOf<List<PlayerSubtitleTrackOption>>(emptyList()) }
    var audioTrackOptions by remember { mutableStateOf<List<PlayerAudioTrackOption>>(emptyList()) }
    var subtitlesDisabled by remember(target.url) {
        mutableStateOf(
            target.subtitleUrl.isNullOrBlank() &&
                SubtitleLanguages.isOff(target.preferredSubtitleLang)
        )
    }

    val player = remember {
        val renderersFactory = object : DefaultRenderersFactory(context) {
            override fun buildAudioSink(
                context: android.content.Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ) = DefaultAudioSink.Builder(context)
                .setAudioProcessors(arrayOf(downmixProcessor, gainProcessor))
                .setEnableFloatOutput(enableFloatOutput)
                .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                .build()
        }
        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent(TipoMidia.BROWSER_UA)
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(10_000)
            .setReadTimeoutMs(15_000)

        ExoPlayer.Builder(context, renderersFactory)
            .setMediaSourceFactory(DefaultMediaSourceFactory(httpFactory))
            .build()
    }

    val liveRecovery = remember {
        LiveWindowRecovery(
            schedule = { r, ms -> mainHandler.postDelayed(r, ms) },
            unschedule = { r -> mainHandler.removeCallbacks(r) },
            active = { true },
            onStatus = { recovering -> isBuffering = recovering }
        )
    }

    fun applyVolume(pct: Int) {
        val clamped = GanhoMath.pct(pct)
        player.volume = GanhoMath.volumePlayer(clamped)
        gainProcessor.ganho = GanhoMath.reforco(clamped)
    }

    fun extractSubtitleTracks(tracks: Tracks): List<PlayerSubtitleTrackOption> {
        val options = mutableListOf<PlayerSubtitleTrackOption>()
        tracks.groups.forEach { group ->
            if (group.type != C.TRACK_TYPE_TEXT) return@forEach
            for (i in 0 until group.length) {
                if (!group.isTrackSupported(i)) continue
                val format = group.getTrackFormat(i)
                val rawLang = format.language
                val langDisplay = SubtitleLanguages.displayName(rawLang ?: format.label)
                val isExternal = format.id?.startsWith("ext_") == true
                val detail = format.label?.takeIf { it.isNotBlank() && !it.equals(langDisplay, true) }
                    ?: if (isExternal) "External Stremio Track" else "Embedded Track"
                options.add(
                    PlayerSubtitleTrackOption(
                        group = group,
                        trackIndex = i,
                        languageDisplay = langDisplay,
                        detailLabel = detail,
                        rawLangCode = rawLang,
                        isSelected = group.isTrackSelected(i),
                        isExternal = isExternal
                    )
                )
            }
        }
        return options
    }

    fun extractAudioTracks(tracks: Tracks): List<PlayerAudioTrackOption> {
        val options = mutableListOf<PlayerAudioTrackOption>()
        tracks.groups.forEach { group ->
            if (group.type != C.TRACK_TYPE_AUDIO) return@forEach
            for (i in 0 until group.length) {
                if (!group.isTrackSupported(i)) continue
                val format = group.getTrackFormat(i)
                val rawLang = format.language
                val langDisplay = rawLang?.let { SubtitleLanguages.displayName(it) }
                    ?: format.label?.takeIf { it.isNotBlank() }
                    ?: if (str.isGreek) "Προεπιλεγμένος Ήχος" else "Default Audio"
                val channels = when (format.channelCount) {
                    6 -> "5.1"
                    8 -> "7.1"
                    2 -> "Stereo"
                    1 -> "Mono"
                    else -> if (format.channelCount > 0) "${format.channelCount}ch" else null
                }
                val detail = listOfNotNull(
                    format.label?.takeIf { it.isNotBlank() && !it.equals(langDisplay, true) },
                    channels,
                    format.codecs?.takeIf { it.isNotBlank() }
                ).joinToString(" • ").ifBlank {
                    if (str.isGreek) "Κανάλι ήχου" else "Audio track"
                }
                options.add(
                    PlayerAudioTrackOption(
                        group = group,
                        trackIndex = i,
                        languageDisplay = langDisplay,
                        detailLabel = detail,
                        isSelected = group.isTrackSelected(i)
                    )
                )
            }
        }
        return options
    }

    fun buildExternalSubtitleConfigs(): List<MediaItem.SubtitleConfiguration> {
        val combined = buildList {
            target.subtitleUrl?.takeIf { it.isNotBlank() }?.let { directUrl ->
                val alreadyInList = target.subtitles.any { it.url == directUrl }
                if (!alreadyInList) {
                    add(
                        StremioSubtitle(
                            id = "selected",
                            url = directUrl,
                            lang = target.subtitleLang ?: target.preferredSubtitleLang,
                            addonName = "Selected"
                        )
                    )
                }
            }
            addAll(target.subtitles)
        }.distinctBy { it.url.trim() }.take(30)

        return combined.mapIndexed { idx, sub ->
            val subUrl = sub.url.trim()
            val subMime = when {
                subUrl.contains(".vtt", ignoreCase = true) -> MimeTypes.TEXT_VTT
                subUrl.contains(".ass", ignoreCase = true) || subUrl.contains(".ssa", ignoreCase = true) -> MimeTypes.TEXT_SSA
                subUrl.contains(".ttml", ignoreCase = true) || subUrl.contains(".dfxp", ignoreCase = true) -> MimeTypes.APPLICATION_TTML
                else -> MimeTypes.APPLICATION_SUBRIP
            }
            val langTag = SubtitleLanguages.bcp47Code(sub.lang) ?: sub.lang
            val readableLang = SubtitleLanguages.displayName(sub.lang)
            val labelSuffix = sub.label.takeIf { it.isNotBlank() } ?: sub.addonName
            val readableLabel = if (labelSuffix.isNotBlank()) "$readableLang • $labelSuffix" else readableLang

            val builder = MediaItem.SubtitleConfiguration.Builder(android.net.Uri.parse(subUrl))
                .setId("ext_${idx}_${sub.id}")
                .setMimeType(subMime)
                .setLanguage(langTag)
                .setLabel(readableLabel)

            if (!target.subtitleUrl.isNullOrBlank() && subUrl == target.subtitleUrl.trim()) {
                builder.setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
            }
            builder.build()
        }
    }

    fun prepareStream(url: String, mime: String?) {
        errorMessage = null
        isBuffering = true
        val itemBuilder = MediaItem.Builder().setUri(url)
        if (!mime.isNullOrBlank()) itemBuilder.setMimeType(mime)

        val externalSubs = buildExternalSubtitleConfigs()
        if (externalSubs.isNotEmpty()) {
            itemBuilder.setSubtitleConfigurations(externalSubs)
        }

        val disableSubtitlesInitially = target.subtitleUrl.isNullOrBlank() &&
            SubtitleLanguages.isOff(target.preferredSubtitleLang)
        subtitlesDisabled = disableSubtitlesInitially

        val trackParamsBuilder = player.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, disableSubtitlesInitially)
        val preferredCodes = SubtitleLanguages.media3PreferredLanguages(
            primaryName = target.preferredSubtitleLang,
            secondaryName = target.secondarySubtitleLang
        )
        if (preferredCodes.isNotEmpty()) {
            trackParamsBuilder.setPreferredTextLanguages(*preferredCodes.toTypedArray())
        }
        val preferredAudioCodes = SubtitleLanguages.media3PreferredLanguages(
            primaryName = target.preferredAudioLang
        )
        if (preferredAudioCodes.isNotEmpty()) {
            trackParamsBuilder.setPreferredAudioLanguages(*preferredAudioCodes.toTypedArray())
        }
        player.trackSelectionParameters = trackParamsBuilder.build()

        player.setMediaItem(itemBuilder.build())
        if (!target.isLive && target.resumePositionMs > 0L) {
            player.seekTo(target.resumePositionMs)
        }
        player.prepare()
        player.playWhenReady = true
    }

    DisposableEffect(player, target.url) {
        applyVolume(volumePct)
        prepareStream(target.url, TipoMidia.guessMime(target.url))

        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    liveRecovery.markReady()
                    durationMs = player.duration.coerceAtLeast(0L)
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onTracksChanged(tracks: Tracks) {
                subtitleTrackOptions = extractSubtitleTracks(tracks)
                audioTrackOptions = extractAudioTracks(tracks)
                subtitlesDisabled = player.trackSelectionParameters.disabledTrackTypes.contains(C.TRACK_TYPE_TEXT)
            }

            override fun onPlayerError(error: PlaybackException) {
                if (target.isLive && liveRecovery.recover(
                        player = player,
                        error = error,
                        nowMs = SystemClock.elapsedRealtime(),
                        onFailed = { errorMessage = "Live stream disconnected. Tap Retry." }
                    )
                ) return

                if (!probedOnce) {
                    probedOnce = true
                    scope.launch {
                        val det = withContext(Dispatchers.IO) { TipoMidia.probe(target.url) }
                        if (det?.mime != null) {
                            prepareStream(target.url, det.mime)
                        } else {
                            isBuffering = false
                            errorMessage = error.localizedMessage ?: "Unable to play this stream."
                        }
                    }
                } else {
                    isBuffering = false
                    errorMessage = error.localizedMessage ?: "Unable to play this stream."
                }
            }
        }
        player.addListener(listener)

        onDispose {
            liveRecovery.cancel()
            player.removeListener(listener)
            player.release()
        }
    }

    LaunchedEffect(player) {
        while (true) {
            positionMs = player.currentPosition.coerceAtLeast(0L)
            durationMs = player.duration.coerceAtLeast(0L)
            delay(500L)
        }
    }

    BackHandler {
        onClose(player.currentPosition.coerceAtLeast(0L), player.duration.coerceAtLeast(0L))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) { controlsVisible = !controlsVisible }
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    this.player = player
                    useController = false
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Buffering Plasma Rings
        if (isBuffering && errorMessage == null) {
            PlasmaLoader(
                size = 84.dp,
                reducedMotion = reduceMotion,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        // Error overlay
        if (errorMessage != null) {
            Surface(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp),
                shape = RoundedCornerShape(20.dp),
                color = ObsidianSurface.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, ErrorCoral.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(str.playbackErrorTitle, style = MaterialTheme.typography.titleLarge, color = ErrorCoral)
                    Text(errorMessage.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { prepareStream(target.url, TipoMidia.guessMime(target.url)) },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = ObsidianBg)
                        ) {
                            Text(str.retry)
                        }
                        Button(
                            onClick = { onClose(positionMs, durationMs) },
                            colors = ButtonDefaults.buttonColors(containerColor = ObsidianBg, contentColor = TextPrimary)
                        ) {
                            Text(str.close)
                        }
                    }
                }
            }
        }

        if (showOnScreenClock && !controlsVisible) {
            OnScreenClockPill(
                subtle = true,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 14.dp, end = 16.dp)
            )
        }

        // Glass controls overlay
        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to ObsidianBg.copy(alpha = 0.78f),
                            0.35f to Color.Transparent,
                            0.65f to Color.Transparent,
                            1f to ObsidianBg.copy(alpha = 0.92f)
                        )
                    )
            ) {
                // Top bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = ObsidianSurface.copy(alpha = 0.72f),
                        border = BorderStroke(0.75.dp, ObsidianOutlineSubtle)
                    ) {
                        IconButton(
                            onClick = { onClose(positionMs, durationMs) },
                            modifier = Modifier.testTag("player_back_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Close player",
                                tint = TextPrimary
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = target.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            maxLines = 1
                        )
                        Text(
                            text = target.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (target.isLive) LiveEmerald else TextSecondary,
                            maxLines = 1
                        )
                    }
                    if (target.isLive) {
                        Surface(
                            shape = CircleShape,
                            color = LiveEmerald.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, LiveEmerald)
                        ) {
                            Text(
                                text = "LIVE",
                                style = MaterialTheme.typography.labelSmall,
                                color = LiveEmerald,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                    if (showOnScreenClock) {
                        OnScreenClockPill()
                    }
                    val hasActiveSub = !subtitlesDisabled && subtitleTrackOptions.any { it.isSelected }
                    Surface(
                        shape = CircleShape,
                        color = ObsidianSurface.copy(alpha = 0.72f),
                        border = BorderStroke(
                            0.75.dp,
                            if (hasActiveSub) MaterialTheme.colorScheme.primary.copy(alpha = 0.65f) else ObsidianOutlineSubtle
                        )
                    ) {
                        IconButton(
                            onClick = { showSubtitleSheet = true },
                            modifier = Modifier.testTag("player_subtitles_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Subtitles,
                                contentDescription = "Subtitle languages",
                                tint = if (hasActiveSub) MaterialTheme.colorScheme.primary else TextPrimary
                            )
                        }
                    }
                }

                // Center playback controls
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalArrangement = Arrangement.spacedBy(28.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!target.isLive) {
                        IconButton(onClick = { player.seekTo((player.currentPosition - 10_000L).coerceAtLeast(0L)) }) {
                            Icon(Icons.Filled.Replay10, contentDescription = "Back 10s", tint = Color.White, modifier = Modifier.size(34.dp))
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(64.dp)
                            .clickable {
                                if (player.isPlaying) player.pause() else player.play()
                            }
                            .testTag("player_play_pause_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = ObsidianBg,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                    if (!target.isLive) {
                        IconButton(onClick = { player.seekTo(player.currentPosition + 10_000L) }) {
                            Icon(Icons.Filled.Forward10, contentDescription = "Forward 10s", tint = Color.White, modifier = Modifier.size(34.dp))
                        }
                    }
                }

                // Bottom glass bar with seek & 0-200% boost slider
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!target.isLive && durationMs > 0L) {
                        Slider(
                            value = positionMs.toFloat().coerceIn(0f, durationMs.toFloat()),
                            onValueChange = { player.seekTo(it.toLong()) },
                            valueRange = 0f..durationMs.toFloat(),
                            colors = SliderDefaults.colors(
                                thumbColor = IceSecondary,
                                activeTrackColor = MaterialTheme.colorScheme.primary
                            )
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(formatTime(positionMs), style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                            Text(formatTime(durationMs), style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Volume boost",
                            tint = IceSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Slider(
                            value = volumePct.toFloat(),
                            onValueChange = {
                                volumePct = it.toInt()
                                applyVolume(volumePct)
                            },
                            valueRange = 0f..200f,
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(
                                thumbColor = IceSecondary,
                                activeTrackColor = IceSecondary
                            )
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "${volumePct}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (volumePct > 100) IceSecondary else TextSecondary
                        )
                    }
                }
            }
        }
    }

    if (showSubtitleSheet) {
        val activeSubTrack = subtitleTrackOptions.firstOrNull { it.isSelected }
        val activeAudioTrack = audioTrackOptions.firstOrNull { it.isSelected }
        val activeSubSummary = when {
            subtitlesDisabled || activeSubTrack == null -> str.off
            else -> str.localizedLanguageName(activeSubTrack.languageDisplay)
        }
        val activeAudioSummary = activeAudioTrack?.let { str.localizedLanguageName(it.languageDisplay) }
            ?: str.localizedLanguageName(target.preferredAudioLang)
        ModalBottomSheet(
            onDismissRequest = { showSubtitleSheet = false },
            containerColor = ObsidianSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = str.audioAndSubtitlesTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary
                    )
                    Text(
                        text = "${str.activePrefix}: $activeAudioSummary • $activeSubSummary",
                        style = MaterialTheme.typography.bodySmall,
                        color = IceSecondary
                    )
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (audioTrackOptions.isNotEmpty()) {
                        item {
                            Text(
                                text = str.audioTracksSection,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 2.dp, bottom = 2.dp)
                            )
                        }
                        itemsIndexed(audioTrackOptions) { index, audioOpt ->
                            val accent = MaterialTheme.colorScheme.primary
                            val isSelected = audioOpt.isSelected
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        player.trackSelectionParameters = player.trackSelectionParameters
                                            .buildUpon()
                                            .setOverrideForType(
                                                TrackSelectionOverride(
                                                    audioOpt.group.mediaTrackGroup,
                                                    audioOpt.trackIndex
                                                )
                                            )
                                            .build()
                                        showSubtitleSheet = false
                                    }
                                    .testTag("player_audio_track_$index"),
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) accent.copy(alpha = 0.16f) else ObsidianSurfaceVariant,
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 0.75.dp,
                                    color = if (isSelected) accent else ObsidianOutlineSubtle
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = str.localizedLanguageName(audioOpt.languageDisplay),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (isSelected) accent else TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = audioOpt.detailLabel,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (isSelected) {
                                        Icon(Icons.Filled.Check, contentDescription = "Selected", tint = accent)
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = str.subtitleTracksSection,
                            style = MaterialTheme.typography.labelLarge,
                            color = IceSecondary,
                            modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                        )
                    }

                    item {
                        val offSelected = subtitlesDisabled || activeSubTrack == null
                        val accent = MaterialTheme.colorScheme.primary
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    subtitlesDisabled = true
                                    player.trackSelectionParameters = player.trackSelectionParameters
                                        .buildUpon()
                                        .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                                        .build()
                                    showSubtitleSheet = false
                                }
                                .testTag("player_subtitle_off_option"),
                            shape = RoundedCornerShape(14.dp),
                            color = if (offSelected) accent.copy(alpha = 0.16f) else ObsidianSurfaceVariant,
                            border = BorderStroke(
                                width = if (offSelected) 1.5.dp else 0.75.dp,
                                color = if (offSelected) accent else ObsidianOutlineSubtle
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = str.off,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (offSelected) accent else TextPrimary
                                    )
                                    Text(
                                        text = str.hideAllSubtitles,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted
                                    )
                                }
                                if (offSelected) {
                                    Icon(Icons.Filled.Check, contentDescription = "Selected", tint = accent)
                                }
                            }
                        }
                    }

                    if (subtitleTrackOptions.isEmpty()) {
                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = ObsidianSurfaceVariant,
                                border = BorderStroke(0.75.dp, ObsidianOutlineSubtle)
                            ) {
                                Text(
                                    text = str.noSubtitleTracksFound,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    } else {
                        itemsIndexed(subtitleTrackOptions) { index, option ->
                            val isSelected = !subtitlesDisabled && option.isSelected
                            val accent = MaterialTheme.colorScheme.primary
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        subtitlesDisabled = false
                                        player.trackSelectionParameters = player.trackSelectionParameters
                                            .buildUpon()
                                            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                            .setOverrideForType(
                                                TrackSelectionOverride(
                                                    option.group.mediaTrackGroup,
                                                    option.trackIndex
                                                )
                                            )
                                            .build()
                                        showSubtitleSheet = false
                                    }
                                    .testTag("player_subtitle_track_$index"),
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) accent.copy(alpha = 0.16f) else ObsidianSurfaceVariant,
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 0.75.dp,
                                    color = if (isSelected) accent else ObsidianOutlineSubtle
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = str.localizedLanguageName(option.languageDisplay),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (isSelected) accent else TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = option.detailLabel,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = ObsidianBg
                                        ) {
                                            Text(
                                                text = if (option.isExternal) str.externalBadge else str.embeddedBadge,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (option.isExternal) IceSecondary else LiveEmerald,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                        if (isSelected) {
                                            Icon(Icons.Filled.Check, contentDescription = "Selected", tint = accent)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.size(8.dp))
            }
        }
    }
}

private fun formatTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}
