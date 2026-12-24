package com.example.ui.character

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

object HapticCookieFeedback {

    /**
     * Triggers an energetic, joyful multi-pulse hardware vibration choreographed to
     * cookies/berries falling across the full screen and bouncing off your buddy!
     */
    fun triggerCookieDropVibration(context: Context, isGoalCelebration: Boolean) {
        val vibrator = resolveVibrator(context) ?: return
        if (!vibrator.hasVibrator()) return

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val timings = if (isGoalCelebration) {
                    longArrayOf(0, 55, 65, 60, 65, 70, 65, 95, 60, 75, 65, 130, 70, 90)
                } else {
                    longArrayOf(0, 45, 70, 55, 75, 65, 75, 100, 65, 75)
                }
                val amplitudes = if (isGoalCelebration) {
                    intArrayOf(0, 160, 0, 190, 0, 220, 0, 255, 0, 200, 0, 255, 0, 210)
                } else {
                    intArrayOf(0, 150, 0, 185, 0, 220, 0, 255, 0, 195)
                }
                vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                @Suppress("DEPRECATION")
                val pattern = if (isGoalCelebration) {
                    longArrayOf(0, 60, 65, 70, 65, 95, 65, 125)
                } else {
                    longArrayOf(0, 45, 70, 55, 75, 90)
                }
                @Suppress("DEPRECATION")
                vibrator.vibrate(pattern, -1)
            }
        } catch (_: Exception) {
            // Gracefully ignore if device blocks vibration in silent/DND mode
        }
    }

    private fun resolveVibrator(context: Context): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(VibratorManager::class.java)
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }
}
