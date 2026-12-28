package app.legenda.core.audio

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** Vibration through predefined effects on API 29+, and short one-shot waveforms below that. */
internal class HapticPlayer(private val appContext: Context) {

    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= 31) {
            appContext.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            appContext.getSystemService(Vibrator::class.java)
        }
    }

    fun play(haptic: Haptic) {
        val device = vibrator ?: return
        if (!device.hasVibrator()) return
        device.vibrate(effectFor(haptic))
    }

    private fun effectFor(haptic: Haptic): VibrationEffect =
        if (Build.VERSION.SDK_INT >= 29) {
            VibrationEffect.createPredefined(
                when (haptic) {
                    Haptic.LIGHT -> VibrationEffect.EFFECT_TICK
                    Haptic.SUCCESS -> VibrationEffect.EFFECT_CLICK
                    Haptic.ERROR -> VibrationEffect.EFFECT_DOUBLE_CLICK
                    Haptic.HEAVY -> VibrationEffect.EFFECT_HEAVY_CLICK
                },
            )
        } else {
            when (haptic) {
                Haptic.LIGHT -> VibrationEffect.createOneShot(12L, 60)
                Haptic.SUCCESS -> VibrationEffect.createWaveform(longArrayOf(0L, 10L, 60L, 14L), -1)
                Haptic.ERROR -> VibrationEffect.createWaveform(longArrayOf(0L, 35L, 70L, 35L), -1)
                Haptic.HEAVY -> VibrationEffect.createOneShot(40L, 255)
            }
        }
}
