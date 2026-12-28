package com.ivanherboch.klemo.ui

import androidx.annotation.DrawableRes
import com.ivanherboch.klemo.R
import com.ivanherboch.klemo.content.Emotion
import com.ivanherboch.klemo.content.Face
import com.ivanherboch.klemo.content.Hue
import com.ivanherboch.klemo.content.Landscape
import com.ivanherboch.klemo.content.LongThing
import com.ivanherboch.klemo.content.Moment
import com.ivanherboch.klemo.content.Place
import com.ivanherboch.klemo.content.PlantPart
import com.ivanherboch.klemo.content.Sketch
import com.ivanherboch.klemo.content.Sounding
import com.ivanherboch.klemo.content.Tale

// Quelle image montre quoi. Toutes sont modelées en 3D dans l'atelier (`scripts/dessins`), une par objet, sur fond transparent.

/** L'image d'un dessin ; nulle pour un signe tout simple, dessiné au trait : voir [sign]. */
@get:DrawableRes
internal val Sketch.image: Int?
    get() = when (this) {
        // Un mot, plusieurs sens
        Sketch.MIRROR -> R.drawable.dessin_mirror
        Sketch.ICE_CREAM -> R.drawable.dessin_ice_cream
        Sketch.PAPER_SHEET -> R.drawable.dessin_paper_sheet
        Sketch.MOUSE -> R.drawable.dessin_mouse
        Sketch.COMPUTER_MOUSE -> R.drawable.dessin_computer_mouse
        Sketch.COIN -> R.drawable.dessin_coin
        Sketch.PUZZLE_PIECE -> R.drawable.dessin_puzzle_piece
        Sketch.MEAL -> R.drawable.dessin_meal
        Sketch.ROPE -> R.drawable.dessin_rope
        Sketch.PLANT_POT -> R.drawable.dessin_plant_pot
        // Contraires
        Sketch.GLASS_FULL -> R.drawable.dessin_glass_full
        Sketch.GLASS_EMPTY -> R.drawable.dessin_glass_empty
        Sketch.DOOR_OPEN -> R.drawable.dessin_door_open
        Sketch.DOOR_SHUT -> R.drawable.dessin_door_shut
        Sketch.LAMP_ON -> R.drawable.dessin_lamp_on
        Sketch.LAMP_OFF -> R.drawable.dessin_lamp_off
        Sketch.SHIRT_CLEAN -> R.drawable.dessin_shirt_clean
        Sketch.SHIRT_DIRTY -> R.drawable.dessin_shirt_dirty
        // Personnages
        Sketch.WOLF -> R.drawable.dessin_wolf
        Sketch.FOX -> R.drawable.dessin_fox
        Sketch.PRINCESS -> R.drawable.dessin_princess
        Sketch.WITCH -> R.drawable.dessin_witch
        Sketch.FAIRY -> R.drawable.dessin_fairy
        Sketch.OGRE -> R.drawable.dessin_ogre
        Sketch.DRAGON -> R.drawable.dessin_dragon
        // Bruits
        Sketch.LOUD -> R.drawable.dessin_loud
        Sketch.SOFT -> R.drawable.dessin_soft
        Sketch.HIGH -> R.drawable.dessin_high
        Sketch.LOW -> R.drawable.dessin_low
        Sketch.QUICK -> R.drawable.dessin_quick
        Sketch.SLOW -> R.drawable.dessin_slow
        Sketch.BRIEF -> R.drawable.dessin_brief
        Sketch.HELD -> R.drawable.dessin_held
        // Écrits
        Sketch.RECIPE -> R.drawable.dessin_recipe
        Sketch.LETTER -> R.drawable.dessin_letter
        Sketch.MENU -> R.drawable.dessin_menu
        Sketch.POSTER -> R.drawable.dessin_poster
        Sketch.SHOPPING_LIST -> R.drawable.dessin_shopping_list
        Sketch.SONG_SHEET -> R.drawable.dessin_song_sheet
        Sketch.ANTHEM -> R.drawable.dessin_anthem
        Sketch.CALENDAR -> R.drawable.dessin_calendar
        Sketch.NEWSPAPER -> R.drawable.dessin_newspaper
        Sketch.ENCYCLOPEDIA -> R.drawable.dessin_encyclopedia
        Sketch.STORY_BOOK -> R.drawable.dessin_story_book
        // Durées et passé
        Sketch.HOURGLASS -> R.drawable.dessin_hourglass
        Sketch.WATCH -> R.drawable.dessin_watch
        Sketch.ALARM_CLOCK -> R.drawable.dessin_alarm_clock
        Sketch.CARRIAGE -> R.drawable.dessin_carriage
        Sketch.OLD_PHONE -> R.drawable.dessin_old_phone
        Sketch.SMARTPHONE -> R.drawable.dessin_smartphone
        Sketch.OIL_LAMP -> R.drawable.dessin_oil_lamp
        Sketch.QUILL -> R.drawable.dessin_quill
        Sketch.CASTLE -> R.drawable.dessin_castle
        Sketch.DINOSAUR -> R.drawable.dessin_dinosaur
        // Quartier
        Sketch.TOWN_HALL -> R.drawable.dessin_town_hall
        Sketch.SCHOOL -> R.drawable.dessin_school
        Sketch.CANTEEN -> R.drawable.dessin_canteen
        Sketch.TOILET -> R.drawable.dessin_toilet
        Sketch.SKIN -> R.drawable.dessin_skin
        Sketch.HOSPITAL -> R.drawable.dessin_hospital
        Sketch.PHARMACY -> R.drawable.dessin_pharmacy
        Sketch.BAKERY -> R.drawable.dessin_bakery
        Sketch.LIBRARY -> R.drawable.dessin_library
        Sketch.POST_OFFICE -> R.drawable.dessin_post_office
        Sketch.FIRE_STATION -> R.drawable.dessin_fire_station
        Sketch.POOL -> R.drawable.dessin_pool
        Sketch.RED_LIGHT -> R.drawable.dessin_red_light
        Sketch.GREEN_LIGHT -> R.drawable.dessin_green_light
        Sketch.CROSSWALK -> R.drawable.dessin_crosswalk
        // Vu d'en haut
        Sketch.TABLE_FROM_ABOVE -> R.drawable.dessin_table_from_above
        Sketch.BED_FROM_ABOVE -> R.drawable.dessin_bed_from_above
        Sketch.CHAIR_FROM_ABOVE -> R.drawable.dessin_chair_from_above
        Sketch.CAR_FROM_ABOVE -> R.drawable.dessin_car_from_above
        Sketch.HOUSE_FROM_ABOVE -> R.drawable.dessin_house_from_above
        Sketch.COMPASS -> R.drawable.dessin_compass
        // Animaux
        Sketch.PUPPY -> R.drawable.dessin_puppy
        Sketch.KITTEN -> R.drawable.dessin_kitten
        Sketch.CHICK -> R.drawable.dessin_chick
        Sketch.CALF -> R.drawable.dessin_calf
        Sketch.LAMB -> R.drawable.dessin_lamb
        Sketch.PIGLET -> R.drawable.dessin_piglet
        Sketch.ROOSTER -> R.drawable.dessin_rooster
        Sketch.RAM -> R.drawable.dessin_ram
        Sketch.SNAKE -> R.drawable.dessin_snake
        Sketch.SNAIL -> R.drawable.dessin_snail
        Sketch.BEE -> R.drawable.dessin_bee
        Sketch.NEST -> R.drawable.dessin_nest
        Sketch.HIVE -> R.drawable.dessin_hive
        Sketch.KENNEL -> R.drawable.dessin_kennel
        Sketch.CATERPILLAR -> R.drawable.dessin_caterpillar
        Sketch.CHRYSALIS -> R.drawable.dessin_chrysalis
        // Aliments et matières premières
        Sketch.EGG -> R.drawable.dessin_egg
        Sketch.MILK -> R.drawable.dessin_milk
        Sketch.MEAT -> R.drawable.dessin_meat
        Sketch.CARROT -> R.drawable.dessin_carrot
        Sketch.HONEY -> R.drawable.dessin_honey
        Sketch.BUTTER -> R.drawable.dessin_butter
        Sketch.SALT -> R.drawable.dessin_salt
        Sketch.WHEAT -> R.drawable.dessin_wheat
        Sketch.LOG -> R.drawable.dessin_log
        Sketch.WOOL -> R.drawable.dessin_wool
        Sketch.DOUGH -> R.drawable.dessin_dough
        Sketch.INGREDIENTS -> R.drawable.dessin_ingredients
        // Matières et expériences
        Sketch.NAIL -> R.drawable.dessin_nail
        Sketch.MAGNET -> R.drawable.dessin_magnet
        Sketch.SPOON -> R.drawable.dessin_spoon
        Sketch.KEY -> R.drawable.dessin_key
        Sketch.CORK -> R.drawable.dessin_cork
        Sketch.SUGAR -> R.drawable.dessin_sugar
        Sketch.WINDOW -> R.drawable.dessin_window
        Sketch.BALLOON -> R.drawable.dessin_balloon
        Sketch.PINWHEEL -> R.drawable.dessin_pinwheel
        Sketch.ICE_CUBE -> R.drawable.dessin_ice_cube
        Sketch.PUDDLE -> R.drawable.dessin_puddle
        Sketch.RAIN -> R.drawable.dessin_rain
        Sketch.GLACIER -> R.drawable.dessin_glacier
        // Environnement
        Sketch.PLASTIC_BOTTLE -> R.drawable.dessin_plastic_bottle
        Sketch.JAR -> R.drawable.dessin_jar
        Sketch.CARTON -> R.drawable.dessin_carton
        Sketch.PEEL -> R.drawable.dessin_peel
        Sketch.TAP_ON -> R.drawable.dessin_tap_on
        Sketch.TAP_OFF -> R.drawable.dessin_tap_off
        Sketch.LITTER -> R.drawable.dessin_litter
        Sketch.BIN -> R.drawable.dessin_bin
        // Outils
        Sketch.SCISSORS -> R.drawable.dessin_scissors
        Sketch.HAMMER -> R.drawable.dessin_hammer
        Sketch.BROOM -> R.drawable.dessin_broom
        Sketch.SPONGE -> R.drawable.dessin_sponge
        Sketch.WATERING_CAN -> R.drawable.dessin_watering_can
        Sketch.SHOVEL -> R.drawable.dessin_shovel
        Sketch.PAINTBRUSH -> R.drawable.dessin_paintbrush
        // Dangers
        Sketch.MEDICINE -> R.drawable.dessin_medicine
        Sketch.KNIFE -> R.drawable.dessin_knife
        Sketch.MATCHES -> R.drawable.dessin_matches
        Sketch.SOCKET -> R.drawable.dessin_socket
        Sketch.EMERGENCY_CALL -> R.drawable.dessin_emergency_call
        // Vivre ensemble
        Sketch.RAISED_HAND -> R.drawable.dessin_raised_hand
        // La Terre et le corps
        Sketch.EARTH -> R.drawable.dessin_earth
        Sketch.EYES -> R.drawable.dessin_two_eyes
        // Objets qui ont la forme d'un solide, puis les solides eux-mêmes, au CP
        Sketch.DIE -> R.drawable.dessin_die
        Sketch.GIFT -> R.drawable.dessin_gift
        Sketch.CAN -> R.drawable.dessin_can
        Sketch.PARTY_HAT -> R.drawable.dessin_party_hat
        Sketch.BRICK -> R.drawable.dessin_brick
        Sketch.PYRAMID -> R.drawable.dessin_pyramid
        Sketch.SOLID_CUBE -> R.drawable.dessin_solid_cube
        Sketch.SOLID_SPHERE -> R.drawable.dessin_solid_sphere
        Sketch.SOLID_CYLINDER -> R.drawable.dessin_solid_cylinder
        Sketch.SOLID_CONE -> R.drawable.dessin_solid_cone
        Sketch.SOLID_BOX -> R.drawable.dessin_solid_box
        Sketch.POISON_SIGN, Sketch.FIRE_SIGN, Sketch.SHOCK_SIGN, Sketch.YES, Sketch.NO -> null
    }

