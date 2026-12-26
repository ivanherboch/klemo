package com.ivanherboch.klemo.feature.exercise

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.FeedbackKind
import com.ivanherboch.klemo.ui.LeoMascot
import com.ivanherboch.klemo.ui.LeoMood
import com.ivanherboch.klemo.ui.leoSize

/** Ce que Léo dit en ce moment. Change à chaque phrase et à chaque image nommée, alors que le jeu, lui, ne bouge pas : à part de [StepUiState]. */
@Immutable
data class Spoken(
    val speaking: Boolean = false,
    /** Vrai tant que Léo donne une consigne ou une aide : les réponses attendent qu'il ait fini. */
    val listening: Boolean = false,
    /** La photo ou la carte que Léo est en train de nommer. */
    val named: String? = null,
    /** Syllabe que Léo est en train de lire dans le mot affiché. */
    val syllable: Int? = null,
)

/** Faux tant que Léo donne la consigne ou une aide : l'enfant écoute d'abord, les réponses attendent en retrait. */
internal val LocalAnswersOpen = compositionLocalOf { true }
internal val LocalLeoSpeaks = compositionLocalOf { false }
internal val LocalNamed = compositionLocalOf<String?> { null }
internal val LocalReadSyllable = compositionLocalOf<Int?> { null }
private val LocalLeoMood = compositionLocalOf { LeoMood.IDLE }

/**
 * Tout un écran de jeu pendant que Léo parle. Chaque élément lit lui-même, là où il s'en sert, ce qui change avec la voix ([LocalAnswersOpen]
 * et les suivants) : une phrase qui commence ne refait que Léo, et une photo nommée, que cette photo.
 */
@Composable
internal fun WhileLeoSpeaks(session: ExerciseSessionState, spoken: State<Spoken>, content: @Composable () -> Unit) {
    val now = spoken.value
    CompositionLocalProvider(
        LocalAnswersOpen provides !now.listening,
        LocalLeoSpeaks provides now.speaking,
        LocalNamed provides now.named,
        LocalReadSyllable provides now.syllable,
        LocalLeoMood provides when {
            session.feedback == FeedbackKind.CORRECT -> LeoMood.CELEBRATING
            now.speaking && !session.isMistake -> LeoMood.SPEAKING
            else -> LeoMood.IDLE
        },
        content = content,
    )
}

/** Léo dans un jeu : il parle, se réjouit ou attend. */
@Composable
internal fun GameLeo(onClick: () -> Unit, showsSuccess: Boolean = true) =
    LeoMascot(mood = LocalLeoMood.current, size = leoSize(), showsSuccess = showsSuccess, onClick = onClick)

/** L'humeur de Léo, pour un jeu où il est lui-même l'image. */
@Composable
internal fun leoMood(): LeoMood = LocalLeoMood.current
