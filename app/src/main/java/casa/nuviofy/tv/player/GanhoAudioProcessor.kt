package casa.nuviofy.tv.player

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Media3 PCM gain processor ported from Atlas/Nuviofy for 100-200% boost.
 */
@androidx.annotation.OptIn(UnstableApi::class)
class GanhoAudioProcessor : BaseAudioProcessor() {
    @Volatile
    var ganho: Float = 1f

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        val enc = inputAudioFormat.encoding
        if (enc != C.ENCODING_PCM_16BIT && enc != C.ENCODING_PCM_FLOAT) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val g = ganho
        if (g <= 1f) {
            val remaining = inputBuffer.remaining()
            val out = replaceOutputBuffer(remaining)
            out.put(inputBuffer)
            out.flip()
            return
        }
        val isFloat = inputAudioFormat.encoding == C.ENCODING_PCM_FLOAT
        val remaining = inputBuffer.remaining()
        val out = replaceOutputBuffer(remaining).order(ByteOrder.nativeOrder())
        val src = inputBuffer.duplicate().order(ByteOrder.nativeOrder())
        if (isFloat) {
            while (src.remaining() >= 4) {
                out.putFloat(GanhoMath.amostra(src.float, g))
            }
        } else {
            while (src.remaining() >= 2) {
                out.putShort(GanhoMath.pcm16(src.short, g))
            }
        }
        inputBuffer.position(inputBuffer.limit())
        out.flip()
    }
}
