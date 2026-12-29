package com.ivanherboch.klemo

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ivanherboch.klemo.content.ParentGate
import com.ivanherboch.klemo.content.ThemeId
import com.ivanherboch.klemo.feature.slate.PatientReader
import com.ivanherboch.klemo.ui.tied
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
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

    /** Un glissement du doigt, dans un sens ou dans l'autre. */
    private fun versLesActivites() {
        await(described("Jouer tout de suite"))
        rule.onNode(described("Jouer tout de suite")).performTouchInput { if (gauche) swipeLeft() else swipeRight() }
        gauche = !gauche
        await(described("L'imagier"))
    }

    private var gauche = true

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
        runBlocking { ApplicationProvider.getApplicationContext<KlemoApp>().container.settings.setKeepsHistory(true) }
        await(hasText("Bienvenue dans Klémo"))
        rule.onNode(hasText("Prénom de l'enfant")).performTextInput("Lina")
        rule.onNode(hasText("Commencer")).performScrollTo().assertIsNotEnabled() // Aucune classe n'est choisie d'avance.
        rule.onNode(hasText("Moyenne section")).performScrollTo().performClick()
        rule.onNode(hasText("Commencer")).performScrollTo().performClick()
        moyenneSection()

        // Les parents : appui long, question écrite, puis le programme, la classe et le banc d'écoute.
        ouvrirEspaceParents()
        choisirDesLecons()
        petiteSection()
        tab("Leçons")
        rule.onNode(hasText("CP")).performScrollTo().performClick()
        await(hasText("Dernière étape de lecture ouverte")) // Le choix des étapes s'ajoute et décale la suite de la page.
        tab("Réglages")
        tapInPage("Aide au développement")
        await(described("sons à revoir")) // Personne n'a encore rien écouté.
        tapInPage("Banc d'écoute")
        tap(hasText("Remettre le son")) // L'appareil des tests démarre sans volume.
        tap(hasText("Écouter les", substring = true))
        await(hasText("Pause"))
        tap(described("Retour"))
        bancDesDessins()
        bancDesJeux()
        unSeulBilan()
        tap(described("Retour"))
        await(hasText("Aide au développement")) // On retrouve la page que l'on avait quittée, à la même hauteur.
        tap(described("Retour"))
        await(described("Jouer tout de suite"))
        cp()
        historique()
    }

    /** Deux dessins à refaire sur la première page, et le rond rouge compte ce qui reste. */
    private fun bancDesDessins() {
        val all = ApplicationProvider.getApplicationContext<KlemoApp>().container.drawings.size
        await(described("$all dessins à revoir"))
        tapInPage("Banc des dessins")
        await(hasText("Tout est bon"))
        rule.onAllNodes(hasStateDescription("pas marqué"))[4].performClick()
        await(hasText("Les 11 autres sont bons"))
        tap(hasText("Moche"))
        rule.onAllNodes(hasStateDescription("pas marqué"))[0].performClick()
        tap(hasText("Les 10 autres sont bons"))
        await(hasText("12 sur $all"))
        tap(described("Retour"))
        await(described("${all - 10} dessins à revoir"))
    }

    /** Le jeu à l'écran se garde en image, sans que rien n'attende. */
    private fun photographie() = rule.waitUntil(10_000) {
        rule.mainClock.advanceTimeBy(100)
        ApplicationProvider.getApplicationContext<KlemoApp>().noBackupFilesDir.walk().any { it.extension == "jpg" }
    }

    /** Ce que Lina vient de jouer se revoit, en images, et se signale. */
    private fun bancDesJeux() {
        tapInPage("Banc des jeux")
        await(described("Envoyer le bilan"))
        // La vraie voix a dit les questions, et le vrai écran s'est laissé photographier.
        val container = ApplicationProvider.getApplicationContext<KlemoApp>().container
        val games = runBlocking { container.history.games(container.profiles.profiles.first().first { it.name == "Lina" }) }
        val told = "${games.map { listOf(it.asked, it.words.right, it.pictures.size) }}"
        assertTrue(told, games.any { it.asked.isNotEmpty() && it.words.right != null && it.pictures.isNotEmpty() })
        assertTrue("« C'est parti ! » n'est pas la question : $told", games.none { game -> listOf("C'est parti", "La boîte à jouets", "Les nombres et les formes").any { it in game.asked } })
        rule.onAllNodes(hasClickAction() and (hasText("Trouvé", substring = true) or hasText("Pas fini", substring = true))).onFirst().performClick()
        await(hasText("Ce jeu est-il mal fait ?"))
        rule.onNode(hasText("Répétitif")).performScrollTo().performClick()
        tap(described("Fermer"))
        await(hasText("répétitif"))
        tap(described("Retour"))
        await(hasText("1 à corriger", substring = true))
    }

    /** Tout ce que l'on vient de juger part ensemble, sans le prénom ; et rien n'en reste au prochain démarrage. */
    private fun unSeulBilan() {
        val app = ApplicationProvider.getApplicationContext<KlemoApp>()
        tapInPage("Envoyer le bilan")
        await(hasText("À corriger : 2 dessins, 1 jeu.".tied()))
        tap(hasText("Partager"))
        rule.waitUntil(WAIT_MS) { shadowOf(app).peekNextStartedActivity() != null }
        val sent = shadowOf(app).nextStartedActivity.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)!!
        val text = sent.getStringExtra(Intent.EXTRA_TEXT)!!
        for (part in listOf("# Les sons", "# Les dessins", "— moche", "# Les jeux de l'enfant 1", "- **Reproche** : répétitif")) assertTrue("$part\n---\n$text", part in text)
        val file = app.contentResolver.openInputStream(sent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)!!)!!.use { it.readBytes().decodeToString() }
        assertTrue("l'historique est dans le fichier", file.startsWith(text) && "\"REPETITIVE\"" in file)
        assertFalse("Lina" in file)
        tap(described("Fermer"))
    }

    /** Provisoire : tout ce parcours est dans l'historique, sans le prénom. */
    private fun historique() {
        val text = runBlocking { ApplicationProvider.getApplicationContext<KlemoApp>().container.history.export("essai") }
        assertFalse("Lina" in text)
        val lines = JSONObject(text).getJSONArray("proposed").getJSONObject(0).getJSONArray("lines").let { all -> List(all.length(), all::getJSONObject) }
        for (what in listOf("opens", "leaves", "ends")) assertTrue("$what : ${lines.size} lignes", lines.count { it.has(what) } > 5)
        assertEquals("ce que les parents ont signalé", listOf("REPETITIVE"), lines.filter { it.has("says") }.map { it.getJSONArray("flaws").getString(0) })
        val pages = lines.filter { it.has("visited") }.map { it.getString("page") }.toSet()
        assertEquals(setOf("HOME", "GAME", "LESSONS", "SLATE", "ALPHABET", "IMAGIER", "ROOM", "PARENTS"), pages)
    }

    /** Supprimé, l'enfant revient d'une touche ; l'effacer demande un nombre à trois chiffres, et se tromper n'efface rien. */
    @Test
    fun supprimerRecupererEffacerUnEnfant() {
        await(hasText("Bienvenue dans Klémo"))
        rule.onNode(hasText("Prénom de l'enfant")).performTextInput("Lina")
        rule.onNode(hasText("Moyenne section")).performScrollTo().performClick()
        rule.onNode(hasText("Commencer")).performScrollTo().performClick()
        ouvrirEspaceParents()
        tab("Réglages")
        tapInPage("Ajouter un profil")
        await(hasText("Prénom de l'enfant"))
        rule.onNode(hasText("Prénom de l'enfant")).performTextInput("Sacha")
        rule.onAllNodes(hasText("Grande section")).onLast().performScrollTo().performClick()
        rule.onNode(hasText("Enregistrer")).performScrollTo().performClick()
        jouerSansLimiteDemandeUnAdulte()
        passerLeRelais()

        supprimer("Sacha")
        tapInPage("Profils supprimés")
        tapInPage("Récupérer")
        await(described("Supprimer Sacha"))
        rule.onNode(hasText("Profils supprimés")).assertDoesNotExist()

        supprimer("Sacha")
        tapInPage("Profils supprimés")
        tapInPage("Supprimer définitivement")
        await(hasText("Tapez ", substring = true))
        repeat(6) { tap(described("1")) }
        rule.waitUntil(WAIT_MS) { rule.onAllNodes(hasText("Tapez ", substring = true)).fetchSemanticsNodes().isEmpty() }
        await(hasText("Sacha"))
        tapInPage("Supprimer définitivement")
        await(hasText("Tapez ", substring = true))
        val code = ParentGate.longCodes.first { rule.onAllNodesWithText("Tapez ${it.words}").fetchSemanticsNodes().isNotEmpty() }
        for (digit in code.digits) tap(described("$digit"))
        rule.waitUntil(WAIT_MS) { rule.onAllNodes(hasText("Sacha") or hasText("Profils supprimés")).fetchSemanticsNodes().isEmpty() }
        await(hasText("Lina"))
    }

    private fun jouerSansLimiteDemandeUnAdulte() {
        val settings = ApplicationProvider.getApplicationContext<KlemoApp>().container.settings
        fun rule() = runBlocking { settings.settings.first().run { forChild(activeProfileId).playRule } }
        await(described("Supprimer Sacha")) // La fiche du nouveau profil s'est refermée.
        tapInPage("Sans limite")
        await(hasText("Jouer sans limite", substring = true))
        assertTrue("rien ne change avant la réponse", rule().isOn)
        repeat(6) { tap(described("1")) }
        rule.waitUntil(WAIT_MS) { rule.onAllNodes(hasText("Tapez ", substring = true)).fetchSemanticsNodes().isEmpty() }
        assertTrue(rule().isOn)
    }

    /** Sur l'accueil, le doigt reste sur le prénom, l'adulte tape le nombre, puis touche le portrait de l'autre. */
    private fun passerLeRelais() {
        tap(described("Retour"))
        await(described("Ton prénom"))
        val now = if (rule.onAllNodes(described("Lina")).fetchSemanticsNodes().isNotEmpty()) "Lina" else "Sacha"
        val other = if (now == "Lina") "Sacha" else "Lina"
        rule.onNode(described("Ton prénom")).performTouchInput { longClick() }
        taperLeNombre()
        tap(described(other) and hasClickAction() and !described("Ton prénom"))
        await(described("Ton prénom") and described(other))
        ouvrirEspaceParents(other)
        tab("Réglages")
    }

    private fun supprimer(name: String) {
        await(described("Supprimer $name"))
        rule.onNode(described("Supprimer $name")).performScrollTo().performClick()
        tap(hasText("Supprimer") and hasClickAction())
        await(hasText("Profils supprimés"))
    }

    /** Moyenne section : rien à lire. La flèche verte est seule ; un glissement plus loin, Léo ouvre l'abécédaire sur la première lettre du prénom. */
    private fun moyenneSection() {
        await(described("Jouer tout de suite"))
        rule.onNode(described("L'imagier")).assertDoesNotExist()
        versLesActivites()
        await(described("Jouer avec les sons et les syllabes, à l'oreille"))
        rule.onNode(described("Apprendre les syllabes")).assertDoesNotExist()
        rule.onNode(described("Apprendre les mots")).assertDoesNotExist()
        tap(described("Jouer avec les sons et les syllabes, à l'oreille"))
        tap(described("Tambour"))
        tap(described("Retour"))
        tap(described("Les lettres : "))
        await(described("Lettre l, un lapin"))
        await(described("Trace la lettre l"))
        tap(described("Retour au grand menu"))
        ardoiseMagique()
        tap(described("Jouer avec les nombres et les formes"))
        await(described("Donner "))
        photographie()
        rule.onAllNodes(described("Donner "))[0].performClick()
        tap(described("Retour"))
        tap(described("La boîte à jouets : "))
        await(described("Pièce 1") or described("Exercice suivant"))
        tap(described("Retour"))
        tap(described("L'imagier"))
        tap(described("Jouer avec les images du monde"))
        await(described("Carte à choisir"))
        tap(described("Retour"))
        tap(described("Retour au grand menu"))
    }

    /** Un M écrit au doigt, d'un seul geste, est lu par le vrai lecteur embarqué. */
    private fun ardoiseMagique() {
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

    /** La petite section se choisit dans l'Espace parents : la boîte à jouets, le tambour, et une séance qui commence par un mot. */
    private fun petiteSection() {
        tab("Leçons")
        tapInPage("Petite section")
        await(hasText("des traits et des cercles", substring = true))
        tap(described("Retour"))
        versLesActivites()
        tap(described("La boîte à jouets"))
        await(described("Pièce 1") or described("Léo : mon nez") or described("Exercice suivant"))
        tap(described("Retour"))
        tap(described("Jouer avec les sons et les syllabes, à l'oreille"))
        tap(described("Tambour"))
        tap(described("Retour"))
        tap(described("Revenir à la flèche verte"))
        tap(described("Jouer tout de suite"))
        await(described("Image à choisir") or described("Carte à choisir"))
        tap(described("Retour"))
        ouvrirEspaceParents()
    }

    /** Au CP : abécédaire, leçons, imagier, séance. */
    private fun cp() {
        versLesActivites()
        tap(described("Les lettres : "))
        suivre("Lettre suivante")
        await(described("Lettre m, une maison"))
        suivre("Lettre suivante")
        await(described("Lettre n, "))
        tap(described("Toutes les lettres"))
        tap(described("Lettre m"))
        await(described("Lettre m, une maison"))
        await(described("Trace la lettre m"))
        tap(described("Retour au grand menu"))
        apprendreDesSyllabes()
        apprendreDesMots()
        tap(described("L'imagier"))
        for (theme in ThemeId.entries) await(hasText(theme.label))
        tap(described("Le jardin des animaux"))
        tap(described("Retour"))
        tap(described("Retour au grand menu"))
        tap(described("Revenir à la flèche verte"))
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

    private fun ouvrirEspaceParents(name: String = "Lina") {
        await(described("Espace parents"))
        rule.onNode(described("Espace parents")).performClick()
        taperLeNombre()
        await(hasText("Où en est $name"))
    }

    private fun taperLeNombre() {
        await(hasText("Tapez ", substring = true))
        val code = ParentGate.codes.first { rule.onAllNodesWithText("Tapez ${it.words}").fetchSemanticsNodes().isNotEmpty() }
        for (digit in code.digits) tap(described("$digit"))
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
        await(described("Les lettres : "))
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
        await(described("Les lettres : "))
    }

    private companion object {
        const val WAIT_MS = 10_000L
    }
}
