package com.ivanherboch.klemo.feature.drawinglab

import android.content.res.Resources
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.R
import com.ivanherboch.klemo.content.Book
import com.ivanherboch.klemo.content.Continent
import com.ivanherboch.klemo.content.Country
import com.ivanherboch.klemo.content.Emotion
import com.ivanherboch.klemo.content.Face
import com.ivanherboch.klemo.content.Furniture
import com.ivanherboch.klemo.content.Heat
import com.ivanherboch.klemo.content.Joint
import com.ivanherboch.klemo.content.Landscape
import com.ivanherboch.klemo.content.MapSpot
import com.ivanherboch.klemo.content.Moment
import com.ivanherboch.klemo.content.Noise
import com.ivanherboch.klemo.content.PICTURE_RES
import com.ivanherboch.klemo.content.PROFILE_PICTURES
import com.ivanherboch.klemo.content.Place
import com.ivanherboch.klemo.content.PlantPart
import com.ivanherboch.klemo.content.ROOM_RES
import com.ivanherboch.klemo.content.Sketch
import com.ivanherboch.klemo.content.Sounding
import com.ivanherboch.klemo.content.Tale
import com.ivanherboch.klemo.content.ThemeId
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.feature.home.ImagierArt
import com.ivanherboch.klemo.ui.Avatar
import com.ivanherboch.klemo.ui.BedsideLamp
import com.ivanherboch.klemo.ui.CubesArt
import com.ivanherboch.klemo.ui.DrumArt
import com.ivanherboch.klemo.ui.EarArt
import com.ivanherboch.klemo.ui.FaceArt
import com.ivanherboch.klemo.ui.FinishedBoard
import com.ivanherboch.klemo.ui.LEO_FEET
import com.ivanherboch.klemo.ui.Land
import com.ivanherboch.klemo.ui.LandView
import com.ivanherboch.klemo.ui.LeoInBed
import com.ivanherboch.klemo.ui.LeoPiece
import com.ivanherboch.klemo.ui.MUSIC_NOTES
import com.ivanherboch.klemo.ui.MoonAfterSunset
import com.ivanherboch.klemo.ui.MoonPath
import com.ivanherboch.klemo.ui.NightBlue
import com.ivanherboch.klemo.ui.NumbersArt
import com.ivanherboch.klemo.ui.Outside
import com.ivanherboch.klemo.ui.PLUSH_FRAMES
import com.ivanherboch.klemo.ui.PLUSH_WINDS
import com.ivanherboch.klemo.ui.Performance
import com.ivanherboch.klemo.ui.Picture
import com.ivanherboch.klemo.ui.PlushArrow
import com.ivanherboch.klemo.ui.PuzzleArt
import com.ivanherboch.klemo.ui.ROOM_COLORS
import com.ivanherboch.klemo.ui.Render
import com.ivanherboch.klemo.ui.Renders
import com.ivanherboch.klemo.ui.Scenery
import com.ivanherboch.klemo.ui.SlateArt
import com.ivanherboch.klemo.ui.SlateBoard
import com.ivanherboch.klemo.ui.SunThenMoon
import com.ivanherboch.klemo.ui.ToyBoxArt
import com.ivanherboch.klemo.ui.WINDOW_RATIO
import com.ivanherboch.klemo.ui.World
import com.ivanherboch.klemo.ui.drawLeo
import com.ivanherboch.klemo.ui.drawPaw
import com.ivanherboch.klemo.ui.image
import com.ivanherboch.klemo.ui.land
import com.ivanherboch.klemo.ui.landOf
import com.ivanherboch.klemo.ui.landscapeOf
import com.ivanherboch.klemo.ui.mouthOf
import com.ivanherboch.klemo.ui.preparePhoto
import com.ivanherboch.klemo.ui.preparePlush
import com.ivanherboch.klemo.ui.rememberCalmTime
import com.ivanherboch.klemo.ui.wideMouth
import com.ivanherboch.klemo.voice.LipShape

/**
 * Tout ce qui se voit dans Klémo, une fois chacun : les photos, les dessins des cartes, les scènes, les plateaux, Léo et ses décors. Chaque image de l'application
 * est dans l'un d'eux. Les identifiants sont enregistrés avec les avis : ils ne changent jamais.
 */
