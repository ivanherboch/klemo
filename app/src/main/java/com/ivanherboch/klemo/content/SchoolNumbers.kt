package com.ivanherboch.klemo.content

/**
 * Les nombres au-delà de la collection que l'on compte : petits problèmes, paquets, doubles et comparaison ; puis, au CP, les nombres
 * jusqu'à cent, les calculs écrits, la monnaie, la règle graduée, les tableaux et les graphiques.
 */
internal class SchoolNumbers(private val setup: GameSetup, private val numbers: NumberGames) {
    private val rng = setup.rng
    private val skills = setup.skills
    private val cp = setup.level == SchoolLevel.CP
    private val problems = setup.deck(Skill.PROBLEM, Problem.entries.filter { it.from <= setup.level })

    private fun <T> bySkill(skill: Skill, easy: T, normal: T, hard: T): T = when (skills.difficulty(skill)) {
        Difficulty.EASY -> easy
        Difficulty.NORMAL -> normal
        Difficulty.HARD -> hard
    }

    /** Des nombres que l'on confond avec [right] : ses voisins, une dizaine de plus ou de moins, et ses deux chiffres retournés. */
    private fun close(right: Int, range: IntRange): List<Int> {
        val turned = if (right in 10..99) right % 10 * 10 + right / 10 else right
        return (listOf(right - 1, right + 1, right - 10, right + 10, turned) + if (right < 20) listOf(right - 2, right + 2) else emptyList()).distinct().filter { it != right && it in range }.shuffled(rng)
    }

    // ---- Dès la petite section ----

    /**
     * Une petite histoire où l'on ajoute, et où l'on enlève. En grande section, on compare, on trouve une collection à partir d'une autre et de l'écart,
     * on réunit trois parties, ou l'on cherche ce qui a changé ;
     * au CP, il se passe deux choses l'une après l'autre, ou chacun a autant.
     */
    private enum class Problem(val from: SchoolLevel) {
        MORE(SchoolLevel.PETITE), LESS(SchoolLevel.PETITE), GAP(SchoolLevel.GRANDE), OTHER(SchoolLevel.GRANDE), THREE(SchoolLevel.GRANDE), CHANGE(SchoolLevel.GRANDE), TWO_STEPS(SchoolLevel.CP), EACH(SchoolLevel.CP)
    }

