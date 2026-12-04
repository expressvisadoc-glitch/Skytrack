package com.skypass.skytrack.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.skypass.skytrack.ui.theme.SkyTheme
import com.skypass.skytrack.ui.theme.SkyType

/**
 * Text field from the design (Sign in, Forgot password, Change password): label above, 52 dp field with a leading icon,
 * optional show/hide toggle for passwords, helper text below. An error turns the border and helper red.
 */
@Composable
fun SkyTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    placeholder: String? = null,
    helper: String? = null,
    error: String? = null,
    isPassword: Boolean = false,
    passwordVisible: Boolean = false,
    onTogglePasswordVisible: (() -> Unit)? = null,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    minHeight: androidx.compose.ui.unit.Dp = 52.dp,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    val c = SkyTheme.colors
    val shape = RoundedCornerShape(18.dp)
    val hasError = error != null
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = SkyType.subtitleMedium, color = c.text2)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = minHeight)
                .clip(shape)
                .background(if (c.isDark) c.surface2 else c.bg)
                .border(1.dp, if (hasError) c.red else c.border, shape)
                .padding(horizontal = 16.dp, vertical = if (singleLine) 0.dp else 14.dp),
            verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (icon != null) SkyIcon(icon, c.text2, modifier = if (singleLine) Modifier else Modifier.padding(top = 1.dp))
            Box(Modifier.weight(1f).padding(vertical = if (singleLine) 14.dp else 0.dp)) {
                if (value.isEmpty() && placeholder != null) {
                    Text(placeholder, style = SkyType.body.copy(fontSize = 15.sp), color = c.text3)
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    enabled = enabled,
                    singleLine = singleLine,
                    textStyle = SkyType.body.copy(fontSize = 15.sp, color = c.text),
                    cursorBrush = SolidColor(c.red),
                    visualTransformation = if (isPassword && !passwordVisible) PasswordVisualTransformation() else VisualTransformation.None,
                    keyboardOptions = keyboardOptions,
                    keyboardActions = keyboardActions,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (isPassword && onTogglePasswordVisible != null) {
                Box(
                    Modifier.clip(CircleShape).clickable(role = Role.Button, onClick = onTogglePasswordVisible).padding(4.dp)
                ) {
                    SkyIcon(
                        if (passwordVisible) SkyIcons.eyeOff else SkyIcons.eye,
                        c.text2,
                        contentDescription = if (passwordVisible) "Hide password" else "Show password"
                    )
                }
            }
        }
        val below = error ?: helper
        if (!below.isNullOrEmpty()) {
            Text(below, style = SkyType.caption, color = if (hasError) c.red else c.text2)
        }
    }
}

/** Red-tinted message box above a form ("Employee ID or password is incorrect.") */
@Composable
fun SkyErrorBanner(message: String, modifier: Modifier = Modifier) {
    val c = SkyTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(c.redSoft)
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        SkyIcon(SkyIcons.alert, c.red)
        Text(message, style = SkyType.button14, color = c.text, modifier = Modifier.weight(1f))
    }
}

/** Square red checkbox with a label (Remember me) */
@Composable
fun SkyCheckbox(checked: Boolean, onCheckedChange: (Boolean) -> Unit, label: String, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val c = SkyTheme.colors
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(enabled = enabled, role = Role.Checkbox) { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            Modifier
                .padding(0.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(if (checked) c.red else c.surface)
                .border(1.dp, if (checked) c.red else c.border, RoundedCornerShape(7.dp))
                .padding(4.dp),
            contentAlignment = Alignment.Center
        ) {
            SkyIcon(SkyIcons.check, if (checked) c.onRed else androidx.compose.ui.graphics.Color.Transparent, size = 14.dp)
        }
        Text(label, style = SkyType.bodyMedium, color = c.text)
    }
}
