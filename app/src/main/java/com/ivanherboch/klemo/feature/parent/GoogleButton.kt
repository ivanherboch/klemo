package com.ivanherboch.klemo.feature.parent

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivanherboch.klemo.R
import com.ivanherboch.klemo.ui.LocalFeedback
import com.ivanherboch.klemo.ui.LocalKlemo

/** Google Sans Medium (Google Fonts, licence OFL), réduite aux lettres du français. */
private val GoogleSans = FontFamily(Font(R.font.google_sans_medium, FontWeight.Medium))

/**
 * « Se connecter avec Google », comme dans les autres applications : logo, police, couleurs et marges du modèle clair de Google
 * (developers.google.com/identity/branding-guidelines). Rien n'y suit le style de Klémo, c'est ce qui le fait reconnaître.
 * [busy] : ce qui est en cours, à la place de l'invitation.
 */
@Composable
internal fun GoogleButton(busy: String?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val fb = LocalFeedback.current
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(CircleShape)
            .background(Color.White)
            .border(1.dp, Color(0xFF747775), CircleShape)
            .clickable(enabled = busy == null, role = Role.Button, indication = ripple(), interactionSource = null) { fb?.key(); onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Le logo grandit avec le texte.
        if (busy == null) Image(painterResource(R.drawable.google_g), contentDescription = null, Modifier.size(with(LocalDensity.current) { 20.sp.toDp() }))
        Text(
            busy ?: "Se connecter avec Google",
            color = if (busy == null) Color(0xFF1F1F1F) else LocalKlemo.current.muted,
            style = TextStyle(fontFamily = GoogleSans, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp, textAlign = TextAlign.Center),
        )
    }
}
