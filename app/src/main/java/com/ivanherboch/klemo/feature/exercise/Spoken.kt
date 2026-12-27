package com.ivanherboch.klemo.feature.exercise

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.FeedbackKind
import com.ivanherboch.klemo.ui.HandHint
import com.ivanherboch.klemo.ui.LeoMascot
import com.ivanherboch.klemo.ui.LeoMood
import com.ivanherboch.klemo.ui.VoiceWaves
import com.ivanherboch.klemo.ui.adaptive
import com.ivanherboch.klemo.ui.leoSize
import com.ivanherboch.klemo.ui.rememberDecorEnabled
import kotlin.math.PI
import kotlin.math.sin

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
    /** L'enfant ne fait rien depuis un moment : une main lui montre Léo, qui peut redire sa question. */
    val pointed: Boolean = false,
)

/** Faux tant que Léo donne la consigne ou une aide : l'enfant écoute d'abord, les réponses attendent en retrait. */
internal val LocalAnswersOpen = compositionLocalOf { true }
internal val LocalLeoSpeaks = compositionLocalOf { false }
internal val LocalNamed = compositionLocalOf<String?> { null }
internal val LocalReadSyllable = compositionLocalOf<Int?> { null }
private val LocalLeoPointed = compositionLocalOf { false }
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
        LocalLeoPointed provides now.pointed,
        LocalLeoMood provides when {
            session.feedback == FeedbackKind.CORRECT -> LeoMood.CELEBRATING
            now.speaking && !session.isMistake -> LeoMood.SPEAKING
            else -> LeoMood.IDLE
        },
        content = content,
    )
}

/** De combien Léo saute quand c'est au tour de l'enfant, en part de sa taille. */
private const val HOP = 0.09f

/**
 * Léo dans un jeu : il parle, se réjouit ou attend. Tant qu'il faut l'écouter, sa voix se voit autour de lui : l'écran n'est pas en panne, c'est à lui de parler.
 * Quand il a fini, un petit bond : à toi. Lui seul change avec la voix, le jeu n'est pas refait.
 */
@Composable
internal fun GameLeo(onClick: () -> Unit) {
    val open = LocalAnswersOpen.current
    val hop = remember { Animatable(0f) }
    val lively = rememberDecorEnabled()
    var listened by remember { mutableStateOf(false) }
    LaunchedEffect(open) {
        if (open && listened && lively) {
            hop.snapTo(1f)
            hop.animateTo(0f, tween(340, easing = LinearEasing))
        }
        listened = !open
    }
    Box {
        if (!open && LocalLeoSpeaks.current) VoiceWaves(Modifier.matchParentSize())
        LeoMascot(
            mood = LocalLeoMood.current,
            size = leoSize(),
            modifier = Modifier.graphicsLayer { translationY = -sin(hop.value * PI.toFloat()) * HOP * size.height },
            onClick = onClick,
        )
        if (LocalLeoPointed.current) HandHint(Modifier.align(Alignment.BottomCenter).offset(y = 8.dp), size = adaptive(phone = 56.dp, tablet = 84.dp))
    }
}

/** L'humeur de Léo, pour un jeu où il est lui-même l'image. */
@Composable
internal fun leoMood(): LeoMood = LocalLeoMood.current
