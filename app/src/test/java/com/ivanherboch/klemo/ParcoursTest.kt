package com.ivanherboch.klemo

import kotlinx.coroutines.cancel
import org.junit.After
import android.content.Context
import android.provider.Settings
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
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
    val rule = createAndroidComposeRule<KlemoActivity>()

    private fun described(text: String) = hasContentDescription(text, substring = true)

    private fun await(matcher: SemanticsMatcher) =
        rule.waitUntil("à l'écran : ${matcher.description}", WAIT_MS) { rule.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }

    private fun tap(matcher: SemanticsMatcher) {
        await(matcher)
        rule.onNode(matcher).performClick()
    }

    /** La flèche verte attend que Léo ait lu la page. */
    private fun suivre(text: String) {
        await(described(text))
        // Ici, la voix ne dit jamais qu'elle a fini : on lui laisse passer le délai de sécurité.
        ShadowLooper.idleMainLooper(20, TimeUnit.SECONDS)
        tap(described(text) and isEnabled())
    }

    /** Klémo quitté, son icône se met à jour une seconde plus tard : ici, l'Android simulé n'existe plus. */
    @After
    fun leave() = ApplicationProvider.getApplicationContext<KlemoApp>().container.scope.cancel()

    @Test
    fun duPremierLancementAuBancDEcoute() {
        await(hasText("Bienvenue dans Klémo"))
        rule.onNode(hasText("Prénom de l'enfant")).performTextInput("Lina")
        rule.onNode(hasText("Commencer")).performScrollTo().performClick()
        moyenneSection()

        // Les parents : appui long, question écrite, puis le programme, la classe et le banc d'écoute.
        ouvrirEspaceParents()
        choisirDesLecons()
        petiteSection()
        tab("Leçons")
        rule.onNode(hasText("CP")).performScrollTo().performClick()
        await(hasText("Dernière étape ouverte")) // Le choix des étapes s'ajoute et décale la suite de la page.
        tab("Réglages")
        tapInPage("Banc d'écoute")
        tap(described("Écouter la voix Estelle"))
        tap(hasText("Voix actuelle"))
        await(hasText("Vitesse de la synthèse vocale"))
        tap(described("Retour à l'Espace parents"))
        await(hasText("Tester la voix")) // On retrouve la page que l'on avait quittée.
        tap(described("Retour"))
        await(described("Jouer tout de suite"))
        cp()
    }

    /** Classe proposée d'office : rien à lire. Léo ouvre l'abécédaire sur la première lettre du prénom. */
    private fun moyenneSection() {
        tap(described("Les lettres et les sons"))
        await(described("Jouer avec les syllabes à l'oreille"))
        rule.onNode(described("Apprendre les syllabes")).assertDoesNotExist()
        rule.onNode(described("Apprendre les mots")).assertDoesNotExist()
        tap(described("Jouer avec les syllabes à l'oreille"))
        tap(described("Tambour"))
        tap(described("Retour"))
        tap(described("L'abécédaire"))
        await(described("Lettre l, un lapin"))
        ardoiseMagique()
        tap(described("Les nombres et la boîte à jouets"))
        tap(described("Jouer avec les nombres et les formes"))
        await(described("Donner "))
        rule.onAllNodes(described("Donner "))[0].performClick()
        tap(described("Retour"))
        tap(described("La boîte à jouets : "))
        await(described("Pièce 1") or described("Exercice suivant"))
        tap(described("Retour"))
        tap(described("Retour au grand menu"))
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
        tap(described("Retour"))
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

    /** La petite section se choisit dans l'Espace parents : la boîte à jouets, le tambour derrière les lettres, et une séance qui commence par un mot. */
    private fun petiteSection() {
        tab("Leçons")
        tapInPage("Petite section")
        await(hasText("des traits et des ronds", substring = true))
        tap(described("Retour"))
        tap(described("La boîte à jouets"))
        await(described("Pièce 1") or described("Léo : mon nez") or described("Exercice suivant"))
        tap(described("Retour"))
        tap(described("Les lettres et les sons"))
        tap(described("Jouer avec les syllabes à l'oreille"))
        tap(described("Tambour"))
        tap(described("Retour"))
        tap(described("Retour au grand menu"))
        tap(described("Jouer tout de suite"))
        await(described("Image à choisir") or described("Carte à choisir"))
        tap(described("Retour"))
        ouvrirEspaceParents()
    }

    /** Au CP : abécédaire, leçons, imagier, séance. */
    private fun cp() {
        tap(described("Les lettres et les sons"))
        tap(described("L'abécédaire"))
        suivre("Lettre suivante")
        await(described("Lettre m, une maison"))
        suivre("Lettre suivante")
        await(described("Lettre n, "))
        tap(described("Toutes les lettres"))
        tap(described("Lettre m"))
        await(described("Lettre m, une maison"))
        tap(described("Tracer la lettre m"))
        tap(described("Retour à la lettre"))
        tap(described("Retour"))
        apprendreDesSyllabes()
        apprendreDesMots()
        tap(described("Retour au grand menu"))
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
        tab("Leçons")
        tapInPage("Leçons choisies")
        tapInPage("Formes, tailles et motifs")
        tapInPage("Reconnaître une forme")
        await(hasText("1 leçon choisie", substring = true))
        await(hasText("1 sur ", substring = true))
        tapInPage("Tout choisir")
        await(hasText("Tout enlever"))
        tapInPage("Toute la classe (conseillé)")
        await(hasText("suit le programme de moyenne section", substring = true))
        tab("Suivi")
    }

    /** Les onglets restent en haut, hors de la page qui défile. */
    private fun tab(text: String) = tap(hasText(text) and hasClickAction())

    private fun tapInPage(text: String) {
        await(hasText(text))
        rule.onNode(hasText(text) and hasClickAction()).performScrollTo().performClick()
    }

    private fun ouvrirEspaceParents() {
        await(described("Espace parents"))
        rule.onNode(described("Espace parents")).performTouchInput { longClick(durationMillis = PARENT_HOLD_MS + 200L) }
        await(hasText("Espace parents", substring = true))
        val question = ParentGate.questions.first { rule.onAllNodesWithText(it.prompt).fetchSemanticsNodes().isNotEmpty() }
        tap(hasText(question.choices[question.correctIndex]))
        await(hasText("Où en est Lina"))
    }

    /** On apprend d'abord : trois pages, puis le bouton vert ; quitter le jeu ramène à la leçon. */
    private fun apprendreDesSyllabes() {
        tap(described("Apprendre les syllabes"))
        await(described("Syllabe ma."))
        suivre("Syllabe suivante")
        await(described("Syllabe mi."))
        tap(described("Toutes les leçons"))
        tap(described("Leçon la, li, lo"))
        await(described("Syllabe la."))
        suivre("Syllabe suivante")
        suivre("Syllabe suivante")
        await(described("Syllabe lo."))
        suivre("Jouer avec ce que tu viens d'apprendre")
        await(described("exercices réussis sur"))
        tap(described("Retour"))
        tap(described("Retour"))
        await(described("L'abécédaire"))
    }

    private fun apprendreDesMots() {
        tap(described("Apprendre les mots"))
        await(described("Mot un lama."))
        suivre("Mot suivant")
        suivre("Mot suivant")
        await(described("Mot le sol."))
        suivre("Jouer avec ce que tu viens d'apprendre")
        await(described("exercices réussis sur"))
        tap(described("Retour"))
        tap(described("Retour"))
        await(described("L'abécédaire"))
    }

    private companion object {
        const val WAIT_MS = 10_000L
    }
}
