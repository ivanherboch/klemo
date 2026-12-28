package com.ivanherboch.klemo.content

/**
 * Ce qui n'a pas de photo dans Klémo, et que l'application dessine elle-même (`ui/SketchArt.kt`), comme un jouet.
 * [spoken] : son nom, tel que Léo le dit quand il présente la carte.
 */
enum class Sketch(val spoken: String) {
    // Un mot, plusieurs sens
    MIRROR("un miroir"),
    ICE_CREAM("une glace à manger"),
    PAPER_SHEET("une feuille de papier"),
    MOUSE("une souris"),
    COMPUTER_MOUSE("une souris d'ordinateur"),
    COIN("une pièce de monnaie"),
    PUZZLE_PIECE("une pièce de puzzle"),
    MEAL("une grande assiette pleine"),
    ROPE("une corde"),
    PLANT_POT("une plante en pot"),

    // Contraires
    GLASS_FULL("un verre plein"),
    GLASS_EMPTY("un verre vide"),
    DOOR_OPEN("une porte ouverte"),
    DOOR_SHUT("une porte fermée"),
    LAMP_ON("une lampe allumée"),
    LAMP_OFF("une lampe éteinte"),
    SHIRT_CLEAN("un maillot propre"),
    SHIRT_DIRTY("un maillot sale"),

    // Personnages
    WOLF("le loup"),
    FOX("le renard"),
    PRINCESS("la princesse"),
    WITCH("la sorcière"),
    FAIRY("la fée"),
    OGRE("l'ogre"),
    DRAGON("le dragon"),

    // Bruits
    LOUD("fort"),
    SOFT("doux"),
    HIGH("aigu"),
    LOW("grave"),
    QUICK("rapide"),
    SLOW("lent"),
    BRIEF("court"),
    HELD("long"),

    // Écrits
    RECIPE("une recette"),
    LETTER("une lettre"),
    MENU("un menu"),
    POSTER("une affiche"),
    SHOPPING_LIST("une liste de courses"),
    SONG_SHEET("une chanson"),
    ANTHEM("La Marseillaise"),
    CALENDAR("un calendrier"),
    NEWSPAPER("un journal"),
    ENCYCLOPEDIA("un livre sur les animaux"),
    STORY_BOOK("un livre d'histoires"),

    // Durées et passé
    HOURGLASS("un sablier"),
    WATCH("une montre"),
    ALARM_CLOCK("un réveil"),
    CARRIAGE("un carrosse"),
    OLD_PHONE("un vieux téléphone"),
    SMARTPHONE("un téléphone d'aujourd'hui"),
    OIL_LAMP("une lampe à huile"),
    QUILL("une plume et son encrier"),
    CASTLE("un château fort"),
    DINOSAUR("un dinosaure"),

    // Quartier
    TOWN_HALL("la mairie"),
    SCHOOL("l'école"),
    CANTEEN("la cantine"),
    TOILET("les toilettes"),
    HOSPITAL("l'hôpital"),
    PHARMACY("la pharmacie"),
    BAKERY("la boulangerie"),
    LIBRARY("la bibliothèque"),
    POST_OFFICE("la poste"),
    FIRE_STATION("la caserne des pompiers"),
    POOL("la piscine"),
    RED_LIGHT("le feu rouge"),
    GREEN_LIGHT("le feu vert"),
    CROSSWALK("le passage piéton"),

    // Vu d'en haut
    TABLE_FROM_ABOVE("une table vue d'en haut"),
    BED_FROM_ABOVE("un lit vu d'en haut"),
    CHAIR_FROM_ABOVE("une chaise vue d'en haut"),
    CAR_FROM_ABOVE("une voiture vue d'en haut"),
    HOUSE_FROM_ABOVE("une maison vue d'en haut"),
    COMPASS("une boussole"),

    // Animaux
    PUPPY("le chiot"),
    KITTEN("le chaton"),
    CHICK("le poussin"),
    CALF("le veau"),
    LAMB("l'agneau"),
    PIGLET("le porcelet"),
    ROOSTER("le coq"),
    RAM("le bélier"),
    SNAKE("le serpent"),
    SNAIL("l'escargot"),
    BEE("l'abeille"),
    NEST("le nid"),
    HIVE("la ruche"),
    KENNEL("la niche"),
    CATERPILLAR("la chenille"),
    CHRYSALIS("la chrysalide"),

    // Aliments et matières premières
    EGG("un œuf"),
    MILK("du lait"),
    MEAT("de la viande"),
    CARROT("une carotte"),
    HONEY("du miel"),
    BUTTER("du beurre"),
    SALT("du sel"),
    WHEAT("du blé"),
    LOG("du bois"),
    WOOL("une pelote de laine"),
    DOUGH("de la pâte"),
    INGREDIENTS("des œufs, de la farine et du beurre"),

    // Matières et expériences
    NAIL("un clou"),
    MAGNET("un aimant"),
    SPOON("une cuillère"),
    KEY("une clé"),
    CORK("un bouchon de liège"),
    SUGAR("un sucre"),
    WINDOW("une vitre"),
    BALLOON("un ballon gonflé"),
    PINWHEEL("un moulin à vent"),
    ICE_CUBE("un glaçon"),
    PUDDLE("une flaque d'eau"),
    RAIN("la pluie"),
    GLACIER("un glacier"),

    // Environnement
    PLASTIC_BOTTLE("une bouteille en plastique"),
    JAR("un bocal en verre"),
    CARTON("une boîte en carton"),
    PEEL("une peau de banane"),
    TAP_ON("un robinet ouvert"),
    TAP_OFF("un robinet fermé"),
    LITTER("des papiers par terre"),
    BIN("une poubelle"),

    // Outils
    SCISSORS("des ciseaux"),
    HAMMER("un marteau"),
    BROOM("un balai"),
    SPONGE("une éponge"),
    WATERING_CAN("un arrosoir"),
    SHOVEL("une pelle"),
    PAINTBRUSH("un pinceau"),

    // Dangers
    POISON_SIGN("le dessin de la tête de mort"),
    FIRE_SIGN("le dessin de la flamme"),
    SHOCK_SIGN("le dessin de l'éclair"),
    MEDICINE("des médicaments"),
    KNIFE("un couteau pointu"),
    MATCHES("des allumettes"),
    SOCKET("une prise électrique"),
    EMERGENCY_CALL("un téléphone qui appelle le 112"),

    // Vivre ensemble
    YES("oui"),
    NO("non"),
    RAISED_HAND("une main levée"),

    // La Terre et le corps
    SKIN("la peau"),
    EARTH("la Terre"),
    EYES("les yeux"),

    // Objets qui ont la forme d'un solide, puis les solides eux-mêmes, au CP
    DIE("un dé"),
    GIFT("un cadeau"),
    CAN("une boîte de conserve"),
    PARTY_HAT("un chapeau pointu"),
    BRICK("une brique"),
    PYRAMID("une pyramide"),
    SOLID_CUBE("un cube"),
    SOLID_SPHERE("une boule"),
    SOLID_CYLINDER("un cylindre"),
    SOLID_CONE("un cône"),
    SOLID_BOX("un pavé"),
}
