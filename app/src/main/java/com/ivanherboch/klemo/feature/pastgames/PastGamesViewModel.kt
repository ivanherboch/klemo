package com.ivanherboch.klemo.feature.pastgames

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ivanherboch.klemo.BuildConfig
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.GameHistory
import com.ivanherboch.klemo.data.PastGame
import com.ivanherboch.klemo.data.ProfileRepository
import com.ivanherboch.klemo.data.SettingsRepository
import com.ivanherboch.klemo.data.activeProfileFlow
import com.ivanherboch.klemo.review.Flaw
import com.ivanherboch.klemo.review.ItemReview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Les derniers jeux d'un enfant, à revoir par ses parents. */
@Immutable
data class PastGamesState(
    val childName: String = "",
    val level: SchoolLevel = SchoolLevel.CP,
    /** Les parents ont activé l'historique : ce qui se joue se garde. */
    val keeps: Boolean = true,
    /** Du plus récent au plus ancien ; nul le temps de les lire. */
    val games: List<PastGame>? = null,
    val onlyFlagged: Boolean = false,
) {
    val flagged: List<PastGame> get() = games.orEmpty().filter { it.isFlagged }

    /** Ce qui est à l'écran. Plus rien de signalé : on revoit tout. */
    val shown: List<PastGame> get() = flagged.takeIf { onlyFlagged && it.isNotEmpty() } ?: games.orEmpty()
}

/** Revoir les derniers jeux : tout vient de [GameHistory], et ce que les parents en disent y retourne. */
class PastGamesViewModel(
    profileRepo: ProfileRepository,
    private val settingsRepo: SettingsRepository,
    private val history: GameHistory,
    private val clockMs: () -> Long = { System.currentTimeMillis() },
) : ViewModel() {
    private data class Opened(val child: ChildProfile? = null, val games: List<PastGame>? = null, val onlyFlagged: Boolean = false)

    private val opened = MutableStateFlow(Opened())
    private val activeProfile = activeProfileFlow(profileRepo, settingsRepo)
    private var reading: Job? = null

    /** Les jeux dont l'avis a changé sans être encore écrit : le commentaire s'écrit en une fois, pas lettre par lettre. */
    private val unsaved = mutableSetOf<Long>()

    val state: StateFlow<PastGamesState> = combine(activeProfile, settingsRepo.settings, opened) { profile, settings, opened ->
        PastGamesState(profile.active?.name.orEmpty(), profile.level, settings.keepsHistory, opened.games, opened.onlyFlagged)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PastGamesState())

    /** L'écran s'ouvre : relit ce que l'enfant actif vient de jouer. */
    fun open() {
        reading?.cancel()
        reading = viewModelScope.launch {
            val child = activeProfile.first().active
            opened.value = Opened(child, child?.let { history.games(it) }.orEmpty())
        }
    }

    fun leave() {
        save()
        reading?.cancel()
        opened.value = Opened()
    }

    fun keepGames() {
        viewModelScope.launch { settingsRepo.setKeepsHistory(true) }
    }

    fun showOnlyFlagged(only: Boolean) = opened.update { it.copy(onlyFlagged = only) }

    fun toggleFlaw(game: PastGame, flaw: Flaw) = change(game) { it.toggled(flaw) }

    fun setComment(game: PastGame, comment: String) = change(game) { it.copy(comment = comment) }

    private fun change(game: PastGame, how: (ItemReview) -> ItemReview) {
        unsaved += game.at
        opened.update { all -> all.copy(games = all.games?.map { if (it.at == game.at) it.copy(review = how(it.review)) else it }) }
    }

    /** Écrit les avis qui viennent de changer. */
    fun save() {
        val (child, games) = opened.value
        val changed = games.orEmpty().filter { it.at in unsaved }
        unsaved.clear()
        if (child != null) for (game in changed) history.says(child, game, clockMs())
    }

    fun buildReport(device: String): String = PastGamesReport.of(state.value, device, BuildConfig.VERSION_NAME)
}
