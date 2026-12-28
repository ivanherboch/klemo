package com.ivanherboch.klemo.feature.parent

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.ivanherboch.klemo.content.GraphemeDef
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.Reading
import com.ivanherboch.klemo.ui.ButtonVariant
import com.ivanherboch.klemo.ui.Caption
import com.ivanherboch.klemo.ui.ChipRow
import com.ivanherboch.klemo.ui.KlemoButton
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.SectionTitle

/** Le cahier de sons de la classe : les parents cochent ce que l'enfant y a étudié, et Klémo ne lui donne plus à lire que des mots faits avec ces sons-là. */
@Composable
internal fun ClassSoundsFold(state: ParentAreaState, onTick: (Collection<String>, Boolean) -> Unit, onFollow: (Boolean) -> Unit) {
    val book = state.settings.classSounds
    val step = state.settings.openStepOf(state.activeProfile)
    val count = book.studied.size
    Fold("Cahier de sons de la classe", note = if (book.active && count > 0) countOf(count, "son") else "non suivi", noted = book.active && count > 0) {
        Caption("La classe apprend les sons dans un autre ordre que Klémo ? Cochez ceux qu'elle a déjà étudiés : votre enfant ne lira seul que des syllabes, des mots et des phrases faits avec eux.")
        if (count > 0) Followed(book.studied, book.active, step)
        if (count == 0) KlemoButton("Partir des étapes 1 à $step", { onTick(soundsUpTo(step), true) }, Modifier.fillMaxWidth(), variant = ButtonVariant.OUTLINED)
        for ((title, sounds) in SOUND_GROUPS) {
            SectionTitle(title)
            ChipRow(sounds, isSelected = { it.id in book.studied }, label = { it.classLabel }, onSelect = { onTick(listOf(it.id), it.id !in book.studied) })
        }
        if (count > 0) {
            KlemoButton(
                if (book.active) "Revenir à l'étape $step de Klémo" else "Suivre de nouveau ce cahier",
                { onFollow(!book.active) },
                Modifier.fillMaxWidth(),
                variant = ButtonVariant.OUTLINED,
            )
        }
    }
}

/** Ce que ces sons permettent de lire, et ce qu'il faut en savoir. */
@Composable
private fun Followed(studied: Set<String>, active: Boolean, step: Int) {
    val c = LocalKlemo.current
    if (!active) return Caption("Klémo suit son étape $step. Vos coches sont gardées.", color = c.text)
    val reading = remember(studied) { Reading.withSounds(studied) }
    val enough = remember(studied, step) { Reading.of(studied, step).followsClass }
    Caption("Avec ces sons, il y a ${countOf(reading.words.size, "mot")} et ${countOf(reading.sentences.size + reading.orders.size, "phrase")} à lire dans Klémo.", color = c.text)
    if (!enough) Caption("Ce n'est pas encore assez pour varier les jeux : il faut des voyelles, des consonnes et quelques mots. En attendant, Klémo suit son étape $step.", color = c.text)
    val confused = remember(studied) { Reading.confusedAmong(studied) }
    if (enough && confused.isNotEmpty()) {
        Caption("Faciles à confondre : ${confused.joinToString(" ; ") { (a, b) -> "$a et $b" }}. Klémo ne les met jamais l'un contre l'autre dans un même jeu.", color = c.text)
    }
    Caption("Vu en classe ne veut pas dire acquis : Klémo continue de vérifier chaque son, et son étape avance quand ils tiennent.")
}

private fun countOf(count: Int, thing: String): String = "$count $thing${if (count > 1) "s" else ""}"

private fun soundsUpTo(step: Int): List<String> = Progression.graphemes.filter { it.step <= step }.map { it.id }

private val GROUPS = listOf("Voyelles", "Consonnes", "Sons à plusieurs lettres")

private val SOUND_GROUPS: List<Pair<String, List<GraphemeDef>>> = Progression.graphemes
    .groupBy { if (it.display.length > 1) GROUPS[2] else if (it.isConsonant) GROUPS[1] else GROUPS[0] }
    .toList()
    .sortedBy { (title, _) -> GROUPS.indexOf(title) }

/** La même lettre peut s'apprendre deux fois : le « s » de « sac », puis celui de « rose ». */
private val GraphemeDef.classLabel: String get() = OTHER_SOUNDS[id]?.let { "$display ($it)" } ?: display

private val OTHER_SOUNDS = mapOf(
    "s:z" to "rose", "c:s" to "citron", "g:j" to "girafe", "er:e" to "rocher", "ez:e" to "nez", "et:è" to "bonnet", "e:è" to "vert", "y:j" to "yaourt", "w:v" to "wagon",
    "gu" to "langue", "ge" to "pigeon", "ill" to "fille", "h" to "muet",
)
