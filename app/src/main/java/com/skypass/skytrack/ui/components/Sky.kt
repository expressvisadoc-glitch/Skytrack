package com.skypass.skytrack.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.skypass.skytrack.R
import com.skypass.skytrack.ui.theme.HeroColors
import com.skypass.skytrack.ui.theme.HeroGlass
import com.skypass.skytrack.ui.theme.HeroGlassBorder
import com.skypass.skytrack.ui.theme.SkyTheme
import com.skypass.skytrack.ui.theme.SkyType

/*
 * SkyTrack design system (Figma "SkyTrack Employee App — Mobile").
 * Shapes: cards 24, hero 28, tiles 16, pills and buttons fully round. Spacing on a 4 dp grid, screen gutter 16.
 */

/** Line icons from the design (res/drawable/ic_sky_*), tinted to the surrounding text */
object SkyIcons {
    @DrawableRes val alert = R.drawable.ic_sky_alert
    @DrawableRes val back = R.drawable.ic_sky_back
    @DrawableRes val bell = R.drawable.ic_sky_bell
    @DrawableRes val briefcase = R.drawable.ic_sky_briefcase
    @DrawableRes val calendar = R.drawable.ic_sky_calendar
    @DrawableRes val camera = R.drawable.ic_sky_camera
    @DrawableRes val chart = R.drawable.ic_sky_chart
    @DrawableRes val check = R.drawable.ic_sky_check
    @DrawableRes val chevLeft = R.drawable.ic_sky_chev_l
    @DrawableRes val chevRight = R.drawable.ic_sky_chev_r
    @DrawableRes val clock = R.drawable.ic_sky_clock
    @DrawableRes val coffee = R.drawable.ic_sky_coffee
    @DrawableRes val download = R.drawable.ic_sky_download
    @DrawableRes val eye = R.drawable.ic_sky_eye
    @DrawableRes val eyeOff = R.drawable.ic_sky_eyeoff
    @DrawableRes val file = R.drawable.ic_sky_file
    @DrawableRes val finger = R.drawable.ic_sky_finger
    @DrawableRes val help = R.drawable.ic_sky_help
    @DrawableRes val home = R.drawable.ic_sky_home
    @DrawableRes val image = R.drawable.ic_sky_image
    @DrawableRes val info = R.drawable.ic_sky_info
    @DrawableRes val lock = R.drawable.ic_sky_lock
    @DrawableRes val logout = R.drawable.ic_sky_logout
    @DrawableRes val mail = R.drawable.ic_sky_mail
    @DrawableRes val medical = R.drawable.ic_sky_medical
    @DrawableRes val pin = R.drawable.ic_sky_pin
    @DrawableRes val plus = R.drawable.ic_sky_plus
    @DrawableRes val share = R.drawable.ic_sky_share
    @DrawableRes val timer = R.drawable.ic_sky_timer
    @DrawableRes val trash = R.drawable.ic_sky_trash
    @DrawableRes val umbrella = R.drawable.ic_sky_umbrella
    @DrawableRes val undo = R.drawable.ic_sky_undo
    @DrawableRes val user = R.drawable.ic_sky_user
    @DrawableRes val users = R.drawable.ic_sky_users
    @DrawableRes val wallet = R.drawable.ic_sky_wallet
    @DrawableRes val wifiOff = R.drawable.ic_sky_wifioff
    @DrawableRes val close = R.drawable.ic_sky_x
}

@Composable
fun SkyIcon(@DrawableRes icon: Int, tint: Color, modifier: Modifier = Modifier, size: Dp = 20.dp, contentDescription: String? = null) {
    Icon(painterResource(icon), contentDescription = contentDescription, tint = tint, modifier = modifier.size(size))
}

