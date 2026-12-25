package casa.nuviofy.tv.player

import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.roundToInt
import kotlin.math.tanh

/**
 * Volume 0-200% math ported from Atlas/Nuviofy.
 * 0..100% maps to AudioTrack / ExoPlayer.volume; 100..200% boosts decoded PCM
 * up to +6.02 dB with a smooth tanh soft limiter above -1 dBFS (JOELHO).
 */
object GanhoMath {
    const val MAX_PCT = 200
    const val JOELHO = 0.8912509f

    fun pct(p: Int): Int = p.coerceIn(0, MAX_PCT)
    fun volumePlayer(p: Int): Float = minOf(100, pct(p)) / 100f
    fun reforco(p: Int): Float = maxOf(100, pct(p)) / 100f
    fun decibeis(p: Int): Double = if (pct(p) <= 0) -120.0 else 20.0 * log10(pct(p) / 100.0)

    fun amostra(x: Float, g: Float): Float {
        if (g <= 1f) return x
        val y = x * g
        val a = abs(y)
        if (a <= JOELHO) return y
        val faixa = 1f - JOELHO
        val c = JOELHO + faixa * tanh((a - JOELHO) / faixa)
        return if (y < 0f) -c else c
    }

    fun pcm16(s: Short, g: Float): Short {
        if (g <= 1f) return s
        val v = (amostra(s / 32768f, g) * 32768f).roundToInt()
        return v.coerceIn(-32768, 32767).toShort()
    }
}
