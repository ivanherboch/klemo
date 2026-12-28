package com.ivanherboch.klemo.feature.parent

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.ivanherboch.klemo.content.ChildReport
import com.ivanherboch.klemo.content.Domain
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.Standing
import com.ivanherboch.klemo.content.guide
import com.ivanherboch.klemo.content.skills
import com.ivanherboch.klemo.ui.ButtonVariant
import com.ivanherboch.klemo.ui.Caption
import com.ivanherboch.klemo.ui.ChipRow
import com.ivanherboch.klemo.ui.KlemoButton
import com.ivanherboch.klemo.ui.KlemoTextField
import java.text.Normalizer

/** Ce que le bouton « Jouer » fait travailler : le programme de la classe, ou les leçons que les parents choisissent, domaine par domaine. */
@Composable
internal fun ProgrammeCard(state: ParentAreaState, report: ChildReport?, onSetActive: (Boolean) -> Unit, onChoose: (Collection<Skill>, Boolean) -> Unit) {
    val level = state.settings.levelOf(state.activeProfile)
    val programme = state.settings.programmes[state.activeProfile?.id]
    val custom = programme?.active == true
    val chosen = programme?.skills.orEmpty()
    ParentCard("Programme de ${state.activeProfile?.name ?: "l'enfant"}") {
        ChipRow(
            options = listOf(false, true),
            isSelected = { it == custom },
            label = { if (it) "Leçons choisies" else "Toute la classe (conseillé)" },
            onSelect = onSetActive,
        )
        if (!custom) {
            Caption("Le bouton « Jouer » suit le programme ${level.ofClass} : un peu de chaque domaine, ce qu'il faut reprendre, et une leçon nouvelle dès que les précédentes tiennent.")
            return@ParentCard
        }
        val count = level.skills.count { it in chosen }
        Caption(
            when (count) {
                0 -> "Touchez un domaine, puis les leçons à travailler. Tant que rien n'est choisi, le bouton « Jouer » suit le programme de la classe."
                1 -> "1 leçon choisie : le bouton « Jouer » la fait travailler à chaque séance, avec un peu de révision. Les autres jeux de l'accueil restent ouverts."
                else -> "$count leçons choisies : le bouton « Jouer » en prend quelques-unes à chaque séance, avec un peu de révision, et passe aux suivantes dès qu'elles tiennent. Les autres jeux de l'accueil restent ouverts."
            },
        )
        var query by remember(state.activeProfile?.id) { mutableStateOf("") }
        var standing by remember(state.activeProfile?.id) { mutableStateOf<Standing?>(null) }
        val standings = remember(report) { report?.skills.orEmpty().associate { it.skill to it.standing } }
        KlemoTextField(query, { query = it }, label = "Chercher une leçon", Modifier.fillMaxWidth())
        val present = Standing.entries.filter { it in standings.values }
        if (present.size > 1) ChipRow(listOf(null) + present, isSelected = { it == standing }, label = { it?.label ?: "Toutes" }, onSelect = { standing = it })
        if (query.isBlank() && standing == null) {
            for (domain in Domain.entries) DomainRow(domain, level.skills.filter { it.domain == domain }, chosen, onChoose)
        } else {
            val found = level.skills.filter { standing == null || standings[it] == standing }.about(query)
            if (found.isEmpty()) Caption("Aucune leçon ne correspond.") else LessonChips(found, chosen, onChoose)
        }
        Caption("Seules les leçons du programme ${level.ofClass} sont proposées${if (level == SchoolLevel.PETITE) "" else ", avec celles des classes d'avant"}.")
    }
}

internal val SchoolLevel.ofClass: String get() = if (this == SchoolLevel.CP) "du CP" else "de $inSentence"

/** « d'ici la fin de la moyenne section ». */
internal val SchoolLevel.ofYear: String get() = if (this == SchoolLevel.CP) "du CP" else "de la $inSentence"

/** Les leçons d'un domaine, à choisir une par une ou toutes à la fois. */
@Composable
private fun DomainRow(domain: Domain, lessons: List<Skill>, chosen: Set<Skill>, onChoose: (Collection<Skill>, Boolean) -> Unit) {
    val count = lessons.count { it in chosen }
    Fold(domain.label, note = "$count sur ${lessons.size}", noted = count > 0) {
        LessonChips(lessons, chosen, onChoose)
        val all = count == lessons.size
        KlemoButton(if (all) "Tout enlever" else "Tout choisir", { onChoose(lessons, !all) }, variant = ButtonVariant.OUTLINED)
    }
}

@Composable
private fun LessonChips(lessons: List<Skill>, chosen: Set<Skill>, onChoose: (Collection<Skill>, Boolean) -> Unit) =
    ChipRow(lessons, isSelected = { it in chosen }, label = { it.label }, onSelect = { onChoose(listOf(it), it !in chosen) })

/** Les leçons dont le nom contient tous les mots cherchés, sans regarder les accents ; à défaut, celles dont le domaine ou ce qu'on y apprend en parle. */
internal fun List<Skill>.about(query: String): List<Skill> {
    val words = query.plain().split(" ")
    fun having(text: (Skill) -> String) = filter { skill -> text(skill).plain().let { plain -> words.all { it in plain } } }
    return having { it.label }.ifEmpty { having { "${it.label} ${it.domain.label} ${it.guide.aim}" } }
}

private fun String.plain(): String = Normalizer.normalize(this, Normalizer.Form.NFD).replace(ACCENTS, "").lowercase().trim()

private val ACCENTS = Regex("\\p{Mn}+")
