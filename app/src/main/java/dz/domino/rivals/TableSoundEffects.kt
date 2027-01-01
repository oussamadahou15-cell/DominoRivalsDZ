package dz.domino.rivals

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.AudioManager
import android.media.ToneGenerator
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Procedural tabletop Foley. The samples are synthesized locally so no external
 * audio files or network permissions are required.
 */
class TableSoundEffects {
    private val tones = ToneGenerator(AudioManager.STREAM_MUSIC, 55)
    private val sampleRate = 22050

    fun fait() { tones.startTone(ToneGenerator.TONE_PROP_NACK, 150) }
    fun balaa() { tones.startTone(ToneGenerator.TONE_PROP_ACK, 280) }

    /** Short gritty friction sound while a domino is dragged over felt/wood. */
    fun drag() {
        val count = (sampleRate * 0.34).toInt()
        val random = Random.Default
        val samples = ShortArray(count)
        var filtered = 0.0
        for (i in samples.indices) {
            val t = i.toDouble() / sampleRate
            val edge = (t / 0.035).coerceAtMost(1.0) *
                ((0.34 - t) / 0.055).coerceIn(0.0, 1.0)
            val grit = (random.nextDouble() * 2.0 - 1.0)
            filtered = filtered * 0.72 + grit * 0.28
            val flutter = 0.72 + 0.28 * sin(2.0 * PI * 17.0 * t)
            samples[i] = (filtered * edge * flutter * 5200.0).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        play(samples)
    }

    /** Two distinct, close-spaced domino knocks on a hard tabletop. */
    fun qarqaba() {
        val one = knock(0.105)
        val gap = ShortArray((sampleRate * 0.075).toInt())
        val two = knock(0.105, 0.82)
        play(one + gap + two)
    }

    private fun knock(duration: Double, level: Double = 1.0): ShortArray {
        val count = (sampleRate * duration).toInt()
        val random = Random.Default
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            val envelope = exp(-t * 34.0)
            val body = sin(2.0 * PI * 185.0 * t) * 0.62 +
                sin(2.0 * PI * 420.0 * t) * 0.23 +
                (random.nextDouble() * 2.0 - 1.0) * 0.15
            (body * envelope * level * 19000.0).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    private fun play(samples: ShortArray) {
        Thread {
            var track: AudioTrack? = null
            try {
                val format = AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
                track = AudioTrack.Builder()
                    .setAudioAttributes(AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build())
                    .setAudioFormat(format)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .setBufferSizeInBytes(maxOf(samples.size * 2, 4096))
                    .build()
                track.play()
                var offset = 0
                while (offset < samples.size) {
                    val written = track.write(samples, offset, samples.size - offset)
                    if (written <= 0) break
                    offset += written
                }
                track.stop()
            } catch (_: Exception) {
                // Audio is optional; gameplay must continue if a device rejects playback.
            } finally {
                track?.release()
            }
        }.start()
    }

    fun release() { tones.release() }
}
