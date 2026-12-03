package com.skypass.skytrack.ui.login

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.skypass.skytrack.BuildConfig
import com.skypass.skytrack.R
import com.skypass.skytrack.data.local.RememberedAccount
import com.skypass.skytrack.ui.components.IconCircle
import com.skypass.skytrack.ui.components.SkyCheckbox
import com.skypass.skytrack.ui.components.SkyErrorBanner
import com.skypass.skytrack.ui.components.SkyIcons
import com.skypass.skytrack.ui.components.SkyOutlineButton
import com.skypass.skytrack.ui.components.SkyPrimaryButton
import com.skypass.skytrack.ui.components.SkyTextField
import com.skypass.skytrack.ui.components.SkyTopBar
import com.skypass.skytrack.ui.theme.SkyTheme
import com.skypass.skytrack.ui.theme.SkyType

/**
 * Sign in (Figma: Sign in · Sign in / Error · Forgot password · Forgot password / Sent).
 * Remember me keeps only the employee ID; the password is never saved here (fingerprint sign-in keeps it encrypted).
 */
@Composable
fun LoginScreen(
    state: LoginState,
    onLogin: (String, String, Boolean) -> Unit,
    onSuccess: () -> Unit,
    onClearError: () -> Unit,
    rememberedAccount: RememberedAccount? = null,
    // Employee ID that fingerprint sign-in is set up for on this phone (null when off or not available)
    biometricEmployeeId: String? = null,
    onBiometricLogin: () -> Unit = {},
    consumeAutoBiometricPrompt: () -> Boolean = { false },
    resetState: ResetRequestState = ResetRequestState.Idle,
    onRequestPasswordReset: (String) -> Unit = {},
    onClearResetState: () -> Unit = {}
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    var employeeId by rememberSaveable(rememberedAccount?.employeeId) {
        mutableStateOf(if (rememberedAccount?.rememberMe == true) rememberedAccount.employeeId else "")
    }
    var password by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var rememberMe by rememberSaveable(rememberedAccount?.rememberMe) { mutableStateOf(rememberedAccount?.rememberMe == true) }
    var showForgot by rememberSaveable { mutableStateOf(false) }
    var hasLoadedRemembered by rememberSaveable { mutableStateOf(false) }
    var missingFields by rememberSaveable { mutableStateOf(false) }

    val loading = state is LoginState.Loading
    val errorMessage = (state as? LoginState.Error)?.message

    LaunchedEffect(rememberedAccount) {
        val account = rememberedAccount ?: return@LaunchedEffect
        if (!hasLoadedRemembered || employeeId.isBlank()) {
            if (account.rememberMe && account.employeeId.isNotBlank()) {
                employeeId = account.employeeId
                password = ""
                rememberMe = true
            }
            hasLoadedRemembered = true
        }
    }

    // Opens the fingerprint prompt by itself once when the app starts here
    LaunchedEffect(biometricEmployeeId) {
        if (biometricEmployeeId != null && consumeAutoBiometricPrompt()) onBiometricLogin()
    }

    LaunchedEffect(state) {
        if (state is LoginState.Success) onSuccess()
    }

    if (showForgot) {
        BackHandler { showForgot = false; onClearResetState() }
        ForgotPasswordScreen(
            initialEmployeeId = employeeId,
            state = resetState,
            onSend = onRequestPasswordReset,
            onBack = { showForgot = false; onClearResetState() }
        )
        return
    }

    val submit = {
        keyboardController?.hide()
        focusManager.clearFocus()
        if (employeeId.isBlank() || password.isBlank()) {
            missingFields = true
        } else {
            missingFields = false
            onLogin(employeeId.trim(), password, rememberMe)
        }
    }

    val c = SkyTheme.colors
    Box(Modifier.fillMaxSize().background(Color(0xFF131313))) {
        // Hero photo (Figma "Neon HR Biometric Dashboard"), 285 dp tall, under the rounded sheet
        Image(
            painter = painterResource(R.drawable.login_hero),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().height(285.dp)
        )
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
        ) {
            Spacer(Modifier.height(250.dp))
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                    .background(c.surface)
                    .padding(horizontal = 24.dp, vertical = 28.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Welcome back", style = SkyType.screenTitle.copy(fontSize = 26.sp), color = c.text)
                    Text("Sign in to record your attendance, breaks and leave.", style = SkyType.body, color = c.text2)
                }

                if (errorMessage != null) {
                    SkyErrorBanner(errorMessage)
                } else if (missingFields) {
                    SkyErrorBanner("Enter your employee ID and password.")
                }

                SkyTextField(
                    value = employeeId,
                    onValueChange = { employeeId = it; if (errorMessage != null) onClearError(); missingFields = false },
                    label = "Employee ID",
                    icon = SkyIcons.user,
                    placeholder = "e.g. SKY001",
                    helper = "Your employee ID, not your email.",
                    error = if (errorMessage != null || (missingFields && employeeId.isBlank())) "Your employee ID, not your email." else null,
                    enabled = !loading,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Next)
                )
                SkyTextField(
                    value = password,
                    onValueChange = { password = it; if (errorMessage != null) onClearError(); missingFields = false },
                    label = "Password",
                    icon = SkyIcons.lock,
                    isPassword = true,
                    passwordVisible = passwordVisible,
                    onTogglePasswordVisible = { passwordVisible = !passwordVisible },
                    error = if (errorMessage != null || (missingFields && password.isBlank())) "" else null,
                    enabled = !loading,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submit() })
                )

                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    SkyCheckbox(rememberMe, { rememberMe = it }, "Remember me", enabled = !loading, modifier = Modifier.weight(1f))
                    Text(
                        "Forgot password?",
                        style = SkyType.button14,
                        color = c.red,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(role = Role.Button) { showForgot = true; onClearResetState() }
                            .padding(4.dp)
                    )
                }

                SkyPrimaryButton("Sign in", onClick = submit, loading = loading, height = 56.dp)

                if (biometricEmployeeId != null) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(Modifier.weight(1f).height(1.dp).background(c.border))
                        Text("or", style = SkyType.subtitle, color = c.text2)
                        Box(Modifier.weight(1f).height(1.dp).background(c.border))
                    }
                    SkyOutlineButton(
                        "Sign in with fingerprint",
                        onClick = { keyboardController?.hide(); focusManager.clearFocus(); onBiometricLogin() },
                        icon = SkyIcons.finger,
                        enabled = !loading,
                        height = 56.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Set up for $biometricEmployeeId", style = SkyType.caption, color = c.text3, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }

                Text(
                    "Version ${BuildConfig.VERSION_NAME}",
                    style = SkyType.caption,
                    color = c.text3,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                )
            }
        }
    }
}