    fun problem(id: String): Exercise = when (problems.next()) {
        Problem.MORE -> {
            val total = total(least = 2)
            val more = (1..minOf(total - 1, if (setup.young) 1 else 3)).random(rng)
            val start = total - more
            val thing = numbers.things.next()
            ask(
                id, "Zoé a ${thing.amount(start)} dans son panier. Elle en ajoute ${some(thing, more)}. Combien y a-t-il de ${thing.many} dans le panier ?",
                "${thing.amount(start).capitalized()}, et encore ${some(thing, more)} : cela fait ${thing.amount(total)}.", total, Face.Group(start, thing, Spread.ROWS, added = more),
            )
        }
        Problem.LESS -> {
            val start = total(least = 2)
            val less = (1..minOf(start - 1, if (setup.young) 1 else 3)).random(rng)
            val thing = numbers.things.next()
            ask(
                id, "Tom a ${thing.amount(start)}. Il en donne ${some(thing, less)} à Lina. Combien de ${thing.many} est-ce qu'il lui reste ?",
                "Tom en a donné ${some(thing, less)} : il lui reste ${thing.amount(start - less)}.", start - less, Face.Group(start, thing, Spread.ROWS, removed = less),
            )
        }
        Problem.GAP -> {
            val few = (1..bySkill(Skill.PROBLEM, 2, 4, 5)).random(rng)
            val gap = (1..bySkill(Skill.PROBLEM, 2, 3, 4)).random(rng)
            val thing = numbers.things.next()
            ask(
                id, "Tom a ${thing.amount(few + gap)}, et Lina en a ${some(thing, few)}. Combien de ${thing.many} est-ce que Tom a en plus ?",
                "Tom a ${thing.amount(gap)} de plus que Lina.", gap, Face.Shares(thing, listOf(few + gap, few)),
            )
        }
        Problem.OTHER -> {
            val few = (1..bySkill(Skill.PROBLEM, 3, 4, 6)).random(rng)
            val gap = (1..bySkill(Skill.PROBLEM, 1, 2, 3)).random(rng)
            val thing = numbers.things.next()
            // « De plus » n'annonce pas toujours une addition : à l'enfant d'imaginer l'histoire au lieu d'écouter un seul mot.
            if (skills.isEasy(Skill.PROBLEM) || rng.nextBoolean()) {
                ask(
                    id, "Lina a ${thing.amount(few)}. Tom en a ${some(thing, gap)} de plus que Lina. Combien de ${thing.many} est-ce que Tom a ?",
                    "Tom en a ${some(thing, gap)} de plus que Lina : il a ${thing.amount(few + gap)}.", few + gap, Face.Group(few, thing, Spread.ROWS),
                )
            } else {
                ask(
                    id, "Tom a ${thing.amount(few + gap)}. Il en a ${some(thing, gap)} de plus que Lina. Combien de ${thing.many} est-ce que Lina a ?",
                    "Lina en a ${some(thing, gap)} de moins que Tom : elle a ${thing.amount(few)}.", few, Face.Group(few + gap, thing, Spread.ROWS),
                )
            }
        }
        Problem.THREE -> {
            val parts = List(3) { (1..bySkill(Skill.PROBLEM, 2, 3, 3)).random(rng) }
            val thing = numbers.things.next()
            val told = parts.map { some(thing, it) }.listed()
            ask(
                id, "Dans les trois assiettes, il y a $told ${thing.many}. Combien y a-t-il de ${thing.many} en tout ?", "${told.capitalized()} : cela fait ${thing.amount(parts.sum())} en tout.", parts.sum(), Face.Shares(thing, parts),
            )
        }
        Problem.CHANGE -> {
            val start = (2..bySkill(Skill.PROBLEM, 3, 5, 6)).random(rng)
            val moved = (1..minOf(start - 1, bySkill(Skill.PROBLEM, 1, 2, 3))).random(rng)
            val thing = numbers.things.next()
            if (rng.nextBoolean()) {
                ask(
                    id, "Ce matin, Zoé avait ${thing.amount(start)}. Ce soir, elle en a ${numberWord(start + moved)}. Combien est-ce qu'elle en a reçu ?",
                    "De ${numberWord(start)} à ${numberWord(start + moved)}, il y en a ${some(thing, moved)} de plus.", moved, Face.Group(start, thing, Spread.ROWS, added = moved),
                )
            } else {
                ask(
                    id, "Ce matin, Tom avait ${thing.amount(start)}. Ce soir, il lui en reste ${some(thing, start - moved)}. Combien est-ce qu'il en a donné ?",
                    "De ${numberWord(start)} à ${numberWord(start - moved)}, il y en a ${some(thing, moved)} de moins.", moved, Face.Group(start, thing, Spread.ROWS, removed = moved),
                )
            }
        }
        Problem.TWO_STEPS -> {
            val start = bySkill(Skill.PROBLEM, 3..5, 5..9, 8..12).random(rng)
            val less = (1..bySkill(Skill.PROBLEM, 1, 3, 4)).random(rng)
            val more = (1..bySkill(Skill.PROBLEM, 2, 3, 5)).random(rng)
            val thing = numbers.things.next()
            val total = start - less + more
            setup.pick(
                id, Skill.PROBLEM, "Léa a ${thing.amount(start)}. Elle en donne ${some(thing, less)}, puis elle en reçoit ${some(thing, more)}. Combien est-ce qu'elle en a maintenant ?",
                "${numberWord(start)} moins ${numberWord(less)}, puis plus ${numberWord(more)} : Léa a ${thing.amount(total)}.".capitalized(), total, close(total, 1..30),
                Face.Group(start, thing, Spread.ROWS, added = more, removed = less), card = Face::Digit,
            )
        }
        Problem.EACH -> {
            val children = (2..bySkill(Skill.PROBLEM, 2, 3, 4)).random(rng)
            val each = (2..bySkill(Skill.PROBLEM, 3, 4, 5)).random(rng)
            val thing = numbers.things.next()
            val total = children * each
            val question = "${numberWord(children).capitalized()} enfants ont chacun ${thing.amount(each)}. Combien de ${thing.many} est-ce que cela fait en tout ?"
            setup.pick(id, Skill.PROBLEM, question, "${numberWord(children).capitalized()} fois ${numberWord(each)}, cela fait ${thing.amount(total)}.", total, close(total, 1..30), Face.Shares(thing, List(children) { each }), card = Face::Digit)
        }
    }

