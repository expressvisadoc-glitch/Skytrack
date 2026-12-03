package com.skypass.skytrack.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.skypass.skytrack.ui.theme.SkyType
import com.skypass.skytrack.util.ImageCompressor
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** "Ananya Kumar" -> "AK" */
fun initialsOf(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    return when {
        parts.isEmpty() -> "?"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> (parts.first().take(1) + parts.last().take(1)).uppercase()
    }
}

/** Loads a profile photo stored as base64 (data URL) or a web URL; null when there is none or it fails */
@Composable
fun rememberProfileBitmap(photoUrl: String?): ImageBitmap? {
    var bitmap by remember(photoUrl) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(photoUrl) {
        val url = photoUrl?.takeIf { it.isNotBlank() } ?: run { bitmap = null; return@LaunchedEffect }
        bitmap = withContext(Dispatchers.IO) {
            runCatching {
                if (url.startsWith("http://") || url.startsWith("https://")) {
                    val conn = URL(url).openConnection() as HttpURLConnection
                    conn.connectTimeout = 5000
                    conn.readTimeout = 5000
                    conn.inputStream.use { BitmapFactory.decodeStream(it) }?.asImageBitmap()
                } else {
                    ImageCompressor.decodeBase64ToBitmap(url)?.asImageBitmap()
                }
            }.getOrNull()
        }
    }
    return bitmap
}

/** Profile photo in a circle, or the initials in a red circle when there is no photo */
@Composable
fun SkyAvatar(
    name: String,
    photoUrl: String?,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    initialsStyle: TextStyle = SkyType.button17
) {
    val bitmap = rememberProfileBitmap(photoUrl)
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = "Profile photo",
            contentScale = ContentScale.Crop,
            modifier = modifier.size(size).clip(CircleShape)
        )
    } else {
        SkyAvatarInitials(initialsOf(name), modifier, size, initialsStyle)
    }
}
