package com.ivanherboch.klemo.content

import java.text.Normalizer

/**
 * Mot du lexique de Klémo. Les découpages en syllabes et graphèmes sont saisis à la main
 * et vérifiés par ContentIntegrityTest (jamais calculés à l'exécution).
 *
 * Dans [graphemes], le préfixe `~` désigne une lettre muette grisée et `:tag` une valeur contextuelle
 * (`s:z`, `c:s`, `g:j`, `e:è`, `er:e`, `ez:e`, `et:è`, `y:j`, `w:v`).
 */
data class WordEntry(
    val id: String,
    val written: String,
    val spoken: String,
    val article: String,
    val theme: ThemeId,
    val step: Int,
    val syllables: List<String>,
    val graphemes: List<String>,
    val silentIndices: Set<Int>,
    val pictureKey: String,
) {
    /** Première lettre, sans son accent : deux mots qui ne la partagent pas ne se confondent pas à l'œil. */
    val initial: Char get() = Normalizer.normalize(written, Normalizer.Form.NFD).first().lowercaseChar()

    /**
     * Son dernier morceau n'a qu'un « e » muet : « ne » dans « banane ». On ne le dit jamais seul, il ferait entendre un « neu » que l'enfant ne retrouverait pas dans le mot ;
     * il se dit avec celui d'avant, « ba, nane ».
     */
    val endsSilent: Boolean
        get() {
            if (syllables.size < 2) return false
            var left = syllables.last().length
            val last = graphemes.reversed().takeWhile { token -> (left > 0).also { left -= Progression.displayToken(token).length } }
            // « mille » dans « famille » : le « i » s'entend dans le graphème « ill ».
            return last.first() == "~e" && last.none { it == "ill" || Progression.graphemeById[Progression.accentedVowelBase[it] ?: it]?.isConsonant == false }
        }

    /** Les rangs des morceaux que Léo dit l'un après l'autre quand il lit le mot. */
    val heardPieces: List<Int> get() = if (endsSilent) syllables.indices - (syllables.lastIndex - 1) else syllables.indices.toList()

    /** Texte complet prononcé dans l'imagier (avec article si présent). */
    val spokenWithArticle: String
        get() = when {
            article.isEmpty() -> spoken
            article.endsWith("'") -> "$article$spoken"
            else -> "$article $spoken"
        }

    /** Le même mot quand on sait déjà duquel on parle : « le lapin », « la pomme », « l'avion ». */
    val spokenWithThe: String
        get() = when {
            article.endsWith("l'") || initial in "aeiou" -> "l'$spoken"
            article in FEMININE -> "la $spoken"
            else -> "le $spoken"
        }

    private companion object {
        val FEMININE = setOf("une", "la", "de la")
    }
}

private fun word(
    id: String,
    written: String,
    article: String,
    theme: ThemeId,
    step: Int,
    syllables: List<String>,
    graphemes: List<String>,
    spoken: String = written,
    pictureKey: String = "pic_$id",
): WordEntry {
    val silent = buildSet {
        var pos = 0
        for (tok in graphemes) {
            val base = Progression.displayToken(tok)
            if (tok.startsWith("~")) {
                for (i in 0 until base.length) add(pos + i)
            }
            pos += base.length
        }
    }
    return WordEntry(
        id = id,
        written = written,
        spoken = spoken,
        article = article,
        theme = theme,
        step = step,
        syllables = syllables,
        graphemes = graphemes,
        silentIndices = silent,
        pictureKey = pictureKey,
    )
}

/**
 * Catalogue de Klémo v1 : 150 mots concrets (12 à 15 par thème) + le mot jalon « Klémo » (étape 3). Un mot se lit à la première étape où tous ses graphèmes sont connus ;
 * à l'étape 5 au plus tôt si deux consonnes s'y suivent devant une voyelle (« livre », « frère »).
 */
