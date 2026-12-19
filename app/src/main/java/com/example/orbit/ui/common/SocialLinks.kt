package com.example.orbit.ui.common

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.orbit.R

private data class SocialLink(val name: String, @DrawableRes val icon: Int, val url: String)

private val socialLinks = listOf(
    SocialLink("YouTube", R.drawable.ic_social_youtube, "https://www.youtube.com/@ATATERP"),
    SocialLink("Instagram", R.drawable.ic_social_instagram, "https://www.instagram.com/ataterp26/"),
    SocialLink("TikTok", R.drawable.ic_social_tiktok, "https://www.tiktok.com/@atat_erp")
)

// "Seguinos" con las redes de A.T.A.T.: cada ícono abre el perfil en su app o en el navegador
@Composable
fun SocialLinks(color: Color, modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current

    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "Seguinos",
            style = MaterialTheme.typography.labelMedium,
            color = color
        )
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            socialLinks.forEach { link ->
                // Si el teléfono no tiene con qué abrir el enlace, no pasa nada
                IconButton(onClick = { runCatching { uriHandler.openUri(link.url) } }) {
                    Icon(
                        painter = painterResource(link.icon),
                        contentDescription = link.name,
                        modifier = Modifier.size(22.dp),
                        tint = color
                    )
                }
            }
        }
    }
}