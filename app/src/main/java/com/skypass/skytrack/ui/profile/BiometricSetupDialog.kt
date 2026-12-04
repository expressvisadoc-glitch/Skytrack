package com.skypass.skytrack.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.skypass.skytrack.ui.components.IconCircle
import com.skypass.skytrack.ui.components.SkyBottomSheet
import com.skypass.skytrack.ui.components.SkyIcons
import com.skypass.skytrack.ui.components.SkyOutlineButton
import com.skypass.skytrack.ui.components.SkyPrimaryButton
import com.skypass.skytrack.ui.components.SkyTextField
import com.skypass.skytrack.ui.theme.SkyTheme
import com.skypass.skytrack.ui.theme.SkyType

/** "Fingerprint sign-in" sheet: asks for the current password once before fingerprint sign-in is turned on */
@Composable
fun BiometricSetupDialog(
    busy: Boolean,
    error: String?,
    onConfirm: (password: String) -> Unit,
    onDismiss: () -> Unit,
    onPasswordEdited: () -> Unit
) {
    val c = SkyTheme.colors
    var password by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    val submit = { if (!busy && password.isNotEmpty()) onConfirm(password) }

    SkyBottomSheet(onDismiss = { if (!busy) onDismiss() }) {
        IconCircle(SkyIcons.finger, c.redSoft, c.red, size = 56.dp, iconSize = 26.dp)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Fingerprint sign-in", style = SkyType.number20, color = c.text)
            Text(
                "Sign in without your password. Enter your password once to turn it on.",
                style = SkyType.body,
                color = c.text2
            )
        }
        SkyTextField(
            value = password,
            onValueChange = {
                password = it
                onPasswordEdited()
            },
            label = "Password",
            icon = SkyIcons.lock,
            helper = "It is stored on this phone, locked by your fingerprint.",
            error = error,
            isPassword = true,
            passwordVisible = visible,
            onTogglePasswordVisible = { visible = !visible },
            enabled = !busy,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { submit() })
        )
        SkyPrimaryButton("Turn on", onClick = submit, enabled = password.isNotEmpty(), loading = busy)
        SkyOutlineButton("Cancel", onClick = onDismiss, enabled = !busy, height = 52.dp)
    }
}