/** White (dark: #1A1A1A) card with a hairline border */
@Composable
fun SkyCard(
    modifier: Modifier = Modifier,
    radius: Dp = 24.dp,
    padding: PaddingValues = PaddingValues(16.dp),
    color: Color = SkyTheme.colors.surface,
    border: Boolean = true,
    onClick: (() -> Unit)? = null,
    verticalSpacing: Dp = 12.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = SkyTheme.colors
    val shape = RoundedCornerShape(radius)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(color, shape)
            .then(if (border) Modifier.border(1.dp, c.border, shape) else Modifier)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(padding),
        verticalArrangement = Arrangement.spacedBy(verticalSpacing),
        content = content
    )
}

/** The dark card at the top of a tab (punch clock, leave available, attendance rate, profile) */
@Composable
fun HeroCard(
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(20.dp),
    verticalSpacing: Dp = 14.dp,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(28.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(24.dp, shape, ambientColor = Color(0x33000000), spotColor = Color(0x33000000))
            .clip(shape)
            .background(HeroGlassBase, shape)
            .drawBehind {
                // Frosted glass: a warm glow behind the glass, a cool one opposite, and a sheen on the top edge
                val warm = Offset(size.width * 0.92f, size.height * 0.04f)
                drawCircle(Brush.radialGradient(listOf(Color(0x38E5404D), Color.Transparent), warm, size.width * 0.62f), size.width * 0.62f, warm)
                val cool = Offset(size.width * 0.04f, size.height * 1.02f)
                drawCircle(Brush.radialGradient(listOf(Color(0x1FFFFFFF), Color.Transparent), cool, size.width * 0.55f), size.width * 0.55f, cool)
                drawRect(Brush.verticalGradient(0f to Color(0x17FFFFFF), 0.45f to Color.Transparent, endY = size.height))
            }
            .border(1.dp, HeroGlassEdge, shape)
            .padding(padding),
        verticalArrangement = Arrangement.spacedBy(verticalSpacing),
        horizontalAlignment = horizontalAlignment,
        content = content
    )
}

/** Deep smoked-glass fill of the dark hero cards */
private val HeroGlassBase = Brush.linearGradient(listOf(Color(0xFF2B2B30), Color(0xFF17171A), Color(0xFF0E0E10)))

/** Glass edge: bright where the light hits (top left), fading round the card */
private val HeroGlassEdge = Brush.linearGradient(listOf(Color(0x66FFFFFF), Color(0x1AFFFFFF), Color(0x0DFFFFFF), Color(0x33FFFFFF)))

/** Soft red panel that groups stat tiles ("Today", "This month", "Month figures") */
@Composable
fun SoftPanel(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = SkyTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(c.redSoft)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = SkyType.sectionTitle, color = c.text, modifier = Modifier.weight(1f))
            trailing?.invoke()
        }
        content()
    }
}

/** White tile with a small label, a coloured icon and a bold value */
@Composable
fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    iconTint: Color = SkyTheme.colors.red,
    valueColor: Color = SkyTheme.colors.text,
    valueStyle: TextStyle = SkyType.stat
) {
    val c = SkyTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(c.surface)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = SkyType.caption, color = c.text2, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (icon != null) SkyIcon(icon, iconTint, size = 15.dp)
        }
        Text(value, style = valueStyle, color = valueColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Two stat tiles side by side */
@Composable
fun StatRow(content: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), content = content)
}

/** Rounded status pill, optionally with a coloured dot */
@Composable
fun SkyBadge(
    text: String,
    background: Color,
    foreground: Color,
    modifier: Modifier = Modifier,
    dot: Boolean = false,
    border: Color? = null
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(background)
            .then(if (border != null) Modifier.border(1.dp, border, CircleShape) else Modifier)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (dot) Box(Modifier.size(6.dp).clip(CircleShape).background(foreground))
        Text(text, style = SkyType.badge, color = foreground, maxLines = 1)
    }
}

enum class BadgeTone { SUCCESS, WARNING, DANGER, NEUTRAL, INK }

