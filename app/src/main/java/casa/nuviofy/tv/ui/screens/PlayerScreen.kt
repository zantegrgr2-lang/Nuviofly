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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import casa.nuviofy.tv.data.PlaybackTarget
import casa.nuviofy.tv.player.DownmixAudioProcessor
import casa.nuviofy.tv.player.GanhoAudioProcessor
import casa.nuviofy.tv.player.GanhoMath
import casa.nuviofy.tv.player.LiveWindowRecovery
import casa.nuviofy.tv.player.TipoMidia
import casa.nuviofy.tv.ui.components.PlasmaLoader
import casa.nuviofy.tv.ui.theme.ErrorCoral
import casa.nuviofy.tv.ui.theme.IceSecondary
import casa.nuviofy.tv.ui.theme.LiveEmerald
import casa.nuviofy.tv.ui.theme.ObsidianBg
import casa.nuviofy.tv.ui.theme.ObsidianOutlineSubtle
import casa.nuviofy.tv.ui.theme.ObsidianSurface
import casa.nuviofy.tv.ui.theme.TextPrimary
import casa.nuviofy.tv.ui.theme.TextSecondary
import casa.nuviofy.tv.ui.theme.VioletPrimary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    target: PlaybackTarget,
    initialVolumePct: Int,
    downmixToStereo: Boolean,
    reduceMotion: Boolean,
    onClose: (Long, Long) -> Unit,
    modifier: Modifier = Modifier
) {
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

    fun prepareStream(url: String, mime: String?) {
        errorMessage = null
        isBuffering = true
        val itemBuilder = MediaItem.Builder().setUri(url)
        if (!mime.isNullOrBlank()) itemBuilder.setMimeType(mime)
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
                    Text("Playback error", style = MaterialTheme.typography.titleLarge, color = ErrorCoral)
                    Text(errorMessage.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { prepareStream(target.url, TipoMidia.guessMime(target.url)) },
                            colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary, contentColor = ObsidianBg)
                        ) {
                            Text("Retry")
                        }
                        Button(
                            onClick = { onClose(positionMs, durationMs) },
                            colors = ButtonDefaults.buttonColors(containerColor = ObsidianBg, contentColor = TextPrimary)
                        ) {
                            Text("Close")
                        }
                    }
                }
            }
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
                        color = VioletPrimary,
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
                                activeTrackColor = VioletPrimary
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
}

private fun formatTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}