class DrawingCatalog private constructor(private val printOf: (Int) -> Int) {
    private val drawings = mutableListOf<Drawing>()

    companion object {
        /** [printOf] : l'empreinte d'une image, voir [fingerprint]. */
        fun of(printOf: (Int) -> Int): List<Drawing> = DrawingCatalog(printOf).run {
            words()
            things()
            scenes()
            games()
            drawings
        }
    }

    /** [take] : à augmenter quand on refait un dessin tracé par le code ; une image refaite se remarque toute seule. */
    private fun add(
        id: String,
        page: DrawingPage,
        names: List<String>,
        about: String? = null,
        files: List<Int> = emptyList(),
        take: Int = 0,
        prepare: (Resources) -> Unit = {},
        art: @Composable (Modifier, Boolean) -> Unit,
    ) {
        drawings += Drawing(id, page, names, about, files, files.fold(take) { sum, file -> sum * 31 + printOf(file) }, prepare, art)
    }

    private fun card(id: String, page: DrawingPage, name: String, face: Face, about: String? = null, files: List<Int> = listOfNotNull(face.image)) =
        add(id, page, listOf(name), about, files, prepare = { files.forEach(Renders::drawing) }) { modifier, _ -> FaceArt(face, modifier) }

    // ---- Mots ----

    private fun words() {
        for ((key, words) in WordCatalog.everyWord.groupBy { it.pictureKey }) {
            val photo = PICTURE_RES[key] ?: continue
            add(key, DrawingPage.WORDS, words.map { it.written }.distinct(), files = listOf(photo), prepare = { preparePhoto(it, photo) }) { modifier, _ -> Picture(photo, modifier) }
        }
    }

    // ---- Objets ----

    private fun things() {
        for (sketch in Sketch.entries) card("objet_${sketch.name.lowercase()}", DrawingPage.THINGS, sketch.spoken, Face.Drawing(sketch))
        for (kind in Sounding.entries) card("son_${kind.name.lowercase()}", DrawingPage.THINGS, INSTRUMENTS.getValue(kind), Face.Instrument(kind))
        card("objet_ball", DrawingPage.THINGS, "la balle", Face.Ball)
        card("objet_noise_box", DrawingPage.THINGS, "la boîte à bruits", Face.NoiseBox)
    }

    // ---- Scènes ----

    private fun scenes() {
        val page = DrawingPage.SCENES
        for (moment in Moment.entries) card("moment_${moment.name.lowercase()}", page, moment.label, Face.Scene(moment))
        for (land in Landscape.entries) card("paysage_${land.name.lowercase()}", page, land.label, Face.Land(land))
        for (emotion in Emotion.entries) card("emotion_${emotion.name.lowercase()}", page, emotion.label, Face.Mood(emotion))
        for (emotion in Emotion.entries.filter { it.girl != null }) card("emotion_fille_${emotion.name.lowercase()}", page, "${emotion.label}, une petite fille", Face.Mood(emotion, ofGirl = true))
        for (place in Place.entries) card("balle_${place.name.lowercase()}", page, "la balle ${place.spoken}", Face.BallAt(place))
        for (part in PlantPart.entries) card("plante_${part.name.lowercase()}", page, part.spoken, Face.Plant(part), if (part.ofTree) "Une partie de l'arbre, en couleurs" else "Une partie de la plante, en couleurs")
        for (tale in Tale.entries.filter { it.pictures.isEmpty() }) for ((rank, step) in tale.steps.withIndex()) {
            card("histoire_${tale.name.lowercase()}_$rank", page, step, Face.Step(tale, rank), "Histoire : ${tale.opening}")
        }
        for (book in Book.entries) for (number in 0 until book.pages) {
            card("album_${book.name.lowercase()}_$number", page, "${number + 1}. ${book.title.removeSuffix(".")}", Face.Page(book, number), "Page ${number + 1} : ${book.told[number]}", files = PAGE_FILES[book].orEmpty())
        }
        for (joint in Joint.entries) card("corps_${joint.name.lowercase()}", page, joint.spoken, Face.JointAt(joint), "L'articulation montrée sur l'enfant", files = listOf(R.drawable.dessin_boy))
        for (continent in Continent.entries) card("carte_${continent.name.lowercase()}", page, continent.spoken, Face.World(continent), "Le continent en couleur sur la carte du monde")
        for (spot in MapSpot.entries) card("carte_ou_${spot.name.lowercase()}", page, spot.spoken, Face.OnMap(spot), "Le repère sur la carte du monde")
        for (country in Country.entries) card("drapeau_${country.name.lowercase()}", page, "drapeau ${FLAGS.getValue(country)}", Face.Flag(country))
        for (heat in Heat.entries) card("thermometre_${heat.name.lowercase()}", page, "${heat.degrees} degrés", Face.Thermometer(heat))
        for (furniture in Furniture.entries) {
            card("plan_${furniture.name.lowercase()}", page, "la balle près ${NEAR.getValue(furniture)}", Face.RoomPlan(furniture), "Une chambre vue d'en haut", files = PLAN)
        }
    }