@Composable
fun SkyStatusBadge(text: String, tone: BadgeTone, modifier: Modifier = Modifier, dot: Boolean = true) {
    val c = SkyTheme.colors
    val (bg, fg) = when (tone) {
        BadgeTone.SUCCESS -> c.successSoft to c.success
        BadgeTone.WARNING -> c.warningSoft to c.warning
        BadgeTone.DANGER -> c.redSoft to c.red
        BadgeTone.NEUTRAL -> c.surface2 to c.text2
        BadgeTone.INK -> c.ink to c.onInk
    }
    SkyBadge(text, bg, fg, modifier, dot = dot)
}

/** Small rounded chip with a white (surface) fill, e.g. the date and shift name */
@Composable
fun SkyChip(text: String, modifier: Modifier = Modifier, bordered: Boolean = true, textColor: Color = SkyTheme.colors.text) {
    val c = SkyTheme.colors
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(c.surface)
            .then(if (bordered) Modifier.border(1.dp, c.border, CircleShape) else Modifier)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(text, style = SkyType.captionMedium, color = textColor, maxLines = 1)
    }
}

/** Round icon holder (40-48 dp) used in cards and lists */
@Composable
fun IconCircle(
    @DrawableRes icon: Int,
    background: Color,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp
) {
    Box(
        modifier = modifier.size(size).clip(CircleShape).background(background),
        contentAlignment = Alignment.Center
    ) { SkyIcon(icon, tint, size = iconSize) }
}

@Composable
private fun ButtonContent(text: String, style: TextStyle, color: Color, @DrawableRes icon: Int?, loading: Boolean) {
    if (loading) {
        CircularProgressIndicator(Modifier.size(20.dp), color = color, strokeWidth = 2.dp)
    } else {
        if (icon != null) {
            SkyIcon(icon, color)
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = style, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Full-width red pill (Sign in, Apply for leave, Sign out) */
@Composable
fun SkyPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
    height: Dp = 52.dp
) {
    val c = SkyTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(if (enabled) c.red else c.red.copy(alpha = 0.45f))
            .clickable(enabled = enabled && !loading, role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) { ButtonContent(text, SkyType.button16, c.onRed, icon, loading) }
}

/** White pill with a hairline border (Cancel, Hide salary, Close) */
@Composable
fun SkyOutlineButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
    height: Dp = 48.dp,
    textColor: Color = SkyTheme.colors.text
) {
    val c = SkyTheme.colors
    Row(
        modifier = modifier
            .height(height)
            .clip(CircleShape)
            .background(c.surface)
            .border(1.dp, c.border, CircleShape)
            .clickable(enabled = enabled && !loading, role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) { ButtonContent(text, SkyType.button14, if (enabled) textColor else c.text3, icon, loading) }
}

/** Black (dark: white) pill (View breakdown, selected segment) */
@Composable
fun SkyInkButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
    height: Dp = 48.dp
) {
    val c = SkyTheme.colors
    Row(
        modifier = modifier
            .height(height)
            .clip(CircleShape)
            .background(if (enabled) c.ink else c.ink.copy(alpha = 0.4f))
            .clickable(enabled = enabled && !loading, role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) { ButtonContent(text, SkyType.button14, c.onInk, icon, loading) }
}

/**
 * The big red action on the punch clock: slide the white knob to the right end to confirm.
 * A plain tap does nothing, so a pocket or stray touch can't check anyone in or out.
 * Screen-reader users get a normal "double-tap to activate" action instead of the drag.
 */
@Composable
fun SkySlideButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    color: Color = HeroColors.red
) {
    val knob = 44.dp
    val inset = 8.dp
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val latestOnClick by rememberUpdatedState(onClick)
    val offset = remember { Animatable(0f) }
    var trackWidthPx by remember { mutableIntStateOf(0) }
    var fired by remember { mutableStateOf(false) }
    val maxPx = with(density) { (trackWidthPx - (knob + inset * 2).toPx()).coerceAtLeast(0f) }
    val canSlide = enabled && !loading && !fired && maxPx > 0f
    val progress = if (maxPx > 0f) (offset.value / maxPx).coerceIn(0f, 1f) else 0f

    // Once the action has finished (or was refused without starting), put the knob back.
    LaunchedEffect(fired, loading) {
        if (fired && !loading) {
            delay(400)
            offset.animateTo(0f)
            fired = false
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(60.dp)
            .clip(CircleShape)
            .background(if (enabled) color else color.copy(alpha = 0.45f))
            .onSizeChanged { trackWidthPx = it.width }
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = text
                if (enabled && !loading) onClick(label = text) { latestOnClick(); true } else disabled()
            }
            .pointerInput(canSlide, maxPx) {
                if (!canSlide) return@pointerInput
                detectHorizontalDragGestures(
                    onDragEnd = {
                        scope.launch {
                            if (offset.value >= maxPx * 0.85f) {
                                offset.animateTo(maxPx)
                                fired = true
                                latestOnClick()
                            } else {
                                offset.animateTo(0f)
                            }
                        }
                    },
                    onDragCancel = { scope.launch { offset.animateTo(0f) } }
                ) { change, dragAmount ->
                    change.consume()
                    scope.launch { offset.snapTo((offset.value + dragAmount).coerceIn(0f, maxPx)) }
                }
            }
            .padding(inset),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            if (loading) text else "Slide to ${text.lowercase()}",
            style = SkyType.button17,
            color = HeroColors.onRed,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = knob + 12.dp, end = 12.dp)
                .alpha(1f - progress * 0.9f)
        )
        Box(
            Modifier
                .offset { IntOffset(offset.value.roundToInt(), 0) }
                .size(knob)
                .clip(CircleShape)
                .background(HeroColors.onRed),
            contentAlignment = Alignment.Center
        ) {
            if (loading) CircularProgressIndicator(Modifier.size(18.dp), color = color, strokeWidth = 2.dp)
            else SkyIcon(SkyIcons.chevRight, color)
        }
    }
}

