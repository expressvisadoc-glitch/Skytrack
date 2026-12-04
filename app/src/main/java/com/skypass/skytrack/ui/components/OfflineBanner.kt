package com.skypass.skytrack.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.skypass.skytrack.ui.theme.HeroColors
import com.skypass.skytrack.ui.theme.SkyType

/** Dark strip at the top of the screen while offline or while queued changes are being sent */
@Composable
fun OfflineBanner(
    isOffline: Boolean,
    isSyncing: Boolean = false,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = isOffline || isSyncing,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
        modifier = modifier
    ) {
        val h = HeroColors
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(h.surface)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (isSyncing && !isOffline) {
                CircularProgressIndicator(Modifier.size(16.dp), color = h.text, strokeWidth = 2.dp)
                Text("Syncing your changes…", style = SkyType.subtitleMedium, color = h.text)
            } else {
                SkyIcon(SkyIcons.wifiOff, h.text, size = 18.dp, contentDescription = "Offline")
                Text("You're offline. Changes will sync when you reconnect.", style = SkyType.subtitleMedium, color = h.text)
            }
        }
    }
}
