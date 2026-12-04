package com.skypass.skytrack.ui.profile

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.skypass.skytrack.data.auth.findFragmentActivity
import com.skypass.skytrack.data.local.Session
import com.skypass.skytrack.ui.components.IconCircle
import com.skypass.skytrack.ui.components.SkyErrorBanner
import com.skypass.skytrack.ui.components.SkyIcon
import com.skypass.skytrack.ui.components.SkyIcons
import com.skypass.skytrack.ui.components.SkyPrimaryButton
import com.skypass.skytrack.ui.components.SkyTextField
import com.skypass.skytrack.ui.components.SkyTopBar
import com.skypass.skytrack.ui.theme.SkyTheme
import com.skypass.skytrack.ui.theme.SkyType
import kotlinx.coroutines.launch

/** Change password (pushed from Profile), then the "Password updated" confirmation */
@Composable
fun ChangePasswordScreen(
    session: Session,
    onBack: () -> Unit,
    onNavigateHome: () -> Unit,
    onNavigateLeaves: () -> Unit,
    onNavigateStatistics: () -> Unit,
    viewModel: ChangePasswordViewModel = hiltViewModel()
) {
    val c = SkyTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val busy by viewModel.busy.collectAsState()

    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showCurrent by remember { mutableStateOf(false) }
    var showNew by remember { mutableStateOf(false) }
    var showConfirm by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var updatedMessage by remember { mutableStateOf<String?>(null) }

    val hasMinLength = newPassword.length >= 8
    val hasUpperAndLower = newPassword.any { it.isUpperCase() } && newPassword.any { it.isLowerCase() }
    val hasDigit = newPassword.any { it.isDigit() }
    val hasSpecial = newPassword.any { !it.isLetterOrDigit() }
    val rulesMet = hasMinLength && hasUpperAndLower && hasDigit && hasSpecial
    val passwordsMatch = confirmPassword.isNotEmpty() && confirmPassword == newPassword

    BackHandler(onBack = onBack)

    updatedMessage?.let { message ->
        PasswordUpdated(message, onDone = onBack)
        return
    }

    val submit = submit@{
        error = null
        when {
            currentPassword.isBlank() -> error = "Enter your current password."
            !rulesMet -> error = "Your new password doesn't meet all the rules below."
            !passwordsMatch -> error = "The new passwords don't match."
            busy -> Unit
            else -> scope.launch {
                when (val outcome = viewModel.changePassword(
                    activity = context.findFragmentActivity(),
                    session = session,
                    currentPassword = currentPassword,
                    newPassword = newPassword
                )) {
                    is ChangePasswordViewModel.Outcome.Changed -> updatedMessage = outcome.message
                    is ChangePasswordViewModel.Outcome.Error -> error = outcome.message
                }
            }
        }
        Unit
    }

    Column(Modifier.fillMaxSize().background(c.bg).statusBarsPadding().navigationBarsPadding().imePadding()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 12.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SkyTopBar("Change password", onBack = onBack)
            error?.let { SkyErrorBanner(it) }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SkyTextField(
                    value = currentPassword,
                    onValueChange = { currentPassword = it; error = null },
                    label = "Current password",
                    icon = SkyIcons.lock,
                    isPassword = true,
                    passwordVisible = showCurrent,
                    onTogglePasswordVisible = { showCurrent = !showCurrent },
                    enabled = !busy,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next)
                )
                if (currentPassword.isNotBlank()) {
                    Text(
                        "Check current password",
                        style = SkyType.captionMedium,
                        color = c.red,
                        modifier = Modifier
                            .align(Alignment.End)
                            .clip(CircleShape)
                            .clickable(enabled = !busy, role = Role.Button) {
                                scope.launch {
                                    val message = viewModel.verifyCurrentPassword(session.employeeId, currentPassword)
                                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                                }
                            }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }
            }
            SkyTextField(
                value = newPassword,
                onValueChange = { newPassword = it; error = null },
                label = "New password",
                icon = SkyIcons.lock,
                isPassword = true,
                passwordVisible = showNew,
                onTogglePasswordVisible = { showNew = !showNew },
                enabled = !busy,
                error = if (newPassword.isNotEmpty() && !rulesMet) "" else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next)
            )
            SkyTextField(
                value = confirmPassword,
                onValueChange = { confirmPassword = it; error = null },
                label = "Confirm new password",
                icon = SkyIcons.lock,
                isPassword = true,
                passwordVisible = showConfirm,
                onTogglePasswordVisible = { showConfirm = !showConfirm },
                enabled = !busy,
                error = if (confirmPassword.isNotEmpty() && !passwordsMatch) "" else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done)
            )

            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(c.surface2)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Rule("At least 8 characters", hasMinLength)
                Rule("Upper- and lower-case letters", hasUpperAndLower)
                Rule("At least one number", hasDigit)
                Rule("At least one symbol (for example ! @ #)", hasSpecial)
                Rule("Passwords match", passwordsMatch)
            }

            Text(
                "Forgot your current password? Ask your administrator for a temporary one.",
                style = SkyType.caption,
                color = c.text2
            )
        }

        SkyPrimaryButton(
            "Update password",
            onClick = submit,
            loading = busy,
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Composable
private fun Rule(text: String, met: Boolean) {
    val c = SkyTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            Modifier.size(20.dp).clip(CircleShape).background(if (met) c.success else c.border),
            contentAlignment = Alignment.Center
        ) {
            SkyIcon(SkyIcons.check, if (met) c.surface else c.text3, size = 13.dp)
        }
        Text(text, style = SkyType.body, color = if (met) c.text else c.text2)
    }
}

@Composable
private fun PasswordUpdated(message: String, onDone: () -> Unit) {
    val c = SkyTheme.colors
    Column(Modifier.fillMaxSize().background(c.bg).statusBarsPadding().navigationBarsPadding()) {
        Column(
            Modifier.weight(1f).fillMaxWidth().padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            IconCircle(SkyIcons.check, c.successSoft, c.success, size = 72.dp, iconSize = 32.dp)
            Spacer(Modifier.size(24.dp))
            Text("Password updated", style = SkyType.number20.copy(fontSize = 24.sp), color = c.text)
            Spacer(Modifier.size(10.dp))
            Text(message, style = SkyType.body, color = c.text2, textAlign = TextAlign.Center)
        }
        SkyPrimaryButton("Done", onClick = onDone, modifier = Modifier.padding(16.dp))
    }
}