    /** « une » ou « deux », sans redire ce que l'on compte. */
    private fun some(thing: Countable, count: Int) = if (count == 1) thing.unit else numberWord(count)

    /** Combien de choses dans une histoire : de quoi voir d'un coup d'œil en petite section, jusqu'à dix à partir de la grande. */
    private fun total(least: Int): Int = when {
        setup.youngest -> bySkill(Skill.PROBLEM, 2..2, 2..3, 3..4)
        setup.young -> bySkill(Skill.PROBLEM, 2..3, 3..5, 4..6)
        else -> bySkill(Skill.PROBLEM, 2..5, 4..8, 6..10)
    }.random(rng).coerceAtLeast(least)

    private fun ask(id: String, question: String, answer: String, right: Int, stage: Face) =
        setup.pick(id, Skill.PROBLEM, question, answer, right, numbers.nearby(right, Skill.PROBLEM), stage, card = numbers.answers(Skill.PROBLEM))

    /** « Trois assiettes de deux pommes » : on reconnaît les paquets, ou l'on trouve combien cela fait en tout. */
    fun groups(id: String): Exercise {
        val (packs, each) = when {
            setup.young -> bySkill(Skill.GROUPS, listOf(2 to 2), listOf(2 to 2, 3 to 2, 2 to 3), listOf(3 to 2, 2 to 3))
            cp -> bySkill(Skill.GROUPS, listOf(2 to 5, 3 to 2), listOf(3 to 3, 4 to 2, 3 to 4, 2 to 5), listOf(4 to 5, 4 to 4, 4 to 3, 3 to 5))
            else -> bySkill(Skill.GROUPS, listOf(2 to 2, 3 to 2), listOf(3 to 2, 4 to 2, 2 to 4, 3 to 3), listOf(2 to 5, 4 to 2, 3 to 3))
        }.random(rng)
        val thing = numbers.things.next()
        val total = packs * each
        val told = "${numberWord(packs).capitalized()} assiettes de ${thing.amount(each)}"
        if (rng.nextBoolean()) {
            val most = if (setup.young) 6 else if (cp) 25 else 10
            val wrong = listOf(packs to each + 1, packs + 1 to each, packs - 1 to each, packs to each - 1, each to packs).filter { (count, inside) -> count to inside != packs to each && count >= 2 && inside >= 1 && count * inside <= most }.map { (count, inside) -> List(count) { inside } }
            return setup.pick(id, Skill.GROUPS, "Où y a-t-il ${numberWord(packs)} assiettes de ${thing.amount(each)} ?", "$told.", List(packs) { each }, wrong.shuffled(rng)) { Face.Shares(thing, it) }
        }
        val wrong = if (cp) close(total, 1..30) else numbers.nearby(total, Skill.GROUPS)
        return setup.pick(
            id, Skill.GROUPS, "Il y a ${thing.amount(each)} dans chaque assiette. Combien y a-t-il de ${thing.many} en tout ?", "$told, cela fait ${thing.amount(total)}.", total, wrong,
            Face.Shares(thing, List(packs) { each }), card = if (cp) Face::Digit else numbers.answers(Skill.GROUPS),
        )
    }

