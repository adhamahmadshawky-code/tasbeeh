package com.tasbeeh.app

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** Haptic feedback shared by both counters. */
class VibrationFeedback(context: Context) {
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        context.getSystemService(Vibrator::class.java)
    }

    fun playForCount(settings: VibrationSettings, count: Int) {
        if (!settings.enabled || count <= 0 || vibrator?.hasVibrator() != true) return

        if (count % settings.milestone == 0) playMilestone(settings) else playNormal(settings)
    }

    private fun playNormal(settings: VibrationSettings) {
        vibrator?.vibrate(VibrationEffect.createOneShot(settings.normalDurationMs, settings.normalAmplitude))
    }

    private fun playMilestone(settings: VibrationSettings) {
        val firstPulse = (settings.milestoneDurationMs / 3).coerceAtLeast(20)
        vibrator?.vibrate(
            VibrationEffect.createWaveform(
                longArrayOf(0, firstPulse, 45, settings.milestoneDurationMs),
                intArrayOf(0, settings.milestoneAmplitude, 0, settings.milestoneAmplitude),
                -1
            )
        )
    }
}