@get:DrawableRes
internal val Moment.image: Int
    get() = when (this) {
        Moment.DAY -> R.drawable.dessin_scene_day
        Moment.NIGHT -> R.drawable.dessin_scene_night
        Moment.MORNING -> R.drawable.dessin_scene_morning
        Moment.NOON -> R.drawable.dessin_scene_noon
        Moment.EVENING -> R.drawable.dessin_scene_evening
        Moment.SPRING -> R.drawable.dessin_scene_spring
        Moment.SUMMER -> R.drawable.dessin_scene_summer
        Moment.AUTUMN -> R.drawable.dessin_scene_autumn
        Moment.WINTER -> R.drawable.dessin_scene_winter
    }

@get:DrawableRes
internal val Landscape.image: Int
    get() = when (this) {
        Landscape.SEA -> R.drawable.dessin_land_sea
        Landscape.MOUNTAIN -> R.drawable.dessin_land_mountain
        Landscape.COUNTRY -> R.drawable.dessin_land_country
        Landscape.CITY -> R.drawable.dessin_land_city
    }

/** La balle à cet endroit. */
@get:DrawableRes
internal val Place.image: Int
    get() = when (this) {
        Place.ON -> R.drawable.dessin_ball_on
        Place.UNDER -> R.drawable.dessin_ball_under
        Place.BESIDE -> R.drawable.dessin_ball_beside
        Place.IN -> R.drawable.dessin_ball_in
        Place.IN_FRONT -> R.drawable.dessin_ball_front
        Place.BEHIND -> R.drawable.dessin_ball_behind
        Place.LEFT -> R.drawable.dessin_ball_left
        Place.RIGHT -> R.drawable.dessin_ball_right
        Place.HIGH -> R.drawable.dessin_ball_high
        Place.LOW -> R.drawable.dessin_ball_low
        Place.NEAR -> R.drawable.dessin_ball_near
        Place.FAR -> R.drawable.dessin_ball_far
        Place.BETWEEN -> R.drawable.dessin_ball_between
        Place.OUTSIDE -> R.drawable.dessin_ball_outside
    }