    /** Deux dés pareils ; au CP, on cherche aussi la moitié, et les doubles vont jusqu'à vingt. */
    fun doubles(id: String): Exercise {
        val one = (1..if (cp) bySkill(Skill.DOUBLES, 5, 8, 10) else bySkill(Skill.DOUBLES, 3, 5, 5)).random(rng)
        val word = numberWord(one)
        val two = numberWord(one * 2)
        if (cp && rng.nextBoolean()) {
            val stage = if (one <= 5) Face.Group(one * 2, numbers.things.next(), Spread.ROWS) else Face.Digit(one * 2)
            return setup.pick(id, Skill.DOUBLES, "Quelle est la moitié de $two ?", "$word et $word font $two : la moitié de $two, c'est $word.".capitalized(), one, close(one, 1..20), stage, card = Face::Digit)
        }
        val stage = if (one <= 6) Face.Dice(listOf(one, one)) else sum(one, "+", one)
        return setup.pick(
            id, Skill.DOUBLES, "$word et $word, combien cela fait-il ?".capitalized(), "$word et $word, cela fait $two : c'est le double de $word.".capitalized(), one * 2, close(one * 2, 1..if (cp) 20 else 10), stage, card = Face::Digit,
        )
    }

    /** Le plus grand ou le plus petit de deux ou trois nombres écrits ; au CP, on choisit aussi le signe. */
    fun compareNumbers(id: String): Exercise {
        val range = if (cp) bySkill(Skill.COMPARE_NUMBERS, 1..20, 10..60, 30..100) else bySkill(Skill.COMPARE_NUMBERS, 1..6, 1..10, 1..10)
        if (cp && rng.nextInt(4) == 0) return sortedNumbers(id, range)
        if (cp && rng.nextBoolean()) {
            val first = range.random(rng)
            val second = if (rng.nextInt(4) == 0) first else close(first, range).first()
            val (right, told) = when {
                first < second -> "<" to "est plus petit que"
                first > second -> ">" to "est plus grand que"
                else -> "=" to "est égal à"
            }
            val spoken = numberWord(first) to numberWord(second)
            return setup.pick(
                id, Skill.COMPARE_NUMBERS, "Quel signe va entre ${spoken.first} et ${spoken.second} ?", "${spoken.first} $told ${spoken.second}.".capitalized(), right, (listOf("<", ">", "=") - right).shuffled(rng),
                Face.LetterStrip(listOf("$first", "", "$second"), missing = 1), name = SIGNS::getValue,
            ) { Face.Written(it) }
        }
        val largest = rng.nextBoolean()
        val found = generateSequence { range.random(rng) }.distinct().filter { it != 6 && it != 9 || cp }.take(3).toList().sorted().let { if (largest) it.reversed() else it }
        val name = "le plus ${if (largest) "grand" else "petit"}"
        return setup.pick(id, Skill.COMPARE_NUMBERS, "Quel nombre est $name ?", "${numberWord(found[0]).capitalized()} est $name.", found[0], found.drop(1), card = Face::Digit)
    }

    /** « Ordonner des nombres dans l'ordre croissant ou décroissant » : trois nombres, bien rangés sur une seule carte. */
    private fun sortedNumbers(id: String, range: IntRange): Exercise {
        val sorted = generateSequence { range.random(rng) }.distinct().take(3).toList().sorted()
        val (low, middle, high) = sorted
        val rising = rng.nextBoolean()
        val order = if (rising) "du plus petit au plus grand" else "du plus grand au plus petit"
        return setup.pick(
            id, Skill.COMPARE_NUMBERS, "Où les nombres sont-ils rangés $order ?", "Ils sont rangés $order.", if (rising) sorted else sorted.reversed(), listOf(listOf(middle, high, low), listOf(middle, low, high)).shuffled(rng),
        ) { Face.NumberStrip(it, missing = -1) }
    }

    // ---- Au CP ----

    fun tens(id: String): Exercise {
        val right = bySkill(Skill.TENS, 11..29, 21..69, 40..99).random(rng)
        val tens = right / 10
        val units = right % 10
        val told = listOfNotNull("${counted(tens)} dizaine${if (tens > 1) "s" else ""}", if (units > 0) "${counted(units)} unité${if (units > 1) "s" else ""}" else null).joinToString(" et ").capitalized()
        val answer = "$told : cela fait ${numberWord(right)}."
        val wrong = close(right, 10..99)
        return if (rng.nextBoolean()) {
            setup.pick(id, Skill.TENS, "Une barre, c'est dix cubes. Combien y a-t-il de cubes en tout ?", answer, right, wrong, Face.Tens(tens, units), card = Face::Digit)
        } else {
            setup.pick(id, Skill.TENS, "Une barre, c'est dix cubes. Où y a-t-il ${numberWord(right)} cubes ?", answer, right, wrong) { Face.Tens(it / 10, it % 10) }
        }
    }

