package com.ivanherboch.klemo.feature.parent

import androidx.compose.runtime.Composable
import com.ivanherboch.klemo.content.Domain
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.skills
import com.ivanherboch.klemo.ui.ButtonVariant
import com.ivanherboch.klemo.ui.Caption
import com.ivanherboch.klemo.ui.ChipRow
import com.ivanherboch.klemo.ui.KlemoButton

/** Ce que le bouton « Jouer » fait travailler : le programme de la classe, ou les leçons que les parents choisissent, domaine par domaine. */
@Composable
internal fun ProgrammeCard(state: ParentAreaState, onSetActive: (Boolean) -> Unit, onChoose: (Collection<Skill>, Boolean) -> Unit) {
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
        for (domain in Domain.entries) DomainRow(domain, level.skills.filter { it.domain == domain }, chosen, onChoose)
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
        ChipRow(lessons, isSelected = { it in chosen }, label = { it.label }, onSelect = { onChoose(listOf(it), it !in chosen) })
        val all = count == lessons.size
        KlemoButton(if (all) "Tout enlever" else "Tout choisir", { onChoose(lessons, !all) }, variant = ButtonVariant.OUTLINED)
    }
}
