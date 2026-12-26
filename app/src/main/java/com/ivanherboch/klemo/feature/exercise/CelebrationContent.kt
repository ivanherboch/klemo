package com.ivanherboch.klemo.feature.exercise

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivanherboch.klemo.R
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.Lesson
import com.ivanherboch.klemo.content.LessonCard
import com.ivanherboch.klemo.content.OralWords
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.content.isEarGame
import com.ivanherboch.klemo.content.photo
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.ui.BubblePlay
import com.ivanherboch.klemo.ui.FaceArt
import com.ivanherboch.klemo.ui.FitInside
import com.ivanherboch.klemo.ui.FittedLetter
import com.ivanherboch.klemo.ui.KlemoBlue
import com.ivanherboch.klemo.ui.KlemoGreen
import com.ivanherboch.klemo.ui.KlemoGoldBg
import com.ivanherboch.klemo.ui.KlemoPillButton
import com.ivanherboch.klemo.ui.LearningText
import com.ivanherboch.klemo.ui.LeoMood
import com.ivanherboch.klemo.ui.LocalFeedback
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.Picture
import com.ivanherboch.klemo.ui.PlayfulLeo
import com.ivanherboch.klemo.ui.SyllableDots
import com.ivanherboch.klemo.ui.SyllableWordDisplay
import com.ivanherboch.klemo.ui.ToyKey
import com.ivanherboch.klemo.ui.adaptive
import com.ivanherboch.klemo.ui.card
import com.ivanherboch.klemo.ui.forHand
import com.ivanherboch.klemo.ui.icons.Play

/** Fin de séance : Léo fait la fête, des bulles s'envolent, les sons travaillés s'écoutent encore, puis on rentre ou on rejoue. */
@Composable
internal fun CelebrationContent(
    state: StepUiState,
    session: ExerciseSessionState,
    actions: ExerciseActions,
    modifier: Modifier = Modifier,
) {
    val fb = LocalFeedback.current
    LaunchedEffect(Unit) { fb?.party() }
    BubblePlay(modifier) { CelebrationLayout(state, session, actions, Modifier.fillMaxSize()) }
}

@Composable
private fun CelebrationLayout(state: StepUiState, session: ExerciseSessionState, actions: ExerciseActions, modifier: Modifier) {
    if (LocalIsTwoPane.current) {
        Row(
            modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = forHand(Arrangement.spacedBy(adaptive(phone = 20.dp, tablet = 28.dp))),
        ) {
            Column(
                Modifier.weight(0.85f).fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            ) {
                PlayfulLeo(mood = LeoMood.CELEBRATING, size = adaptive(phone = 148.dp, compact = 112.dp, tablet = 188.dp))
                if (session.celebratedKlemo) KlemoBanner(state.letterStyle)
            }
            Column(
                Modifier.weight(1.15f).fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
            ) {
                RewardCard(state, session, actions)
                EndButtons(canReplay = !state.level.isNursery && !session.isLast, nextLesson = session.lesson != null, onHome = actions.onExit, onReplay = actions.onReplaySession)
            }
        }
    } else {
        Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceEvenly) {
            PlayfulLeo(
                mood = LeoMood.CELEBRATING,
                size = adaptive(phone = if (session.celebratedKlemo) 118.dp else 140.dp, tablet = 176.dp),
            )
            if (session.celebratedKlemo) KlemoBanner(state.letterStyle)
            RewardCard(state, session, actions)
            EndButtons(canReplay = !state.level.isNursery && !session.isLast, nextLesson = session.lesson != null, onHome = actions.onExit, onReplay = actions.onReplaySession)
        }
    }
}