    private fun counted(count: Int) = if (count == 1) "une" else numberWord(count)

    fun numberWords(id: String): Exercise {
        val range = bySkill(Skill.NUMBER_WORDS, 1..10, 1..20, 11..50)
        val right = range.random(rng)
        val answer = "C'est écrit ${numberWord(right)}."
        val wrong = close(right, range)
        return if (rng.nextBoolean()) {
            setup.pick(id, Skill.NUMBER_WORDS, "Lis ce mot. Quel nombre est-ce ?", answer, right, wrong, Face.Written(numberWord(right)), card = Face::Digit)
        } else {
            setup.pick(id, Skill.NUMBER_WORDS, "Où est-ce que ce nombre est écrit en lettres ?", answer, right, wrong, Face.Digit(right)) { Face.Written(numberWord(it)) }
        }
    }

    /** Une addition, une soustraction, ou ce qu'il faut ajouter pour faire dix ; ensuite, aller à la dizaine suivante, et ajouter ou enlever des dizaines. */
    fun tables(id: String): Exercise {
        val most = bySkill(Skill.TABLES, 10, 15, 20)
        val kind = rng.nextInt(if (skills.isEasy(Skill.TABLES)) 3 else 5)
        if (kind >= 3) return if (kind == 3) nextTen(id) else moreTens(id)
        if (kind == 0) {
            val first = (1..9).random(rng)
            val spoken = numberWord(first)
            return setup.pick(
                id, Skill.TABLES, "$spoken plus combien font dix ?".capitalized(), "$spoken plus ${numberWord(10 - first)} font dix.".capitalized(), 10 - first, close(10 - first, 1..10),
                Face.LetterStrip(listOf("$first", "+", "", "=", "10"), missing = 2), card = Face::Digit,
            )
        }
        val total = (3..most).random(rng)
        val part = (maxOf(1, total - 10)..minOf(10, total - 1)).random(rng)
        return if (kind == 1) {
            val first = total - part
            setup.pick(
                id, Skill.TABLES, "Combien font ${numberWord(first)} plus ${numberWord(part)} ?", "${numberWord(first)} plus ${numberWord(part)} font ${numberWord(total)}.".capitalized(), total, close(total, 1..20), sum(first, "+", part), card = Face::Digit,
            )
        } else {
            val left = total - part
            setup.pick(
                id, Skill.TABLES, "Combien font ${numberWord(total)} moins ${numberWord(part)} ?", "${numberWord(total)} moins ${numberWord(part)} font ${numberWord(left)}.".capitalized(), left, close(left, 1..20), sum(total, "−", part), card = Face::Digit,
            )
        }
    }

    /** « Trouver le complément à la dizaine supérieure » : 27 plus 3 font 30. */
    private fun nextTen(id: String): Exercise {
        val first = (11..bySkill(Skill.TABLES, 19, 49, 89)).filter { it % 10 != 0 }.random(rng)
        val ten = (first / 10 + 1) * 10
        val right = ten - first
        return setup.pick(
            id, Skill.TABLES, "${numberWord(first)} plus combien font ${numberWord(ten)} ?".capitalized(), "${numberWord(first)} plus ${numberWord(right)} font ${numberWord(ten)}.".capitalized(), right, close(right, 1..10),
            Face.LetterStrip(listOf("$first", "+", "", "=", "$ten"), missing = 2), card = Face::Digit,
        )
    }

    /** « Ajouter ou soustraire 10 », puis vingt ou trente : seul le chiffre des dizaines change. */
    private fun moreTens(id: String): Exercise {
        val step = 10 * (1..bySkill(Skill.TABLES, 1, 1, 3)).random(rng)
        val plus = rng.nextBoolean()
        val first = (if (plus) 11..99 - step else step + 11..99).random(rng)
        val right = if (plus) first + step else first - step
        val told = "${numberWord(first)} ${if (plus) "plus" else "moins"} ${numberWord(step)}"
        return setup.pick(id, Skill.TABLES, "Combien font $told ?", "$told font ${numberWord(right)}.".capitalized(), right, close(right, 1..100), sum(first, if (plus) "+" else "−", step), card = Face::Digit)
    }

