package casa.nuviofy.tv.player

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.tanh

/**
 * Multichannel (3/4/5/5.1/7.1) to stereo downmix audio processor ported from Atlas/Nuviofy.
 */
@androidx.annotation.OptIn(UnstableApi::class)
class DownmixAudioProcessor : BaseAudioProcessor() {
    @Volatile
    var ativo: Boolean = true

    private var matriz: FloatArray = FloatArray(0)

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (!ativo) return AudioProcessor.AudioFormat.NOT_SET
        val enc = inputAudioFormat.encoding
        if (enc != C.ENCODING_PCM_16BIT && enc != C.ENCODING_PCM_FLOAT) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        val m = coeficientes(inputAudioFormat.channelCount) ?: return AudioProcessor.AudioFormat.NOT_SET
        matriz = m
        return AudioProcessor.AudioFormat(inputAudioFormat.sampleRate, 2, enc)
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val canais = inputAudioFormat.channelCount
        val isFloat = inputAudioFormat.encoding == C.ENCODING_PCM_FLOAT
        val bytesAmostra = if (isFloat) 4 else 2
        val quadros = inputBuffer.remaining() / (canais * bytesAmostra)
        if (quadros == 0) {
            inputBuffer.position(inputBuffer.limit())
            return
        }
        val out = replaceOutputBuffer(quadros * 2 * bytesAmostra).order(ByteOrder.nativeOrder())
        val src = inputBuffer.duplicate().order(ByteOrder.nativeOrder())
        val m = matriz
        for (q in 0 until quadros) {
            var l = 0f
            var r = 0f
            for (c in 0 until canais) {
                val v = if (isFloat) src.float else src.short / 32768f
                l += v * m[c * 2]
                r += v * m[c * 2 + 1]
            }
            l = joelho(l)
            r = joelho(r)
            if (isFloat) {
                out.putFloat(l)
                out.putFloat(r)
            } else {
                out.putShort(pcm16(l))
                out.putShort(pcm16(r))
            }
        }
        inputBuffer.position(inputBuffer.limit())
        out.flip()
    }

    companion object {
        private const val K = 0.7071f
        private const val LIMIAR = 0.8f

        fun coeficientes(canais: Int): FloatArray? {
            val fl = floatArrayOf(1f, 0f)
            val fr = floatArrayOf(0f, 1f)
            val fc = floatArrayOf(K, K)
            val lfe = floatArrayOf(0f, 0f)
            val bl = floatArrayOf(K, 0f)
            val br = floatArrayOf(0f, K)
            val linhas = when (canais) {
                3 -> arrayOf(fl, fr, fc)
                4 -> arrayOf(fl, fr, bl, br)
                5 -> arrayOf(fl, fr, fc, bl, br)
                6 -> arrayOf(fl, fr, fc, lfe, bl, br)
                8 -> arrayOf(fl, fr, fc, lfe, bl, br, bl, br)
                else -> return null
            }
            val m = FloatArray(canais * 2)
            for (c in 0 until canais) {
                m[c * 2] = linhas[c][0]
                m[c * 2 + 1] = linhas[c][1]
            }
            return m
        }

        fun joelho(x: Float): Float {
            val a = abs(x)
            if (a <= LIMIAR) return x
            val y = LIMIAR + (1f - LIMIAR) * tanh((a - LIMIAR) / (1f - LIMIAR))
            return if (x < 0f) -y else y
        }

        fun pcm16(x: Float): Short = (x * 32767f).toInt().coerceIn(-32768, 32767).toShort()
    }
}