    // ---- Jeux ----

    private fun games() {
        for (sample in SAMPLE_CARDS) card(sample.id, DrawingPage.GAMES, sample.name, sample.face, files = sample.files)
        for ((id, name, board, files) in SAMPLE_BOARDS) {
            add(id, DrawingPage.GAMES, listOf(name), "Boîte à jouets", files, prepare = { files.forEach(Renders::drawing) }) { modifier, _ -> FinishedBoard(board, modifier.on(Sky)) }
        }
        leo()
        doors()
        plush()
        decors()
        for (who in PROFILE_PICTURES) {
            add(who.id, DrawingPage.GAMES, listOf(who.label), "Image de profil", listOf(who.picture), prepare = { preparePhoto(it, who.picture) }) { modifier, _ -> Sized(modifier) { Avatar(who.id, it) } }
        }
        icon("icone_klemo", "l'icône de Klémo", R.drawable.ic_launcher_background, R.drawable.ic_launcher_foreground)
        icon("icone_klemo_dort", "l'icône quand Léo dort", R.drawable.ic_launcher_asleep_background, R.drawable.ic_launcher_asleep_foreground)
    }

    private fun decor(id: String, name: String, about: String?, files: List<Int> = emptyList(), art: @Composable (Modifier) -> Unit) =
        add(id, DrawingPage.GAMES, listOf(name), about, files) { modifier, _ -> art(modifier) }

