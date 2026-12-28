package com.ivanherboch.klemo.feature.devtools

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivanherboch.klemo.content.Ink
import com.ivanherboch.klemo.content.InkReader
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.feature.parent.written
import com.ivanherboch.klemo.feature.slate.SlatePad
import com.ivanherboch.klemo.ui.ButtonVariant
import com.ivanherboch.klemo.ui.Caption
import com.ivanherboch.klemo.ui.ChipRow
import com.ivanherboch.klemo.ui.EqualRow
import com.ivanherboch.klemo.ui.KlemoButton
import com.ivanherboch.klemo.ui.KlemoIconButton
import com.ivanherboch.klemo.ui.KlemoRadius
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.SectionTitle
import com.ivanherboch.klemo.ui.SlateInk
import com.ivanherboch.klemo.ui.fontForStyle
import com.ivanherboch.klemo.ui.formatForStyle
import com.ivanherboch.klemo.ui.icons.Download
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

/** Une lettre écrite par l'enfant, telle que Léo la voit : une image de 28 points de côté, et rien d'autre. */
internal class InkSample(val letter: Char, val writing: LetterStyle, ink: Ink) {
    val picture: FloatArray = InkReader.picture(ink)
}

/** Le fichier que l'adulte emporte : les images, la lettre voulue et son écriture. Ni prénom, ni date, ni rien de l'appareil. */
internal fun fileOf(samples: List<InkSample>): String {
    val letters = samples.map { sample ->
        val points = sample.picture.joinToString("") { "%02x".format((it * 255).roundToInt()) }
        JSONObject().put("letter", sample.letter.toString()).put("writing", sample.writing.id).put("points", points)
    }
    return JSONObject().put("format", "klemo-traces").put("version", 1).put("side", InkReader.SIDE).put("letters", JSONArray(letters)).toString()
}

/** De quoi apprendre quelque chose à Léo, sans fatiguer l'enfant. */
internal val SAMPLE_COUNT = 5..10

/** Celles que les enfants retournent, et que Léo confond le plus. */
private const val FIRST_CHOICE = "bdpqszjl"

/**
 * « Aider Léo à mieux lire les petites mains » : l'enfant écrit quelques lettres, l'adulte près de lui voit chaque image, retire ce qu'il veut, puis choisit où enregistrer le fichier.
 * Tout tient dans cet écran : rien ne s'écrit sur l'appareil, et le fermer oublie tout.
 */
@Composable
internal fun InkWorkshopScreen(onClose: () -> Unit, onMessage: (String) -> Unit) {
    val files = LocalContext.current.contentResolver
    val scope = rememberCoroutineScope()
    var taken by remember { mutableStateOf<String?>(null) }
    val create = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        val text = taken
        taken = null
        if (uri != null && text != null) {
            scope.launch {
                onMessage(written({ files.openOutputStream(uri) }, "Lettres enregistrées. Il n'en reste rien dans Klémo.", "Impossible d'enregistrer les lettres.") { text })
                onClose()
            }
        }
    }
    InkWorkshop(
        onClose = onClose,
        onSave = {
            taken = fileOf(it)
            create.launch("klemo-lettres.txt")
        },
    )
}

private enum class WorkshopPage { CHOICE, WRITING, REVIEW }

