package app.legenda.core.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack

/**
 * Radio static streamed through an [AudioTrack] on its own thread. [fadeOut] fades it out over
 * 200 ms; the thread then stops and releases the track.
 */
internal class RadioStatic(initialVolume: Float, seed: Int) {

    private val stream = StaticStream(RATE, seed, initialVolume)
    private val thread = Thread({ playSafely() }, "legenda-radio").apply { isDaemon = true }

    fun start() = thread.start()

    fun fadeOut() = stream.requestStop()

    /** The voice still plays without static when no audio track is free. */
    private fun playSafely() {
        try {
            playLoop()
        } catch (e: RuntimeException) {
            stream.requestStop()
        }
    }

    private fun playLoop() {
        val minBuffer = AudioTrack.getMinBufferSize(RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val track = AudioTrack.Builder()
            .setAudioAttributes(AudioAttrs.speech)
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(RATE)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setTransferMode(AudioTrack.MODE_STREAM)
            .setBufferSizeInBytes(maxOf(minBuffer, BLOCK * 2 * 2))
            .build()
        try {
            track.play()
            val block = ShortArray(BLOCK)
            while (!stream.finished) {
                stream.render(block)
                if (track.write(block, 0, block.size) < 0) break
            }
        } finally {
            if (track.state == AudioTrack.STATE_INITIALIZED) track.stop()
            track.release()
        }
    }

    private companion object {
        const val RATE = 22_050
        const val BLOCK = 512
    }
}

/** Shared audio attributes: speech for voice and static, sonification for short effects. */
internal object AudioAttrs {
    val speech: AudioAttributes by lazy {
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
    }

    val sonification: AudioAttributes by lazy {
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
    }
}