/** La fleur ou l'arbre, où seule cette partie est en couleurs. */
@get:DrawableRes
internal val PlantPart.image: Int
    get() = when (this) {
        PlantPart.ROOT -> R.drawable.dessin_plant_0
        PlantPart.STEM -> R.drawable.dessin_plant_1
        PlantPart.LEAF -> R.drawable.dessin_plant_2
        PlantPart.FLOWER -> R.drawable.dessin_plant_3
        PlantPart.TRUNK -> R.drawable.dessin_tree_part_0
        PlantPart.BRANCHES -> R.drawable.dessin_tree_part_1
        PlantPart.FOLIAGE -> R.drawable.dessin_tree_part_2
    }

/** Le même visage partout : seuls les yeux, les sourcils et la bouche disent l'émotion. */
@get:DrawableRes
private val Face.Mood.image: Int
    get() = when (emotion) {
        Emotion.JOY -> if (ofGirl) R.drawable.dessin_mood_girl_joy else R.drawable.dessin_mood_joy
        Emotion.SADNESS -> if (ofGirl) R.drawable.dessin_mood_girl_sadness else R.drawable.dessin_mood_sadness
        Emotion.ANGER -> if (ofGirl) R.drawable.dessin_mood_girl_anger else R.drawable.dessin_mood_anger
        Emotion.FEAR -> R.drawable.dessin_mood_fear
        Emotion.SURPRISE -> R.drawable.dessin_mood_surprise
        Emotion.DISGUST -> R.drawable.dessin_mood_disgust
    }

