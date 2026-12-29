package com.ivanherboch.klemo.feature.rest

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ivanherboch.klemo.content.PlayRule
import com.ivanherboch.klemo.content.PlayTime
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.ProfileRepository
import com.ivanherboch.klemo.data.SettingsRepository
import com.ivanherboch.klemo.data.activeProfileFlow
import com.ivanherboch.klemo.voice.Talk
import com.ivanherboch.klemo.voice.Voice
import java.time.ZoneId
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Où en est l'enfant quand le temps s'achève : on ne l'arrête jamais dans un jeu ni dans une leçon. */
enum class PlayPlace {
    /** L'accueil et le choix d'une famille de l'imagier : rien n'est commencé. */
    MENU,

    /** Le choix parmi toutes les leçons : rien n'est commencé non plus, même si l'on y arrive depuis une leçon. */
    LESSON_MENU,

    /** L'abécédaire, l'imagier, l'ardoise ou la fête après un jeu : on s'arrête en tournant la page, ou quand le doigt se repose. */
    PAGE,

    /** Une séance, ou une leçon et les jeux qui la suivent : ils vont jusqu'au bout. */
    GAME,
}

/** Ce que Léo annonce avant la pause : encore un petit moment, ou un dernier jeu. */
enum class RestNotice { SOON, LAST_GAME }

/** Ce qu'une séance demande au temps de jeu, entre deux jeux. */
interface TimeLeft {
    /** Vrai une seule fois, quand la fin approche : Léo le dit avant le jeu suivant. */
    fun takeWarning(): Boolean

    /** Après ce jeu, Léo ira dormir. */
    fun isLastGame(): Boolean

    /** Il reste de quoi finir une autre séance avant que Léo ait sommeil. */
    fun hasTimeForMore(): Boolean

    /** Un parent joue avec l'enfant. */
    val isTogether: Boolean
}

/** Un enfant de la famille, et si Léo dort pour lui. */
@Immutable
data class Sibling(val child: ChildProfile, val isResting: Boolean)

@Immutable
data class PlayTimeState(
    /** Faux tant qu'on ne sait pas si Léo dort. */
    val loaded: Boolean = false,
    /** Carte à l'écran : Léo bâille et prévient. */
    val notice: RestNotice? = null,
    /** Léo est au lit. Tant que la lampe est allumée ([lampOn]), c'est à l'enfant de l'éteindre. */
    val resting: Boolean = false,
    val lampOn: Boolean = false,
    /** Part de la nuit déjà passée, de 0 à 1. */
    val nightDone: Float = 0f,
    val restUntilMs: Long = 0L,
    /** Un parent joue avec l'enfant : ce qu'ils lisent et écoutent ensemble ne compte pas. */
    val together: Boolean = false,
    /** Depuis combien de minutes, quand il est temps de le rappeler à l'adulte. */
    val togetherMinutes: Int? = null,
    /** Les enfants entre qui choisir, tant que l'accueil le demande. */
    val whoPlays: List<Sibling>? = null,
)

/**
 * Compte le temps passé à jouer et met fin au jeu en douceur : Léo prévient, laisse toujours finir ce qui est commencé, puis demande à l'enfant
 * d'éteindre la lumière. Il dort jusqu'à ce que le soleil se lève, et le chemin de la lune montre où l'on en est.
 * Seul le temps où l'enfant est là compte ([count]) : ni l'Espace parents, ni un appareil oublié sur la table, ni les livres et les jeux d'oreille partagés avec un parent
 * ([playTogether]).
 */