/** L'enfant a lu « Klémo » : le nom de l'application lui appartient. */
@Composable
private fun KlemoBanner(style: LetterStyle) {
    val word = WordCatalog.byId[WordCatalog.KLEMO_ID] ?: return
    Row(
        Modifier
            .fillMaxWidth()
            .card(KlemoGoldBg)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .semantics(mergeDescendants = true) { contentDescription = "Bravo, tu sais lire Klémo !" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
    ) {
        Picture(
            R.drawable.pic_klemo,
            Modifier
                .size(adaptive(phone = 68.dp, compact = 54.dp, tablet = 84.dp))
                .clip(RoundedCornerShape(20.dp))
                .background(Color.White)
                .padding(6.dp),
        )
        SyllableWordDisplay(
            word = word,
            style = style,
            fontSize = adaptive(phone = 36.sp, compact = 28.sp, tablet = 44.sp),
            showArcs = true,
            showArticle = false,
        )
    }
}

/** Une leçon remontre ce qu'elle a appris, les jeux d'oreille leurs mots, les jeux sans lettre leurs cartes, et les autres séances leurs lettres. Rien à gagner : ce qu'on vient de travailler s'écoute encore. */
@Composable
private fun RewardCard(state: StepUiState, session: ExerciseSessionState, actions: ExerciseActions) {
    val lesson = session.lesson
    when {
        lesson != null -> LearnedCard(lesson, state.letterStyle, actions)
        session.mode == SessionMode.EARS -> HeardCard(session, actions.onPlayWordHint)
        session.practicedGraphemes.isEmpty() -> FoundCard(session, actions.onPlayAnswer)
        else -> LettersCard(session, state.letterStyle, actions.onPlayLetterName)
    }
}

/** Les mots frappés ou réunis, à écouter encore : une image et ses ronds, rien d'écrit. */
@Composable
private fun HeardCard(session: ExerciseSessionState, onPlayWord: (String) -> Unit) {
    val words = session.queue.filter { it.isEarGame }.mapNotNull { it.targetWordId }.distinct().take(3)
    EndCard {
        for (word in words.map(WordCatalog.byId::getValue)) {
            EndTile("Mot écouté : ${word.written}, touche pour écouter", onClick = { onPlayWord(word.id) }) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    word.photo?.let { Picture(it, Modifier.weight(1f), paper = KlemoGoldBg) }
                    SyllableDots(OralWords.count(word.id), size = adaptive(phone = 14.dp, compact = 12.dp, tablet = 20.dp), gap = 6.dp)
                }
            }
        }
    }
}

/** Trois cartes trouvées dans les jeux de nombres ou du monde ; chacune redit sa phrase. La boîte à jouets n'en a pas : Léo fête tout seul. */
@Composable
private fun FoundCard(session: ExerciseSessionState, onPlayAnswer: (String) -> Unit) {
    val found = session.queue.filterIsInstance<Exercise.PickCard>().distinctBy { it.answer }.take(3)
    if (found.isEmpty()) return
    EndCard {
        for (ex in found) {
            EndTile("${ex.answer} Touche pour écouter", onClick = { onPlayAnswer(ex.answer) }) {
                FaceArt(ex.cards[ex.right], Modifier.fillMaxSize(), paper = KlemoGoldBg)
            }
        }
    }
}

@Composable
private fun EndCard(content: @Composable RowScope.() -> Unit) = Row(
    Modifier
        .fillMaxWidth()
        .card()
        .padding(adaptive(phone = 14.dp, compact = 10.dp, tablet = 24.dp)),
    horizontalArrangement = Arrangement.spacedBy(adaptive(phone = 10.dp, tablet = 18.dp), Alignment.CenterHorizontally),
    content = content,
)

/** Une chose apprise ou entendue pendant la séance, à toucher pour la réécouter. */
@Composable
private fun RowScope.EndTile(contentDescription: String, onClick: () -> Unit, content: @Composable BoxScope.() -> Unit) = ToyKey(
    contentDescription = contentDescription,
    onClick = onClick,
    color = KlemoGoldBg,
    shape = RoundedCornerShape(adaptive(phone = 24.dp, tablet = 32.dp)),
    contentPadding = adaptive(phone = 10.dp, compact = 8.dp, tablet = 16.dp),
    modifier = Modifier.weight(1f).widthIn(max = 220.dp).height(adaptive(phone = 132.dp, compact = 112.dp, tablet = 200.dp)),
    content = content,
)

