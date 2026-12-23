package com.ivanherboch.klemo.feature.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivanherboch.klemo.content.AlphabetContent
import com.ivanherboch.klemo.content.AlphabetLetter
import com.ivanherboch.klemo.content.WordEntry
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.ui.ChildBackButton
import com.ivanherboch.klemo.ui.ChildRepeatButton
import com.ivanherboch.klemo.ui.ChildScreen
import com.ivanherboch.klemo.ui.KlemoGreen
import com.ivanherboch.klemo.ui.KlemoPillButton
import com.ivanherboch.klemo.ui.LearningText
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.PillShape
import com.ivanherboch.klemo.ui.adaptive
import kotlinx.coroutines.flow.first

private val VOWELS = setOf("a", "e", "i", "o", "u", "y")

internal val AlphabetLetter.isVowel: Boolean get() = letter in VOWELS

/**
 * Abécédaire parlant et tactile complet (26 lettres A–Z, zéro texte d'interface, zéro défilement) :
 * - Monde ensoleillé de Léo cohérent avec l'accueil.
 * - Mode grille : 26 lettres avec distinction visuelle voyelles/consonnes + carte mot-repère photo Montessori
 *   montrant la correspondance majuscule ↔ script et des touches-syllabes 3D parlantes.
 * - Mode tracé : ardoise carrée `LetterTracingCanvas` avec repère anti-miroir sur `b, d, p, q` en script/cursive.
 *   Lettre finie : Léo félicite, et la grande flèche verte mène à la lettre suivante.
 * - Une couleur, un sens : crayon orange pour tracer, vert pour jouer ou continuer, bleu pour écouter ou refaire.
 */
@Composable
fun AlphabetScreen(
    state: ChildHomeState,
    onBack: () -> Unit,
    onRepeat: () -> Unit,
    onSpeakLetter: (AlphabetLetter) -> Unit,
    onPlayLetters: (() -> Unit)? = null,
    onSpeakSyllable: ((WordEntry, String) -> Unit)? = null,
    onSpeakWordBySyllables: ((WordEntry) -> Unit)? = null,
    initialLetter: String = "a",
    onTraceCompleted: (AlphabetLetter) -> Unit = {},
) {
    var selected by remember(initialLetter) {
        mutableStateOf(AlphabetContent.byLetter[initialLetter] ?: AlphabetContent.letters.first())
    }
    var tracing by remember { mutableStateOf(false) }
    var traceCompleted by remember { mutableStateOf(false) }
    // Change à chaque nouvelle ardoise : les traits déjà faits s'effacent.
    var traceRun by remember { mutableIntStateOf(0) }

    val select: (AlphabetLetter) -> Unit = { letter ->
        selected = letter
        onSpeakLetter(letter)
    }
    val trace: (AlphabetLetter) -> Unit = { letter ->
        traceCompleted = false
        traceRun++
        tracing = true
        select(letter)
    }
    val goBack: () -> Unit = {
        if (tracing) {
            tracing = false
            traceCompleted = false
        } else {
            onBack()
        }
    }
    BackHandler(onBack = goBack)

    ChildScreen(gap = adaptive(phone = 10.dp, compact = 8.dp, tablet = 16.dp)) {
        // Barre haute : retour discret · bouton vert Jouer (ou pilule « a · b · c ») · Réécouter
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            ChildBackButton(onClick = goBack, contentDescription = if (tracing) "Retour à l'abécédaire" else "Retour au grand menu")
            if (!tracing && onPlayLetters != null) {
                KlemoPillButton(
                    colors = KlemoGreen,
                    onClick = onPlayLetters,
                    modifier = Modifier.width(adaptive(phone = 124.dp, tablet = 156.dp)),
                    height = adaptive(phone = 56.dp, tablet = 68.dp),
                    icon = Icons.Rounded.PlayArrow,
                    iconSize = adaptive(phone = 34.dp, tablet = 40.dp),
                    contentDescription = "Jouer avec les lettres et leurs sons",
                )
            } else {
                AbcPill(state.letterStyle)
            }
            ChildRepeatButton(
                mediaVolumeZero = state.mediaVolumeZero,
                onRepeat = { if (tracing) onSpeakLetter(selected) else onRepeat() },
            )
        }

        val twoPane = LocalIsTwoPane.current
        val letterCard: @Composable (Modifier) -> Unit = { m ->
            SelectedLetterCard(
                entry = selected,
                style = state.letterStyle,
                stacked = twoPane,
                readingSyllableIndex = state.readingSyllableIndex,
                onSpeak = { onSpeakLetter(selected) },
                onSpeakSyllable = onSpeakSyllable,
                onSpeakWordBySyllables = onSpeakWordBySyllables,
                onTrace = { trace(selected) },
                modifier = m,
            )
        }
        val grid: @Composable (List<Int>, Modifier) -> Unit = { rowSizes, m ->
            AlphabetGrid(selected, state.masteredGraphemes, state.letterStyle, rowSizes, onSelect = select, modifier = m)
        }
        when {
            tracing -> AlphabetTracingPane(
                letter = selected,
                style = state.letterStyle,
                speaking = state.speaking,
                completed = traceCompleted,
                traceKey = traceRun,
                onSpeak = { onSpeakLetter(selected) },
                onCompleted = {
                    traceCompleted = true
                    onTraceCompleted(selected)
                },
                onReset = { trace(selected) },
                onNextLetter = {
                    val all = AlphabetContent.letters
                    trace(all[(all.indexOf(selected) + 1) % all.size])
                },
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
            twoPane -> Row(
                Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(adaptive(phone = 16.dp, tablet = 22.dp)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                letterCard(Modifier.weight(0.85f).fillMaxHeight())
                grid(listOf(7, 7, 6, 6), Modifier.weight(1.35f).fillMaxHeight())
            }
            else -> {
                letterCard(Modifier.fillMaxWidth())
                grid(listOf(5, 5, 5, 5, 3, 3), Modifier.weight(1f).fillMaxWidth())
            }
        }
    }
}

/** Pilule décorative « a b c » : l'enfant sait qu'il est chez les lettres. */
@Composable
private fun AbcPill(style: LetterStyle) {
    val c = LocalKlemo.current
    Row(
        Modifier
            .clip(PillShape)
            .background(c.surface)
            .border(3.dp, c.outline, PillShape)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .semantics(mergeDescendants = true) { contentDescription = "L'abécédaire des vingt-six lettres" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        for ((letter, color) in listOf("a" to c.blue, "b" to c.green, "c" to c.goldText)) {
            LearningText(letter, style, adaptive(phone = 20.sp, tablet = 24.sp), color = color)
        }
    }
}