/** Ce qui fait ce bruit. */
@get:DrawableRes
internal val Sounding.image: Int
    get() = when (this) {
        Sounding.DRUM -> R.drawable.dessin_drum
        Sounding.BELL -> R.drawable.dessin_handbell
        Sounding.MARACAS -> R.drawable.dessin_maracas
        Sounding.XYLOPHONE -> R.drawable.dessin_xylophone
        Sounding.CLOCK -> R.drawable.dessin_wall_clock
        Sounding.WOOD_BLOCK -> R.drawable.dessin_wood_block
        Sounding.FLUTE -> R.drawable.dessin_recorder
        Sounding.TRUMPET -> R.drawable.dessin_trumpet
    }

@get:DrawableRes
internal val Hue.scarf: Int
    get() = when (this) {
        Hue.RED -> R.drawable.longueur_scarf_red
        Hue.BLUE -> R.drawable.longueur_scarf_blue
        Hue.YELLOW -> R.drawable.longueur_scarf_yellow
        Hue.GREEN -> R.drawable.longueur_scarf_green
    }

@get:DrawableRes
internal val Hue.caterpillarHead: Int
    get() = when (this) {
        Hue.RED -> R.drawable.longueur_head_red
        Hue.BLUE -> R.drawable.longueur_head_blue
        Hue.YELLOW -> R.drawable.longueur_head_yellow
        Hue.GREEN -> R.drawable.longueur_head_green
    }

