package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.Domain
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.skills
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** `docs/programme-officiel.md` dit la vérité : les leçons qu'il cite existent, dans la bonne classe, et aucune n'est oubliée. */
class ProgrammeOfficielTest {

    private class Point(val level: SchoolLevel, val asked: String, val page: String, val taught: List<Skill>, val offScreen: String?)

    private val titles = mapOf("Petite section" to SchoolLevel.PETITE, "Moyenne section" to SchoolLevel.MOYENNE, "Grande section" to SchoolLevel.GRANDE, "CP" to SchoolLevel.CP)

    private val points: List<Point> = buildList {
        val byLabel = Skill.entries.associateBy { it.label }
        var level: SchoolLevel? = null
        for (line in listOf(File("../docs/programme-officiel.md"), File("docs/programme-officiel.md")).first { it.exists() }.readLines()) {
            if (line.startsWith("## ")) level = titles.entries.firstOrNull { line.removePrefix("## ").startsWith(it.key) }?.value
            if (!line.startsWith("| ") || line.startsWith("| Ce que demande")) continue
            val (asked, page, cell) = line.trim('|').split("|").map { it.trim() }
            val (off, lessons) = cell.split(" · ").partition { it.startsWith(OFF) }
            add(Point(level!!, asked, page, lessons.map { requireNotNull(byLabel[it]) { "Leçon inconnue : « $it » ($asked)" } }, off.singleOrNull()?.removePrefix(OFF)))
        }
    }

    @Test
    fun everyPointHasALessonOfItsClassOrAReason() {
        assertTrue("${points.size}", points.size > 150)
        for (point in points) {
            val where = "${point.level} : ${point.asked}"
            assertTrue("$where : ni leçon ni raison", point.taught.isNotEmpty() || !point.offScreen.isNullOrBlank())
            assertTrue("$where : pas de page", point.page.isNotBlank())
            assertEquals("$where : leçons d'une autre classe", emptyList<Skill>(), point.taught.filter { it !in point.level.skills })
        }
    }

    /** Une leçon apparaît au moins là où elle commence : sinon, soit le tableau l'oublie, soit elle ne vient pas du programme. */
    @Test
    fun everyLessonComesFromTheProgramme() {
        for (level in SchoolLevel.entries) {
            val cited = points.filter { it.level == level }.flatMap { it.taught }.toSet()
            assertEquals("$level", emptyList<Skill>(), level.skills.filter { it.from == level && it !in cited })
            for (domain in Domain.entries) assertTrue("$level : $domain", cited.any { it.domain == domain })
        }
    }

    /** Les totaux annoncés en tête du tableau. */
    @Test
    fun theTotalsAreRight() {
        val text = listOf(File("../docs/programme-officiel.md"), File("docs/programme-officiel.md")).first { it.exists() }.readText()
        val onScreen = points.count { it.taught.isNotEmpty() }
        assertTrue("${points.size} points, $onScreen travaillés dans Klémo, ${points.size - onScreen} entièrement hors de l'écran" in text)
    }

    private companion object {
        const val OFF = "Hors de l'écran : "
    }
}