    private fun leo() {
        fun pose(id: String, name: String, pieces: List<LeoPiece>, wall: Color = Color.White, others: List<Int> = emptyList(), draw: DrawScope.() -> Unit) =
            decor("leo_$id", name, "Léo, dans les jeux", pieces.map { it.res } + others) { modifier -> Canvas(modifier.on(wall)) { centered(draw) } }
        pose("debout", "Léo", LEO + LeoPiece.BODY + LeoPiece.SMILE) { drawLeo(eyesOpen = 1f, mouth = null) }
        pose("parle", "Léo parle", LEO + LeoPiece.BODY) { drawLeo(eyesOpen = 1f, mouth = mouthOf(LipShape.EH)) }
        pose("fete", "Léo fait la fête", LEO + listOf(LeoPiece.BODY_CHEERING, LeoPiece.EYES_LAUGHING)) { drawLeo(eyesOpen = 1f, mouth = null, cheering = true) }
        pose("sommeil", "Léo a sommeil", LEO + listOf(LeoPiece.BODY_PYJAMAS, LeoPiece.HEAD_EYELIDS)) { drawLeo(eyesOpen = 0f, mouth = wideMouth(1f), pyjamas = true) }
        fun plays(id: String, name: String, noise: Noise, pieces: List<LeoPiece>, mystery: Boolean = false, others: List<Int> = emptyList()) = pose(id, name, LEO + listOf(LeoPiece.BODY_ALONE, LeoPiece.LEFT_ARM) + pieces, others = others) {
            val performance = checkNotNull(Performance.of(noise, mystery, ms = 1_000, still = true))
            drawLeo(eyesOpen = 1f, mouth = performance.mouth, nod = performance.nod, performance = performance)
        }
        plays("ecoute", "Léo écoute", Noise.DRUM, listOf(LeoPiece.LISTENING_ARM), mystery = true)
        // Les notes s'envolent de tous les instruments : une seule fois suffit pour les juger.
        plays("tambour", "Léo joue du tambour", Noise.DRUM, listOf(LeoPiece.DRUM, LeoPiece.LEFT_STICK, LeoPiece.RIGHT_STICK), others = MUSIC_NOTES)
        plays("clochette", "Léo fait sonner la clochette", Noise.BELL, listOf(LeoPiece.BELL))
        plays("maracas", "Léo joue des maracas", Noise.MARACAS, listOf(LeoPiece.LEFT_MARACA, LeoPiece.RIGHT_MARACA))
        plays("bloc", "Léo tape sur le bloc de bois", Noise.USUAL, listOf(LeoPiece.WOOD_BLOCK, LeoPiece.MALLET))
        plays("flute", "Léo joue de la flûte", Noise.HIGH, listOf(LeoPiece.FLUTE))
        plays("trompette", "Léo joue de la trompette", Noise.MARSEILLAISE, listOf(LeoPiece.TRUMPET))
        pose("patte", "la patte de Léo", listOf(LeoPiece.PAW)) { drawPaw(Offset(size.width * 0.12f, size.height * 0.1f), size.width * 0.85f, leftHanded = false, chalk = false) }
        pose("patte_craie", "la patte de Léo et sa craie", listOf(LeoPiece.CHALK_PAW), wall = SlateBoard) { drawPaw(Offset(size.width * 0.12f, size.height * 0.1f), size.width * 0.85f, leftHanded = false, chalk = true) }

        val bedtime = "Quand Léo va dormir"
        val bed = listOf(R.drawable.dessin_night_bed_back, R.drawable.dessin_night_bed_front)
        decor("nuit_lit", "Léo dans son lit", bedtime, bed) { LeoInBed(awake = true, it) }
        decor("nuit_dort", "Léo dort", bedtime, bed + LeoPiece.EYES_ASLEEP.res) { LeoInBed(awake = false, it.on(NightBlue)) }
        decor("nuit_lampe_allumee", "la lampe allumée", bedtime, listOf(R.drawable.dessin_night_lamp_on)) { modifier -> Sized(modifier) { BedsideLamp(on = true, Modifier.size(it)) } }
        decor("nuit_lampe_eteinte", "la lampe éteinte", bedtime, listOf(R.drawable.dessin_night_lamp_off)) { modifier -> Sized(modifier) { BedsideLamp(on = false, Modifier.size(it)) } }
        decor("nuit_fenetre", "la fenêtre de Léo", bedtime, listOf(R.drawable.dessin_night_window, R.drawable.dessin_night_hills, R.drawable.ciel_lune, R.drawable.ciel_soleil, R.drawable.ciel_etoile)) { Wide(it.on(NightBlue)) { place -> MoonPath(0.5f, place) } }
        decor("nuit_soleil_lune", "le soleil, puis la lune", bedtime) { Wide(it) { place -> SunThenMoon(place) } }
        decor("nuit_lune_soir", "la lune après le soleil", bedtime) { Wide(it) { place -> MoonAfterSunset(place) } }
    }

    /** La flèche en peluche ; en grand, elle bouge comme sur l'accueil. */
    private fun plush() = add("fleche_verte", DrawingPage.GAMES, listOf(ARROW), "Sur l'accueil", PLUSH_FRAMES + PLUSH_WINDS, prepare = { preparePlush() }) { modifier, large ->
        Sized(modifier.on(Sky)) { side ->
            if (large) PlushArrow(remember { MutableInteractionSource() }, Modifier.size(side * 0.88f)) else Render(PLUSH_FRAMES.first(), Modifier.size(side))
        }
    }

    /** Les cartes de l'accueil. */
    private fun doors() {
        val style = LetterStyle.UPPERCASE
        val home = "Carte de l'accueil"
        val cubes = listOf(R.drawable.carte_cube_blanc, R.drawable.carte_cube_bleu, R.drawable.carte_cube_corail)
        decor("accueil_lettres", "Lettres", home, cubes) { modifier -> Sized(modifier) { CubesArt(style, Modifier.size(it)) } }
        decor("accueil_sons", "Écouter les sons", home, listOf(R.drawable.carte_oreille)) { EarArt(it) }
        decor("accueil_syllabes", "Syllabes", home, listOf(R.drawable.carte_syllabe)) { PuzzleArt("m", "a", style, it) }
        decor("accueil_mots", "Images et mots", home) { ImagierArt(it) }
        decor("accueil_ardoise", "Ardoise", home, listOf(R.drawable.carte_ardoise)) { SlateArt("L", it) }
        decor("accueil_nombres", "Nombres et formes", home, listOf(R.drawable.carte_chiffres, R.drawable.carte_rond, R.drawable.carte_carre, R.drawable.carte_triangle)) { NumbersArt(it) }
        decor("accueil_jouets", "Trier et assembler", home, listOf(R.drawable.carte_coffre)) { ToyBoxArt(it) }
        decor("jeu_grand_tambour", "le grand tambour des syllabes", null, listOf(R.drawable.carte_tambour)) { DrumArt(it) }
    }

