package com.ivanherboch.klemo.data

import androidx.compose.runtime.Immutable
import com.ivanherboch.klemo.content.Difficulty
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.Outcome
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.review.Flaw
import com.ivanherboch.klemo.review.ItemReview
import com.ivanherboch.klemo.review.Judgeable
import java.io.File
import org.json.JSONArray
import org.json.JSONObject

/** Un jeu déjà joué, tel que [GameHistory] l'a gardé, et ce que les parents en disent. */
@Immutable
data class PastGame(
    /** Le moment où il a quitté l'écran. */
    val at: Long,
    /** Nul s'il n'existe plus. */
    val skill: Skill?,
    /** La consigne, telle que l'enfant l'a entendue ; vide avant la 0.63. */
    val asked: String = "",
    val difficulty: Difficulty? = null,
    val outcome: Outcome? = null,
    /** La réponse a été trouvée, ou montrée. */
    val isSettled: Boolean = false,
    val mistakes: Int = 0,
    /** Ce qu'il a touché avant la bonne réponse. */
    val touched: List<String> = emptyList(),
    val seconds: Int = 0,
    /** Combien de fois il a redemandé la consigne, et combien de fois Léo l'a redite de lui-même. */
    val again: Int = 0,
    val reminders: Int = 0,
    /** Combien de fois il a touché avant la fin de la consigne. */
    val early: Int = 0,
    /** L'exercice en entier, avec toutes ses cartes : voir [GameHistory]. */
    val game: String = "",
    /** L'écran quand la question se pose, puis quand la réponse est là. */
    val pictures: List<File> = emptyList(),
    val review: ItemReview = ItemReview(),
) : Judgeable {
    override val id get() = at.toString()
    override val print: Int? get() = null

    /** Rien à trouver : une petite leçon, ou un album. */
    val isOnlyHeard: Boolean get() = game.startsWith("Look(") || game.startsWith("Album(")

    /** Les parents y ont trouvé quelque chose à dire. */
    val isFlagged: Boolean get() = !review.isEmpty

    companion object {
        /** Une ligne « leaves » de l'historique. */
        internal fun of(line: JSONObject, firstName: String, difficulty: Difficulty?, review: ItemReview?, pictures: List<File>) = PastGame(
            at = line.getLong("leaves"),
            skill = Skill.entries.firstOrNull { it.id == line.optString("skill") },
            asked = line.optString("asked").naming(firstName),
            difficulty = difficulty,
            outcome = Outcome.entries.firstOrNull { it.name == line.optString("outcome") },
            isSettled = line.optBoolean("settled"),
            mistakes = line.optInt("mistakes"),
            touched = line.optJSONArray("touched")?.strings().orEmpty(),
            seconds = line.optInt("seconds"),
            again = line.optInt("again"),
            reminders = line.optInt("reminders"),
            early = line.optInt("early"),
            game = line.optString("game"),
            pictures = pictures,
            review = review ?: ItemReview(),
        )
    }
}

/** Ce que les parents disent d'un jeu, en une ligne « says » de l'historique. */
internal fun ItemReview.toLine(of: PastGame, firstName: String, now: Long): JSONObject =
    JSONObject().put("says", now).put("about", of.at).put("flaws", JSONArray(flaws.map { it.name })).put("comment", comment.hiding(firstName))

internal fun reviewOf(line: JSONObject, firstName: String) = ItemReview(
    flaws = line.optJSONArray("flaws")?.strings().orEmpty().mapNotNull { name -> Flaw.entries.firstOrNull { it.name == name } }.toSet(),
    comment = line.optString("comment").naming(firstName),
)

private fun JSONArray.strings(): List<String> = List(length(), ::getString)

/** Ce qui tient la place du prénom de l'enfant dans l'historique. */
private const val FIRST_NAME = "{prénom}"

private fun quoted(firstName: String): Regex? =
    firstName.trim().takeIf { it.isNotEmpty() }?.let { Regex("(?<!\\p{L})${Regex.escape(it)}(?!\\p{L})", RegexOption.IGNORE_CASE) }

internal fun String.hiding(firstName: String): String = quoted(firstName)?.replace(this, Regex.escapeReplacement(FIRST_NAME)) ?: this

/** À l'écran, les parents lisent le prénom à sa place. */
private fun String.naming(firstName: String): String = replace(FIRST_NAME, firstName.trim())

/** L'exercice en entier. S'il cite le prénom de l'enfant, ou l'épelle, il n'en reste que la sorte et la question. */
internal fun Exercise.without(firstName: String): String {
    val all = toString()
    if (quoted(firstName)?.containsMatchIn(all) != true) return all
    val question = when (this) {
        is Exercise.PickCard -> question
        is Exercise.Arrange -> question
        is Exercise.WriteSign -> question
        else -> ""
    }
    return "${all.substringBefore('(')}(${question.hiding(firstName)})"
}
