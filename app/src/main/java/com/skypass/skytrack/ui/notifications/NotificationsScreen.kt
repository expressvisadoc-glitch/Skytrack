package com.skypass.skytrack.ui.notifications

import com.skypass.skytrack.ui.components.buttonNavigationBarHeight
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.skypass.skytrack.data.local.Session
import com.skypass.skytrack.data.remote.NotificationDto
import com.skypass.skytrack.ui.components.SkyShimmerList
import com.skypass.skytrack.ui.components.IconCircle
import com.skypass.skytrack.ui.components.SkyCard
import com.skypass.skytrack.ui.components.SkyIcon
import com.skypass.skytrack.ui.components.SkyIcons
import com.skypass.skytrack.ui.components.SkyOutlineButton
import com.skypass.skytrack.ui.components.SkyTopBar
import com.skypass.skytrack.ui.theme.SkyColors
import com.skypass.skytrack.ui.theme.SkyTheme
import com.skypass.skytrack.ui.theme.SkyType
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    session: Session,
    viewModel: NotificationsViewModel,
    onBack: () -> Unit,
    onOpenScreen: (String) -> Unit
) {
    val c = SkyTheme.colors
    val state by viewModel.state.collectAsState()

    LaunchedEffect(session.token) {
        viewModel.open(session.token)
    }
    BackHandler(onBack = onBack)
    var pulling by remember { mutableStateOf(false) }
    LaunchedEffect(state.isLoading) { if (!state.isLoading) pulling = false }

    PullToRefreshBox(
        isRefreshing = pulling && state.isLoading,
        onRefresh = { pulling = true; viewModel.open(session.token) },
        modifier = Modifier.fillMaxSize().background(c.bg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(top = 12.dp, bottom = 24.dp + buttonNavigationBarHeight()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SkyTopBar("Notifications", onBack = onBack)

            when {
                state.isLoading && state.items.isEmpty() -> SkyShimmerList(rows = 5)
                state.error != null && state.items.isEmpty() -> EmptyMessage(
                    title = "Notifications unavailable",
                    message = state.error.orEmpty(),
                    actionLabel = "Try again",
                    onAction = { viewModel.open(session.token) }
                )
                state.items.isEmpty() -> EmptyMessage(
                    title = "No notifications yet",
                    message = "Shift reminders and updates about your attendance, leave and salary will appear here."
                )
                else -> {
                    val zone = ZoneId.systemDefault()
                    val today = LocalDate.now(zone)
                    state.items.groupBy { group(it.createdAt, today, zone) }.toSortedMap().forEach { (g, items) ->
                        Text(g.label, style = SkyType.subtitle.copy(fontWeight = FontWeight.SemiBold), color = c.text2)
                        items.forEach { item ->
                            NotificationCard(item, timeLabel(item.createdAt, g, zone)) { onOpenScreen(item.data?.screen ?: "home") }
                        }
                    }
                    if (state.hasMore) {
                        SkyOutlineButton(
                            text = "Show older",
                            onClick = { viewModel.loadMore(session.token) },
                            loading = state.isLoadingMore,
                            height = 46.dp
                        )
                    }
                }
            }
        }
    }
}

private enum class Group(val label: String) { TODAY("Today"), YESTERDAY("Yesterday"), EARLIER("Earlier") }

private fun parseInstant(createdAt: String?): Instant? = createdAt?.let {
    runCatching { Instant.parse(it) }.getOrNull() ?: runCatching { java.time.OffsetDateTime.parse(it).toInstant() }.getOrNull()
}

private fun group(createdAt: String?, today: LocalDate, zone: ZoneId): Group {
    val date = parseInstant(createdAt)?.atZone(zone)?.toLocalDate() ?: return Group.EARLIER
    return when (date) {
        today -> Group.TODAY
        today.minusDays(1) -> Group.YESTERDAY
        else -> Group.EARLIER
    }
}

private fun timeLabel(createdAt: String?, group: Group, zone: ZoneId): String = when (group) {
    Group.TODAY -> formatNotificationTime(createdAt, zone = zone)
    Group.YESTERDAY -> "Yesterday"
    Group.EARLIER -> parseInstant(createdAt)?.let { DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH).withZone(zone).format(it) }.orEmpty()
}

