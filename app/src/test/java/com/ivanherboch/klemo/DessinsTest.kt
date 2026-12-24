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
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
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
import com.ivanherboch.klemo.content.Sketch
import com.ivanherboch.klemo.content.Spread
import com.ivanherboch.klemo.ui.FaceArt
import com.ivanherboch.klemo.ui.inSquare
import com.ivanherboch.klemo.ui.sketch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Les dessins qui remplacent une photo : chacun existe, se voit et ne ressemble à aucun autre. Les planches servent à les regarder tous d'un coup. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = TABLET)
class DessinsTest {
    @get:Rule
    val rule = createComposeRule()

    /** Le dessin en petit, sur du blanc. */
    private fun painted(sketch: Sketch): List<Int> {
        val side = 48
        val image = ImageBitmap(side, side)
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(image), Size(side.toFloat(), side.toFloat())) {
            drawRect(Color.White)
            inSquare { sketch(sketch) }
        }
        return image.toPixelMap().let { map -> List(side * side) { map[it % side, it / side].value.toInt() + map[it % side, it / side].hashCode() } }
    }

    @Test
    fun everySketchIsDrawnAndUnique() {
        val drawings = Sketch.entries.associateWith(::painted)
        for ((sketch, pixels) in drawings) {
            val inked = pixels.count { it != pixels[0] }
            assertTrue("$sketch : presque rien n'est dessiné ($inked points)", inked > pixels.size / 20)
        }
        assertEquals("Deux dessins identiques", Sketch.entries.size, drawings.values.toSet().size)
    }

    private fun sheet(name: String, faces: List<Face>, columns: Int, width: Int = 126, height: Int = 126) = rule.shoot(name, Device.TABLET) {
        Column(Modifier.fillMaxSize().background(Color.White).padding(8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for (row in faces.chunked(columns)) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (face in row) FaceArt(face, Modifier.size(width.dp, height.dp))
            }
        }
    }

    private fun sketches(part: Int) = sheet("dessins_${part + 1}", Sketch.entries.map { Face.Drawing(it) }.chunked(60)[part], columns = 10)

    @Test
    fun sketches1() = sketches(0)

    @Test
    fun sketches2() = sketches(1)

    @Test
    fun sketches3() = sketches(2)

    @Test
    fun placesAndPeople() = sheet(
        "dessins_monde",
        Place.entries.map { Face.BallAt(it) } + Moment.entries.map { Face.Scene(it) } + Emotion.entries.map { Face.Mood(it) } + Joint.entries.map { Face.JointAt(it) } + Heat.entries.map { Face.Thermometer(it) } +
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
}
