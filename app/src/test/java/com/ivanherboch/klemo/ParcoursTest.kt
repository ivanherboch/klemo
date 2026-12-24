package com.ivanherboch.klemo

import android.content.Context
import android.provider.Settings
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ivanherboch.klemo.content.ParentGate
import com.ivanherboch.klemo.content.ThemeId
import com.ivanherboch.klemo.feature.home.PARENT_HOLD_MS
import com.ivanherboch.klemo.feature.slate.PatientReader
import java.util.concurrent.TimeUnit
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

/** Parcours complet dans la vraie activité : premier lancement, écrans de l'enfant, cadenas et espaces des parents. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h760dp-mdpi")
class ParcoursTest {
    init {
        val context = ApplicationProvider.getApplicationContext<Context>()
        Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
    }

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private fun described(text: String) = hasContentDescription(text, substring = true)

    private fun await(matcher: SemanticsMatcher) =
        rule.waitUntil("à l'écran : ${matcher.description}", WAIT_MS) { rule.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }

    private fun tap(matcher: SemanticsMatcher) {
        await(matcher)
        rule.onNode(matcher).performClick()
    }

    @Test
    fun duPremierLancementAuBancDEcoute() {
        await(hasText("Bienvenue dans Klémo"))
        rule.onNode(hasText("Prénom de l'enfant")).performTextInput("Lina")
        rule.onNode(hasText("Commencer")).performScrollTo().performClick()
        moyenneSection()

        // Les parents : appui long, question écrite, menu, espace, puis le programme, la classe et le banc d'écoute.
        ouvrirEspaceParents()
        choisirDesLecons()
        petiteSection()
        rule.onNode(hasText("CP")).performScrollTo().performClick()
        await(hasText("Dernière étape ouverte")) // Le choix des étapes s'ajoute et décale la suite de la page.
        rule.onNode(hasText("Banc d'écoute")).performScrollTo().performClick()
        tap(described("Retour à l'Espace parents"))
        await(hasText("Progression de Lina"))
        tap(described("Retour"))
        await(described("Jouer tout de suite"))
        cp()
    }

    /** Classe proposée d'office : rien à lire. Léo ouvre l'abécédaire sur la première lettre du prénom. */
    private fun moyenneSection() {
        await(described("Jouer avec les syllabes à l'oreille"))
        rule.onNode(described("Apprendre les syllabes")).assertDoesNotExist()
        rule.onNode(described("Apprendre les mots")).assertDoesNotExist()
        tap(described("Les lettres et l'abécédaire"))
        await(described("Lettre l, un lapin"))
        ardoiseMagique()
        tap(described("Jouer avec les syllabes à l'oreille"))
        tap(described("Tambour"))
        tap(described("Retour"))
        tap(described("Jouer avec les nombres et les formes"))
        tap(described("Donner "))
        tap(described("Retour"))
        tap(described("L'imagier"))
        tap(described("Jouer avec les images du monde"))
        await(described("Carte à choisir"))
        tap(described("Retour"))
        tap(described("Retour au grand menu"))
    }

    /** Du tracé à la même lettre sans modèle, puis depuis l'accueil : un M écrit au doigt, d'un seul geste, est lu par le vrai lecteur embarqué. */
    private fun ardoiseMagique() {
        tap(described("Tracer la lettre l"))
        tap(described("L'ardoise magique"))
        await(described("La lettre à écrire"))
        tap(described("Retour"))
        tap(described("Retour à la lettre"))
        tap(described("Retour au grand menu"))
        tap(described("L'ardoise magique"))
        await(described("Ton prénom, lettre par lettre"))
        rule.onNode(described("Ardoise magique : écris")).performTouchInput {
            fun at(x: Float, y: Float) = Offset(width * x, height * y)
            down(at(0.2f, 0.8f))
            for ((x, y) in listOf(0.25f to 0.2f, 0.5f to 0.6f, 0.75f to 0.2f, 0.8f to 0.8f)) moveTo(at(x, y))
            up()
        }
        // Ici, l'horloge d'Android avance bien plus lentement que la vraie : on lui fait passer le temps que Léo laisse à l'enfant.
        ShadowLooper.idleMainLooper(PatientReader.SHORT_REST_MS, TimeUnit.MILLISECONDS)
        await(described("Léo lit la lettre m"))
        tap(described("Jouer à écrire"))
        await(described("Trace la lettre"))
        tap(described("Retour"))
        await(described("Ton prénom, lettre par lettre"))
        tap(described("Retour"))
    }

    /** La petite section se choisit dans l'Espace parents : quatre cartes sans rien à lire, et une séance qui commence par un mot. */
    private fun petiteSection() {
        tapInPage("Petite section")
        await(hasText("des traits et des ronds", substring = true))
        rule.onNode(described("Retour")).performScrollTo().performClick() // Le bouton défile avec la page.
        tap(described("Jouer avec les syllabes à l'oreille"))
        tap(described("Tambour"))
        tap(described("Retour"))
        tap(described("Jouer tout de suite"))
        await(described("Image à choisir") or described("Carte à choisir"))
        tap(described("Retour"))
        ouvrirEspaceParents()
    }

    /** Au CP : abécédaire, leçons, imagier, séance. */
    private fun cp() {
        tap(described("Les lettres et l'abécédaire"))
        tap(described("Lettre suivante"))
        await(described("Lettre m, une maison"))
        tap(described("Lettre suivante"))
        await(described("Lettre n, "))
        tap(described("Toutes les lettres"))
        tap(described("Lettre m"))
        await(described("Lettre m, une maison"))
        tap(described("Tracer la lettre m"))
        tap(described("Retour à la lettre"))
        tap(described("Retour au grand menu"))
        apprendreDesSyllabes()
        apprendreDesMots()
        tap(described("L'imagier"))
        for (theme in ThemeId.entries) await(hasText(theme.label))
        tap(described("Le jardin des animaux"))
        tap(described("Retour"))
        tap(described("Retour au grand menu"))
        tap(described("Jouer tout de suite"))
        await(described("exercices réussis sur"))
        tap(described("Retour"))
        await(described("Jouer tout de suite"))
    }

    /** Deux touchers pour une leçon : le domaine se déplie, on la choisit ; puis retour au programme de la classe. */
    private fun choisirDesLecons() {
        tapInPage("Leçons choisies")
        tapInPage("Formes, tailles et motifs")
        tapInPage("Reconnaître une forme")
        await(hasText("1 leçon choisie", substring = true))
        await(hasText("1 sur ", substring = true))
        tapInPage("Tout choisir")
        await(hasText("Tout enlever"))
        tapInPage("Toute la classe (conseillé)")
        await(hasText("suit le programme de moyenne section", substring = true))
    }

    private fun tapInPage(text: String) {
        await(hasText(text))
        rule.onNode(hasText(text) and hasClickAction()).performScrollTo().performClick()
    }

    private fun ouvrirEspaceParents() {
        await(described("Menu des parents"))
        rule.onNode(described("Menu des parents")).performTouchInput { longClick(durationMillis = PARENT_HOLD_MS + 200L) }
        await(hasText("Espace parents"))
        val question = ParentGate.questions.first { rule.onAllNodesWithText(it.prompt).fetchSemanticsNodes().isNotEmpty() }
        tap(hasText(question.choices[question.correctIndex]))
        // La feuille du menu a sa propre fenêtre, où Robolectric ne transmet pas les touchers simulés.
        await(hasText("Ouvrir l'Espace parents"))
        rule.onNode(hasText("Ouvrir l'Espace parents")).performSemanticsAction(SemanticsActions.OnClick)
        await(hasText("Progression de Lina"))
    }

    /** On apprend d'abord : trois pages, puis le bouton vert ; quitter le jeu ramène à la leçon. */
    private fun apprendreDesSyllabes() {
        tap(described("Apprendre les syllabes"))
        await(described("Syllabe ma."))
        rule.onNode(described("Syllabe précédente")).assertDoesNotExist()
        tap(described("Syllabe suivante"))
        await(described("Syllabe mi."))
        tap(described("Toutes les leçons"))
        tap(described("Leçon la, li, lo"))
        await(described("Syllabe la."))
        tap(described("Syllabe suivante"))
        tap(described("Syllabe suivante"))
        await(described("Syllabe lo."))
        tap(described("Jouer avec ce que tu viens d'apprendre"))
        await(described("exercices réussis sur"))
        tap(described("Retour"))
        tap(described("Retour au grand menu"))
    }

    private fun apprendreDesMots() {
        tap(described("Apprendre les mots"))
        await(described("Mot un lama."))
        tap(described("Mot suivant"))
        tap(described("Mot suivant"))
        await(described("Mot le sol."))
        tap(described("Jouer avec ce que tu viens d'apprendre"))
        await(described("exercices réussis sur"))
        tap(described("Retour"))
        tap(described("Retour au grand menu"))
    }

    private companion object {
        const val WAIT_MS = 10_000L
    }
}
