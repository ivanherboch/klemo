package com.ivanherboch.klemo.ui

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.staticCompositionLocalOf
import java.io.Closeable

/**
 * Retours haptiques discrets de Klémo (touche, succès, erreur).
 * Aucun bruitage ici : l'audio pédagogique est géré par l'interface Voice.
 */
class Feedback(context: Context) : Closeable {
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= 31) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    /** Retour haptique activable dans les réglages parents. */
    @Volatile
    var hapticsEnabled = true

    private fun buzz(effect: VibrationEffect) {
        if (!hapticsEnabled) return
        runCatching { vibrator?.takeIf { it.hasVibrator() }?.vibrate(effect) }
    }

    /** Vibration brève d'appui sur un bouton. */
    fun key() = buzz(VibrationEffect.createOneShot(8, 45))

    /** Vibration double douce pour signaler une erreur. */
    fun error() = buzz(VibrationEffect.createWaveform(longArrayOf(0, 35, 70, 35), intArrayOf(0, 150, 0, 150), -1))

    /** Vibration franche pour une réussite. */
    fun success() = buzz(VibrationEffect.createOneShot(45, 130))

    override fun close() = Unit
}

val LocalFeedback = staticCompositionLocalOf<Feedback?> { null }
