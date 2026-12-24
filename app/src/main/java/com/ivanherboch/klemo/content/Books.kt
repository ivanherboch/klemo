package com.ivanherboch.klemo.content

/** Une question sur un album : la bonne réponse est l'une de ses pages. */
class BookQuestion(val asked: String, val page: Int, val answer: String)

/**
 * Les petits albums de Léo : trois pages dessinées, que Léo raconte et que l'enfant tourne lui-même.
 * Ils racontent ce que vit un enfant de trois ans : le bain, le coucher, le goûter, la pluie.
 */
enum class Book(val title: String, val told: List<String>, val questions: List<BookQuestion>) {
    BATH(
        "Léo prend son bain.",
        listOf(
            "Léo a joué dehors. Oh ! Il est tout sale !",
            "Vite, dans le bain ! Il y a de la mousse, et un petit canard.",
            "Voilà, Léo est tout propre. Il s'enroule dans sa serviette.",
        ),
        listOf(
            BookQuestion("Où est-ce que Léo est tout sale ?", 0, "Ici, Léo est tout sale : il a joué dehors."),
            BookQuestion("Où est-ce que Léo prend son bain ?", 1, "Ici, Léo prend son bain, avec un petit canard."),
        ),
    ),
    BEDTIME(
        "Léo va au lit.",
        listOf(
            "C'est le soir. Léo met son pyjama.",
            "Il se brosse les dents, en haut et en bas.",
            "Léo se couche avec son doudou. Bonne nuit, Léo !",
        ),
        listOf(
            BookQuestion("Où est-ce que Léo dort ?", 2, "Ici, Léo dort avec son doudou."),
            BookQuestion("Où est-ce que Léo se brosse les dents ?", 1, "Ici, Léo se brosse les dents."),
        ),
    ),
    SNACK(
        "Le goûter de Léo.",
        listOf(
            "Léo a faim. Sur la table, il y a une belle pomme.",
            "Miam ! Léo croque la pomme.",
            "La pomme est finie. Léo met le trognon à la poubelle.",
        ),
        listOf(
            BookQuestion("Où est-ce que Léo croque la pomme ?", 1, "Ici, Léo croque la pomme."),
            BookQuestion("Où est-ce que la pomme est finie ?", 2, "Ici, la pomme est finie : il reste le trognon."),
        ),
    ),
    RAIN(
        "Léo et la pluie.",
        listOf(
            "Il pleut. Léo regarde la pluie par la fenêtre.",
            "Il met ses bottes, et il prend son parapluie.",
            "Plouf ! Léo saute dans une grande flaque.",
        ),
        listOf(
            BookQuestion("Où est-ce que Léo saute dans la flaque ?", 2, "Ici, Léo saute dans une grande flaque. Plouf !"),
            BookQuestion("Où est-ce que Léo a un parapluie ?", 1, "Ici, Léo a pris son parapluie."),
        ),
    ),
    ;

    val pages: Int get() = told.size
}