class PlayTimeViewModel(
    private val profileRepo: ProfileRepository,
    private val settingsRepo: SettingsRepository,
    private val voice: Voice,
    private val clockMs: () -> Long = System::currentTimeMillis,
    private val zone: ZoneId = ZoneId.systemDefault(),
) : ViewModel(), TimeLeft {
    private val stateFlow = MutableStateFlow(PlayTimeState())
    val state: StateFlow<PlayTimeState> = stateFlow.asStateFlow()

    private var profileId: Long? = null
    private var rule = PlayRule(playMinutes = PlayRule.NO_LIMIT)
    private var nearEndMs = NEAR_END_MS
    private var time = PlayTime()

    internal var place = PlayPlace.MENU
        private set
    private var touchedAt = 0L

    /** L'enfant a été prévenu : sans cela, on ne l'arrête pas. */
    private var warned = false

    /** La fin approche, et c'est dit ; ou bien à dire dans la séance en cours, entre deux jeux ([tellInGame]). */
    private var soonSaid = false
    private var tellInGame = false

    /** Le jeu en cours a été annoncé comme le dernier. */
    private var lastGame = false

    /** Ce qui est ouvert se partage à voix haute : un livre d'images, ou un jeu d'oreille du CP. */
    private var isShared = false
    private var togetherMs = 0L
    override val isTogether: Boolean get() = stateFlow.value.together

    /** Ce moment à deux ne compte pas, et Léo n'y a pas sommeil. */
    private val isFree: Boolean get() = isTogether && isShared

    /** Ce que l'enfant allait commencer quand Léo l'a prévenu. */
    private var afterNotice: (() -> Unit)? = null
    private val talk = Talk(voice, viewModelScope, clockMs)

    init {
        viewModelScope.launch {
            activeProfileFlow(profileRepo, settingsRepo).distinctUntilChangedBy { Triple(it.active?.id, it.settings.playRule, it.level) }.collect {
                val id = it.active?.id
                val newRule = it.settings.playRule
                val changed = id != profileId || newRule != rule
                if (id != profileId) {
                    if (profileId != null && it.profiles.any { child -> child.id == profileId }) save()
                    time = if (id == null) PlayTime() else settingsRepo.playTime(id)
                    playTogether(false)
                }
                profileId = id
                rule = newRule
                nearEndMs = if (it.level <= SchoolLevel.MOYENNE) NEAR_END_YOUNG_MS else NEAR_END_MS
                if (changed) freshStart()
                refresh()
                stateFlow.update { it.copy(loaded = true) }
            }
        }
    }

    private val leftMs: Long get() = time.leftMs(rule)

    /** Ce qui reste avant la pause, en minutes entamées ; nul sans limite. */
    val minutesLeft: Int? get() = if (rule.isOn) ((leftMs + 59_999L) / 60_000L).toInt().coerceAtLeast(0) else null

    // ---- Le temps qui passe ----

    /** Compte, tant que l'enfant a l'écran devant lui ; s'arrête avec la coroutine de l'appelant. */
    suspend fun count() {
        touchedAt = clockMs()
        var last = clockMs()
        var unsavedMs = 0L
        try {
            while (true) {
                refresh()
                delay(TICK_MS)
                val now = clockMs()
                // Un appareil qui dort ou change d'heure ne fait pas perdre une heure de jeu.
                val passed = (now - last).coerceIn(0L, 2 * TICK_MS)
                last = now
                if (isTogether) countTogether(passed)
                if (!time.isResting && rule.isOn && !isFree && now - touchedAt < AWAY_MS) {
                    time = time.played(passed, now)
                    unsavedMs += passed
                }
                if (unsavedMs >= SAVE_EVERY_MS) {
                    unsavedMs = 0L
                    save()
                }
                followTime(now)
            }
        } finally {
            withContext(NonCancellable) { save() }
        }
    }

    /** Au bout de vingt minutes, puis toutes les dix, un petit rappel que seul l'adulte sait lire. */
    private fun countTogether(passed: Long) {
        togetherMs += passed
        val late = togetherMs - TOGETHER_MS
        val minutes = (togetherMs / 60_000L).toInt().takeIf { late >= 0L && late % TOGETHER_AGAIN_MS < TOGETHER_SHOWN_MS }
        stateFlow.update { it.copy(togetherMinutes = minutes) }
    }

    private suspend fun save() {
        profileId?.let { settingsRepo.setPlayTime(it, time) }
    }

    fun onTouch() {
        touchedAt = clockMs()
    }

    /** Met à jour la pause : elle avance, ou elle est finie et l'accueil revient, sans un mot. */
    private fun refresh() {
        val now = clockMs()
        val before = time
        time = time.at(now, rule, zone)
        if (before != time && !time.isResting) freshStart()
        stateFlow.update {
            it.copy(
                resting = time.isResting,
                lampOn = it.lampOn && time.isResting,
                nightDone = if (time.isResting) time.restDone(now) else 0f,
                restUntilMs = time.restUntil,
            )
        }
    }

    private fun freshStart() {
        warned = false
        soonSaid = false
        tellInGame = false
        lastGame = false
        afterNotice = null
        stateFlow.update { PlayTimeState(loaded = it.loaded, resting = time.isResting, lampOn = it.lampOn && time.isResting, together = it.together) }
    }

    /** Prévient assez tôt, puis arrête à un moment où rien n'est commencé. */
    private fun followTime(now: Long) {
        if (time.isResting || isFree) return
        val calm = !voice.speaking.value && now - touchedAt >= CALM_MS
        when {
            stateFlow.value.notice != null -> Unit
            !soonSaid && leftMs <= SOON_MS -> when (place) {
                PlayPlace.GAME -> tellInGame = true
                else -> if (calm) announce(RestNotice.SOON)
            }
            leftMs > 0L -> Unit
            // Une leçon ou un jeu commencé va jusqu'au bout, même longtemps après l'heure : sans personne devant l'écran, le temps ne compte plus.
            place == PlayPlace.GAME -> Unit
            // Un doigt qui ne s'arrête jamais ne repousse pas la pause sans fin.
            leftMs <= -LATE_MS -> rest()
            (place == PlayPlace.MENU || place == PlayPlace.LESSON_MENU) && calm -> rest()
            place == PlayPlace.PAGE && !voice.speaking.value && now - touchedAt >= REST_AFTER_MS -> rest()
        }
    }

    // ---- Ce que fait l'enfant ----

    fun onPlace(now: PlayPlace) {
        place = now
    }

    /** Ce qui est ouvert se partage à voix haute, ou plus. */
    fun onShared(now: Boolean) {
        isShared = now
    }

    /** L'enfant veut commencer un jeu ou une leçon : s'il ne reste de temps que pour celui-là, Léo le dit d'abord. */
    fun startGame(begin: () -> Unit) {
        when {
            stateFlow.value.resting -> Unit
            warned && leftMs <= 0L -> rest()
            // Déjà annoncé en ouvrant les leçons : en choisir une autre ne le redit pas.
            lastGame && place == PlayPlace.LESSON_MENU -> begin()
            leftMs <= nearEndMs -> announce(RestNotice.LAST_GAME, begin)
            else -> begin()
        }
    }

    /** L'enfant tourne une page, ou quitte l'abécédaire, l'imagier ou l'ardoise : c'est là qu'on peut s'arrêter. */
    fun turnPage(go: () -> Unit) {
        if (warned && leftMs <= 0L && !isFree) rest() else go()
    }

    /** Vrai une seule fois : la séance dit à l'enfant, entre deux jeux, que la fin approche. */
    override fun takeWarning(): Boolean {
        if (!tellInGame) return false
        tellInGame = false
        soonSaid = true
        warned = true
        // « On finit ce jeu, et après, je fais dodo » : c'est donc le dernier, même s'il se termine un peu tôt.
        lastGame = true
        return true
    }

    override fun isLastGame(): Boolean = rule.isOn && (lastGame || warned && leftMs <= nearEndMs)

    override fun hasTimeForMore(): Boolean = !rule.isOn || leftMs >= ONE_MORE_MS

    /** Un jeu se ferme ; [last] : il est allé jusqu'au bout, et c'était le dernier. Faux si Léo va dormir : il n'y a plus rien à ouvrir. */
    fun closeGame(last: Boolean): Boolean {
        lastGame = false
        tellInGame = false
        if (!last && !(warned && leftMs <= 0L)) return true
        rest()
        return false
    }

    private fun announce(notice: RestNotice, then: (() -> Unit)? = null) {
        warned = true
        if (leftMs <= SOON_MS) soonSaid = true
        afterNotice = then
        // Il reste toujours un petit moment entre l'annonce et la pause.
        if (leftMs < GRACE_MS) time = time.withLeft(GRACE_MS, rule)
        stateFlow.update { it.copy(notice = notice) }
        repeatNotice(first = true)
    }

    fun repeatNotice(first: Boolean = false) {
        val notice = stateFlow.value.notice ?: return
        val words = when (notice) {
            RestNotice.SOON -> "Je commence à avoir sommeil. Tu peux encore jouer un petit peu, et après, je fais dodo ! $GREEN_ARROW"
            RestNotice.LAST_GAME -> "Je commence à avoir sommeil. On fait un dernier jeu, et après, je fais dodo ! $GREEN_ARROW"
        }
        if (first) talk.forget()
        say(words, "rest_notice")
    }

    /** Flèche verte de la carte : l'enfant a compris, il continue. */
    fun acceptNotice() {
        val go = afterNotice
        afterNotice = null
        talk.stop()
        lastGame = go != null
        stateFlow.update { it.copy(notice = null) }
        go?.invoke()
    }

    // ---- La pause ----

    private fun rest() {
        val now = clockMs()
        time = time.resting(now, rule, zone)
        stateFlow.update { PlayTimeState(loaded = true, resting = true, lampOn = true, restUntilMs = time.restUntil) }
        talk.forget()
        viewModelScope.launch {
            save()
            // Le temps que ce qui était ouvert se range et se taise.
            delay(BEFORE_SPEECH_MS)
            if (stateFlow.value.lampOn) say("On a bien joué ! Maintenant, je suis fatigué. Tu veux bien éteindre la lumière ? Touche la lampe !", "rest_lamp")
        }
    }

    /** L'enfant éteint la lampe, ou elle s'éteint toute seule. */
    fun lampOff() {
        if (!stateFlow.value.lampOn) return
        stateFlow.update { it.copy(lampOn = false) }
        talk.forget()
        say("Bonne nuit, Léo ! $WAIT_FOR_SUN Maintenant, va jouer à autre chose !", "rest_night")
    }

    /** L'enfant touche Léo ou la lune : il faut attendre. Il l'entend quelques fois, puis tout se tait. */
    fun askWhileAsleep() {
        if (stateFlow.value.lampOn) say("Je suis fatigué. Touche la lampe pour éteindre la lumière !", "rest_lamp") else say("Chut ! Léo dort. $WAIT_FOR_SUN", "rest_night")
    }

    /** L'application s'ouvre pendant que Léo dort. */
    fun greetAsleep() {
        if (!stateFlow.value.lampOn && !voice.speaking.value) askWhileAsleep()
    }

    // ---- Entre frères et sœurs ----

    /** Toute la famille ; un enfant dont la pause n'est pas finie ne peut pas jouer. */
    suspend fun family(): List<Sibling> {
        val settings = settingsRepo.settings.first()
        return profileRepo.profiles.first().map { child -> Sibling(child, settingsRepo.playTime(child.id).at(clockMs(), settings.forChild(child.id, settings.levelOf(child)).playRule, zone).isResting) }
    }

    /** Un parent a tapé le nombre : qui joue maintenant ? Jamais pendant une pause : il faut alors passer par les parents. */
    fun askWhoPlays() {
        viewModelScope.launch {
            val family = family()
            if (family.size > 1 && !time.isResting) stateFlow.update { it.copy(whoPlays = family) }
        }
    }

    /** [who] joue ; nul : on reste comme avant. */
    fun plays(who: Sibling?) {
        stateFlow.update { it.copy(whoPlays = null) }
        if (who != null && !who.isResting) viewModelScope.launch { settingsRepo.setActiveProfileId(who.child.id) }
    }

    /** Un parent s'installe à côté de l'enfant ; seul l'Espace parents le permet. Jamais enregistré : quitter Klémo y met fin. */
    fun playTogether(together: Boolean) {
        togetherMs = 0L
        stateFlow.update { it.copy(together = together, togetherMinutes = null) }
    }

    /** Les parents laissent rejouer tout de suite : le compteur repart de zéro, et les autres appareils le sauront. */
    fun letPlay() {
        val lifted = profileId.takeIf { time.isResting }
        val now = clockMs()
        time = PlayTime(lastAt = now, todayAt = now)
        freshStart()
        refresh()
        viewModelScope.launch {
            save()
            if (lifted != null) settingsRepo.notePauseLifted(lifted, now)
        }
    }

    /** Un autre appareil a peut-être compté du temps de jeu, couché Léo ou l'a réveillé : c'est le plus récent des deux qui dit vrai. */
    fun catchUp() {
        val id = profileId ?: return
        viewModelScope.launch {
            val stored = settingsRepo.playTime(id)
            if (id != profileId) return@launch
            val newer = if (time.isResting) stored.lastAt > time.restFrom || stored.restUntil > time.restUntil else stored.isResting || stored.lastAt > time.lastAt
            if (!newer) return@launch save()
            val woken = stored.isResting != time.isResting
            time = stored
            if (woken) freshStart()
            refresh()
        }
    }

    private fun say(words: String, id: String) = talk.again(id) { talk.say(words) }

    companion object {
        const val TICK_MS = 1_000L
        const val SAVE_EVERY_MS = 15_000L

        /** L'enfant est prévenu trois minutes avant la fin. */
        const val SOON_MS = 180_000L

        /** Une séance commencée ou finie si près de la fin est la dernière : une autre dépasserait de beaucoup. Celles des petits sont plus courtes. */
        const val NEAR_END_MS = 120_000L
        const val NEAR_END_YOUNG_MS = 90_000L

        /** À moins de quatre minutes de la fin, on ne propose plus de recommencer. */
        const val ONE_MORE_MS = 240_000L
        const val GRACE_MS = 90_000L

        /** Personne n'a touché l'écran depuis deux minutes : l'enfant n'est plus là. */
        const val AWAY_MS = 120_000L

        /** On ne prévient ni n'arrête pendant que le doigt est occupé. */
        private const val CALM_MS = 1_500L
        const val REST_AFTER_MS = 10_000L
        const val LATE_MS = 180_000L
        const val BEFORE_SPEECH_MS = 300L
        const val TOGETHER_MS = 20 * 60_000L
        const val TOGETHER_AGAIN_MS = 10 * 60_000L
        const val TOGETHER_SHOWN_MS = 15_000L

        private const val GREEN_ARROW = "Touche la flèche verte !"
        private const val WAIT_FOR_SUN = "Quand la lune sera arrivée au soleil, tu pourras rejouer !"
    }
}