    private fun decors() {
        for ((theme, photo) in ROOM_RES) {
            val files = listOf(photo).filter { theme != ThemeId.FAMILLE }
            add("famille_${theme.id}", DrawingPage.GAMES, listOf(theme.label), "Famille de mots de l'imagier", files, prepare = { preparePhoto(it, photo) }) { modifier, _ ->
                val paper = ROOM_COLORS.getValue(theme).tile
                Box(modifier.clip(ROUNDED).background(paper).padding(6.dp)) { Picture(photo, Modifier.fillMaxSize(), paper = paper) }
            }
        }
        for ((season, name) in SEASONS) for (night in listOf(false, true)) {
            val outside = Outside(season, night)
            val file = landscapeOf(outside)
            val sky = if (night) emptyList() else listOf(R.drawable.ciel_nuage1, R.drawable.ciel_nuage2)
            add(
                "accueil_${season.name.lowercase()}_${if (night) "nuit" else "jour"}", DrawingPage.GAMES, listOf("$name, ${if (night) "la nuit" else "le jour"}"), "Paysage de l'accueil", listOf(file) + sky,
                prepare = { Renders.mini(file) },
            ) { modifier, large -> HomeLandscape(outside, large, modifier) }
        }
        for ((id, name, where, world, season) in WALKS) {
            val land = landOf(world, Outside(season))
            add("pays_$id", DrawingPage.GAMES, listOf(name), "Paysage : $where", listOf(land.far, land.near), prepare = { Renders.mini(land.far); Renders.mini(land.near) }) { modifier, large -> Walk(land, large, modifier) }
        }
        add("pays_doux", DrawingPage.GAMES, listOf("les collines"), "Paysage : l'imagier", listOf(R.drawable.pays_doux_loin, R.drawable.pays_doux)) { modifier, large ->
            Walk(ROOM_COLORS.getValue(ThemeId.ANIMAUX).land(), large, modifier)
        }
    }

    private fun icon(id: String, name: String, back: Int, front: Int) = decor(id, name, "Sur l'écran du téléphone", listOf(front)) { modifier ->
        Sized(modifier) { side ->
            // Android n'en montre que le milieu, découpé en rond ou en carré arrondi.
            Box(Modifier.size(side).clip(RoundedCornerShape(28))) {
                Image(painterResource(back), null, Modifier.fillMaxSize().scale(1.5f), contentScale = ContentScale.FillBounds)
                Picture(front, Modifier.fillMaxSize().scale(1.5f))
            }
        }
    }
}

private val ROUNDED = RoundedCornerShape(16.dp)

/** Ce que Léo a toujours. */
private val LEO = listOf(LeoPiece.TAIL, LeoPiece.HEAD, LeoPiece.EYES)

private val SEASONS = listOf(Moment.SPRING to "le printemps", Moment.SUMMER to "l'été", Moment.AUTUMN to "l'automne", Moment.WINTER to "l'hiver")

private data class Stroll(val id: String, val name: String, val where: String, val world: World, val season: Moment = Moment.SPRING)

private const val ARROW = "la flèche verte"

/** Les pays des jeux, et où l'on s'y promène. */
private val WALKS = listOf(
    Stroll("printemps", "les jeux au printemps", ARROW, World.PLAY),
    Stroll("ete", "les jeux en été", ARROW, World.PLAY, Moment.SUMMER),
    Stroll("automne", "les jeux en automne", ARROW, World.PLAY, Moment.AUTUMN),
    Stroll("hiver", "les jeux en hiver", ARROW, World.PLAY, Moment.WINTER),
    Stroll("plage", "la plage", "les lettres", World.LETTERS),
    Stroll("champignons", "les champignons", "les syllabes", World.SYLLABLES),
    Stroll("jungle", "la jungle", "les mots", World.WORDS),
    Stroll("lavande", "la lavande", "l'imagier", World.HOUSE),
    Stroll("cerisiers", "les cerisiers", "les nombres", World.NUMBERS),
    Stroll("tournesols", "les tournesols", "l'ardoise", World.SLATE),
    Stroll("ballons", "les ballons", "la boîte à jouets", World.TOYS),
)

