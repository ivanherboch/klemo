package com.ivanherboch.klemo.feature.pastgames

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.GameHistory
import com.ivanherboch.klemo.data.PastGame
import com.ivanherboch.klemo.data.ProfileRepository
import com.ivanherboch.klemo.data.SettingsRepository
import com.ivanherboch.klemo.data.activeProfileFlow
import com.ivanherboch.klemo.review.Flaw
import com.ivanherboch.klemo.review.ItemReview
import com.ivanherboch.klemo.review.Verdict
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Les pages du banc des jeux. */
enum class GamePage(val label: String) {
    /** Ce qui a gêné l'enfant : voir [PastGame.isToCheck]. */
    TO_CHECK("À vérifier"),
    FLAGGED("À corriger"),
    ALL("Tous"),
}

/** Les derniers jeux d'un enfant, à revoir par ses parents. */
@Immutable
data class PastGamesState(
    val childName: String = "",
    /** Les parents ont activé l'historique : ce qui se joue se garde. */
    val keeps: Boolean = true,
    /** Du plus récent au plus ancien ; nul le temps de les lire. */
    val games: List<PastGame>? = null,
    private val chosen: GamePage? = null,
) {
    /** Les pages où il y a quelque chose à voir. */
    val pages: Map<GamePage, List<PastGame>> = games.orEmpty().let { all ->
        mapOf(GamePage.TO_CHECK to all.filter { it.isToCheck }, GamePage.FLAGGED to all.filter { it.isFlagged }, GamePage.ALL to all).filterValues { it.isNotEmpty() }
    }

    /** La page ouverte : celle que l'on a choisie tant qu'il y reste quelque chose, sinon ce qui attend d'être vérifié. */
    val page: GamePage = listOfNotNull(chosen, GamePage.TO_CHECK).firstOrNull { it in pages } ?: GamePage.ALL
    val shown: List<PastGame> get() = pages[page].orEmpty()

    /** Le jeu à vérifier après [game], du plus récent au plus ancien ; nul s'il n'en reste pas d'autre. */
    fun nextToCheck(game: PastGame): PastGame? = pages[GamePage.TO_CHECK].orEmpty().filter { it.at != game.at }.let { left -> left.firstOrNull { it.at < game.at } ?: left.firstOrNull() }
}

/** Le banc des jeux : tout vient de [GameHistory], et ce que les parents en disent y retourne. */
class PastGamesViewModel(
    profileRepo: ProfileRepository,
    private val settingsRepo: SettingsRepository,
    private val history: GameHistory,
    private val clockMs: () -> Long = { System.currentTimeMillis() },
) : ViewModel() {
    private data class Opened(val child: ChildProfile? = null, val games: List<PastGame>? = null, val chosen: GamePage? = null)

    private val opened = MutableStateFlow(Opened())
    private val activeProfile = activeProfileFlow(profileRepo, settingsRepo)
    private var reading: Job? = null

    /** Les jeux dont l'avis a changé sans être encore écrit : le commentaire s'écrit en une fois, pas lettre par lettre. */
    private val unsaved = mutableSetOf<Long>()

    val state: StateFlow<PastGamesState> = combine(activeProfile, settingsRepo.settings, opened) { profile, settings, opened ->
        PastGamesState(profile.active?.name.orEmpty(), settings.keepsHistory, opened.games, opened.chosen)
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

    fun choose(page: GamePage) = opened.update { it.copy(chosen = page) }

    fun toggleFlaw(game: PastGame, flaw: Flaw) = change(game) { it.toggled(flaw).copy(verdict = Verdict.UNRATED) }

    fun setComment(game: PastGame, comment: String) = change(game) { it.copy(comment = comment, verdict = Verdict.UNRATED) }

    /** Les parents ont fini avec [game]. S'ils n'y ont rien trouvé à redire, il est bien fait : l'enfant apprend, c'est tout. */
    fun done(game: PastGame) {
        change(game) { if (it.remark.isEmpty()) ItemReview(Verdict.GOOD) else it }
        save()
    }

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
}
