package com.ivanherboch.klemo

import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ivanherboch.klemo.content.Advice
import com.ivanherboch.klemo.content.AlphabetContent
import com.ivanherboch.klemo.content.Difficulty
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.Moment
import com.ivanherboch.klemo.content.Outcome
import com.ivanherboch.klemo.content.ParentCode
import com.ivanherboch.klemo.content.PlayRule
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionLength
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.SkillState
import com.ivanherboch.klemo.content.advisedPlay
import com.ivanherboch.klemo.content.reportOf
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.ChildSettings
import com.ivanherboch.klemo.data.KlemoSettings
import com.ivanherboch.klemo.feature.exercise.ExerciseActions
import com.ivanherboch.klemo.feature.exercise.StepExerciseScreen
import com.ivanherboch.klemo.feature.exercise.StepUiState
import com.ivanherboch.klemo.feature.home.AlphabetActions
import com.ivanherboch.klemo.feature.home.AlphabetScreen
import com.ivanherboch.klemo.feature.home.ChildHomeScreen
import com.ivanherboch.klemo.feature.home.ChildHomeState
import com.ivanherboch.klemo.feature.home.HomeActions
import com.ivanherboch.klemo.feature.parent.AdultCheckDialog
import com.ivanherboch.klemo.feature.parent.FirstLaunchScreen
import com.ivanherboch.klemo.feature.parent.HistoryState
import com.ivanherboch.klemo.feature.parent.ParentAreaActions
import com.ivanherboch.klemo.feature.parent.ParentAreaContent
import com.ivanherboch.klemo.feature.parent.ParentAreaState
import com.ivanherboch.klemo.feature.parent.ParentTab
import com.ivanherboch.klemo.feature.parent.noLimitCheck
import com.ivanherboch.klemo.feature.parent.screenAdvice
import com.ivanherboch.klemo.feature.rest.PlayTimeState
import com.ivanherboch.klemo.feature.rest.RestActions
import com.ivanherboch.klemo.feature.rest.RestNotice
import com.ivanherboch.klemo.feature.rest.RestNoticeOverlay
import com.ivanherboch.klemo.feature.rest.RestScreen
import com.ivanherboch.klemo.review.BenchesLeft
import com.ivanherboch.klemo.ui.ChildZone
import com.ivanherboch.klemo.ui.Outside
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** La pause de Léo, ce qu'il annonce avant, et le suivi montré aux parents. */
@RunWith(AndroidJUnit4::class)
class PauseEtSuiviScreenshotsTest {
    @get:Rule
    val rule = createComposeRule()

    private val lina = ChildProfile(1L, "Lina", "avatar_renard", 1000L)
    private val home = ChildHomeState(loaded = true, profiles = listOf(lina), activeProfile = lina, settings = settings(SchoolLevel.MOYENNE))

    private fun settings(level: SchoolLevel) = KlemoSettings(activeProfileId = 1L, schoolLevels = mapOf(1L to level))

    // ---- Léo dort ----

    private val untilMs = 1_770_000_000_000L
    private val evening = PlayTimeState(loaded = true, resting = true, lampOn = true, restUntilMs = untilMs)
    private fun night(done: Float) = evening.copy(lampOn = false, nightDone = done)

    private fun rest(name: String, state: PlayTimeState, device: Device) = rule.shoot(name, device) { ChildZone { RestScreen(state, RestActions()) } }

    @Test @Config(qualifiers = PHONE)
    fun lampPhone() = rest("pause_lamp_phone", evening, Device.PHONE)

    @Test @Config(qualifiers = SMALL)
    fun lampSmall() = rest("pause_lamp_small", evening, Device.PHONE)

    @Test @Config(qualifiers = LANDSCAPE)
    fun lampLandscape() = rest("pause_lamp_landscape", evening, Device.LANDSCAPE)

    @Test @Config(qualifiers = TABLET)
    fun lampTablet() = rest("pause_lamp_tab_s11_land", evening, Device.TABLET)

