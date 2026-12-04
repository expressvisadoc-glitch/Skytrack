package com.skypass.skytrack.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.skypass.skytrack.BuildConfig
import com.skypass.skytrack.data.repository.AppUpdateInfo
import com.skypass.skytrack.ui.theme.SkyTheme
import com.skypass.skytrack.ui.theme.SkyType

/** "Update available" overlay: new version in red, release notes, Update and Later */
@Composable
fun AppUpdateDialog(
    updateInfo: AppUpdateInfo,
    onUpdateClick: (releaseUrl: String) -> Unit,
    onDismiss: () -> Unit
) {
    val c = SkyTheme.colors
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxWidth().padding(horizontal = 24.dp), contentAlignment = Alignment.Center) {
            SkyDialogCard {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Update available", style = SkyType.stat, color = c.text)
                    Text("Version ${updateInfo.versionName}", style = SkyType.bodyMedium, color = c.red)
                    Text("You have version ${BuildConfig.VERSION_NAME}", style = SkyType.caption, color = c.text3)
                }
                val notes = updateInfo.releaseNotes?.trim().orEmpty()
                    .lines()
                    .map { it.trim().removePrefix("-").removePrefix("*").removePrefix("•").trim() }
                    .filter { it.isNotBlank() }
                    .ifEmpty { listOf("Improvements and bug fixes") }
                Column(
                    Modifier.heightIn(max = 180.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    notes.forEach { Text("• $it", style = SkyType.body, color = c.text2) }
                }
                Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SkyPrimaryButton("Update", onClick = { onUpdateClick(updateInfo.releaseUrl) })
                    SkyOutlineButton("Later", onClick = onDismiss, modifier = Modifier.fillMaxWidth(), height = 52.dp)
                }
            }
        }
    }
}