/** Icon and tint for a notification type, as in the design (salary red, leave green, late amber, others grey) */
private data class Look(@DrawableRes val icon: Int, val background: Color, val tint: Color)

private fun look(type: String?, c: SkyColors, body: String? = null): Look {
    val t = type.orEmpty().lowercase()
    return when {
        // Approved, but some days are loss of pay: amber, not the "all good" green
        t == "leave_approved" && body.orEmpty().contains("unpaid", ignoreCase = true) -> Look(SkyIcons.calendar, c.warningSoft, c.warning)
        t == "absent" -> Look(SkyIcons.alert, c.redSoft, c.red)
        t.startsWith("salary") -> Look(SkyIcons.wallet, c.redSoft, c.red)
        t.startsWith("payslip") -> Look(SkyIcons.file, c.surface2, c.text)
        t == "leave_rejected" -> Look(SkyIcons.calendar, c.warningSoft, c.warning)
        t.startsWith("leave") -> Look(SkyIcons.calendar, c.successSoft, c.success)
        t.startsWith("late") -> Look(SkyIcons.alert, c.warningSoft, c.warning)
        t.startsWith("holiday") -> Look(SkyIcons.calendar, c.surface2, c.text)
        t.contains("reminder") || t.startsWith("attendance") || t.startsWith("check") || t == "not_checked_in" -> Look(SkyIcons.clock, c.surface2, c.text)
        else -> Look(SkyIcons.bell, c.surface2, c.text)
    }
}

@Composable
private fun NotificationCard(item: NotificationDto, time: String, onClick: () -> Unit) {
    val c = SkyTheme.colors
    val unread = item.readAt == null
    val l = look(item.type, c, item.body)
    SkyCard(onClick = onClick, padding = androidx.compose.foundation.layout.PaddingValues(14.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(l.background), contentAlignment = Alignment.Center) {
                SkyIcon(l.icon, l.tint)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        item.title.orEmpty(),
                        style = SkyType.rowTitle.copy(fontWeight = if (unread) FontWeight.Bold else FontWeight.SemiBold),
                        color = c.text,
                        modifier = Modifier.weight(1f)
                    )
                    Text(time, style = SkyType.caption, color = c.text2)
                    if (unread) Box(Modifier.size(8.dp).clip(CircleShape).background(c.red))
                }
                Text(item.body.orEmpty(), style = SkyType.subtitleMedium.copy(fontWeight = FontWeight.Normal), color = c.text2)
            }
        }
    }
}

@Composable
private fun EmptyMessage(title: String, message: String, actionLabel: String? = null, onAction: () -> Unit = {}) {
    val c = SkyTheme.colors
    Column(
        Modifier.fillMaxWidth().padding(top = 48.dp, start = 12.dp, end = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        IconCircle(SkyIcons.bell, c.surface2, c.text2, size = 56.dp, iconSize = 26.dp)
        Text(title, style = SkyType.cardTitle, color = c.text)
        Text(message, style = SkyType.body, color = c.text2, textAlign = TextAlign.Center)
        if (actionLabel != null) SkyOutlineButton(actionLabel, onClick = onAction, modifier = Modifier.padding(top = 6.dp))
    }
}

/** "Just now", "12 min ago", "3 h ago", then the local date and time */
internal fun formatNotificationTime(createdAt: String?, now: Instant = Instant.now(), zone: ZoneId = ZoneId.systemDefault()): String {
    val instant = createdAt?.let { runCatching { Instant.parse(it) }.getOrNull() ?: runCatching { java.time.OffsetDateTime.parse(it).toInstant() }.getOrNull() }
        ?: return ""
    val minutes = Duration.between(instant, now).toMinutes()
    return when {
        minutes < 1 -> "Just now"
        minutes < 60 -> "$minutes min ago"
        minutes < 24 * 60 -> "${minutes / 60} h ago"
        else -> DateTimeFormatter.ofPattern("d MMM, h:mm a", Locale.ENGLISH).withZone(zone).format(instant)
    }
}