    @Test @Config(qualifiers = PHONE)
    fun nightPhone() = rest("pause_night_phone", night(0.05f), Device.PHONE)

    @Test @Config(qualifiers = PHONE)
    fun almostSunPhone() = rest("pause_almost_sun_phone", night(0.9f), Device.PHONE)

    @Test @Config(qualifiers = SMALL)
    fun nightSmall() = rest("pause_night_small", night(0.4f), Device.PHONE)

    @Test @Config(qualifiers = LANDSCAPE)
    fun nightLandscape() = rest("pause_night_landscape", night(0.4f), Device.LANDSCAPE)

    @Test @Config(qualifiers = TABLET)
    fun nightTablet() = rest("pause_night_tab_s11_land", night(0.6f), Device.TABLET)

    @Test @Config(qualifiers = TABLET_PORT)
    fun nightTabletPort() = rest("pause_night_tab_s11_port", night(0.6f), Device.TABLET_PORT)

    /** L'enfant éteint lui-même ; le cadenas mène à la porte des parents, qui dit jusqu'à quand. Rien d'autre ne se touche. */
    @Test @Config(qualifiers = PHONE)
    fun theLampAndThePadlockWork() {
        val log = mutableListOf<String>()
        rule.prepare(Device.PHONE) {
            ChildZone { RestScreen(evening, RestActions(onLampOff = { log += "lampe" }, onAsk = { log += "Léo" }, onOpenParents = { log += "cadenas" })) }
        }
        rule.onNodeWithContentDescription("Éteindre la lampe").performClick()
        rule.onNodeWithContentDescription("Léo est au lit, il a sommeil").performClick()
        rule.onNodeWithContentDescription("Espace parents").performClick()
        rule.runOnIdle { assertEquals(listOf("lampe", "Léo", "cadenas"), log) }
    }

    /** Sous le doigt, la lampe s'éteint d'abord ; la lune prend sa place ensuite. L'enfant voit ce qu'il a fait. */
    @Test @Config(qualifiers = PHONE)
    fun theLampGoesOutBeforeTheMoonComes() {
        rule.mainClock.autoAdvance = false
        var state by mutableStateOf(evening)
        rule.prepare(Device.PHONE) { ChildZone { RestScreen(state, RestActions(onLampOff = { state = night(0f) })) } }
        rule.mainClock.advanceTimeBy(500L)
        rule.onNodeWithContentDescription("Éteindre la lampe").performClick()
        rule.mainClock.advanceTimeBy(850L)
        rule.onNodeWithContentDescription("Éteindre la lampe").assertIsNotEnabled()
        rule.capture("pause_lamp_going_out_phone")
        rule.mainClock.advanceTimeBy(2_000L)
        rule.onNodeWithContentDescription("Éteindre la lampe").assertDoesNotExist()
        rule.onNodeWithContentDescription("La lune avance vers le soleil").assertIsDisplayed()
    }

    // ---- Léo prévient ----

    private fun notice(name: String, device: Device, notice: RestNotice = RestNotice.SOON) = rule.shoot(name, device) {
        ChildZone {
            Box(Modifier.fillMaxSize()) {
                ChildHomeScreen(home, HomeActions(), outside = Outside(Moment.SPRING))
                RestNoticeOverlay(notice, {}, {})
            }
        }
    }

    @Test @Config(qualifiers = PHONE)
    fun noticePhone() = notice("pause_notice_phone", Device.PHONE)

    @Test @Config(qualifiers = PHONE)
    fun lastGamePhone() = notice("pause_last_game_phone", Device.PHONE, RestNotice.LAST_GAME)

    @Test @Config(qualifiers = LANDSCAPE)
    fun lastGameLandscape() = notice("pause_last_game_landscape", Device.LANDSCAPE, RestNotice.LAST_GAME)

    @Test @Config(qualifiers = TABLET)
    fun lastGameTablet() = notice("pause_last_game_tab_s11_land", Device.TABLET, RestNotice.LAST_GAME)

