package com.ivanherboch.klemo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.content.Bar
import com.ivanherboch.klemo.content.Continent
import com.ivanherboch.klemo.content.Countable
import com.ivanherboch.klemo.content.Country
import com.ivanherboch.klemo.content.Emotion
import com.ivanherboch.klemo.content.Face
import com.ivanherboch.klemo.content.Form
import com.ivanherboch.klemo.content.Furniture
import com.ivanherboch.klemo.content.Heat
import com.ivanherboch.klemo.content.Hue
import com.ivanherboch.klemo.content.Joint
import com.ivanherboch.klemo.content.Landscape
import com.ivanherboch.klemo.content.MapSpot
import com.ivanherboch.klemo.content.Moment
import com.ivanherboch.klemo.content.Place
import com.ivanherboch.klemo.content.PlantPart
import com.ivanherboch.klemo.content.Sketch
import com.ivanherboch.klemo.content.Sounding
import com.ivanherboch.klemo.content.Spread
import com.ivanherboch.klemo.content.Tale
import com.ivanherboch.klemo.ui.FaceArt
import com.ivanherboch.klemo.ui.inSquare
import com.ivanherboch.klemo.ui.image
import com.ivanherboch.klemo.ui.picture
import com.ivanherboch.klemo.ui.sign
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Les dessins des cartes : chacun existe, se voit et ne ressemble à aucun autre. Les planches servent à les regarder tous d'un coup. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = TABLET)
class DessinsTest {
    @get:Rule
    val rule = createComposeRule()

    /** Toutes les cartes qui montrent un objet, une scène ou un signe. */
    private val pictured: List<Face> = Sketch.entries.map { Face.Drawing(it) } + Place.entries.map { Face.BallAt(it) } + Moment.entries.map { Face.Scene(it) } + Landscape.entries.map { Face.Land(it) } +
        Emotion.entries.map { Face.Mood(it) } + PlantPart.entries.map { Face.Plant(it) } + Sounding.entries.map { Face.Instrument(it) } + Face.Ball + Face.NoiseBox +
        Tale.entries.filter { it.pictures.isEmpty() }.flatMap { tale -> tale.steps.indices.map { Face.Step(tale, it) } }