    private fun sum(first: Int, sign: String, second: Int) = Face.LetterStrip(listOf("$first", sign, "$second", "=", ""), missing = 4)

    /** Compter la monnaie, choisir de quoi payer juste, ou trouver ce que le marchand rend. Des euros entiers seulement. */
    fun money(id: String): Exercise {
        if (!skills.isEasy(Skill.MONEY) && rng.nextInt(3) == 0) return moneyBack(id)
        val price = bySkill(Skill.MONEY, 2..6, 3..15, 11..40).random(rng)
        val wrong = close(price, 1..50)
        val euros = "${numberWord(price)} euros"
        if (rng.nextBoolean()) return setup.pick(id, Skill.MONEY, "Combien d'euros y a-t-il ?", "Cela fait $euros.", price, wrong, Face.Euros(change(price)), card = Face::Digit)
        val thing = TO_BUY.random(rng)
        return setup.pick(
            id, Skill.MONEY, "${entry(thing).spokenWithThe.capitalized()} coûte $euros. Avec quoi est-ce qu'on paye juste ?", "On paye juste avec $euros.", price, wrong, Face.Photo(thing),
        ) { Face.Euros(change(it)) }
    }

    private fun moneyBack(id: String): Exercise {
        val given = bySkill(Skill.MONEY, 5, 10, 20)
        val back = (1..minOf(given - 1, 9)).random(rng)
        val price = given - back
        val thing = entry(TO_BUY.random(rng)).spokenWithThe.capitalized()
        fun euros(count: Int) = if (count == 1) "un euro" else "${numberWord(count)} euros"
        return setup.pick(
            id, Skill.MONEY, "$thing coûte ${euros(price)}. Je donne ce billet de ${euros(given)}. Combien est-ce que le marchand me rend ?", "${euros(given)} moins ${euros(price)} : il me rend ${euros(back)}.".capitalized(),
            back, close(back, 1..given), Face.Euros(listOf(given)), card = Face::Digit,
        )
    }

    /** Le moins de pièces et de billets possible, du plus grand au plus petit. */
    private fun change(price: Int): List<Int> = buildList {
        var left = price
        for (value in EUROS) while (left >= value) {
            add(value)
            left -= value
        }
    }

    fun corners(id: String): Exercise {
        if (rng.nextInt(3) == 0) {
            val turns = listOf(0, 30, 60, 90, 120, 150).shuffled(rng)
            return setup.pick(
                id, Skill.CORNERS, "Où les trois points sont-ils alignés ?", "Ils sont alignés : une seule ligne droite passe par les trois points.", Face.Dots(true, turns[0]), listOf(Face.Dots(false, turns[1]), Face.Dots(false, turns[2])),
            ) { it }
        }
        val form = listOf(Form.TRIANGLE, Form.SQUARE, Form.RECTANGLE).random(rng)
        val right = if (form == Form.TRIANGLE) 3 else 4
        val sides = rng.nextBoolean()
        val part = if (sides) "côtés" else "sommets"
        val answer = if (sides) "Le ${form.spoken} a ${numberWord(right)} côtés." else "Le ${form.spoken} a ${numberWord(right)} sommets. Un sommet, c'est un coin."
        return setup.pick(id, Skill.CORNERS, "Combien de $part a ce ${form.spoken} ?", answer, right, (2..6).filter { it != right }.shuffled(rng), Face.Figure(form, Hue.entries.random(rng)), card = Face::Digit)
    }