/** Translucent pill on the dark hero card (Start break, Change photo) */
@Composable
fun HeroGlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
    height: Dp = 52.dp
) {
    Row(
        modifier = modifier
            .height(height)
            .clip(CircleShape)
            .background(HeroGlass)
            .border(1.dp, HeroGlassBorder, CircleShape)
            .clickable(enabled = enabled && !loading, role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) { ButtonContent(text, SkyType.button16, if (enabled) HeroColors.text else HeroColors.text3, icon, loading) }
}

/** Badge on the dark hero card */
@Composable
fun HeroBadge(text: String, color: Color, modifier: Modifier = Modifier, dot: Boolean = true) {
    SkyBadge(text, HeroGlass, color, modifier, dot = dot, border = HeroGlassBorder)
}

/** Big screen title for a tab ("Leave", "Monthly", "Profile") */
@Composable
fun SkyScreenTitle(text: String, modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = SkyType.screenTitle, color = SkyTheme.colors.text, modifier = Modifier.weight(1f))
        trailing?.invoke()
    }
}

/** Section heading with an optional red action ("This week · See all") */
@Composable
fun SkySectionTitle(text: String, modifier: Modifier = Modifier, action: String? = null, onAction: (() -> Unit)? = null) {
    val c = SkyTheme.colors
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = SkyType.sectionTitle, color = c.text, modifier = Modifier.weight(1f))
        if (action != null && onAction != null) {
            Text(
                action,
                style = SkyType.button14,
                color = c.red,
                modifier = Modifier.clip(CircleShape).clickable(onClick = onAction).padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }
    }
}

/** Back button + title for pushed screens (Notifications, Change password, Payslip) */
@Composable
fun SkyTopBar(title: String, onBack: () -> Unit, modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null) {
    val c = SkyTheme.colors
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(c.surface)
                .border(1.dp, c.border, CircleShape)
                .clickable(role = Role.Button, onClick = onBack),
            contentAlignment = Alignment.Center
        ) { SkyIcon(SkyIcons.back, c.text, contentDescription = "Back") }
        Text(title, style = SkyType.greetingName, color = c.text, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        trailing?.invoke()
    }
}