    /** Avant le dernier jeu, le geste « retour » ne range pas la carte : Léo redit que c'est le dernier. */
    @Test @Config(qualifiers = PHONE)
    fun backKeepsTheLastNotice() {
        val log = mutableListOf<String>()
        lateinit var back: OnBackPressedDispatcher
        var shown by mutableStateOf(RestNotice.LAST_GAME)
        rule.prepare(Device.PHONE) {
            back = checkNotNull(LocalOnBackPressedDispatcherOwner.current).onBackPressedDispatcher
            ChildZone { RestNoticeOverlay(shown, onAccept = { log += "compris" }, onRepeat = { log += "encore" }) }
        }
        rule.runOnIdle { back.onBackPressed() }
        rule.runOnIdle { assertEquals(listOf("encore"), log) }
        shown = RestNotice.SOON
        rule.runOnIdle { back.onBackPressed() }
        rule.runOnIdle { assertEquals(listOf("encore", "compris"), log) }
    }

    @Test @Config(qualifiers = SMALL)
    fun noticeSmall() = notice("pause_notice_small", Device.PHONE)

    @Test @Config(qualifiers = LANDSCAPE)
    fun noticeLandscape() = notice("pause_notice_landscape", Device.LANDSCAPE)

    @Test @Config(qualifiers = TABLET)
    fun noticeTablet() = notice("pause_notice_tab_s11_land", Device.TABLET)

    /** Au CP, la fin d'une séance propose de continuer ; pas quand c'était le dernier jeu. */
    @Test @Config(qualifiers = PHONE)
    fun theLastGameOnlyLeadsHome() {
        val done = ExerciseSessionState(SessionMode.LETTERS, listOf(Exercise.LetterTrace("t", "l")), index = 1, practicedGraphemes = setOf("l"), isLast = true)
        rule.prepare(Device.PHONE) { ChildZone { StepExerciseScreen(StepUiState(level = SchoolLevel.CP, session = done), done, ExerciseActions()) } }
        rule.onNodeWithContentDescription("Rejouer une séance").assertDoesNotExist()
        rule.onNodeWithContentDescription("Retour au menu").assertExists()
        rule.capture("pause_last_game_phone")
    }

    // ---- La flèche verte ----

    @Composable
    private fun Letter(state: ChildHomeState, actions: AlphabetActions = AlphabetActions()) = ChildZone { AlphabetScreen(state, actions) }

    private val letterG = home.copy(openAlphabet = true, alphabetLetter = AlphabetContent.byLetter.getValue("g"))

    @Test @Config(qualifiers = PHONE)
    fun theArrowWaitsThenIsPointedAt() {
        val turned = mutableListOf<String>()
        rule.prepare(Device.PHONE) { Letter(letterG.copy(canTurn = false), AlphabetActions(onNextLetter = { turned += "suivante" })) }
        rule.onNodeWithContentDescription("Lettre suivante").assertIsNotEnabled().performClick()
        rule.runOnIdle { assertEquals(emptyList<String>(), turned) }
        rule.capture("arrow_waits_phone")
    }

    @Test @Config(qualifiers = PHONE)
    fun arrowPointedPhone() = rule.shoot("arrow_pointed_phone", Device.PHONE) { Letter(letterG.copy(pointsNext = true)) }

    // ---- Les parents ----

    private fun played(skill: Skill, difficulty: Difficulty, vararg recent: Outcome) = SkillState(skill, difficulty, lastPlayedAt = untilMs - 1L, recent = recent.toList(), acquiredAt = if (difficulty == Difficulty.HARD) untilMs - 1L else 0L)

