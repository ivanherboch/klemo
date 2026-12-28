package com.ivanherboch.klemo.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import com.ivanherboch.klemo.R
import com.ivanherboch.klemo.content.Face
import com.ivanherboch.klemo.content.Noise
import com.ivanherboch.klemo.content.Rhythm
import com.ivanherboch.klemo.content.Sounding
import com.ivanherboch.klemo.content.rhythm
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

/**
 * Vrai quand l'enfant doit deviner ce qui fait le bruit : Léo ne joue pas, il écoute avec lui, une patte à l'oreille. Montrer l'instrument donnerait
 * la réponse.
 */
internal val LocalMystery = staticCompositionLocalOf { false }

/** Léo pendant un bruit, à l'instant [ms] : il le joue sur son [instrument], ou il l'écoute. [still] : Android supprime les animations. */
internal class Performance(val instrument: Sounding?, private val rhythm: Rhythm, private val ms: Long, private val still: Boolean) {
    /** Il souffle, ou il sourit. */
    val mouth: Mouth? = if (instrument == Sounding.TRUMPET || instrument == Sounding.FLUTE) Mouth(half = 5f, open = 0f) else null

    /** La tête bat la mesure, sauf quand elle tient l'instrument ; elle se penche pour mieux entendre. */
    val nod: Float = when (instrument) {
        null -> 4f + if (still) 0f else 1.2f * sin(ms / 420f)
        Sounding.TRUMPET, Sounding.FLUTE -> 0f
        else -> if (still) 0f else 1.8f * rhythm.swing(ms)
    }

    /** Ses pattes et ce qu'elles tiennent, par-dessus tout le reste. */
    fun draw(scope: DrawScope) = with(scope) {
        // L'instrument arrive dans ses pattes, sans surgir d'un coup.
        val size = if (still) 1f else 0.8f + 0.2f * (ms / ARRIVES_MS).coerceAtMost(1f)
        scale(size, Offset(MIDDLE, 165f)) { hold() }
        if (instrument != null) notes(rhythm, ms, still, from = instrument.voice)
    }

    private fun DrawScope.hold() {
        when (instrument) {
            Sounding.DRUM -> {
                piece(LeoPiece.DRUM)
                // Une baguette, puis l'autre : elle attend levée, et tombe juste sur le coup.
                turned(-8f + 22f * hit(0, every = 2), LEFT_ELBOW, LeoPiece.LEFT_STICK)
                turned(8f - 22f * hit(1, every = 2), RIGHT_ELBOW, LeoPiece.RIGHT_STICK)
            }
            Sounding.WOOD_BLOCK -> {
                piece(LeoPiece.WOOD_BLOCK)
                turned(17f - 18f * hit(0, every = 1), RIGHT_ELBOW, LeoPiece.MALLET)
            }
            Sounding.BELL -> {
                piece(LeoPiece.LEFT_ARM)
                turned(9f * swing(), RIGHT_ELBOW, LeoPiece.BELL)
            }
            Sounding.MARACAS -> {
                turned(8f * swing(), LEFT_ELBOW, LeoPiece.LEFT_MARACA)
                turned(8f * swing(), RIGHT_ELBOW, LeoPiece.RIGHT_MARACA)
            }
            Sounding.TRUMPET -> turned(1.5f - 5f * blow(), LIPS, LeoPiece.TRUMPET)
            Sounding.FLUTE -> turned(3f * blow() * if (rhythm.last(ms) % 2 == 0) 1f else -1f, LIPS, LeoPiece.FLUTE)
            else -> {
                piece(LeoPiece.LEFT_ARM)
                piece(LeoPiece.LISTENING_ARM)
            }
        }
    }

    private fun DrawScope.turned(degrees: Float, pivot: Offset, what: LeoPiece) = rotate(degrees, pivot) { piece(what) }

    private fun hit(first: Int, every: Int) = if (still) 0f else rhythm.hit(ms, first, every)
    private fun swing() = if (still) 0f else rhythm.swing(ms)
    private fun blow() = if (still) 1f else rhythm.blow(ms)

    /** Là d'où sortent les notes. */
    private val Sounding.voice: Offset
        get() = when (this) {
            Sounding.TRUMPET -> Offset(214f, 116f)
            Sounding.BELL -> Offset(214f, 134f)
            Sounding.MARACAS -> Offset(212f, 118f)
            else -> Offset(212f, 146f)
        }

    companion object {
        /** Ce que Léo fait de [noise], ou null s'il n'a rien à montrer : la locomotive siffle toute seule. */
        fun of(noise: Noise, mystery: Boolean, ms: Long, still: Boolean): Performance? = when {
            mystery -> Performance(null, noise.rhythm, ms, still)
            noise.instrument != null -> Performance(noise.instrument, noise.rhythm, ms, still)
            else -> null
        }

        private const val ARRIVES_MS = 160f
        private const val MIDDLE = 120f
        private val LEFT_ELBOW = Offset(66f, 166f)
        private val RIGHT_ELBOW = Offset(174f, 166f)
        private val LIPS = Offset(MIDDLE, 135f)
    }
}

// ---- Les gestes ----

private const val FALL_MS = 80f
private const val RISE_MS = 170f