@get:DrawableRes
internal val Hue.caterpillarRing: Int
    get() = when (this) {
        Hue.RED -> R.drawable.longueur_ring_red
        Hue.BLUE -> R.drawable.longueur_ring_blue
        Hue.YELLOW -> R.drawable.longueur_ring_yellow
        Hue.GREEN -> R.drawable.longueur_ring_green
    }

/** Les images de cette chose de couleur [hue] ; vide si elle est tracée par le code. */
internal fun LongThing.images(hue: Hue): List<Int> = when (this) {
    LongThing.PENCIL, LongThing.RIBBON -> emptyList()
    LongThing.SCARF -> listOf(hue.scarf)
    LongThing.CATERPILLAR -> listOf(hue.caterpillarHead, hue.caterpillarRing, R.drawable.longueur_ring_cream)
}

/** Les trois images d'une histoire dessinée pour elle ; vide si elle en emprunte ailleurs ([Tale.pictures]). */
private val Tale.images: List<Int>
    get() = when (this) {
        Tale.BATH -> listOf(R.drawable.dessin_bath_0, R.drawable.dessin_bath_1, R.drawable.dessin_bath_2)
        Tale.FLOWER -> listOf(R.drawable.dessin_flower_0, R.drawable.dessin_flower_1, R.drawable.dessin_flower_2)
        Tale.APPLE -> listOf(R.drawable.dessin_apple_0, R.drawable.dessin_apple_1, R.drawable.dessin_apple_2)
        Tale.CANDLE -> listOf(R.drawable.dessin_candle_0, R.drawable.dessin_candle_1, R.drawable.dessin_candle_2)
        Tale.SNOWMAN -> listOf(R.drawable.dessin_snowman_0, R.drawable.dessin_snowman_1, R.drawable.dessin_snowman_2)
        Tale.DAY, Tale.BUTTERFLY, Tale.HEN, Tale.GROWING_UP, Tale.GROWING_OLD, Tale.BREAD, Tale.BOOK, Tale.SWEATER, Tale.CAKE -> emptyList()
    }

/** L'image d'une carte ; nulle si elle se dessine, s'écrit ou montre une photo. */
@get:DrawableRes
internal val Face.image: Int?
    get() = when (this) {
        is Face.Drawing -> sketch.image
        is Face.Step -> tale.images.getOrNull(rank) ?: tale.pictures.getOrNull(rank)?.image
        is Face.Framed -> image.image
        is Face.Scene -> moment.image
        is Face.Land -> landscape.image
        is Face.BallAt -> place.image
        is Face.Plant -> part.image
        is Face.Mood -> image
        is Face.Instrument -> kind.image
        is Face.HiddenBox -> if (cup) R.drawable.dessin_cup else R.drawable.dessin_carton_closed
        is Face.JointAt -> R.drawable.dessin_boy
        Face.Ball -> R.drawable.dessin_ball
        Face.NoiseBox -> R.drawable.dessin_noise_box
        else -> null
    }

/** Tout ce qu'une carte dessine et qu'on peut lire d'avance. */
internal val Face.images: List<Int>
    get() = when (this) {
        is Face.Pencil -> kind.images(color)
        is Face.PencilRow -> pencils.flatMap { it.images }
        else -> listOfNotNull(image)
    }