    private val met = listOf(
        played(Skill.COLORS, Difficulty.HARD, *Array(6) { Outcome.ALONE }),
        played(Skill.SHAPE, Difficulty.HARD, *Array(5) { Outcome.ALONE }),
        played(Skill.BEAT_SYLLABLES, Difficulty.HARD, *Array(5) { Outcome.ALONE }),
        played(Skill.COMPARE, Difficulty.EASY, Outcome.SHOWN, Outcome.HELPED),
        played(Skill.PATTERN, Difficulty.EASY, Outcome.SHOWN, Outcome.SHOWN),
        played(Skill.QUANTITY, Difficulty.NORMAL, Outcome.ALONE),
        played(Skill.COUNTING, Difficulty.NORMAL),
    ).sortedBy { it.skill }

    private fun parent(advice: Advice?, level: SchoolLevel = SchoolLevel.MOYENNE) =
        ParentAreaState(profiles = listOf(lina), activeProfile = lina, settings = settings(level), advice = advice)

    private fun report(state: ParentAreaState) = reportOf(state.settings.levelOf(lina), met.associateBy { it.skill }, emptyList(), emptySet(), untilMs, ZoneId.of("Europe/Paris"))

    private fun parents(name: String, state: ParentAreaState, device: Device = Device.PHONE, tab: ParentTab = ParentTab.CHILD, restUntilMs: Long? = null) =
        rule.shoot(name, device) { ParentAreaContent(state, ParentAreaActions(), tab, restUntilMs = restUntilMs, report = report(state)) }

    @Test @Config(qualifiers = PHONE)
    fun focusAdvicePhone() = parents("parent_advice_focus_phone", parent(Advice.Focus(listOf(Skill.COMPARE, Skill.PATTERN))))

    @Test @Config(qualifiers = PHONE)
    fun goUpAdvicePhone() = parents("parent_advice_up_phone", parent(Advice.GoUp(SchoolLevel.GRANDE)))

    @Test @Config(qualifiers = PHONE)
    fun goDownAdvicePhone() = parents("parent_advice_down_phone", parent(Advice.GoDown(SchoolLevel.GRANDE), SchoolLevel.CP))

    @Test @Config(qualifiers = TABLET)
    fun fullProgrammeAdviceTablet() = parents("parent_advice_full_tab_s11_land", parent(Advice.FullProgramme), Device.TABLET)

    @Test @Config(qualifiers = PHONE)
    fun restingNoticePhone() = parents("parent_resting_phone", parent(null), restUntilMs = untilMs)

    /** La pause de l'un n'empêche pas l'autre de jouer : ses parents lui passent l'écran d'un appui. */
    @Test @Config(qualifiers = PHONE)
    fun anotherChildTakesTheScreen() {
        val sacha = ChildProfile(2L, "Sacha", "avatar_lapin", 1000L)
        val log = mutableListOf<String>()
        val state = parent(null).copy(profiles = listOf(lina, sacha))
        rule.prepare(Device.PHONE) {
            ParentAreaContent(state, ParentAreaActions(onPlayAs = { log += it.name }, onLetPlay = { log += "réveil" }), restUntilMs = untilMs, siblings = listOf(sacha), report = report(state))
        }
        rule.capture("parent_resting_siblings_phone")
        rule.onNode(hasText("Passer au profil de Sacha") and hasClickAction()).performScrollTo().performClick()
        rule.runOnIdle { assertEquals(listOf("Sacha"), log) }
    }

    /** Sans limite de temps, le conseil du ministère reste sous les yeux. */
    @Test @Config(qualifiers = PHONE)
    fun withoutALimitTheAdviceStays() {
        var state by mutableStateOf(parent(null))
        rule.prepare(Device.PHONE) { ParentAreaContent(state, ParentAreaActions(), ParentTab.SETTINGS) }
        val advice = hasText(SchoolLevel.MOYENNE.screenAdvice)
        rule.onNode(advice).assertDoesNotExist()
        state = state.copy(settings = state.settings.copy(children = mapOf(1L to ChildSettings(playMinutes = PlayRule.NO_LIMIT))).forChild(1L))
        rule.onNode(advice).performScrollTo()
        rule.waitForIdle()
        rule.capture("parent_no_limit_phone")
    }

