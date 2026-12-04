package com.skypass.skytrack.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.skypass.skytrack.ui.theme.SkyTheme
import com.skypass.skytrack.ui.theme.SkyType

enum class SkyTrackDialogType {
    INFO,
    SUCCESS,
    WARNING,
    ERROR
}

/**
 * The app's dialog, styled as the Figma overlays (e.g. "Sign out of SkyTrack?"): rounded card, bold title, grey text,
 * a full-width red action and an outlined secondary action. Errors, warnings and successes show a small status icon.
 */
@Composable
fun SkyTrackDialog(
    title: String,
    message: String,
    icon: ImageVector? = null,
    type: SkyTrackDialogType = SkyTrackDialogType.INFO,
    confirmText: String = "OK",
    dismissText: String? = null,
    onConfirm: () -> Unit,
    onDismiss: (() -> Unit)? = null,
    onDismissRequest: () -> Unit = { onDismiss?.invoke() ?: onConfirm() }
) {
    val c = SkyTheme.colors
    Dialog(onDismissRequest = onDismissRequest, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxWidth().padding(horizontal = 24.dp), contentAlignment = Alignment.Center) {
            SkyDialogCard {
                val status = when (type) {
                    SkyTrackDialogType.ERROR -> SkyIcons.alert to (c.redSoft to c.red)
                    SkyTrackDialogType.WARNING -> SkyIcons.alert to (c.warningSoft to c.warning)
                    SkyTrackDialogType.SUCCESS -> SkyIcons.check to (c.successSoft to c.success)
                    SkyTrackDialogType.INFO -> null
                }
                if (icon != null) {
                    val (bg, fg) = status?.second ?: (c.surface2 to c.text)
                    Box(Modifier.size(44.dp).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(22.dp))
                    }
                } else if (status != null) {
                    IconCircle(status.first, status.second.first, status.second.second, size = 44.dp)
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(title, style = SkyType.greetingName.copy(fontSize = SkyType.stat.fontSize), color = c.text)
                    Text(message, style = SkyType.body, color = c.text2)
                }
                Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SkyPrimaryButton(confirmText, onClick = onConfirm)
                    if (dismissText != null) {
                        SkyOutlineButton(dismissText, onClick = { onDismiss?.invoke() ?: onDismissRequest() }, modifier = Modifier.fillMaxWidth(), height = 52.dp)
                    }
                }
            }
        }
    }
}

/** Centred prompt shown before an Android permission request (Notifications, Camera / Photos) */
@Composable
fun SkyPermissionPrompt(
    @androidx.annotation.DrawableRes icon: Int,
    title: String,
    message: String,
    onContinue: () -> Unit,
    onNotNow: () -> Unit
) {
    val c = SkyTheme.colors
    Dialog(onDismissRequest = onNotNow, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxWidth().padding(horizontal = 24.dp), contentAlignment = Alignment.Center) {
            SkyDialogCard {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconCircle(icon, c.redSoft, c.red, size = 64.dp, iconSize = 26.dp)
                    Text(title, style = SkyType.stat, color = c.text, modifier = Modifier.padding(top = 4.dp))
                    Text(message, style = SkyType.body, color = c.text2, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                }
                Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SkyPrimaryButton("Continue", onClick = onContinue)
                    SkyOutlineButton("Not now", onClick = onNotNow, modifier = Modifier.fillMaxWidth(), height = 52.dp)
                }
            }
        }
    }
}
