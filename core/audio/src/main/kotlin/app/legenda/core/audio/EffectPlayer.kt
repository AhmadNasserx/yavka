package app.legenda.core.audio

import android.media.AudioFormat
import android.media.AudioTrack
import java.util.EnumMap
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * Plays pre-rendered effects. Each effect keeps one static-mode [AudioTrack], rendered on first use;
 * playback is queued on a single background thread so the caller never blocks.
 */
internal class EffectPlayer {

    private val worker: ExecutorService = Executors.newSingleThreadExecutor { task ->
        Thread(task, "legenda-effects").apply { isDaemon = true }
    }
    private val tracks = EnumMap<Effect, AudioTrack>(Effect::class.java)

    fun play(effect: Effect) {
        worker.execute { playNow(effect) }
    }

    /** A device without a free audio track stays silent; a sound effect must never end the app. */
    private fun playNow(effect: Effect) {
        try {
            val track = tracks.getOrPut(effect) { create(effect) }
            track.stop()
            track.setPlaybackHeadPosition(0)
            track.play()
        } catch (e: RuntimeException) {
            tracks.remove(effect)?.release()
        }
    }

    private fun create(effect: Effect): AudioTrack {
        val pcm = EffectSynth.render(effect)
        val track = AudioTrack.Builder()
            .setAudioAttributes(AudioAttrs.sonification)
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(EffectSynth.RATE)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(pcm.size * 2)
            .build()
        track.write(pcm, 0, pcm.size)
        return track
    }
}