object WordCatalog {
    /** Mot jalon : le jour où l'enfant lit le nom de son jeu, on le fête. */
    const val KLEMO_ID = "klemo"

    val specialWords: List<WordEntry> = listOf(
        word(KLEMO_ID, "Klémo", "", ThemeId.FAMILLE, 3, listOf("Klé", "mo"), listOf("k", "l", "é", "m", "o"), spoken = "Clémo"),
    )

    val themedWords: List<WordEntry> = listOf(
        // ==================== 1. ANIMAUX (16 — inclut morse étape 1) ====================
        word("lama", "lama", "un", ThemeId.ANIMAUX, 1, listOf("la", "ma"), listOf("l", "a", "m", "a")),
        word("morse", "morse", "un", ThemeId.ANIMAUX, 1, listOf("mor", "se"), listOf("m", "o", "r", "s", "~e")),
        word("ours", "ours", "un", ThemeId.ANIMAUX, 2, listOf("ours"), listOf("ou", "r", "s")),
        word("vache", "vache", "une", ThemeId.ANIMAUX, 2, listOf("va", "che"), listOf("v", "a", "ch", "~e")),
        word("cheval", "cheval", "un", ThemeId.ANIMAUX, 2, listOf("che", "val"), listOf("ch", "e", "v", "a", "l")),
        word("chat", "chat", "un", ThemeId.ANIMAUX, 3, listOf("chat"), listOf("ch", "a", "~t")),
        word("poule", "poule", "une", ThemeId.ANIMAUX, 3, listOf("pou", "le"), listOf("p", "ou", "l", "~e")),
        word("koala", "koala", "un", ThemeId.ANIMAUX, 3, listOf("ko", "a", "la"), listOf("k", "o", "a", "l", "a")),
        word("zebre", "zèbre", "un", ThemeId.ANIMAUX, 5, listOf("zè", "bre"), listOf("z", "è", "b", "r", "~e")),
        word("mouton", "mouton", "un", ThemeId.ANIMAUX, 6, listOf("mou", "ton"), listOf("m", "ou", "t", "on")),
        word("lapin", "lapin", "un", ThemeId.ANIMAUX, 6, listOf("la", "pin"), listOf("l", "a", "p", "in")),
        word("poisson", "poisson", "un", ThemeId.ANIMAUX, 8, listOf("poi", "sson"), listOf("p", "oi", "ss", "on")),
        word("girafe", "girafe", "une", ThemeId.ANIMAUX, 9, listOf("gi", "ra", "fe"), listOf("g:j", "i", "r", "a", "f", "~e")),
        word("pigeon", "pigeon", "un", ThemeId.ANIMAUX, 9, listOf("pi", "geon"), listOf("p", "i", "ge", "on")),
        word("papillon", "papillon", "un", ThemeId.ANIMAUX, 11, listOf("pa", "pill", "on"), listOf("p", "a", "p", "ill", "on")),
        word("chien", "chien", "un", ThemeId.ANIMAUX, 10, listOf("chien"), listOf("ch", "ien")),

        // ==================== 2. MAISON (15) ====================
        word("mur", "mur", "un", ThemeId.MAISON, 1, listOf("mur"), listOf("m", "u", "r")),
        word("sol", "sol", "le", ThemeId.MAISON, 1, listOf("sol"), listOf("s", "o", "l")),
        word("four", "four", "un", ThemeId.MAISON, 2, listOf("four"), listOf("f", "ou", "r")),
        word("table", "table", "une", ThemeId.MAISON, 5, listOf("ta", "ble"), listOf("t", "a", "b", "l", "~e")),
        word("lit", "lit", "un", ThemeId.MAISON, 3, listOf("lit"), listOf("l", "i", "~t")),
        word("canape", "canapé", "un", ThemeId.MAISON, 3, listOf("ca", "na", "pé"), listOf("c", "a", "n", "a", "p", "é")),
        word("bol", "bol", "un", ThemeId.MAISON, 4, listOf("bol"), listOf("b", "o", "l")),
        word("nappe", "nappe", "une", ThemeId.MAISON, 5, listOf("nap", "pe"), listOf("n", "a", "pp", "~e")),
        word("lampe", "lampe", "une", ThemeId.MAISON, 7, listOf("lam", "pe"), listOf("l", "am", "p", "~e")),
        word("timbre", "timbre", "un", ThemeId.MAISON, 6, listOf("tim", "bre"), listOf("t", "im", "b", "r", "~e")),
        word("maison", "maison", "une", ThemeId.MAISON, 8, listOf("mai", "son"), listOf("m", "ai", "s:z", "on")),
        word("chaise", "chaise", "une", ThemeId.MAISON, 8, listOf("chai", "se"), listOf("ch", "ai", "s:z", "~e"), spoken = "chaize"),
        word("brosse", "brosse", "une", ThemeId.MAISON, 8, listOf("bro", "sse"), listOf("b", "r", "o", "ss", "~e")),
        word("portail", "portail", "un", ThemeId.MAISON, 11, listOf("por", "tail"), listOf("p", "o", "r", "t", "ail")),
        word("telephone", "téléphone", "un", ThemeId.MAISON, 10, listOf("té", "lé", "pho", "ne"), listOf("t", "é", "l", "é", "ph", "o", "n", "~e")),

        // ==================== 3. NOURRITURE (15) ====================
        word("salami", "salami", "du", ThemeId.NOURRITURE, 1, listOf("sa", "la", "mi"), listOf("s", "a", "l", "a", "m", "i")),
        word("farine", "farine", "de la", ThemeId.NOURRITURE, 2, listOf("fa", "ri", "ne"), listOf("f", "a", "r", "i", "n", "~e")),
        word("olive", "olive", "une", ThemeId.NOURRITURE, 2, listOf("o", "li", "ve"), listOf("o", "l", "i", "v", "~e")),
        word("chou", "chou", "un", ThemeId.NOURRITURE, 2, listOf("chou"), listOf("ch", "ou")),
        word("jus", "jus", "un", ThemeId.NOURRITURE, 2, listOf("jus"), listOf("j", "u", "~s")),
        word("pomme", "pomme", "une", ThemeId.NOURRITURE, 5, listOf("pom", "me"), listOf("p", "o", "mm", "~e")),
        word("banane", "banane", "une", ThemeId.NOURRITURE, 4, listOf("ba", "na", "ne"), listOf("b", "a", "n", "a", "n", "~e")),
        word("gateau", "gâteau", "un", ThemeId.NOURRITURE, 6, listOf("gâ", "teau"), listOf("g", "â", "t", "eau")),
        word("compote", "compote", "une", ThemeId.NOURRITURE, 6, listOf("com", "po", "te"), listOf("c", "om", "p", "o", "t", "~e")),
        word("poire", "poire", "une", ThemeId.NOURRITURE, 6, listOf("poi", "re"), listOf("p", "oi", "r", "~e")),
        word("fraise", "fraise", "une", ThemeId.NOURRITURE, 8, listOf("frai", "se"), listOf("f", "r", "ai", "s:z", "~e"), spoken = "fraize"),
        word("citron", "citron", "un", ThemeId.NOURRITURE, 9, listOf("ci", "tron"), listOf("c:s", "i", "t", "r", "on")),
        word("fromage", "fromage", "du", ThemeId.NOURRITURE, 9, listOf("fro", "ma", "ge"), listOf("f", "r", "o", "m", "a", "g:j", "~e")),
        word("pain", "pain", "du", ThemeId.NOURRITURE, 10, listOf("pain"), listOf("p", "ain")),
        word("kiwi", "kiwi", "un", ThemeId.NOURRITURE, 12, listOf("ki", "wi"), listOf("k", "i", "w", "i")),

        // ==================== 4. CORPS (15) ====================
        word("os", "os", "un", ThemeId.CORPS, 1, listOf("os"), listOf("o", "s")),
        word("joue", "joue", "une", ThemeId.CORPS, 2, listOf("joue"), listOf("j", "ou", "~e")),
        word("cou", "cou", "le", ThemeId.CORPS, 3, listOf("cou"), listOf("c", "ou")),
        word("dos", "dos", "le", ThemeId.CORPS, 4, listOf("dos"), listOf("d", "o", "~s")),
        word("bras", "bras", "un", ThemeId.CORPS, 5, listOf("bras"), listOf("b", "r", "a", "~s")),
        word("tete", "tête", "la", ThemeId.CORPS, 4, listOf("tê", "te"), listOf("t", "ê", "t", "~e")),
        word("jambe", "jambe", "une", ThemeId.CORPS, 7, listOf("jam", "be"), listOf("j", "am", "b", "~e")),
        word("dent", "dent", "une", ThemeId.CORPS, 7, listOf("dent"), listOf("d", "en", "~t")),
        word("ventre", "ventre", "le", ThemeId.CORPS, 7, listOf("ven", "tre"), listOf("v", "en", "t", "r", "~e")),
        word("nez", "nez", "le", ThemeId.CORPS, 9, listOf("nez"), listOf("n", "ez:e")),
        word("pouce", "pouce", "le", ThemeId.CORPS, 9, listOf("pou", "ce"), listOf("p", "ou", "c:s", "~e")),
        word("langue", "langue", "la", ThemeId.CORPS, 8, listOf("lan", "gue"), listOf("l", "an", "gu", "~e")),
        word("coeur", "cœur", "le", ThemeId.CORPS, 8, listOf("cœur"), listOf("c", "œu", "r")),
        word("main", "main", "une", ThemeId.CORPS, 10, listOf("main"), listOf("m", "ain")),
        word("oreille", "oreille", "une", ThemeId.CORPS, 11, listOf("o", "reille"), listOf("o", "r", "eill", "~e")),

        // ==================== 5. VÊTEMENTS (15) ====================
        word("jupe", "jupe", "une", ThemeId.VETEMENTS, 3, listOf("ju", "pe"), listOf("j", "u", "p", "~e")),
        word("robe", "robe", "une", ThemeId.VETEMENTS, 4, listOf("ro", "be"), listOf("r", "o", "b", "~e")),
        word("pull", "pull", "un", ThemeId.VETEMENTS, 5, listOf("pull"), listOf("p", "u", "ll"), spoken = "pule"),
        word("botte", "botte", "une", ThemeId.VETEMENTS, 5, listOf("bot", "te"), listOf("b", "o", "tt", "~e")),
        word("kimono", "kimono", "un", ThemeId.VETEMENTS, 3, listOf("ki", "mo", "no"), listOf("k", "i", "m", "o", "n", "o")),
        word("chapeau", "chapeau", "un", ThemeId.VETEMENTS, 6, listOf("cha", "peau"), listOf("ch", "a", "p", "eau")),
        word("manteau", "manteau", "un", ThemeId.VETEMENTS, 7, listOf("man", "teau"), listOf("m", "an", "t", "eau")),
        word("pantalon", "pantalon", "un", ThemeId.VETEMENTS, 7, listOf("pan", "ta", "lon"), listOf("p", "an", "t", "a", "l", "on")),
        word("gant", "gant", "un", ThemeId.VETEMENTS, 7, listOf("gant"), listOf("g", "an", "~t")),
        word("chaussette", "chaussette", "une", ThemeId.VETEMENTS, 9, listOf("chau", "sset", "te"), listOf("ch", "au", "ss", "e:è", "tt", "~e")),
        word("chemise", "chemise", "une", ThemeId.VETEMENTS, 8, listOf("che", "mi", "se"), listOf("ch", "e", "m", "i", "s:z", "~e"), spoken = "chemize"),
        word("bonnet", "bonnet", "un", ThemeId.VETEMENTS, 9, listOf("bon", "net"), listOf("b", "o", "nn", "et:è")),
        word("casquette", "casquette", "une", ThemeId.VETEMENTS, 9, listOf("cas", "quet", "te"), listOf("c", "a", "s", "qu", "e:è", "tt", "~e")),
        word("pyjama", "pyjama", "un", ThemeId.VETEMENTS, 11, listOf("py", "ja", "ma"), listOf("p", "y", "j", "a", "m", "a")),
        word("ceinture", "ceinture", "une", ThemeId.VETEMENTS, 10, listOf("cein", "tu", "re"), listOf("c:s", "ein", "t", "u", "r", "~e")),

        // ==================== 6. ÉCOLE (15) ====================
        word("zero", "zéro", "un", ThemeId.ECOLE, 2, listOf("zé", "ro"), listOf("z", "é", "r", "o")),
        word("livre", "livre", "un", ThemeId.ECOLE, 5, listOf("li", "vre"), listOf("l", "i", "v", "r", "~e")),
        word("sac", "sac", "un", ThemeId.ECOLE, 3, listOf("sac"), listOf("s", "a", "c")),
        word("colle", "colle", "de la", ThemeId.ECOLE, 5, listOf("col", "le"), listOf("c", "o", "ll", "~e")),
        word("gomme", "gomme", "une", ThemeId.ECOLE, 5, listOf("gom", "me"), listOf("g", "o", "mm", "~e")),
        word("regle", "règle", "une", ThemeId.ECOLE, 5, listOf("rè", "gle"), listOf("r", "è", "g", "l", "~e")),
        word("tableau", "tableau", "un", ThemeId.ECOLE, 6, listOf("ta", "bleau"), listOf("t", "a", "b", "l", "eau")),
        word("banc", "banc", "un", ThemeId.ECOLE, 7, listOf("banc"), listOf("b", "an", "~c")),
        word("trousse", "trousse", "une", ThemeId.ECOLE, 8, listOf("trou", "sse"), listOf("t", "r", "ou", "ss", "~e")),
        word("feutre", "feutre", "un", ThemeId.ECOLE, 8, listOf("feu", "tre"), listOf("f", "eu", "t", "r", "~e")),
        word("equerre", "équerre", "une", ThemeId.ECOLE, 9, listOf("é", "quer", "re"), listOf("é", "qu", "e:è", "rr", "~e")),
        word("bille", "bille", "une", ThemeId.ECOLE, 11, listOf("bille"), listOf("b", "ill", "~e")),
        word("stylo", "stylo", "un", ThemeId.ECOLE, 11, listOf("sty", "lo"), listOf("s", "t", "y", "l", "o")),
        word("peinture", "peinture", "de la", ThemeId.ECOLE, 10, listOf("pein", "tu", "re"), listOf("p", "ein", "t", "u", "r", "~e")),
        word("cahier", "cahier", "un", ThemeId.ECOLE, 12, listOf("ca", "hier"), listOf("c", "a", "~h", "i", "er:e")),

        // ==================== 7. TRANSPORTS (16 — inclut rue étape 1 et rame étape 1) ====================
        word("rue", "rue", "une", ThemeId.TRANSPORTS, 1, listOf("rue"), listOf("r", "u", "~e")),
        word("rame", "rame", "une", ThemeId.TRANSPORTS, 1, listOf("ra", "me"), listOf("r", "a", "m", "~e")),
        word("roue", "roue", "une", ThemeId.TRANSPORTS, 2, listOf("roue"), listOf("r", "ou", "~e")),
        word("velo", "vélo", "un", ThemeId.TRANSPORTS, 2, listOf("vé", "lo"), listOf("v", "é", "l", "o")),
        word("moto", "moto", "une", ThemeId.TRANSPORTS, 3, listOf("mo", "to"), listOf("m", "o", "t", "o")),
        word("bus", "bus", "un", ThemeId.TRANSPORTS, 4, listOf("bus"), listOf("b", "u", "s")),
        word("bateau", "bateau", "un", ThemeId.TRANSPORTS, 6, listOf("ba", "teau"), listOf("b", "a", "t", "eau")),
        word("voiture", "voiture", "une", ThemeId.TRANSPORTS, 6, listOf("voi", "tu", "re"), listOf("v", "oi", "t", "u", "r", "~e")),
        word("avion", "avion", "un", ThemeId.TRANSPORTS, 6, listOf("a", "vion"), listOf("a", "v", "i", "on")),
        word("camion", "camion", "un", ThemeId.TRANSPORTS, 6, listOf("ca", "mion"), listOf("c", "a", "m", "i", "on")),
        word("fusee", "fusée", "une", ThemeId.TRANSPORTS, 8, listOf("fu", "sée"), listOf("f", "u", "s:z", "é", "~e")),
        word("casque", "casque", "un", ThemeId.TRANSPORTS, 8, listOf("cas", "que"), listOf("c", "a", "s", "qu", "~e")),
        word("luge", "luge", "une", ThemeId.TRANSPORTS, 9, listOf("lu", "ge"), listOf("l", "u", "g:j", "~e")),
        word("train", "train", "un", ThemeId.TRANSPORTS, 10, listOf("train"), listOf("t", "r", "ain")),
        word("taxi", "taxi", "un", ThemeId.TRANSPORTS, 12, listOf("ta", "xi"), listOf("t", "a", "x", "i")),
        word("wagon", "wagon", "un", ThemeId.TRANSPORTS, 12, listOf("wa", "gon"), listOf("w:v", "a", "g", "on")),
        word("kayak", "kayak", "un", ThemeId.TRANSPORTS, 11, listOf("ka", "yak"), listOf("k", "a", "y:j", "a", "k")),

        // ==================== 8. NATURE (16 — inclut île et mare étape 1) ====================
        word("iris", "iris", "un", ThemeId.NATURE, 1, listOf("i", "ris"), listOf("i", "r", "i", "s")),
        word("ile", "île", "une", ThemeId.NATURE, 1, listOf("î", "le"), listOf("î", "l", "~e")),
        word("mare", "mare", "une", ThemeId.NATURE, 1, listOf("ma", "re"), listOf("m", "a", "r", "~e")),
        word("lune", "lune", "la", ThemeId.NATURE, 2, listOf("lu", "ne"), listOf("l", "u", "n", "~e")),
        word("foret", "forêt", "une", ThemeId.NATURE, 4, listOf("fo", "rêt"), listOf("f", "o", "r", "ê", "~t")),
        word("sapin", "sapin", "un", ThemeId.NATURE, 6, listOf("sa", "pin"), listOf("s", "a", "p", "in")),
        word("etoile", "étoile", "une", ThemeId.NATURE, 6, listOf("é", "toi", "le"), listOf("é", "t", "oi", "l", "~e")),
        word("tempete", "tempête", "une", ThemeId.NATURE, 7, listOf("tem", "pê", "te"), listOf("t", "em", "p", "ê", "t", "~e")),
        word("vague", "vague", "une", ThemeId.NATURE, 8, listOf("va", "gue"), listOf("v", "a", "gu", "~e")),
        word("neige", "neige", "la", ThemeId.NATURE, 9, listOf("nei", "ge"), listOf("n", "ei", "g:j", "~e")),
        word("rocher", "rocher", "un", ThemeId.NATURE, 9, listOf("ro", "cher"), listOf("r", "o", "ch", "er:e")),
        word("montagne", "montagne", "une", ThemeId.NATURE, 10, listOf("mon", "ta", "gne"), listOf("m", "on", "t", "a", "gn", "~e")),
        word("soleil", "soleil", "le", ThemeId.NATURE, 11, listOf("so", "leil"), listOf("s", "o", "l", "eil")),
        word("feuille", "feuille", "une", ThemeId.NATURE, 11, listOf("feuille"), listOf("f", "euill", "~e")),
        word("herbe", "herbe", "de l'", ThemeId.NATURE, 12, listOf("her", "be"), listOf("~h", "e:è", "r", "b", "~e")),
        word("foin", "foin", "du", ThemeId.NATURE, 10, listOf("foin"), listOf("f", "oin")),

        // ==================== 9. FAMILLE (14) ====================
        word("ami", "ami", "un", ThemeId.FAMILLE, 1, listOf("a", "mi"), listOf("a", "m", "i")),
        word("mamie", "mamie", "une", ThemeId.FAMILLE, 1, listOf("ma", "mie"), listOf("m", "a", "m", "i", "~e")),
        word("papa", "papa", "un", ThemeId.FAMILLE, 3, listOf("pa", "pa"), listOf("p", "a", "p", "a")),
        word("papi", "papi", "un", ThemeId.FAMILLE, 3, listOf("pa", "pi"), listOf("p", "a", "p", "i")),
        word("bebe", "bébé", "un", ThemeId.FAMILLE, 4, listOf("bé", "bé"), listOf("b", "é", "b", "é")),
        word("frere", "frère", "un", ThemeId.FAMILLE, 5, listOf("frè", "re"), listOf("f", "r", "è", "r", "~e")),
        word("maman", "maman", "une", ThemeId.FAMILLE, 7, listOf("ma", "man"), listOf("m", "a", "m", "an")),
        word("tante", "tante", "une", ThemeId.FAMILLE, 7, listOf("tan", "te"), listOf("t", "an", "t", "~e")),
        word("oncle", "oncle", "un", ThemeId.FAMILLE, 6, listOf("on", "cle"), listOf("on", "c", "l", "~e")),
        word("roi", "roi", "un", ThemeId.FAMILLE, 6, listOf("roi"), listOf("r", "oi")),
        word("soeur", "sœur", "une", ThemeId.FAMILLE, 8, listOf("sœur"), listOf("s", "œu", "r")),
        word("garcon", "garçon", "un", ThemeId.FAMILLE, 9, listOf("gar", "çon"), listOf("g", "a", "r", "ç", "on")),
        word("fille", "fille", "une", ThemeId.FAMILLE, 11, listOf("fille"), listOf("f", "ill", "~e")),
        word("famille", "famille", "une", ThemeId.FAMILLE, 11, listOf("fa", "mille"), listOf("f", "a", "m", "ill", "~e")),

        // ==================== 10. COULEURS (12) ====================
        word("or", "or", "l'", ThemeId.COULEURS, 1, listOf("or"), listOf("o", "r")),
        word("gris", "gris", "le", ThemeId.COULEURS, 5, listOf("gris"), listOf("g", "r", "i", "~s")),
        word("noir", "noir", "le", ThemeId.COULEURS, 6, listOf("noir"), listOf("n", "oi", "r")),
        word("jaune", "jaune", "le", ThemeId.COULEURS, 6, listOf("jau", "ne"), listOf("j", "au", "n", "~e")),
        word("blanc", "blanc", "le", ThemeId.COULEURS, 7, listOf("blanc"), listOf("b", "l", "an", "~c")),
        word("brun", "brun", "le", ThemeId.COULEURS, 7, listOf("brun"), listOf("b", "r", "un")),
        word("rouge", "rouge", "le", ThemeId.COULEURS, 9, listOf("rou", "ge"), listOf("r", "ou", "g:j", "~e")),
        word("bleu", "bleu", "le", ThemeId.COULEURS, 8, listOf("bleu"), listOf("b", "l", "eu")),
        word("vert", "vert", "le", ThemeId.COULEURS, 9, listOf("vert"), listOf("v", "e:è", "r", "~t")),
        word("rose", "rose", "le", ThemeId.COULEURS, 8, listOf("ro", "se"), listOf("r", "o", "s:z", "~e"), spoken = "roze"),
        word("orange", "orange", "l'", ThemeId.COULEURS, 9, listOf("o", "ran", "ge"), listOf("o", "r", "an", "g:j", "~e")),
        word("violet", "violet", "le", ThemeId.COULEURS, 9, listOf("vio", "let"), listOf("v", "i", "o", "l", "et:è")),
    )

