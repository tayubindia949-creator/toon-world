package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import com.example.R

@DrawableRes
fun resolveArtworkDrawable(artworkKey: String): Int {
    return when (artworkKey.lowercase()) {
        "secret_kingdom" -> R.drawable.img_secret_kingdom_hero
        "starlight_mechanics" -> R.drawable.img_starlight_mechanics
        "banyan_tales" -> R.drawable.img_banyan_tales
        "tidecaller_twins" -> R.drawable.img_tidecaller_twins
        else -> R.drawable.img_secret_kingdom_hero
    }
}

@Composable
fun ToonArtworkImage(
    artworkKey: String,
    thumbnailUrl: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val fallbackRes = resolveArtworkDrawable(artworkKey)
    if (!thumbnailUrl.isNullOrBlank()) {
        AsyncImage(
            model = thumbnailUrl,
            contentDescription = contentDescription,
            placeholder = painterResource(id = fallbackRes),
            error = painterResource(id = fallbackRes),
            contentScale = contentScale,
            modifier = modifier
        )
    } else {
        Image(
            painter = painterResource(id = fallbackRes),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    }
}
