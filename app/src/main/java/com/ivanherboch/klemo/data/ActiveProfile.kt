package com.ivanherboch.klemo.data

import com.ivanherboch.klemo.content.SchoolLevel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf

/** Enfants de l'appareil, enfant qui joue en ce moment et réglages, toujours cohérents entre eux. */
data class ActiveProfile(
    val profiles: List<ChildProfile>,
    val active: ChildProfile?,
    val settings: KlemoSettings,
) {
    val level: SchoolLevel get() = settings.levelOf(active)
}

/** L'enfant actif est celui des réglages ; à défaut, le premier créé. */
fun activeProfileFlow(profileRepo: ProfileRepository, settingsRepo: SettingsRepository): Flow<ActiveProfile> =
    combine(profileRepo.profiles, settingsRepo.settings) { profiles, settings ->
        val active = profiles.firstOrNull { it.id == settings.activeProfileId } ?: profiles.firstOrNull()
        ActiveProfile(profiles, active, settings)
    }

/** Suit une donnée de l'enfant actif ; liste vide tant qu'aucun enfant n'existe. */
@OptIn(ExperimentalCoroutinesApi::class)
fun <T> Flow<ActiveProfile>.observeForActive(query: (profileId: Long) -> Flow<List<T>>): Flow<List<T>> =
    flatMapLatest { (_, active) -> if (active == null) flowOf(emptyList()) else query(active.id) }