    val all: List<WordEntry> = specialWords + themedWords

    /** Mots-repères de l'abécédaire et de l'ardoise seulement, pour les lettres par lesquelles aucun mot du lexique ne commence : ni leçons, ni imagier. */
    val alphabetWords: List<WordEntry> = listOf(
        word("escargot", "escargot", "un", ThemeId.ANIMAUX, 9, listOf("es", "car", "got"), listOf("e:è", "s", "c", "a", "r", "g", "o", "~t")),
        word("quille", "quille", "une", ThemeId.MAISON, 11, listOf("quille"), listOf("qu", "ill", "~e")),
        word("usine", "usine", "une", ThemeId.MAISON, 8, listOf("u", "si", "ne"), listOf("u", "s:z", "i", "n", "~e")),
        word("xylophone", "xylophone", "un", ThemeId.ECOLE, 12, listOf("xy", "lo", "pho", "ne"), listOf("x", "y", "l", "o", "ph", "o", "n", "~e")),
        word("yaourt", "yaourt", "un", ThemeId.NOURRITURE, 11, listOf("ya", "ourt"), listOf("y:j", "a", "ou", "r", "~t")),
    )

    /** Mots des jeux d'oreille seulement, là où le lexique en a trop peu pour ne pas toujours redire les mêmes : on les entend, on les voit, on ne les lit pas. */
    val soundWords: List<WordEntry> = listOf(
        word("loup", "loup", "un", ThemeId.ANIMAUX, 3, listOf("loup"), listOf("l", "ou", "~p")),
        word("niche", "niche", "une", ThemeId.ANIMAUX, 2, listOf("ni", "che"), listOf("n", "i", "ch", "~e")),
        word("ruche", "ruche", "une", ThemeId.ANIMAUX, 2, listOf("ru", "che"), listOf("r", "u", "ch", "~e")),
        word("buche", "bûche", "une", ThemeId.NATURE, 4, listOf("bû", "che"), listOf("b", "û", "ch", "~e")),
        word("oeuf", "œuf", "un", ThemeId.NOURRITURE, 8, listOf("œuf"), listOf("œu", "f")),
        word("coffre", "coffre", "un", ThemeId.MAISON, 5, listOf("co", "ffre"), listOf("c", "o", "~f", "f", "r", "~e")),
    )

    /** Tout ce qui a un nom et une image. */
    val everyWord: List<WordEntry> = all + alphabetWords + soundWords

    val byId: Map<String, WordEntry> = everyWord.associateBy { it.id }

    private val byTheme: Map<ThemeId, List<WordEntry>> =
        all.sortedWith(compareBy({ it.step }, { it.written })).groupBy { it.theme }

    /** Mots d'une famille, dans l'ordre des étapes. */
    fun wordsByTheme(theme: ThemeId): List<WordEntry> = byTheme.getValue(theme)

    /** Règle déchiffrable : tous les graphèmes et lettres muettes du mot appartiennent à une étape ≤ [unlockedStep]. Hors des étapes : voir [Reading]. */
    fun isDecodableAt(entry: WordEntry, unlockedStep: Int): Boolean = entry.step <= unlockedStep && entry.graphemes.all { (Progression.graphemeStep(it) ?: NEVER) <= unlockedStep }

    private const val NEVER = Int.MAX_VALUE
}
