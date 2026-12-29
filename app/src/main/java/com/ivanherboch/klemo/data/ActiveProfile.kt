package com.ivanherboch.klemo.data

import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.Skill
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/**
 * Enfants de l'appareil, enfant [active] et réglages, toujours cohérents entre eux. [settings] : tels qu'ils valent pour lui.
 * C'est celui qui joue ([playing]) ; dans l'Espace parents, celui dont ils regardent la page.
 */
data class ActiveProfile(
    val profiles: List<ChildProfile>,
    val active: ChildProfile?,
    val settings: KlemoSettings,
    val playing: ChildProfile? = active,
) {
    val level: SchoolLevel get() = settings.levelOf(active)
    val programme: Set<Skill> get() = settings.programmeOf(active)
}

/** L'enfant qui joue est celui des réglages ; à défaut, le premier créé. [watched] : celui que les parents regardent, sans que cela change qui joue. */
fun activeProfileFlow(profileRepo: ProfileRepository, settingsRepo: SettingsRepository, watched: Flow<Long?> = flowOf(null)): Flow<ActiveProfile> =
    combine(profileRepo.profiles, settingsRepo.settings, watched) { profiles, settings, seen ->
        val playing = profiles.firstOrNull { it.id == settings.activeProfileId } ?: profiles.firstOrNull()
        val active = profiles.firstOrNull { it.id == seen } ?: playing
        ActiveProfile(profiles, active, settings.forChild(active?.id, active?.let(settings::levelOf)), playing)
    }

/** Suit une donnée de l'enfant actif ; liste vide tant qu'aucun enfant n'existe. Un réglage qui change ne la fait pas relire. */
@OptIn(ExperimentalCoroutinesApi::class)
fun <T> Flow<ActiveProfile>.observeForActive(query: (profileId: Long) -> Flow<List<T>>): Flow<List<T>> =
    map { it.active?.id }.distinctUntilChanged().flatMapLatest { id -> if (id == null) flowOf(emptyList()) else query(id) }
