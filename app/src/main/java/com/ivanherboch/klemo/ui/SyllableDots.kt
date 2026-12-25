package com.ivanherboch.klemo.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp

/** Le rond qui vaut une syllabe, sur le tambour comme sur les cartes à compter. */
val SyllableDot = Color(0xFFE64A3F)

/** [count] ronds alignés : autant que de syllabes. */
@Composable
fun SyllableDots(count: Int, size: Dp, gap: Dp, modifier: Modifier = Modifier) = Row(
    modifier,
    horizontalArrangement = Arrangement.spacedBy(gap),
    verticalAlignment = Alignment.CenterVertically,
) {
    repeat(count) { Canvas(Modifier.size(size)) { marble(SyllableDot, center, this.size.minDimension / 2f) } }
}
