package com.ivanherboch.klemo.content

/**
 * Combien de temps dure une séance du bouton vert, et combien de jeux elle compte. Les durées viennent des phrases enregistrées, mises bout à bout avec le geste de l'enfant :
 * une douzaine de secondes par jeu chez les petits, un peu plus quand il faut lire ou calculer. `DureeDesSeancesTest` vérifie que [minutes] dit vrai.
 * [stored] : ce qui s'enregistre, en minutes ; une version plus ancienne sait le lire. [games] : les jeux, petites leçons non comprises. [themed] : ceux d'une séance d'un seul thème.
 */
enum class SessionLength(val label: String, val stored: Int, val minutes: Int, val games: Int, val themed: Int) {
    /** En petite et en moyenne section, il n'y en a qu'une. */
    YOUNG("Courte", 5, 3, 14, 6),
    SHORT("Courte", 7, 4, 16, 8),
    USUAL("Normale", 10, 6, 26, 12),
    ;

    companion object {
        /** Ce que les parents peuvent choisir dans cette classe. */
        fun of(level: SchoolLevel): List<SessionLength> = if (level <= SchoolLevel.MOYENNE) listOf(YOUNG) else listOf(SHORT, USUAL)

        /** Jusqu'à la 0.54, on choisissait 5, 7 ou 10 minutes : tout ce qui est au-dessus de 7 est une séance normale. */
        fun of(level: SchoolLevel, sessionMinutes: Int): SessionLength = of(level).let { all -> all.lastOrNull { it.stored <= sessionMinutes } ?: all.first() }
    }
}
