package com.ivanherboch.klemo.feature.bench

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.review.Flaw
import com.ivanherboch.klemo.review.ItemReview
import com.ivanherboch.klemo.review.Judgeable
import com.ivanherboch.klemo.review.Verdict
import com.ivanherboch.klemo.ui.Caption
import com.ivanherboch.klemo.ui.ChipRow
import com.ivanherboch.klemo.ui.KlemoIconButton
import com.ivanherboch.klemo.ui.KlemoSheet
import com.ivanherboch.klemo.ui.KlemoTextField
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.icons.ThumbDown
import com.ivanherboch.klemo.ui.icons.ThumbUp
import java.text.Normalizer

/** Quels avis montrer dans la page « Chercher ». */
enum class ReviewFilter(val label: String, val verdict: Verdict?) {
    ALL("Tous", null),
    BAD("Mauvais", Verdict.BAD),
    GOOD("Bons", Verdict.GOOD),
    UNRATED("À juger", Verdict.UNRATED),
}

/** Ce qu'on cherche dans un banc : « fe » trouve « fé », et les avis voulus. */
internal class Wanted(query: String, private val filter: ReviewFilter) {
    private val query = plain(query)

    fun fits(verdict: Verdict, names: List<String>): Boolean = (filter.verdict == null || filter.verdict == verdict) && (query.isEmpty() || names.any { query in plain(it) })

    /** Sans majuscules ni accents, pour chercher sans y penser. */
    private fun plain(text: String) = Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD).filter { it.isLetter() }
}

/** Le mot cherché, et quels avis montrer. */
@Composable
internal fun SearchControls(shown: String, label: String, onSearch: (String) -> Unit, filter: ReviewFilter, onSelectFilter: (ReviewFilter) -> Unit) {
    // Le champ garde ce qu'on tape : attendre la réponse du ViewModel ferait sauter le curseur.
    var query by remember { mutableStateOf(shown) }
    KlemoTextField(
        value = query,
        onValueChange = {
            query = it
            onSearch(it)
        },
        label = label,
        modifier = Modifier.fillMaxWidth(),
    )
    ChipRow(ReviewFilter.entries, isSelected = { it == filter }, label = { it.label }, onSelect = onSelectFilter)
}

/** Tout ce qui est trouvé, un par ligne. [none] : ce qu'on lit s'il n'y a rien. */
@Composable
internal fun <T : Judgeable> SearchResults(found: List<T>, none: String, modifier: Modifier, row: @Composable (T) -> Unit) {
    if (found.isEmpty()) {
        Box(modifier.padding(top = 24.dp), contentAlignment = Alignment.TopCenter) {
            Text(none, color = LocalKlemo.current.muted, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
        }
        return
    }
    LazyVerticalGrid(GridCells.Adaptive(300.dp), modifier, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        items(found, key = { it.id }) { row(it) }
    }
}

/** Une ligne de la page « Chercher » : [picture] et son nom se touchent pour l'écouter ou le voir en grand, le pouce le juge. */
@Composable
internal fun ReviewRow(
    names: List<String>,
    hint: String?,
    review: ItemReview,
    outdated: ItemReview?,
    onOpenLabel: String,
    onOpen: () -> Unit,
    onRemark: () -> Unit,
    onSetVerdict: (Verdict) -> Unit,
    picture: @Composable () -> Unit,
) {
    val c = LocalKlemo.current
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier.weight(1f).heightIn(min = 56.dp).clickable(onClickLabel = onOpenLabel, role = Role.Button, onClick = onOpen),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            picture()
            Column {
                Text(names.joinToString(", "), color = c.text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (hint != null) Caption(hint)
                if (outdated != null) Caption("Refait depuis votre avis" + if (outdated.remark.isEmpty()) "" else " (${outdated.remark})")
                if (review.remark.isNotEmpty()) Caption(review.remark, color = c.redText)
            }
        }
        val name = names.first()
        if (review.verdict == Verdict.BAD || review.remark.isNotEmpty()) KlemoIconButton(Icons.Rounded.Edit, "Dire ce qui ne va pas dans $name", onRemark, accent = c.blue)
        KlemoIconButton(Icons.Rounded.ThumbDown, "$name : mauvais", { onSetVerdict(Verdict.BAD) }, accent = c.red, selected = review.verdict == Verdict.BAD)
        KlemoIconButton(Icons.Rounded.ThumbUp, "$name : bon", { onSetVerdict(Verdict.GOOD) }, accent = c.green, selected = review.verdict == Verdict.GOOD)
    }
}

/** Ce qui ne va pas : des reproches tout prêts, et quelques mots si besoin, gardés au fil de la frappe. [top] et [bottom] : de quoi le réentendre ou le revoir. */
@Composable
internal fun RemarkSheet(
    title: String,
    of: Judgeable,
    review: ItemReview,
    flaws: List<Flaw>,
    onToggleFlaw: (Flaw) -> Unit,
    onComment: (String) -> Unit,
    onClose: () -> Unit,
    top: @Composable ColumnScope.() -> Unit = {},
    bottom: @Composable ColumnScope.() -> Unit = {},
) {
    val c = LocalKlemo.current
    var comment by remember(of.id) { mutableStateOf(review.comment) }
    KlemoSheet(title = title, onClose = onClose) {
        top()
        ChipRow(flaws, isSelected = { it in review.flaws }, label = { it.label }, onSelect = onToggleFlaw, accent = { c.red })
        KlemoTextField(
            value = comment,
            onValueChange = {
                comment = it
                onComment(it)
            },
            label = "Avec vos mots",
            modifier = Modifier.fillMaxWidth(),
        )
        bottom()
    }
}
