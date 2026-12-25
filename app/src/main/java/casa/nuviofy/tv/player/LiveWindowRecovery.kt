package casa.nuviofy.tv.player

import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.hls.playlist.HlsPlaylistTracker

/**
 * Bounded live HLS window recovery policy ported from Atlas/Nuviofy.
 */
@androidx.annotation.OptIn(UnstableApi::class)
class LiveWindowRecovery(
    private val schedule: (Runnable, Long) -> Unit,
    private val unschedule: (Runnable) -> Unit,
    private val active: () -> Boolean,
    private val onStatus: (Boolean) -> Unit = {}
) {
    private var pending: Runnable? = null
    private var windowStart = -1L
    private var attempts = 0

    fun recover(player: Player, error: PlaybackException, nowMs: Long, onFailed: () -> Unit): Boolean {
        if (!active()) return false
        val isReset = error.errorCode == PlaybackException.ERROR_CODE_IO_UNSPECIFIED &&
            generateSequence(error.cause) { it.cause }.take(8)
                .any { it is HlsPlaylistTracker.PlaylistResetException }
        if (error.errorCode != PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW &&
            !(isReset && player.isCurrentMediaItemLive)
        ) return false
        if (pending != null) return false
        if (windowStart < 0L || nowMs - windowStart >= 60_000L) {
            windowStart = nowMs
            attempts = 0
        }
        if (attempts >= 2) return false
        attempts++

        val deadline = object : Runnable {
            override fun run() {
                if (pending !== this) return
                pending = null
                if (active()) {
                    if (player.playbackState == Player.STATE_READY) {
                        onStatus(false)
                    } else {
                        try {
                            player.stop()
                        } finally {
                            onStatus(false)
                            onFailed()
                        }
                    }
                }
            }
        }
        pending = deadline
        return try {
            onStatus(true)
            player.seekToDefaultPosition()
            player.prepare()
            if (pending === deadline) schedule(deadline, 10_000L)
            true
        } catch (_: Exception) {
            cancel()
            false
        }
    }

    fun markReady() {
        cancel()
    }

    fun cancel() {
        val task = pending ?: return
        pending = null
        unschedule(task)
        onStatus(false)
    }
}