    /** Au premier lancement, le temps de jeu conseillé suit la classe, et se change avant même de commencer. */
    @Test @Config(qualifiers = PHONE)
    fun theFirstLaunchTellsThePlayTime() {
        val created = mutableListOf<Pair<SchoolLevel, PlayRule?>>()
        rule.prepare(Device.PHONE) { FirstLaunchScreen(onCreateProfile = { _, _, level, _, play -> created += level to play }) }
        rule.onNode(hasText("Prénom de l'enfant")).performTextInput("Lina")
        rule.onNode(hasText("Commencer")).performScrollTo().assertIsNotEnabled()
        rule.onNode(hasText("Petite section")).performScrollTo().performClick()
        rule.onNode(hasText("Commencer")).performScrollTo().performClick()
        rule.onNode(hasText("Son temps de jeu")).performScrollTo()
        rule.waitForIdle()
        rule.capture("first_launch_play_time_phone")
        rule.onNode(hasText("15 min")).performScrollTo().performClick()
        rule.onNode(hasText("Commencer")).performScrollTo().performClick()
        rule.onNode(hasText("CP")).performScrollTo().performClick()
        rule.onNode(hasText("Commencer")).performScrollTo().performClick()
        rule.runOnIdle {
            assertEquals("ce qui est conseillé n'est pas un choix : il suivra la classe", listOf(SchoolLevel.PETITE to null, SchoolLevel.PETITE to PlayRule(15, 180, 20), SchoolLevel.CP to null), created)
        }
    }

    /** Le total de la journée et la durée d'une séance, tels que les parents les lisent en grande section. */
    @Test @Config(qualifiers = PHONE)
    fun theLengthOfASessionIsTold() {
        val state = parent(null).let { it.copy(settings = it.settings.copy(schoolLevels = mapOf(1L to SchoolLevel.GRANDE)).forChild(1L)) }
        val chosen = mutableListOf<Int>()
        rule.prepare(Device.PHONE) { ParentAreaContent(state, ParentAreaActions(onSetSessionMinutes = { chosen += it }), ParentTab.SETTINGS) }
        rule.onNode(hasText("Reprendre ces durées")).assertDoesNotExist()
        rule.onNode(hasText("Normale") and hasClickAction()).performScrollTo().performClick()
        rule.runOnIdle { assertEquals(listOf(SessionLength.USUAL.stored), chosen) }
        rule.capture("parent_session_length_phone")
    }

    @Test @Config(qualifiers = PHONE)
    fun noLimitNeedsAnAdult() = rule.shoot("no_limit_gate_phone", Device.PHONE) { AdultCheckDialog(noLimitCheck(SchoolLevel.MOYENNE) {}, onDismiss = {}, code = ParentCode(346)) }

    @Test @Config(qualifiers = PHONE)
    fun playTimePhone() = parents("parent_play_time_phone", parent(null), tab = ParentTab.SETTINGS)

    @Test @Config(qualifiers = PHONE)
    fun iconMayVanishPhone() = parents("parent_play_time_icon_phone", parent(null).copy(homeDropsIcons = true), tab = ParentTab.SETTINGS)

    /** Le conseil se suit d'un appui. */
    @Test @Config(qualifiers = PHONE)
    fun adviceIsFollowedInOneTap() {
        val advice = Advice.Focus(listOf(Skill.COMPARE, Skill.PATTERN))
        val log = mutableListOf<Any>()
        val state = parent(advice)
        rule.prepare(Device.PHONE) { ParentAreaContent(state, ParentAreaActions(onFollowAdvice = { log += it }), report = report(state)) }
        rule.onNode(hasText("Travailler ces leçons") and hasClickAction()).performScrollTo().performClick()
        rule.runOnIdle { assertEquals(listOf<Any>(advice), log) }
    }

