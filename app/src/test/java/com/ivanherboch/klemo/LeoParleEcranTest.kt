package com.ivanherboch.klemo

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivanherboch.klemo.content.Board
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.Face
import com.ivanherboch.klemo.content.Noise
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.Sketch
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.Sounding
import com.ivanherboch.klemo.content.StepGenerator
import com.ivanherboch.klemo.feature.exercise.ExerciseActions
import com.ivanherboch.klemo.feature.exercise.SlateState
import com.ivanherboch.klemo.feature.exercise.Spoken
import com.ivanherboch.klemo.feature.exercise.StepExerciseScreen
import com.ivanherboch.klemo.feature.exercise.StepUiState
import com.ivanherboch.klemo.ui.ChildZone
import com.ivanherboch.klemo.ui.LocalPlaying
import com.ivanherboch.klemo.ui.Mouth
import com.ivanherboch.klemo.ui.Performance
import com.ivanherboch.klemo.ui.drawLeo
import com.ivanherboch.klemo.ui.mouthAt
import com.ivanherboch.klemo.ui.mouthOf
import com.ivanherboch.klemo.ui.wideMouth
import com.ivanherboch.klemo.voice.LipShape
import com.ivanherboch.klemo.voice.Lips
import com.ivanherboch.klemo.voice.Playing
import kotlin.random.Random
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Léo prononce ce qu'on entend, et joue lui-même la musique. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LeoParleEcranTest {
    @get:Rule
    val compose = createComposeRule()

    private fun sheet(name: String, columns: Int, mouths: List<Pair<String, Mouth?>>) = compose.shoot(name, Device.TABLET) {
        Column(Modifier.background(Color(0xFFBFE1A8))) {
            for (row in mouths.chunked(columns)) Row {
                for ((title, mouth) in row) Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Canvas(Modifier.size((1_390 / columns).dp)) { drawLeo(eyesOpen = 1f, mouth = mouth) }
                    Text(title, fontSize = 18.sp)
                }
            }
        }
    }

    @Test
    @Config(qualifiers = TABLET)
    fun everyShapeOfTheMouth() = sheet("leo_mouth_shapes", 6, listOf("silence" to null) + LipShape.entries.map { it.name to mouthOf(it) } + listOf("bâille" to wideMouth(1f)))

    /** Chaque bruit, à des instants qui montrent le geste : juste sur un coup, puis entre deux. */
    @Test
    @Config(qualifiers = TABLET)
    fun leoPlaysEveryNoise() = compose.shoot("leo_plays_everything", Device.TABLET) {
        val scenes = listOf(
            Noise.DRUM to 0L, Noise.DRUM to 210L, Noise.DRUM to 400L, Noise.DRUM to 1_200L, Noise.BELL to 300L, Noise.BELL to 610L,
            Noise.MARACAS to 210L, Noise.MARACAS to 380L, Noise.LOUD to 410L, Noise.SOFT to 600L, Noise.HIGH to 200L, Noise.HELD to 1_000L,
            Noise.MARSEILLAISE to 700L, Noise.MARSEILLAISE to 2_500L, Noise.FRERE_JACQUES to 1_000L, Noise.BRIEF to 60L,
        ).map { (noise, ms) -> "$noise $ms ms" to Performance.of(noise, mystery = false, ms, still = false) } + listOf(
            "devinette" to Performance.of(Noise.BELL, mystery = true, 900L, still = false), "sans animations" to Performance.of(Noise.MARSEILLAISE, mystery = false, 0L, still = true),
        )
        Column(Modifier.background(Color(0xFFBFE1A8))) {
            for (row in scenes.chunked(6)) Row {
                for ((title, performance) in row) Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Canvas(Modifier.size(230.dp)) { drawLeo(eyesOpen = 1f, mouth = performance?.mouth, nod = performance?.nod ?: 0f, performance = performance) }
                    Text(title, fontSize = 18.sp)
                }
            }
        }
    }

    @Test
    @Config(qualifiers = TABLET)
    fun aWordFrameByFrame() {
        val lips = RecordedVoice.recordings.speech("Bravo, maman !")?.lips ?: RecordedVoice.recordings.speech("Maman.")!!.lips
        sheet("leo_says_maman", 8, (0 until minOf(32, lips.size * Lips.STEP_MS / 33 + 2)).map { "${it * 33} ms" to lips.mouthAt(it * 33L) })
    }

    // ---- Dans les jeux ----

    /** Le jeu [ex] pendant que [heard] s'entend. [after] : le temps passé sur l'écran, pour les gestes qui ne suivent pas le son. */
    private fun game(
        name: String,
        device: Device,
        ex: Exercise,
        heard: Playing?,
        spoken: Spoken = Spoken(speaking = true, listening = true),
        slate: SlateState = SlateState(),
        after: Long = 0L,
        change: ExerciseSessionState.() -> ExerciseSessionState = { this },
    ) {
        val session = ExerciseSessionState(SessionMode.GUIDED, listOf(ex), totalPlanned = 6).change()
        if (after > 0L) compose.mainClock.autoAdvance = false
        compose.prepare(device) {
            CompositionLocalProvider(LocalPlaying provides rememberUpdatedState(heard)) {
                ChildZone {
                    Box(Modifier.fillMaxSize()) {
                        StepExerciseScreen(StepUiState(session = session, level = SchoolLevel.MOYENNE, slate = slate), session, ExerciseActions(), rememberUpdatedState(spoken))
                    }
                }
            }
        }
        if (after > 0L) compose.mainClock.advanceTimeBy(after)
        compose.capture(name)
    }

    private fun during(noise: Noise, ms: Long) = Playing(noise = noise) { ms }

    private val riddle = Exercise.PickCard(
        "n", Skill.HEAR_NOISE, "Qu'est-ce qui fait ce bruit ?", "C'est la clochette.", listOf(Noise.CLOCK, Noise.BELL).map { it.face }, right = 1, stage = Face.NoiseBox, noise = Noise.BELL,
    )
    private val lesson = Exercise.Look("l", Skill.HEAR_NOISE, Noise.INSTRUMENTS.map { it.face }, Noise.INSTRUMENTS.map { it.told }, "", Noise.INSTRUMENTS)
    private val nuance = Exercise.PickCard(
        "u", Skill.NUANCE, "Est-il rapide, ou lent ?", "C'est rapide.", listOf(Noise.QUICK, Noise.SLOW).map { it.face }, right = 0, stage = Face.Instrument(Sounding.WOOD_BLOCK), noise = Noise.QUICK,
    )
    private val anthem = Exercise.PickCard(
        "f", Skill.FRANCE, "Est-ce que c'est La Marseillaise ?", "Oui.", listOf(Sketch.YES, Sketch.NO).map { Face.Drawing(it) }, right = 0, stage = Face.Instrument(Sounding.TRUMPET), noise = Noise.MARSEILLAISE,
    )
    private val drum = Exercise.SyllableDrum("d", "pantalon")
    private val letter = Exercise.WriteSign("w", inkSign("N"), Skill.WRITE_LETTER, "Écris la lettre N !", "Regarde, j'écris la lettre N.", "C'est la lettre N.", shown = true)

    @Test @Config(qualifiers = PHONE)
    fun riddlePhone() = game("leo_listens_phone", Device.PHONE, riddle, during(Noise.BELL, 640))

    @Test @Config(qualifiers = LANDSCAPE)
    fun riddleLandscape() = game("leo_listens_landscape", Device.LANDSCAPE, riddle, during(Noise.BELL, 640))

    @Test @Config(qualifiers = TABLET)
    fun riddleTablet() = game("leo_listens_tab_s11_land", Device.TABLET, riddle, during(Noise.BELL, 640))

    @Test @Config(qualifiers = PHONE)
    fun lessonPhone() = game("leo_shows_drum_phone", Device.PHONE, lesson, during(Noise.DRUM, 400), Spoken(speaking = true, listening = true, named = "0"))

    @Test @Config(qualifiers = LANDSCAPE)
    fun lessonLandscape() = game("leo_shows_maracas_landscape", Device.LANDSCAPE, lesson, during(Noise.MARACAS, 400), Spoken(speaking = true, listening = true, named = "2"))

    @Test @Config(qualifiers = PHONE)
    fun nuancePhone() = game("leo_plays_quick_phone", Device.PHONE, nuance, during(Noise.QUICK, 780))

    @Test @Config(qualifiers = PHONE)
    fun anthemPhone() = game("leo_plays_anthem_phone", Device.PHONE, anthem, during(Noise.MARSEILLAISE, 2_600))

    @Test @Config(qualifiers = SMALL)
    fun anthemSmall() = game("leo_plays_anthem_small", Device.PHONE, anthem, during(Noise.MARSEILLAISE, 2_600))

    @Test @Config(qualifiers = LANDSCAPE)
    fun anthemLandscape() = game("leo_plays_anthem_landscape", Device.LANDSCAPE, anthem, during(Noise.MARSEILLAISE, 2_600))

    @Test @Config(qualifiers = TABLET_PORT)
    fun anthemTablet() = game("leo_plays_anthem_tab_s11_port", Device.TABLET_PORT, anthem, during(Noise.MARSEILLAISE, 2_600))

    @Test @Config(qualifiers = PHONE)
    fun drumPhone() = game("leo_beats_phone", Device.PHONE, drum, null, Spoken(speaking = true, listening = true, syllable = 0), after = 2_000)

    @Test @Config(qualifiers = LANDSCAPE)
    fun drumLandscape() = game("leo_beats_landscape", Device.LANDSCAPE, drum, null, Spoken(speaking = true, listening = true, syllable = 0), after = 2_000)

    @Test @Config(qualifiers = PHONE)
    fun writingPhone() = game("leo_writes_phone", Device.PHONE, letter, null, slate = SlateState(shows = 1), after = 1_300)

    @Test @Config(qualifiers = TABLET)
    fun writingTablet() = game("leo_writes_tab_s11_land", Device.TABLET, letter, null, slate = SlateState(shows = 1), after = 700)

    @Test @Config(qualifiers = PHONE)
    fun trainPhone() {
        val train = generateSequence(0, Int::inc).flatMap { StepGenerator.buildSession(1, SessionMode.TOYS, 10, emptyMap(), 0L, Random(it), level = SchoolLevel.PETITE) }
            .filterIsInstance<Exercise.Arrange>().first { it.board is Board.Wagon }
        game("train_whistles_phone", Device.PHONE, train, during(Noise.TRAIN, 1_400)) { placing(train.goal) }
    }
}
