package com.ivanherboch.klemo.content

import kotlin.random.Random

/**
 * Question écrite pour l'accès à l'Espace parents (après un appui long sur le cadenas de l'accueil).
 * Ne doit JAMAIS être lue à voix haute afin qu'un enfant non-lecteur ne puisse pas y répondre.
 */
data class ParentQuestion(
    val prompt: String,
    val choices: List<String>,
    val correctIndex: Int,
)

object ParentGate {
    val questions: List<ParentQuestion> = listOf(
        ParentQuestion("Quel jour vient après mardi ?", listOf("Lundi", "Mercredi", "Jeudi", "Vendredi"), 1),
        ParentQuestion("Combien font trois plus quatre ?", listOf("Cinq", "Six", "Sept", "Huit"), 2),
        ParentQuestion("Quel mois vient après janvier ?", listOf("Février", "Mars", "Décembre", "Avril"), 0),
        ParentQuestion("Touchez le mot : nuage", listOf("Nuage", "Garage", "Orage", "Plage"), 0),
        ParentQuestion("Combien font deux fois quatre ?", listOf("Six", "Sept", "Huit", "Neuf"), 2),
        ParentQuestion("Quelle saison vient après l'été ?", listOf("Printemps", "Hiver", "Automne", "Janvier"), 2),
        ParentQuestion("Touchez le nombre écrit en lettres : neuf", listOf("Sept", "Huit", "Neuf", "Dix"), 2),
        ParentQuestion("Quel animal aboie ?", listOf("Le chat", "Le chien", "La poule", "Le poisson"), 1),
        ParentQuestion("Combien de doigts sur une main ?", listOf("Quatre", "Cinq", "Six", "Dix"), 1),
        ParentQuestion("Quel jour précède dimanche ?", listOf("Vendredi", "Lundi", "Samedi", "Mardi"), 2),
        ParentQuestion("Combien font dix moins trois ?", listOf("Cinq", "Six", "Sept", "Huit"), 2),
        ParentQuestion("Touchez le contraire de « grand »", listOf("Haut", "Petit", "Large", "Fort"), 1),
    )

    fun pick(random: Random = Random.Default): ParentQuestion = questions[random.nextInt(questions.size)]
}