    @Test @Config(qualifiers = PHONE)
    fun playTimeIsSetInOneTap() {
        val usual = PlayRule()
        val rules = mutableListOf<PlayRule>()
        val sleeps = mutableListOf<Boolean>()
        val together = mutableListOf<Boolean>()
        rule.prepare(Device.PHONE) { ParentAreaContent(parent(null), ParentAreaActions(onSetPlayRule = { rules += it }, onSetIconSleeps = { sleeps += it }, onPlayTogether = { together += it }), ParentTab.SETTINGS) }
        rule.onAllNodes(hasText("20 min") and hasClickAction()).onFirst().performScrollTo().performClick()
        rule.onNode(hasText("45 min") and hasClickAction()).performScrollTo().performClick()
        rule.onNode(hasText("Reprendre ces durées") and hasClickAction()).performScrollTo().performClick()
        rule.onNode(hasText("Jusqu'à demain") and hasClickAction()).performScrollTo().performClick()
        rule.onNode(hasText("Nous jouons à deux", substring = true) and isToggleable()).performScrollTo().performClick()
        rule.runOnIdle { assertEquals(listOf(true), together) }
        rule.onNode(hasText("L'icône de Klémo", substring = true) and isToggleable()).performScrollTo().performClick()
        rule.runOnIdle { assertEquals("l'icône dort d'office, et s'éteint d'un appui", listOf(false), sleeps) }
        rule.runOnIdle { assertEquals(listOf(usual.copy(playMinutes = 20), usual.copy(dayMinutes = 45), SchoolLevel.MOYENNE.advisedPlay, usual.copy(restMinutes = PlayRule.UNTIL_TOMORROW)), rules) }
    }

    /** Un rond rouge sur chaque banc dit combien de sons ou de dessins attendent ; rien quand tout est bon. */
    @Test @Config(qualifiers = PHONE)
    fun theBenchesSayHowMuchIsWaiting() {
        var left by mutableIntStateOf(1)
        rule.prepare(Device.PHONE) { ParentAreaContent(parent(null), ParentAreaActions(), ParentTab.SETTINGS, benchesLeft = BenchesLeft(sounds = left, drawings = left)) }
        rule.onNode(hasText("Outils d'aide au développement") and hasClickAction()).performScrollTo().performClick()
        rule.onNode(hasText("Banc d'écoute") and hasClickAction()).performScrollTo()
        rule.onNodeWithContentDescription("Un son à revoir").assertExists()
        rule.onNodeWithContentDescription("Un dessin à revoir").assertExists()
        rule.capture("parent_bench_one_phone")
        left = 420
        rule.onNodeWithContentDescription("420 sons à revoir").assertExists()
        rule.onNodeWithContentDescription("420 dessins à revoir").assertExists()
        rule.capture("parent_bench_all_phone")
        left = 0
        rule.waitForIdle()
        rule.onNodeWithContentDescription("à revoir", substring = true).assertDoesNotExist()
    }

    @Test @Config(qualifiers = PHONE)
    fun historyIsKeptOnlyIfParentsAsk() {
        var history by mutableStateOf(HistoryState())
        var state by mutableStateOf(parent(null))
        val actions = ParentAreaActions(
            onSetKeepsHistory = { state = state.copy(settings = state.settings.copy(keepsHistory = it)) },
            onDownloadHistory = { history = HistoryState(isEmpty = false, message = "Historique enregistré.") },
        )
        rule.prepare(Device.PHONE) { ParentAreaContent(state, actions, ParentTab.SETTINGS, history = history) }
        rule.onNode(hasText("Outils d'aide au développement") and hasClickAction()).performScrollTo().performClick()
        rule.onNodeWithText("Télécharger").assertDoesNotExist()
        rule.onNode(hasText("Garder l'historique des jeux", substring = true) and isToggleable()).performScrollTo().performClick()
        rule.onNode(hasText("Effacer") and hasClickAction()).performScrollTo().assertIsNotEnabled()
        rule.onNode(hasText("Télécharger") and hasClickAction()).performClick()
        rule.onNodeWithText("Historique enregistré.").assertExists()
        rule.onNode(hasText("Aider Léo à mieux lire") and hasClickAction()).performScrollTo()
        rule.capture("parent_history_phone")
    }
}
