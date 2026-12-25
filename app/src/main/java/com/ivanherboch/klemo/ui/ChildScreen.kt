package com.ivanherboch.klemo.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Cadre commun des écrans enfant : fond de l'univers ([background]) et ses deux collines ton sur ton, zones sûres et marges adaptées à l'appareil,
 * sans défilement.
 * [backdrop] remplace ce fond, sur l'accueil : un paysage. [overlay] se pose par-dessus tout l'écran (confettis, question de Léo).
 */
@Composable
fun ChildScreen(
    background: Color,
    gap: Dp,
    modifier: Modifier = Modifier,
    backdrop: @Composable () -> Unit = { Box(Modifier.fillMaxSize().hills(background)) },
    verticalPadding: Dp = adaptive(phone = 10.dp, compact = 6.dp, tablet = 14.dp),
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    overlay: @Composable BoxScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(Modifier.fillMaxSize().then(modifier)) {
        backdrop()
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = adaptive(phone = 14.dp, tablet = 24.dp), vertical = verticalPadding)
                // Les touches du bas ont une épaisseur, qui déborde.
                .padding(bottom = KEY_DEPTH),
            horizontalAlignment = horizontalAlignment,
            verticalArrangement = Arrangement.spacedBy(gap),
            content = content,
        )
        overlay()
    }
}

/** Un ciel qui s'éclaircit et deux collines ton sur ton, tout en bas : assez pâles pour ne jamais distraire de l'exercice. */
internal fun Modifier.hills(page: Color): Modifier = drawWithCache {
    val sky = Brush.verticalGradient(listOf(page.lit(0.45f), page), endY = size.height * 0.7f)
    val rise = size.height * 0.16f
    fun hill(from: Float, crest: Float, crestAt: Float, to: Float) = Path().apply {
        moveTo(0f, size.height)
        lineTo(0f, size.height - rise * from)
        cubicTo(size.width * crestAt * 0.5f, size.height - rise * crest, size.width * crestAt, size.height - rise * crest, size.width * (crestAt + 0.2f), size.height - rise * crest * 0.86f)
        cubicTo(size.width * (crestAt + 0.42f), size.height - rise * crest * 0.7f, size.width * 0.96f, size.height - rise * to, size.width, size.height - rise * to)
        lineTo(size.width, size.height)
        close()
    }
    val far = hill(from = 0.75f, crest = 0.72f, crestAt = 0.45f, to = 1.35f)
    val near = hill(from = 0.7f, crest = 1f, crestAt = 0.24f, to = 0.3f)
    onDrawBehind {
        drawRect(page)
        drawRect(sky)
        drawPath(far, page.deep(0.035f))
        drawPath(near, page.deep(0.07f))
    }
}
