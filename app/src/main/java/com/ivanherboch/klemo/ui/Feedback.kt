package com.ivanherboch.klemo.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.staticCompositionLocalOf
import com.ivanherboch.klemo.R
import java.io.Closeable

/**
 * Retours sensoriels de Klémo (appui, réussite, à réessayer, fin de séance) : vibration et bruitage doux.
 * Un enfant qui ne lit pas comprend ainsi tout de suite l'effet de son geste. La voix pédagogique
 * reste gérée par l'interface Voice ; les bruitages sont joués plus bas pour ne jamais la couvrir.
 */
class Feedback(context: Context) : Closeable {
    private val appContext = context.applicationContext
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= 31) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private var pool: SoundPool? = null
    private var sounds: Map<Int, Int> = emptyMap()
    private var lastSuccessAt = 0L

    /** Retour haptique activable dans les réglages parents. */
    @Volatile
    var hapticsEnabled = true

    /** Bruitages activables dans les réglages parents (« Effets sonores »). */
    @Volatile
    var soundsEnabled = true

    /** Charge les bruitages à l'avance pour que le tout premier appui réponde immédiatement. */
    fun prepareSounds() {
        if (pool != null) return
        runCatching {
            val created = SoundPool.Builder()
                .setMaxStreams(3)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                .build()
            pool = created
            sounds = listOf(R.raw.fx_tap, R.raw.fx_success, R.raw.fx_retry, R.raw.fx_party)
                .associateWith { created.load(appContext, it, 1) }
        }
    }

    private fun sound(res: Int, volume: Float) {
        if (!soundsEnabled) return
        prepareSounds()
        val id = sounds[res] ?: return
        runCatching { pool?.play(id, volume, volume, 1, 0, 1f) }
    }

    private fun buzz(effect: VibrationEffect) {
        if (!hapticsEnabled) return
        runCatching { vibrator?.takeIf { it.hasVibrator() }?.vibrate(effect) }
    }

    /** Vibration brève et petite bulle sonore d'appui sur un bouton. */
    fun key() {
        buzz(VibrationEffect.createOneShot(8, 45))
        tapSound()
    }

    fun tapSound() = sound(R.raw.fx_tap, 0.30f)

    // ---- La flèche verte, un pouf rempli d'eau ----

    /** Le pouf s'enfonce sous le doigt : un choc sourd et rond, comme un coussin qui touche le sol. */
    fun cushionDown() = cushion(THUD, PRESS_SCALE) { if (Build.VERSION.SDK_INT >= 29) VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK) else VibrationEffect.createOneShot(18, 110) }

    /** Il remonte : le même, en bien plus léger. */
    fun cushionUp() = cushion(LOW_TICK, RISE_SCALE) { if (Build.VERSION.SDK_INT >= 29) VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK) else VibrationEffect.createOneShot(8, 45) }

    /**
     * L'eau du pouf cogne sa toile, plus ou moins fort ([strength], de 0 à 1) : une touche grave et très brève, toujours plus légère que l'appui.
     * Un moteur trop simple bourdonnerait : il se tait, ou ne marque que les plus grands coups.
     */
    fun slosh(strength: Float) = cushion(LOW_TICK, SLOSH_SCALE.start + (SLOSH_SCALE.endInclusive - SLOSH_SCALE.start) * strength) {
        if (Build.VERSION.SDK_INT >= 29 && strength > STRONG) VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK) else null
    }

    private fun cushion(primitive: Int, scale: Float, otherwise: () -> VibrationEffect?) {
        val effect = if (Build.VERSION.SDK_INT >= 31 && feelsCushions) VibrationEffect.startComposition().addPrimitive(primitive, scale).compose() else otherwise()
        effect?.let(::buzz)
    }

    /** Une seule touche inconnue de l'appareil, et il ne vibrerait pas du tout. */
    private val feelsCushions by lazy { Build.VERSION.SDK_INT >= 31 && runCatching { vibrator?.areAllPrimitivesSupported(THUD, LOW_TICK) }.getOrNull() == true }

    /** Invitation douce à réessayer (jamais un signal de faute). */
    fun error() {
        buzz(VibrationEffect.createWaveform(longArrayOf(0, 30, 70, 30), intArrayOf(0, 90, 0, 90), -1))
        sound(R.raw.fx_retry, 0.45f)
    }

    /** Vibration franche et trois notes montantes pour une réussite. */
    fun success() {
        // Le geste réussi puis la correction peuvent le signaler tous deux : un seul retour suffit.
        val now = SystemClock.uptimeMillis()
        if (now - lastSuccessAt < 500L) return
        lastSuccessAt = now
        buzz(VibrationEffect.createOneShot(45, 130))
        sound(R.raw.fx_success, 0.50f)
    }

    /** Petite fanfare de fin de séance. */
    fun party() {
        buzz(VibrationEffect.createWaveform(longArrayOf(0, 40, 60, 40, 60, 90), intArrayOf(0, 110, 0, 110, 0, 150), -1))
        sound(R.raw.fx_party, 0.55f)
    }

    /** Libère les bruitages ; ils se rechargent au prochain [prepareSounds]. */
    override fun close() {
        runCatching { pool?.release() }
        pool = null
        sounds = emptyMap()
    }

    private companion object {
        /** Connus d'Android 12. */
        const val THUD = VibrationEffect.Composition.PRIMITIVE_THUD
        const val LOW_TICK = VibrationEffect.Composition.PRIMITIVE_LOW_TICK

        /** Android conseille des forces qui se distinguent d'un rapport de 1,4 au moins, et des touches très discrètes pour ce qui se répète. */
        const val PRESS_SCALE = 0.7f
        const val RISE_SCALE = 0.4f
        val SLOSH_SCALE = 0.1f..0.5f
        const val STRONG = 0.6f
    }
}

val LocalFeedback = staticCompositionLocalOf<Feedback?> { null }