@Composable
internal fun InkWorkshop(onClose: () -> Unit, onSave: (List<InkSample>) -> Unit, ink: SlateInk = remember { SlateInk() }) {
    // Jamais « rememberSaveable » : Android l'écrirait sur le disque.
    var page by remember { mutableStateOf(WorkshopPage.CHOICE) }
    var writing by remember { mutableStateOf(LetterStyle.UPPERCASE) }
    var letters by remember { mutableStateOf(FIRST_CHOICE.toSet()) }
    var toWrite by remember { mutableStateOf(emptyList<Char>()) }
    var samples by remember { mutableStateOf(emptyList<InkSample>()) }
    BackHandler(onBack = onClose)
    when (page) {
        WorkshopPage.CHOICE -> Workshop("Aider Léo à mieux lire", onClose) {
            Caption(
                "Votre enfant écrit quelques lettres, près de vous. Klémo n'en fait que de toutes petites images, sans son prénom, sans date et sans rien d'autre. " +
                    "Vous les verrez toutes, et vous pourrez en retirer, avant d'enregistrer le fichier. Rien ne reste dans Klémo, et rien ne part tout seul.",
                color = LocalKlemo.current.text,
            )
            SectionTitle("Son écriture")
            ChipRow(LetterStyle.entries, isSelected = { it == writing }, label = { it.label }, onSelect = { writing = it })
            SectionTitle("${letters.size} lettre${if (letters.size > 1) "s" else ""}, entre ${SAMPLE_COUNT.first} et ${SAMPLE_COUNT.last}")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (letter in 'a'..'z') {
                    val chosen = letter in letters
                    KlemoButton(
                        formatForStyle(letter.toString(), if (writing == LetterStyle.UPPERCASE) writing else LetterStyle.SCRIPT),
                        { letters = if (chosen) letters - letter else letters + letter },
                        Modifier.widthIn(min = 52.dp).semantics { contentDescription = "Lettre $letter${if (chosen) ", choisie" else ""}" },
                        enabled = chosen || letters.size < SAMPLE_COUNT.last,
                        accent = LocalKlemo.current.blue,
                        variant = if (chosen) ButtonVariant.PRIMARY else ButtonVariant.OUTLINED,
                    )
                }
            }
            KlemoButton(
                "Commencer",
                {
                    toWrite = letters.sorted()
                    page = WorkshopPage.WRITING
                },
                Modifier.fillMaxWidth(),
                enabled = letters.size in SAMPLE_COUNT,
                accent = LocalKlemo.current.green,
                variant = ButtonVariant.PRIMARY,
            )
        }
        WorkshopPage.WRITING -> Writing(
            letter = toWrite.first(),
            writing = writing,
            left = toWrite.size,
            ink = ink,
            onClose = onClose,
            onDone = { keep ->
                if (keep) samples = samples + InkSample(toWrite.first(), writing, ink.strokes)
                ink.clear()
                toWrite = toWrite.drop(1)
                if (toWrite.isEmpty()) page = WorkshopPage.REVIEW
            },
        )
        WorkshopPage.REVIEW -> Workshop("Ce que le fichier contiendra", onClose) {
            Caption(if (samples.isEmpty()) "Plus rien à enregistrer." else "Touchez « Retirer » sous une image pour ne pas l'emporter.", color = LocalKlemo.current.text)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                for (sample in samples) SampleCard(sample, onRemove = { samples = samples - sample })
            }
            EqualRow {
                KlemoButton("Enregistrer", { onSave(samples) }, Modifier.weight(1f), enabled = samples.isNotEmpty(), accent = LocalKlemo.current.green, variant = ButtonVariant.PRIMARY, icon = Icons.Rounded.Download)
                KlemoButton("Tout oublier", onClose, Modifier.weight(1f), accent = LocalKlemo.current.blue, variant = ButtonVariant.OUTLINED)
            }
        }
    }
}

@Composable
private fun Workshop(title: String, onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) = Frame(title, onClose) {
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
}

@Composable
private fun Frame(title: String, onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val c = LocalKlemo.current
    Box(Modifier.fillMaxSize().background(c.bg).windowInsetsPadding(WindowInsets.safeDrawing), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 760.dp).padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KlemoIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "Retour", onClose, accent = c.blue)
                Text(title, color = c.text, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f).semantics { heading() })
            }
            content()
        }
    }
}

/** Une lettre à écrire : l'adulte la montre, l'enfant l'écrit sur l'ardoise. Personne ne la juge. */
@Composable
private fun Writing(letter: Char, writing: LetterStyle, left: Int, ink: SlateInk, onClose: () -> Unit, onDone: (keep: Boolean) -> Unit) {
    val c = LocalKlemo.current
    Frame(if (left > 1) "Encore $left lettres" else "La dernière lettre", onClose) {
        Text(
            formatForStyle(letter.toString(), writing),
            color = c.text,
            fontFamily = fontForStyle(writing),
            fontSize = 64.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        SlatePad(
            ink = ink,
            description = "Ardoise : écrire la lettre $letter",
            model = null,
            shows = 0,
            read = false,
            onWriting = {},
            onPause = {},
            modifier = Modifier.weight(1f).fillMaxWidth(),
        )
        EqualRow {
            KlemoButton(if (ink.isEmpty) "Passer" else "Effacer", { if (ink.isEmpty) onDone(false) else ink.clear() }, Modifier.weight(1f), accent = c.blue, variant = ButtonVariant.OUTLINED)
            KlemoButton("Suivante", { onDone(true) }, Modifier.weight(1f), enabled = !ink.isEmpty, accent = c.green, variant = ButtonVariant.PRIMARY)
        }
    }
}

@Composable
private fun SampleCard(sample: InkSample, onRemove: () -> Unit) {
    val c = LocalKlemo.current
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(Modifier.size(112.dp).clip(RoundedCornerShape(KlemoRadius.M)).background(c.surface).semantics { contentDescription = "Lettre ${sample.letter}" }) {
            val point = size.width / InkReader.SIDE
            sample.picture.forEachIndexed { i, shade ->
                if (shade > 0f) drawRect(c.text.copy(alpha = shade), Offset(i % InkReader.SIDE * point, i / InkReader.SIDE * point), Size(point, point))
            }
        }
        KlemoButton("Retirer", onRemove, accent = c.blue)
    }
}
