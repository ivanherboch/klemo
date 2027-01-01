package com.ivanherboch.klemo.simulateur

import com.ivanherboch.klemo.content.*
import kotlin.math.exp
import kotlin.math.pow
import kotlin.random.Random

internal fun chance(logit: Double) = 1.0 / (1.0 + exp(-logit))
internal fun Random.gauss() = (1..12).sumOf { nextDouble() } - 6.0

/** Un caractère d'enfant. L'aisance et la dureté se comptent en logits, l'unité du modèle de Rasch : 0 = une chance sur deux de savoir, 1,4 = quatre sur cinq. */
internal class Trait(
    val id: String,
    val label: String,
    /** Son aisance en arrivant. */
    val ease: Double = 0.0,
    val learning: Double = 1.0,
    /** Jours avant d'oublier la moitié d'une leçon neuve. */
    val halfLife: Double = 3.0,
    /** Part des jeux où il pense à autre chose, et où il touche avant d'avoir réfléchi. */
    val lapse: Double = 0.04,
    val impulse: Double = 0.04,
    /** Aisance perdue toutes les dix minutes de jeu, et la toute première fois. */
    val fatigue: Double = 0.25,
    val newness: Double = 0.2,
    /** Inattention ajoutée par chaque échec de suite, et par chaque reprise de la même leçon dans la journée. */
    val upset: Double = 0.03,
    val boredom: Double = 0.03,
    /** D'un jour à l'autre. */
    val mood: Double = 0.25,
    val slowness: Double = 1.0,
    /** Chance de jouer un jour donné, moments de jeu dans la journée, chance d'enchaîner une séance, de s'arrêter après un jeu. */
    val days: Double = 0.8,
    val moments: Int = 2,
    val goesOn: Double = 0.75,
    val quits: Double = 0.004,
    /** Part des séances où il tape n'importe où. */
    val taps: Double = 0.0,
    val domains: Map<Domain, Double> = emptyMap(),
    val learningIn: Map<Domain, Double> = emptyMap(),
)

private val NUMBERS = mapOf(Domain.NUMBERS to 1.0, Domain.SHAPES to 0.7)
private val LANGUAGE = mapOf(Domain.SPEECH to 1.0, Domain.SOUNDS to 0.9, Domain.READING to 0.8)
private operator fun Map<Domain, Double>.times(k: Double) = mapValues { it.value * k }

/** Vingt et un caractères. Pour en essayer un autre, l'ajouter ici : ses parties se tirent à part, celles des autres ne changent pas. */
internal val TRAITS = listOf(
    Trait("regulier", "Régulier, dans la moyenne"),
    Trait("avance", "En avance partout", ease = 1.6, learning = 1.3),
    Trait("fragile", "En difficulté partout", ease = -1.4, learning = 0.7),
    Trait("eclair", "Apprend vite, oublie vite", learning = 1.8, halfLife = 0.9),
    Trait("tortue", "Lent mais solide", ease = -0.3, learning = 0.6, halfLife = 8.0, slowness = 1.8),
    Trait("impulsif", "Touche avant de réfléchir", impulse = 0.30, slowness = 0.5),
    Trait("reflechi", "Prend tout son temps", lapse = 0.01, impulse = 0.0, slowness = 2.2),
    Trait("reveur", "Attention qui décroche", lapse = 0.20, slowness = 1.3),
    Trait("fatigable", "Se fatigue vite", fatigue = 1.4, quits = 0.015),
    Trait("perfection", "Se décourage après une erreur", upset = 0.22, quits = 0.008, learning = 0.9),
    Trait("passionne", "Joue le plus possible", days = 1.0, moments = 4, goesOn = 0.97, quits = 0.0),
    Trait("occasionnel", "Joue une ou deux fois par semaine", days = 0.22, moments = 1),
    Trait("nombres", "Fort en nombres, fragile en langage", domains = NUMBERS * 1.1 + LANGUAGE * -1.1),
    Trait("langage", "Fort en langage, fragile en nombres", domains = LANGUAGE * 1.1 + NUMBERS * -1.1),
    Trait(
        "bilingue", "Parle une autre langue à la maison",
        domains = mapOf(Domain.SPEECH to -1.8, Domain.SOUNDS to -0.6, Domain.WORLD to -0.9, Domain.SPACE_TIME to -0.5),
        learningIn = mapOf(Domain.SPEECH to 1.8, Domain.WORLD to 1.4),
    ),
    Trait("oreille", "Oreille fragile", domains = mapOf(Domain.SOUNDS to -1.6, Domain.SPEECH to -0.5, Domain.READING to -0.4)),
    Trait("lasse", "Vite lassé", boredom = 0.12, goesOn = 0.55, quits = 0.012),
    Trait("prudent", "N'aime pas la nouveauté", newness = 1.3, learning = 0.9),
    Trait("humeur", "Bons et mauvais jours", mood = 1.1),
    Trait("testeur", "Teste les limites, tape partout par moments", taps = 0.25, impulse = 0.10),
    Trait("pose", "Joue une partie par jour", days = 0.9, moments = 1, goesOn = 0.1),
)

/** Il ne se trompe jamais : ce qu'il n'a pas acquis au bout de cinq mois, personne ne peut l'acquérir ; voir `simuler.sh parfait`. */
internal val PERFECT = Trait("parfait", "Ne se trompe jamais", ease = 30.0, lapse = 0.0, impulse = 0.0, upset = 0.0, boredom = 0.0, days = 1.0, quits = 0.0)

