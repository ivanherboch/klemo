package com.ivanherboch.klemo.feature.parent

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.content.Domain
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.skills
import com.ivanherboch.klemo.ui.ButtonVariant
import com.ivanherboch.klemo.ui.Caption
import com.ivanherboch.klemo.ui.ChipRow
import com.ivanherboch.klemo.ui.KlemoButton
import com.ivanherboch.klemo.ui.KlemoRadius
import com.ivanherboch.klemo.ui.LocalKlemo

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
            Caption("Le bouton « Jouer » suit le programme ${level.ofClass} : un peu de chaque domaine, et une seule nouveauté par séance.")
            return@ParentCard
        }
        val count = level.skills.count { it in chosen }
        Caption(
            when (count) {
                0 -> "Touchez un domaine, puis les leçons à travailler. Tant que rien n'est choisi, le bouton « Jouer » suit le programme de la classe."
                1 -> "1 leçon choisie : le bouton « Jouer » ne fait travailler qu'elle. Les autres jeux de l'accueil restent ouverts."
                else -> "$count leçons choisies : le bouton « Jouer » en prend quelques-unes à chaque séance, à tour de rôle. Les autres jeux de l'accueil restent ouverts."
            },
        )
        for (domain in Domain.entries) DomainRow(domain, level.skills.filter { it.domain == domain }, chosen, onChoose)
        Caption("Seules les leçons du programme ${level.ofClass} sont proposées${if (level == SchoolLevel.PETITE) "" else ", avec celles des classes d'avant"}.")
    }
}

private val SchoolLevel.ofClass: String get() = if (this == SchoolLevel.CP) "du CP" else "de ${label.lowercase()}"

/** Un domaine se déplie au toucher : ses leçons, à choisir une par une ou toutes à la fois. */
@Composable
private fun DomainRow(domain: Domain, lessons: List<Skill>, chosen: Set<Skill>, onChoose: (Collection<Skill>, Boolean) -> Unit) {
    val c = LocalKlemo.current
    var open by rememberSaveable(domain) { mutableStateOf(false) }
    val count = lessons.count { it in chosen }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(KlemoRadius.L)).background(c.surfaceSubtle),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button) { open = !open }
                .semantics { stateDescription = if (open) "déplié" else "replié" }
                .heightIn(min = 52.dp)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(domain.label, color = c.text, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text("$count sur ${lessons.size}", color = if (count > 0) c.blueRole.text else c.muted, style = MaterialTheme.typography.labelLarge)
            Icon(if (open) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = c.muted)
        }
        if (!open) return@Column
        Column(Modifier.padding(start = 14.dp, end = 14.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ChipRow(lessons, isSelected = { it in chosen }, label = { it.label }, onSelect = { onChoose(listOf(it), it !in chosen) })
            val all = count == lessons.size
            KlemoButton(if (all) "Tout enlever" else "Tout choisir", { onChoose(lessons, !all) }, variant = ButtonVariant.OUTLINED)
        }
    }
}