    /** Lire une longueur sur la règle graduée, ou choisir entre le centimètre et le mètre. */
    fun measure(id: String): Exercise {
        if (rng.nextInt(3) == 0) {
            val small = rng.nextBoolean()
            val thing = (if (small) SMALL_THINGS else TALL_THINGS).random(rng)
            val (right, wrong) = if (small) "cm" to "m" else "m" to "cm"
            return setup.pick(
                id, Skill.MEASURE, "On mesure ${entry(thing).spokenWithThe}. Est-ce en centimètres, ou en mètres ?",
                if (small) "On mesure en centimètres ce qui est petit." else "On mesure en mètres ce qui est grand.", right, listOf(wrong), Face.Photo(thing), name = { if (it == "cm") "en centimètres" else "en mètres" },
            ) { Face.Written(it) }
        }
        if (skills.difficulty(Skill.MEASURE) == Difficulty.HARD && rng.nextInt(5) == 0) {
            return setup.pick(id, Skill.MEASURE, "Combien de centimètres y a-t-il dans un mètre ?", "Dans un mètre, il y a cent centimètres.", 100, listOf(10, 50), Face.Written("1 m"), card = Face::Digit)
        }
        val length = bySkill(Skill.MEASURE, 2..5, 2..9, 4..12).random(rng)
        return setup.pick(
            id, Skill.MEASURE, "Le crayon commence à zéro. Combien de centimètres mesure-t-il ?", "Le crayon mesure ${numberWord(length)} centimètres.", length, close(length, 1..14), Face.Ruler(length), card = Face::Digit,
        )
    }

    /** « Compléter un tableau à double entrée » : la forme de la ligne, et la couleur de la colonne. */
    private fun table(id: String): Exercise {
        val forms = listOf(Form.DISC, Form.SQUARE, Form.TRIANGLE).shuffled(rng).take(if (skills.isEasy(Skill.DATA)) 2 else 3)
        val hues = Hue.entries.shuffled(rng).take(forms.size)
        val row = forms.indices.random(rng)
        val column = hues.indices.random(rng)
        val right = Face.Figure(forms[row], hues[column])
        val wrong = listOf(Face.Figure(forms[row], (hues - hues[column]).random(rng)), Face.Figure((forms - forms[row]).random(rng), hues[column]))
        return setup.pick(
            id, Skill.DATA, "Sur chaque ligne, c'est la même forme. Dans chaque colonne, c'est la même couleur. Que met-on dans la case vide ?", "C'est la forme de la ligne et la couleur de la colonne : le ${forms[row].spoken} ${hues[column].spoken}.",
            right, wrong.shuffled(rng), Face.Table(forms, hues, row, column),
        ) { it }
    }

    fun data(id: String): Exercise {
        if (rng.nextInt(3) == 0) return table(id)
        val counts = (1..bySkill(Skill.DATA, 4, 6, 8)).shuffled(rng).take(FRUITS.size)
        val things = FRUITS.shuffled(rng)
        val chart = Face.Chart(things, counts, bars = rng.nextBoolean())
        val opening = "Des enfants ont choisi leur fruit préféré."
        if (rng.nextBoolean()) {
            val most = rng.nextBoolean()
            val right = things[counts.indexOf(if (most) counts.max() else counts.min())]
            val name = "le ${if (most) "plus" else "moins"} choisi"
            return setup.photos(
                id, Skill.DATA, "$opening Quel fruit a été $name ?", "Le fruit $name, c'est ${entry(right.wordId).spokenWithThe}.", right.wordId, (things - right).map { it.wordId }, stage = chart,
            )
        }
        val (thing, right) = things.zip(counts).random(rng)
        val said = if (right == 1) "Un enfant a choisi" else "${numberWord(right).capitalized()} enfants ont choisi"
        return setup.pick(id, Skill.DATA, "$opening Combien d'enfants ont choisi ${entry(thing.wordId).spokenWithThe} ?", "$said ${entry(thing.wordId).spokenWithThe}.", right, close(right, 1..10), chart, card = Face::Digit)
    }

    companion object {
        val SIGNS = mapOf("<" to "plus petit que", ">" to "plus grand que", "=" to "égal")
        private val EUROS = listOf(20, 10, 5, 2, 1)
        private val FRUITS = listOf(Countable.APPLE, Countable.PEAR, Countable.BANANA)
        private val TO_BUY = listOf("livre", "bonnet", "gateau", "casquette", "trousse")
        private val SMALL_THINGS = listOf("gomme", "stylo", "livre", "brosse")
        private val TALL_THINGS = listOf("maison", "bus", "train", "bateau")
    }
}