private val INSTRUMENTS = mapOf(
    Sounding.DRUM to "le tambour",
    Sounding.BELL to "la clochette",
    Sounding.MARACAS to "les maracas",
    Sounding.XYLOPHONE to "le xylophone",
    Sounding.CLOCK to "l'horloge",
    Sounding.WOOD_BLOCK to "le bloc de bois",
    Sounding.FLUTE to "la flûte",
    Sounding.TRUMPET to "la trompette",
)

private val FLAGS = mapOf(Country.FRANCE to "français", Country.ITALY to "italien", Country.GERMANY to "allemand", Country.SPAIN to "espagnol", Country.JAPAN to "japonais")

private val NEAR = mapOf(Furniture.BED to "du lit", Furniture.TABLE to "de la table", Furniture.SOFA to "du canapé")

private val PLAN = listOf(R.drawable.dessin_bed_from_above, R.drawable.dessin_table_from_above, R.drawable.dessin_sofa_from_above)

/** Les images qu'on ne voit que dans un album. */
private val PAGE_FILES = mapOf(
    Book.BATH to listOf(R.drawable.dessin_duck),
    Book.BEDTIME to listOf(R.drawable.dessin_night_toy),
    Book.RAIN to listOf(LeoPiece.BOOTS.res),
)

// ---- Montrer un décor ----

/** Le ciel des jeux : sur du blanc, ce qui est blanc ne se verrait pas. */
private val Sky = Color(0xFFCFE7FA)

/** Sur le même fond que dans l'application : le ciel, la nuit ou l'ardoise. */
private fun Modifier.on(wall: Color) = clip(ROUNDED).background(wall).padding(4.dp)

/** Le plus grand carré qui tient. */
@Composable
private fun Sized(modifier: Modifier, content: @Composable (Dp) -> Unit) = BoxWithConstraints(modifier, contentAlignment = Alignment.Center) { content(minOf(maxWidth, maxHeight)) }

/** Le plus grand rectangle de la forme de la fenêtre. */
@Composable
private fun Wide(modifier: Modifier, content: @Composable (Modifier) -> Unit) = BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
    val width = minOf(maxWidth, maxHeight * WINDOW_RATIO)
    content(Modifier.size(width, width / WINDOW_RATIO))
}

private fun DrawScope.centered(draw: DrawScope.() -> Unit) {
    val side = size.minDimension
    inset((size.width - side) / 2f, (size.height - side) / 2f) { draw() }
}

/** Où se tient Léo dans un paysage, les pieds un peu au-dessus du bord. */
private fun leoIn(place: Size): Rect {
    val tall = place.minDimension * 0.42f
    return Rect(Offset((place.width - tall) / 2f, place.height * 0.8f - tall * LEO_FEET), Size(tall, tall))
}

private fun DrawScope.standingLeo() = leoIn(size).let { inset(it.left, it.top, size.width - it.right, size.height - it.bottom) { drawLeo(eyesOpen = 1f, mouth = null) } }

@Composable
private fun HomeLandscape(outside: Outside, large: Boolean, modifier: Modifier) = BoxWithConstraints(modifier.clip(ROUNDED)) {
    val leo = with(LocalDensity.current) { leoIn(Size(maxWidth.toPx(), maxHeight.toPx())) }
    Scenery(outside, mini = !large) { leo }
    Canvas(Modifier.fillMaxSize()) { standingLeo() }
}

/** Un pays des jeux. En grand, Léo s'y promène : on en voit le tour. */
@Composable
private fun Walk(land: Land, large: Boolean, modifier: Modifier) = Box(modifier.clip(ROUNDED)) {
    val time = if (large) rememberCalmTime() else null
    LandView(land, mini = !large, Modifier.fillMaxSize(), ::leoIn) { (time?.value ?: 0L) / STEP_MS }
    Canvas(Modifier.fillMaxSize()) { standingLeo() }
}

/** D'un arrêt au suivant, sans se presser : le tour prend une demi-minute. */
private const val STEP_MS = 3_500f
