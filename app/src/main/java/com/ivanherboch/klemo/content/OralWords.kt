package com.ivanherboch.klemo.content

/**
 * Mots des jeux d'oreille : on les entend et on voit leur image entière, jamais leur écriture.
 *
 * Choisis comme en classe : des mots que tout enfant de 4 ans connaît, dits sans article (« un » ajouterait une syllabe),
 * et jamais terminés par un « e » muet, que l'on prononce dans le sud et pas dans le nord : « girafe » y a deux ou trois syllabes.
 */
object OralWords {
    /** Nombre de syllabes → mots. */
    val byCount: Map<Int, List<String>> = mapOf(
        1 to listOf("chat", "chou", "nez", "pain", "lit", "main", "dent", "bol", "bus", "ours", "roi", "chien", "sac", "train"),
        2 to listOf(
            "papa", "velo", "moto", "bebe", "lapin", "mouton", "chapeau", "bateau", "gateau", "maman",
            "camion", "avion", "sapin", "soleil", "poisson", "maison",
        ),
        3 to listOf("canape", "pantalon", "pyjama", "papillon", "salami"),
    )

    val maxCount: Int = byCount.keys.max()

    private val counts: Map<String, Int> = byCount.flatMap { (count, ids) -> ids.map { it to count } }.toMap()

    val all: List<String> = counts.keys.toList()

    fun count(wordId: String): Int = counts.getValue(wordId)

    /** Ce que la voix dit pour chaque syllabe, telle qu'on l'entend dans le mot entier. */
    fun syllables(wordId: String): List<String> = heard[wordId] ?: WordCatalog.byId.getValue(wordId).syllables.map { tile ->
        when (val audio = WordTileAudio.of(wordId, tile)) {
            is TileAudio.Clip -> Progression.graphemeById.getValue(audio.graphemeId).spoken
            is TileAudio.Tts -> audio.spoken
        }
    }

    /** Mots que l'on coupe autrement à l'oreille qu'à l'écrit : on écrit pa-pil-lon, on entend « pa, pi, yon ». */
    private val heard: Map<String, List<String>> = mapOf("papillon" to listOf("pas", "pie", "yon"))
}