/** Des mondes où l'on apprend autrement : une modification qui n'aide que dans l'un d'eux tient à une hypothèse du simulateur, pas à l'application. */
internal class Rules(names: Set<String>) {
    /** On apprend autant d'un jeu trop facile que d'un jeu à sa portée. */
    val isFlat = "plat" in names
    val learning = if ("lent" in names) 0.5 else 1.0
    val memory = if ("oubli" in names) 0.4 else 1.0

    /** Ce que perd chaque reprise d'une leçon dans la même journée. */
    val crowding = if ("masse" in names) 0.0 else 0.35

    /** Une leçon reste difficile tant que celle dont elle dépend n'est pas sue. */
    val isStacked = "marches" in names

    /** Il grandit et apprend aussi à l'école : ce qu'il y gagne en un an, en logits. */
    val school = if ("ecole" in names) 1.0 else 0.0
}

/** Ce qu'une classe trouve dur : l'ordre du programme et un tirage fixe, ou [measured], une ligne « savoir-faire, tabulation, logits » par leçon. */
internal class Hardness(private val measured: Map<String, Double>) {
    private val byLevel = HashMap<SchoolLevel, Map<Skill, Double>>()

    private fun depth(skill: Skill, level: SchoolLevel): Int = skill.buildsOn?.takeIf { it in level.skills }?.let { 1 + depth(it, level) } ?: 0

    fun of(level: SchoolLevel): Map<Skill, Double> = byLevel.getOrPut(level) {
        val raw = level.skills.associateWith { skill ->
            val own = measured[skill.id] ?: (0.5 * Random(skill.id.hashCode()).gauss())
            own + 0.25 * depth(skill, level) - 0.45 * (level.ordinal - skill.from.ordinal)
        }
        val mean = raw.values.average()
        raw.mapValues { it.value - mean }
    }

    /** Chaque question a la sienne ; trois sur cent sont mal faites, pour vérifier qu'on saurait les retrouver. */
    fun ofQuestion(key: String): Pair<Double, Boolean> {
        val rng = Random(key.hashCode())
        val own = 0.45 * rng.gauss()
        val isBad = rng.nextInt(100) < 3
        return (if (isBad) own + 2.2 else own) to isBad
    }
}

/** Ce que l'enfant a gagné dans une leçon, ou sur une question. Il en perd avec les jours, de moins en moins vite s'il y revient. */
internal class Memory(var half: Double) {
    var isMet = false
    private var gain = 0.0
    private var at = 0L

    fun at(nowMs: Long): Double = if (at == 0L) gain else gain * (0.35 + 0.65 * 2.0.pow(-((nowMs - at) / DAY_MS) / half))

    /** Retrouvé un autre jour : la prochaine fois, il l'aura gardé plus longtemps. */
    fun recalled(nowMs: Long) {
        if (at != 0L && nowMs - at > 0.6 * DAY_MS) half = (half * 1.7).coerceAtMost(120.0)
    }

    fun learns(nowMs: Long, more: Double) {
        gain = (at(nowMs) + more).coerceAtMost(3.2)
        at = nowMs
    }

    private companion object {
        const val DAY_MS = 86_400_000.0
    }
}

/** Un enfant virtuel : ce qu'il sait vraiment, et ce que Klémo en a retenu. [draw] : le même caractère, tiré une autre fois. */
internal class Child(val trait: Trait, val level: SchoolLevel, val draw: Int, private val rules: Rules, private val hardness: Hardness) {
    val rng = Random(trait.id.hashCode() * 17 + level.ordinal * 3 + draw * 77_003 + 5)
    val firstName = "Lina"
    val base: Map<Skill, Double> = Random(trait.id.hashCode() * 31 + level.ordinal * 7 + draw * 1009).let { own -> level.skills.associateWith { trait.ease + (trait.domains[it.domain] ?: 0.0) + 0.5 * own.gauss() } }
    private val lessons = HashMap<Skill, Memory>()
    private val questions = HashMap<String, Memory>()
    private var bornAt = 0L

    var states: Map<Skill, SkillState> = emptyMap()
    var sounds: Map<String, GraphemeState> = emptyMap()
    val journal = ArrayList<GameTrace>()
    val played = HashMap<Skill, Int>()
    var lately = LatelyAsked()
    var step = 1
    var time = PlayTime()

    fun lesson(skill: Skill) = lessons.getOrPut(skill, ::newMemory)
    fun question(key: String) = questions.getOrPut(key, ::newMemory)
    private fun newMemory() = Memory(trait.halfLife * rules.memory)

    /** Ce qu'il sait vraiment de ce savoir-faire, face à la dureté de la leçon : Klémo ne le voit jamais. */
    fun mastery(skill: Skill, nowMs: Long): Double = ease(skill, nowMs) - hardness.of(level).getValue(skill)

    /** Son aisance dans ce savoir-faire : ce qu'il avait en arrivant, et ce qu'il y a gagné. */
    fun ease(skill: Skill, nowMs: Long): Double {
        if (bornAt == 0L) bornAt = nowMs
        val below = skill.buildsOn?.takeIf { rules.isStacked && it in level.skills }
        return base.getValue(skill) + lesson(skill).at(nowMs) + rules.school * (nowMs - bornAt) / YEAR_MS - if (below == null) 0.0 else 1.5 * (1 - chance(mastery(below, nowMs)))
    }

    private companion object {
        const val YEAR_MS = 365 * 86_400_000.0
    }
}
