package com.ivanherboch.klemo.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.content.ROOM_RES
import com.ivanherboch.klemo.content.ThemeId
import com.ivanherboch.klemo.ui.LocalFeedback
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.Picture
import com.ivanherboch.klemo.ui.ROOM_COLORS
import com.ivanherboch.klemo.ui.adaptive
import com.ivanherboch.klemo.ui.toyEdge

/** Les dix pièces de la maison : 2 colonnes en portrait, 5 en paysage, toutes visibles sans défilement. */
@Composable
internal fun HouseSpace(state: ChildHomeState, onOpenRoom: (ThemeId) -> Unit) {
    val twoPane = LocalIsTwoPane.current
    val gap = adaptive(phone = if (twoPane) 10.dp else 8.dp, tablet = 16.dp)
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(gap)) {
        for (row in ThemeId.entries.chunked(if (twoPane) 5 else 2)) {
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                for (theme in row) {
                    val (readable, total) = state.decodableInRoom(theme)
                    RoomCard(
                        theme = theme,
                        contentDescription = "${theme.spokenRoom}, $readable mots lisibles sur $total",
                        onClick = { onOpenRoom(theme) },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
            }
        }
    }
}

@Composable
private fun RoomCard(theme: ThemeId, contentDescription: String, onClick: () -> Unit, modifier: Modifier) {
    val fb = LocalFeedback.current
    val color = ROOM_COLORS.getValue(theme).border
    val shape = RoundedCornerShape(adaptive(phone = 22.dp, tablet = 26.dp))
    val depth = adaptive(phone = 4.dp, tablet = 6.dp)
    Box(modifier) {
        Box(Modifier.fillMaxSize().toyEdge(depth, shape, color, elevation = 3.dp))
        Box(
            Modifier
                .fillMaxSize()
                .padding(bottom = depth)
                .clip(shape)
                .background(LocalKlemo.current.surface)
                .border(adaptive(phone = 3.dp, tablet = 3.5.dp), color, shape)
                .clickable(role = Role.Button) {
                    fb?.key()
                    onClick()
                }
                .semantics { this.contentDescription = contentDescription }
                .padding(adaptive(phone = 7.dp, tablet = 10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            ROOM_RES[theme]?.let { Picture(it, Modifier.fillMaxSize()) }
        }
    }
}