    /** Le dessin en petit, sur du blanc. */
    private fun painted(face: Face): List<Int> {
        val side = 48
        val image = ImageBitmap(side, side)
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(image), Size(side.toFloat(), side.toFloat())) {
            drawRect(Color.White)
            inSquare { face.image?.let { picture(it) } ?: sign((face as Face.Drawing).sketch) }
        }
        return image.toPixelMap().let { map -> List(side * side) { map[it % side, it / side].toArgb() } }
    }

    @Test
    fun everyDrawingIsSeenAndUnique() {
        val drawings = pictured.associateWith(::painted)
        for ((face, pixels) in drawings) {
            val inked = pixels.count { it != Color.White.toArgb() }
            assertTrue("$face : presque rien n'est dessiné ($inked points)", inked > pixels.size / 20)
        }
        assertEquals("Deux dessins identiques", pictured.size, drawings.values.toSet().size)
    }

    private fun sheet(name: String, faces: List<Face>, columns: Int, width: Int = 126, height: Int = 126) = rule.shoot(name, Device.TABLET) {
        Column(Modifier.fillMaxSize().background(Color.White).padding(8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for (row in faces.chunked(columns)) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (face in row) FaceArt(face, Modifier.size(width.dp, height.dp))
            }
        }
    }

    private fun pictures(part: Int) = sheet("dessins_${part + 1}", pictured.chunked(60)[part], columns = 10)

    @Test
    fun pictures1() = pictures(0)

    @Test
    fun pictures2() = pictures(1)

    @Test
    fun pictures3() = pictures(2)

    @Test
    fun pictures4() = pictures(3)

    @Test
    fun placesAndPeople() = sheet(
        "dessins_monde",
        Joint.entries.map { Face.JointAt(it) } + Heat.entries.map { Face.Thermometer(it) } +
            Country.entries.map { Face.Flag(it) } + Furniture.entries.map { Face.RoomPlan(it) } + listOf(1, 6, 10).map { Face.Clock(it) } + listOf(Face.Dots(true, 30), Face.Dots(false, 0)) +
            listOf(Face.Framed(Face.Photo("mamie")), Face.Framed(Face.Land(Landscape.SEA)), Face.Framed(Face.Photo("pomme"))),
        columns = 10,
    )

    @Test
    fun schoolCards() = sheet(
        "dessins_ecole",
        Continent.entries.map { Face.World(it) } + MapSpot.entries.map { Face.OnMap(it) } + listOf(
            Face.Table(listOf(Form.DISC, Form.SQUARE, Form.TRIANGLE), listOf(Hue.RED, Hue.BLUE, Hue.YELLOW), row = 1, column = 2), Face.Table(listOf(Form.DISC, Form.SQUARE), listOf(Hue.GREEN, Hue.BLUE), row = 0, column = 0),
            Face.Necklace(List(6) { Face.Figure(Form.DISC, if (it % 3 == 0) Hue.RED else Hue.BLUE) }), Face.Group(8, Countable.MARBLE, Spread.ROWS, added = 2, removed = 3),
            Face.Ranked(10, 4), Face.Ranked(20, 13), Face.Dice(listOf(3, 3)), Face.Euros(listOf(1, 2)), Face.Euros(listOf(20, 10, 5, 2, 2)), Face.Ruler(3), Face.Ruler(12),
            Face.Tens(1, 0), Face.Tens(0, 1), Face.Tens(2, 3), Face.Tens(9, 9), Face.SoundPlace(2, 0), Face.SoundPlace(3, 1), Face.Written("cinquante-quatre"), Face.Written("Maman lave le mouton."), Face.Written("Liberté, Égalité, Fraternité"),
            Face.DatePage("lundi", 0), Face.DatePage("septembre", 2), Face.Crowd(listOf("garcon", "fille")), Face.Shares(Countable.APPLE, listOf(2, 2, 2)),
            Face.Chart(listOf(Countable.APPLE, Countable.PEAR, Countable.BANANA), listOf(4, 2, 6), bars = true), Face.Chart(listOf(Countable.APPLE, Countable.PEAR, Countable.BANANA), listOf(4, 2, 6), bars = false),
        ),
        columns = 5, width = 262, height = 126,
    )

    /** Barres, frise, mois entier et carton ouvert : ce que le CP ajoute aux nombres et au temps. */
    @Test
    fun problemsAndDates() = sheet(
        "dessins_ecole_2",
        listOf(
            Face.Bars(listOf(listOf(Bar(9)), listOf(Bar(5), Bar(4, "?")))), Face.Bars(listOf(listOf(Bar(18, "?")), listOf(Bar(17), Bar(1)))), Face.Bars(listOf(listOf(Bar(6), Bar(3, isGap = true)), listOf(Bar(9, "?")))),
            Face.Bars(listOf(listOf(Bar(8)), listOf(Bar(5, ""), Bar(3, isGap = true)), listOf(Bar(5, ""), Bar(6)), listOf(Bar(11, "?")))), Face.Bars(listOf(listOf(Bar(15)), listOf(Bar(3), Bar(12, "…", isGap = true)))),
            Face.Mix(listOf(Countable.APPLE to 3, Countable.PEAR to 9)), Face.MonthGrid("décembre", 31, 0, 25), Face.MonthGrid("juillet", 31, 6, 14), Face.Timeline(listOf(null, Face.Photo("voiture"))),
            Face.Timeline(listOf(Face.Photo("papi"), Face.Photo("papa"), null)), Face.HiddenBox(Countable.APPLE, 3), Face.HiddenBox(Countable.APPLE, 3, inside = 5), Face.Track(10, 4, to = 6), Face.Euros(listOf(50, 5, 2)),
        ),
        columns = 3, width = 380, height = 150,
    )
}