/** Figma: Forgot password · Forgot password / Sent */
@Composable
private fun ForgotPasswordScreen(
    initialEmployeeId: String,
    state: ResetRequestState,
    onSend: (String) -> Unit,
    onBack: () -> Unit
) {
    val c = SkyTheme.colors
    var employeeId by rememberSaveable { mutableStateOf(initialEmployeeId) }
    Box(Modifier.fillMaxSize().background(c.surface).statusBarsPadding().navigationBarsPadding().imePadding()) {
        if (state is ResetRequestState.Sent) {
            Column(
                Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.weight(1f))
                IconCircle(SkyIcons.check, c.successSoft, c.success, size = 72.dp, iconSize = 30.dp)
                Spacer(Modifier.height(20.dp))
                Text("Request sent", style = SkyType.greetingName, color = c.text)
                Spacer(Modifier.height(10.dp))
                Text(
                    if (state.delivered) "Request sent. Your administrator will give you a temporary password."
                    else "Please contact your administrator or HR. They will give you a temporary password.",
                    style = SkyType.body,
                    color = c.text2,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 300.dp)
                )
                Spacer(Modifier.weight(1.3f))
                SkyOutlineButton("Back to sign in", onClick = onBack, height = 52.dp, modifier = Modifier.fillMaxWidth())
            }
        } else {
            Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                SkyTopBar("Forgot password", onBack = onBack)
                Text("Your administrator will set a temporary password for you.", style = SkyType.body, color = c.text2)
                if (state is ResetRequestState.Error) SkyErrorBanner(state.message)
                SkyTextField(
                    value = employeeId,
                    onValueChange = { employeeId = it },
                    label = "Employee ID",
                    icon = SkyIcons.user,
                    placeholder = "e.g. SKY001",
                    helper = "Your employee ID, not your email.",
                    enabled = state !is ResetRequestState.Sending,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { if (employeeId.isNotBlank()) onSend(employeeId) })
                )
                Spacer(Modifier.weight(1f))
                SkyPrimaryButton(
                    "Send request",
                    onClick = { onSend(employeeId) },
                    enabled = employeeId.isNotBlank(),
                    loading = state is ResetRequestState.Sending,
                    height = 56.dp
                )
            }
        }
    }
}