/** À quel point la baguette touche la peau, de 0 (levée) à 1 : pour les coups numéro [first], [first] + [every]… Elle tombe vite et remonte doucement. */
internal fun Rhythm.hit(ms: Long, first: Int = 0, every: Int = 1): Float = (first until beats.size step every).maxOfOrNull { index ->
    val since = (ms - beats[index]).toFloat()
    when {
        since < -FALL_MS || since > RISE_MS -> 0f
        since < 0f -> (1f + since / FALL_MS).let { it * it }
        else -> 1f - since / RISE_MS
    }
} ?: 0f

/** Un balancement de -1 à 1, d'un côté puis de l'autre à chaque note ; après la dernière, il s'éteint. */
internal fun Rhythm.swing(ms: Long): Float {
    val index = last(ms)
    val from = if (index < 0) 0f else if (index % 2 == 0) 1f else -1f
    val since = (ms - beats.getOrElse(index) { 0 }).toFloat()
    val next = beats.getOrNull(index + 1) ?: return from * exp(-since / 260f) * cos(since * PI.toFloat() / 190f)
    val part = (since / (next - beats.getOrElse(index) { 0 }).coerceAtLeast(1)).coerceIn(0f, 1f)
    val to = if (index % 2 == 0) -1f else 1f
    return from + (to - from) * (1f - cos(part * PI.toFloat())) / 2f
}

/** Le souffle, de 0 à 1 : il monte au début d'une note et retombe à la fin. */
internal fun Rhythm.blow(ms: Long): Float {
    val index = last(ms)
    if (index < 0) return 0f
    return minOf((ms - beats[index]) / 70f, (end(index) - ms) / 90f).coerceIn(0f, 1f)
}

// ---- Les notes qui s'envolent ----

internal val MUSIC_NOTES = listOf(R.drawable.dessin_note_red, R.drawable.dessin_note_blue, R.drawable.dessin_note_green)

/** Plus rapprochées, elles feraient un essaim. */
private const val NOTES_APART_MS = 340
private const val FLIGHT_MS = 1_000f
private const val NOTE_SIDE = 34f

/**
 * À chaque coup, une note sort de [from] ; elle reste là tant qu'il s'entend, puis s'envole en s'effaçant. Repère de 240, comme Léo.
 * Sans animations, deux notes attendent, immobiles.
 */
private fun DrawScope.notes(rhythm: Rhythm, ms: Long, still: Boolean, from: Offset) {
    if (still) {
        note(MUSIC_NOTES[0], from + Offset(-4f, -26f), 1f, 1f)
        note(MUSIC_NOTES[1], from + Offset(14f, -58f), 0.9f, 1f)
        return
    }
    var shown = 0
    var latest = Int.MIN_VALUE / 2
    rhythm.beats.forEachIndexed { index, beat ->
        if (beat - latest < NOTES_APART_MS) return@forEachIndexed
        latest = beat
        val number = shown++
        val since = ms - beat
        if (since < 0) return@forEachIndexed
        val held = minOf(rhythm.end(index), beat + NOTES_APART_MS.coerceAtLeast(rhythm.end(index) - beat)) - beat
        val flight = ((since - held) / FLIGHT_MS).coerceAtLeast(0f)
        if (flight >= 1f) return@forEachIndexed
        val grown = (since / 140f).coerceAtMost(1f)
        val side = if (number % 2 == 0) -1f else 1f
        val at = from + Offset(side * (6f + 14f * flight) + 3f * sin(since / 110f), -14f - 6f * grown - 74f * flight)
        note(MUSIC_NOTES[number % MUSIC_NOTES.size], at, (0.55f + 0.45f * grown) * (1f - 0.25f * flight), (1.6f * (1f - flight)).coerceAtMost(1f))
    }
}

private fun DrawScope.note(@DrawableRes res: Int, center: Offset, size: Float, alpha: Float) {
    val side = NOTE_SIDE * size
    render(Renders[res], center.x - side / 2f, center.y - side / 2f, side, side, alpha)
}

/**
 * La grande image d'un bruit : elle tressaute au rythme de ce qu'on entend. [notes] : des notes s'en échappent ; inutile quand Léo joue juste à côté.
 */
@Composable
internal fun SoundingArt(face: Face, noise: Noise, notes: Boolean, modifier: Modifier = Modifier) {
    val playing = LocalPlaying.current
    val time = rememberCalmTime()
    Box(modifier) {
        FaceArt(
            face,
            Modifier.fillMaxSize().graphicsLayer {
                // Le temps ne se lit que si on entend quelque chose : le reste du temps, rien ne se redessine.
                val heard = playing.value?.takeIf { it.noise == noise } ?: return@graphicsLayer
                time?.value ?: return@graphicsLayer
                val ms = heard.elapsedMs
                transformOrigin = TransformOrigin(0.5f, 0.9f)
                rotationZ = 2.5f * noise.rhythm.swing(ms)
                val squash = 0.05f * noise.rhythm.hit(ms)
                scaleX = 1f + squash
                scaleY = 1f - squash
            },
        )
        if (notes) LivelyCanvas(Modifier.fillMaxSize()) {
            val heard = playing.value?.takeIf { it.noise == noise } ?: return@LivelyCanvas
            val still = time?.value == null
            val unit = size.minDimension / LEO_SIDE
            scale(unit, Offset.Zero) { notes(noise.rhythm, heard.elapsedMs, still, from = Offset(size.width / unit / 2f, 96f)) }
        }
    }
}