/** Les syllabes ou les mots de la leçon, à écouter encore. */
@Composable
private fun LearnedCard(lesson: Lesson, style: LetterStyle, actions: ExerciseActions) {
    EndCard {
        for (card in lesson.cards) {
            val description = when (card) {
                is LessonCard.Syllable -> "Syllabe apprise : ${card.syllable.written}, touche pour écouter"
                is LessonCard.Word -> "Mot appris : ${card.word.written}, touche pour écouter"
            }
            EndTile(
                description,
                onClick = {
                    when (card) {
                        is LessonCard.Syllable -> actions.onPlaySyllable(card.syllable)
                        is LessonCard.Word -> actions.onPlayWordHint(card.word.id)
                    }
                },
            ) {
                when (card) {
                    is LessonCard.Syllable -> FitInside(Modifier.fillMaxWidth(0.86f).fillMaxHeight(0.62f)) {
                        LearningText(card.syllable.written, style, 40.sp, maxLines = 1)
                    }
                    is LessonCard.Word -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        card.word.photo?.let { Picture(it, Modifier.weight(1f), paper = KlemoGoldBg) }
                        FitInside(Modifier.fillMaxWidth().height(adaptive(phone = 32.dp, compact = 28.dp, tablet = 48.dp))) {
                            LearningText(card.word.written, style, 26.sp, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

/** Les lettres et les sons de la séance, à toucher pour les réécouter ; plus grands quand il y en a peu. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LettersCard(session: ExerciseSessionState, style: LetterStyle, onPlayName: (String) -> Unit) {
    val letters = session.practicedGraphemes.sorted()
    val few = letters.size <= 3
    val size = adaptive(phone = if (few) 88.dp else 68.dp, compact = if (few) 76.dp else 54.dp, tablet = if (few) 128.dp else 92.dp)
    val gap = adaptive(phone = 10.dp, tablet = 16.dp)
    FlowRow(
        Modifier.fillMaxWidth().card().padding(adaptive(phone = 18.dp, compact = 12.dp, tablet = 28.dp)),
        horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(gap),
    ) {
        for (id in letters) {
            val sound = Progression.graphemeById[id]?.display ?: Progression.displayToken(id)
            ToyKey(
                contentDescription = "$sound, touche pour écouter",
                onClick = { onPlayName(id) },
                color = KlemoGoldBg,
                shape = RoundedCornerShape(size * 0.3f),
                contentPadding = size * 0.14f,
                modifier = Modifier.size(size),
            ) { FittedLetter(sound, style, maxSize = with(LocalDensity.current) { (size * 0.5f).toSp() }) }
        }
    }
}

/** En maternelle, et quand Léo va dormir, rien n'invite à enchaîner : une séance courte, puis on fait autre chose. */
@Composable
private fun EndButtons(canReplay: Boolean, nextLesson: Boolean, onHome: () -> Unit, onReplay: () -> Unit) {
    val height = adaptive(phone = 78.dp, compact = 64.dp, tablet = 88.dp)
    Row(
        Modifier.widthIn(max = 720.dp).fillMaxWidth(),
        horizontalArrangement = forHand(Arrangement.spacedBy(adaptive(phone = 14.dp, tablet = 20.dp))),
    ) {
        KlemoPillButton(
            color = KlemoBlue,
            onClick = onHome,
            modifier = Modifier.weight(1f),
            height = height,
            icon = Icons.Rounded.Home,
            iconSize = adaptive(phone = 44.dp, compact = 36.dp, tablet = 44.dp),
            contentDescription = "Retour au menu",
        )
        if (canReplay) KlemoPillButton(
            color = KlemoGreen,
            onClick = onReplay,
            modifier = Modifier.weight(1f),
            height = height,
            icon = if (nextLesson) Icons.AutoMirrored.Rounded.KeyboardArrowRight else Icons.Rounded.Play,
            iconSize = adaptive(phone = 48.dp, compact = 38.dp, tablet = 48.dp),
            contentDescription = if (nextLesson) "Leçon suivante" else "Rejouer une séance",
        )
    }
}