/** Initials (or photo, by the caller) in a red circle */
@Composable
fun SkyAvatarInitials(initials: String, modifier: Modifier = Modifier, size: Dp = 48.dp, style: TextStyle = SkyType.button17) {
    val c = SkyTheme.colors
    Box(modifier.size(size).clip(CircleShape).background(c.red), contentAlignment = Alignment.Center) {
        Text(initials, style = style, color = c.onRed)
    }
}

/** Two-option switch (Calendar | Daily log): selected = ink pill */
@Composable
fun SkySegmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = SkyTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(c.surface)
            .border(1.dp, c.border, CircleShape)
            .padding(4.dp)
    ) {
        options.forEachIndexed { i, label ->
            val active = i == selected
            Box(
                Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(CircleShape)
                    .background(if (active) c.ink else Color.Transparent)
                    .clickable(role = Role.Tab) { onSelect(i) },
                contentAlignment = Alignment.Center
            ) {
                Text(label, style = SkyType.button14, color = if (active) c.onInk else c.text2)
            }
        }
    }
}

/** Thin progress bar (red on surface2) */
@Composable
fun SkyProgressBar(fraction: Float, modifier: Modifier = Modifier, color: Color = SkyTheme.colors.red, track: Color = SkyTheme.colors.surface2, height: Dp = 10.dp) {
    Box(modifier.fillMaxWidth().height(height).clip(CircleShape).background(track)) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).height(height).clip(CircleShape).background(color))
    }
}

/** Row inside a card: icon circle, label above value, optional trailing */
@Composable
fun SkyInfoRow(
    @DrawableRes icon: Int,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    val c = SkyTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        IconCircle(icon, c.surface2, c.text)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = SkyType.caption, color = c.text2)
            Text(value, style = SkyType.rowTitle, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        trailing?.invoke()
    }
}

/** Small round icon button (bell, close, month arrows) */
@Composable
fun SkyIconButton(
    @DrawableRes icon: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    enabled: Boolean = true,
    contentDescription: String? = null,
    background: Color = SkyTheme.colors.surface,
    tint: Color = SkyTheme.colors.text,
    elevated: Boolean = false
) {
    val c = SkyTheme.colors
    Box(
        modifier = modifier
            .size(size)
            .then(if (elevated) Modifier.shadow(10.dp, CircleShape, ambientColor = Color(0x12000000), spotColor = Color(0x12000000)) else Modifier)
            .clip(CircleShape)
            .background(background)
            .border(1.dp, c.border, CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) { SkyIcon(icon, if (enabled) tint else c.text3, contentDescription = contentDescription) }
}

/** Divider line in the border colour */
@Composable
fun SkyDivider(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(SkyTheme.colors.border))
}

/** Container used for dialogs (the Figma "Overlay" cards) */
@Composable
fun SkyDialogCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = SkyTheme.colors.surface,
        border = BorderStroke(1.dp, SkyTheme.colors.border)
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

/** 48 x 28 switch from the design: red track when on, grey when off, white thumb */
@Composable
fun SkyToggle(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val c = SkyTheme.colors
    val offset by androidx.compose.animation.core.animateDpAsState(if (checked) 22.dp else 2.dp, label = "toggle")
    Box(
        modifier = modifier
            .size(width = 48.dp, height = 28.dp)
            .alpha(if (enabled) 1f else 0.5f)
            .clip(CircleShape)
            .background(if (checked) c.red else if (c.isDark) c.surface2 else c.border)
            .clickable(enabled = enabled, role = Role.Switch) { onCheckedChange(!checked) }
    ) {
        Box(
            Modifier
                .padding(start = offset, top = 2.dp)
                .size(24.dp)
                .shadow(2.dp, CircleShape)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}
