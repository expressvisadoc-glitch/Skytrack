package com.skypass.skytrack.ui.home

import com.skypass.skytrack.ui.components.buttonNavigationBarHeight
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.skypass.skytrack.data.local.Session
import com.skypass.skytrack.data.remote.AttendanceDto
import com.skypass.skytrack.data.remote.LeaveBalanceItemDto
import com.skypass.skytrack.data.remote.MonthlyAttendanceDto
import com.skypass.skytrack.data.reminders.ReminderRules
import com.skypass.skytrack.ui.components.SkyShimmerBox
import com.skypass.skytrack.ui.components.BadgeTone
import com.skypass.skytrack.ui.components.HeroBadge
import com.skypass.skytrack.ui.components.HeroCard
import com.skypass.skytrack.ui.components.HeroGlassButton
import com.skypass.skytrack.ui.components.IconCircle
import com.skypass.skytrack.ui.components.SkyAvatar
import com.skypass.skytrack.ui.components.SkyBadge
import com.skypass.skytrack.ui.components.SkyCard
import com.skypass.skytrack.ui.components.SkyChip
import com.skypass.skytrack.ui.components.SkyIcon
import com.skypass.skytrack.ui.components.SkyIconButton
import com.skypass.skytrack.ui.components.SkyIcons
import com.skypass.skytrack.ui.components.SkyProgressBar
import com.skypass.skytrack.ui.components.SkySectionTitle
import com.skypass.skytrack.ui.components.SkySlideButton
import com.skypass.skytrack.ui.components.SkyStatusBadge
import com.skypass.skytrack.ui.components.SkyTrackBottomNavigationDock
import com.skypass.skytrack.ui.components.SkyTrackDialog
import com.skypass.skytrack.ui.components.SkyTrackDialogType
import com.skypass.skytrack.ui.components.SkyTrackNavTab
import com.skypass.skytrack.ui.components.SoftPanel
import com.skypass.skytrack.ui.components.StatRow
import com.skypass.skytrack.ui.components.StatTile
import com.skypass.skytrack.ui.theme.HeroColors
import com.skypass.skytrack.ui.theme.SkyTheme
import com.skypass.skytrack.ui.theme.SkyType
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay

private val OFFICE_ZONE: ZoneId = ZoneId.of("Asia/Kolkata")
private val TIME_12: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)

/**
 * Home (Figma: Home / Not checked in · Working · On break · Checked out · Salary shown).
 * Greeting, the dark punch clock, Today's figures, this month's salary, leave balances, month progress and this week.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    session: Session,
    viewModel: HomeViewModel,
    salaryViewModel: SalaryViewModel,
    overviewViewModel: HomeOverviewViewModel,
    onLogout: () -> Unit,
    onOpenLeave: () -> Unit,
    onOpenMonthlyStatistics: () -> Unit,
    onOpenProfile: () -> Unit = {},
    unreadNotifications: Int = 0,
    onOpenNotifications: () -> Unit = {},
    /** Pull to refresh: what Home shows from outside this screen (bell count, name, photo, shift) */
    onRefreshShared: () -> Unit = {}
) {
    val c = SkyTheme.colors
    val state by viewModel.state.collectAsState()
    val salaryState by salaryViewModel.state.collectAsState()
    val overview by overviewViewModel.state.collectAsState()

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                // Salary figures are dropped when the app leaves the foreground
                salaryViewModel.hide()
            }
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshTimers()
                viewModel.loadToday(session)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(session.token) {
        viewModel.loadToday(session)
        overviewViewModel.load(session)
    }

    // Recalculate a revealed salary card (and the month figures) whenever attendance settles after a change
    LaunchedEffect(state.attendance?.login, state.attendance?.logout, state.attendance?.breakStartedAt, state.isActionLoading) {
        if (!state.isActionLoading) {
            salaryViewModel.refreshIfRevealed(session)
        }
    }

    if (state.error != null) {
        SkyTrackDialog(
            title = "SkyTrack",
            message = state.error.orEmpty(),
            type = SkyTrackDialogType.ERROR,
            confirmText = "OK",
            onConfirm = viewModel::clearError,
            onDismissRequest = viewModel::clearError
        )
    }

    val attendance = state.attendance
    val hasStarted = !attendance?.login.isNullOrBlank()
    val hasEnded = !attendance?.logout.isNullOrBlank()

    // Live work time (break excluded), ticking while checked in
    var workedSeconds by remember { mutableLongStateOf(0L) }
    var nowTick by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(attendance?.login, attendance?.logout, attendance?.workedMinutes, hasStarted, hasEnded, state.breakSeconds) {
        if (hasStarted && !hasEnded) {
            val checkIn = parseInstant(attendance?.login)
            while (true) {
                nowTick = System.currentTimeMillis()
                val span = Duration.between(checkIn, Instant.ofEpochMilli(nowTick)).seconds.coerceAtLeast(0)
                workedSeconds = (span - state.breakSeconds).coerceAtLeast(0)
                delay(1000)
            }
        } else if (hasStarted && hasEnded) {
            workedSeconds = attendance?.workedMinutes?.let { it * 60L } ?: run {
                val span = Duration.between(parseInstant(attendance?.login), parseInstant(attendance?.logout)).seconds.coerceAtLeast(0)
                (span - state.breakSeconds).coerceAtLeast(0)
            }
        } else {
            workedSeconds = 0L
        }
    }

    val shift = remember(session.workShiftName) { ShiftInfo.parse(session.workShiftName) }
    val isInitialLoad = state.isLoading && attendance == null && overview.updatedAt == null

    Box(Modifier.fillMaxSize().background(c.bg)) {
        PullToRefreshBox(
            isRefreshing = overview.isRefreshing && overview.updatedAt != null,
            onRefresh = {
                viewModel.loadToday(session)                 // attendance_today: the punch clock and Today
                overviewViewModel.load(session)              // leave_balance + attendance_monthly: balances, month, this week
                salaryViewModel.refreshIfRevealed(session)   // salary_summary, only while the amount is shown
                onRefreshShared()                            // notifications count + get_profile
            },
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(top = 12.dp, bottom = 100.dp + buttonNavigationBarHeight()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Greeting(session, unreadNotifications, onOpenNotifications, onOpenProfile)

                if (isInitialLoad) {
                    HomeSkeleton()
                } else {
                    PunchClock(
                        attendance = attendance,
                        shift = shift,
                        hasStarted = hasStarted,
                        hasEnded = hasEnded,
                        isOnBreak = state.isOnBreak,
                        workedSeconds = workedSeconds,
                        nowMillis = nowTick,
                        busy = state.isActionLoading || state.isStartingWork || state.isEndingWork,
                        isStarting = state.isStartingWork,
                        isEnding = state.isEndingWork,
                        onCheckIn = { viewModel.startWork(session) },
                        onCheckOut = { viewModel.endWork(session) },
                        onToggleBreak = { viewModel.toggleBreak(session) },
                        onUndoCheckOut = { viewModel.undoCheckout(session) }
                    )

                    TodayPanel(attendance, shift, hasStarted, hasEnded, workedSeconds, state.breakSeconds)

                    SalaryCard(
                        state = salaryState,
                        onToggle = { salaryViewModel.toggle(session) },
                        onRetry = { salaryViewModel.retry(session) }
                    )

                    overview.balance?.let { b ->
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            LeaveBalanceCard("Casual leave", b.casual, SkyIcons.umbrella, highlight = true, onClick = onOpenLeave, modifier = Modifier.weight(1f))
                            LeaveBalanceCard("Sick leave", b.sick, SkyIcons.medical, highlight = false, onClick = onOpenLeave, modifier = Modifier.weight(1f))
                        }
                    }

                    overview.summary?.let { s ->
                        MonthProgress(
                            present = s.presentDays,
                            workingDays = s.workingDays,
                            late = overview.lateDays,
                            leave = s.leaveDays ?: 0,
                            // The server counts today as absent until a check-in arrives; today isn't over yet
                            absent = (s.absentDays - if (overview.week.any { d ->
                                d.date.take(10) == com.skypass.skytrack.util.AttendanceDates.today() &&
                                    d.status.equals("absent", ignoreCase = true) &&
                                    d.login.isNullOrBlank() && d.rawCheckIn.isNullOrBlank()
                            } && attendance?.login.isNullOrBlank()) 1 else 0).coerceAtLeast(0),
                            onClick = onOpenMonthlyStatistics
                        )
                    }

                    if (overview.week.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SkySectionTitle("This week", action = "See all", onAction = onOpenMonthlyStatistics)
                            overview.week.forEach { day -> WeekDayRow(day, todayLive = if (day.date.take(10) == LocalDate.now(OFFICE_ZONE).toString()) attendance else null, workedSeconds = workedSeconds) }
                        }
                    }

                    Text(
                        text = overview.updatedAt?.let { "Last updated ${it.format(TIME_12)} · Pull down to refresh" } ?: "Pull down to refresh",
                        style = SkyType.caption,
                        color = c.text3,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        SkyTrackBottomNavigationDock(
            currentTab = SkyTrackNavTab.HOME,
            modifier = Modifier.align(Alignment.BottomCenter),
            onHomeClick = { },
            onLeavesClick = onOpenLeave,
            onAnalyticsClick = onOpenMonthlyStatistics,
            onProfileClick = onOpenProfile
        )
    }
}

/** Shift name and times from the server's shift label, e.g. "General Shift (10:00 - 19:00)" */
internal data class ShiftInfo(val name: String, val start: LocalTime?, val end: LocalTime?) {
    val timesLabel: String?
        get() = if (start != null && end != null) "${start.format(TIME_12)} – ${end.format(TIME_12)}" else null

    companion object {
        fun parse(label: String?): ShiftInfo {
            val text = label.orEmpty().trim()
            val name = text.substringBefore("(").trim().ifBlank { "Your shift" }
            val times = Regex("""(\d{1,2}):(\d{2})""").findAll(text).mapNotNull { m ->
                val h = m.groupValues[1].toInt(); val min = m.groupValues[2].toInt()
                if (h in 0..23 && min in 0..59) LocalTime.of(h, min) else null
            }.toList()
            return ShiftInfo(name, times.getOrNull(0) ?: ReminderRules.shiftStart(text), times.getOrNull(1))
        }
    }
}

@Composable
private fun Greeting(session: Session, unread: Int, onBell: () -> Unit, onProfile: () -> Unit) {
    val c = SkyTheme.colors
    val hour = LocalTime.now().hour
    val greeting = when {
        hour < 12 -> "Good morning,"
        hour < 17 -> "Good afternoon,"
        else -> "Good evening,"
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        SkyAvatar(session.name, session.profilePhotoUrl, modifier = Modifier.clickable(onClick = onProfile))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(greeting, style = SkyType.subtitle, color = c.text2)
            Text(
                session.name.trim().substringBefore(" ").ifBlank { session.employeeId },
                style = SkyType.greetingName,
                color = c.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        SkyChip(LocalDate.now().format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH)))
        Box {
            SkyIconButton(
                SkyIcons.bell,
                onClick = onBell,
                elevated = true,
                contentDescription = if (unread > 0) "Notifications, $unread unread" else "Notifications"
            )
            if (unread > 0) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 2.dp, y = (-2).dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(c.red),
                    contentAlignment = Alignment.Center
                ) {
                    Text(if (unread > 9) "9+" else unread.toString(), style = SkyType.micro.copy(fontWeight = SkyType.number20.fontWeight), color = c.onRed)
                }
            }
        }
    }
}

@Composable
private fun PunchClock(
    attendance: AttendanceDto?,
    shift: ShiftInfo,
    hasStarted: Boolean,
    hasEnded: Boolean,
    isOnBreak: Boolean,
    workedSeconds: Long,
    nowMillis: Long,
    busy: Boolean,
    isStarting: Boolean,
    isEnding: Boolean,
    onCheckIn: () -> Unit,
    onCheckOut: () -> Unit,
    onToggleBreak: () -> Unit,
    onUndoCheckOut: () -> Unit
) {
    val h = HeroColors
    // The server lets an employee take back a check-out for 15 minutes; offer it only while that holds
    var canUndo by remember { mutableStateOf(false) }
    LaunchedEffect(hasEnded, attendance?.logout) {
        canUndo = false
        if (!hasEnded) return@LaunchedEffect
        val deadline = parseInstant(attendance?.logout).plusSeconds(UNDO_CHECKOUT_WINDOW_SECONDS)
        while (Instant.now().isBefore(deadline)) {
            canUndo = true
            delay(Duration.between(Instant.now(), deadline).toMillis().coerceIn(1L, 30_000L))
        }
        canUndo = false
    }
    val isLate = attendance?.status.equals("late", ignoreCase = true)
    val checkInTime = displayTime(attendance?.login)
    HeroCard {
        // Status badge
        when {
            !hasStarted -> HeroBadge("Ready", h.text2)
            hasEnded -> HeroBadge("Done for today", h.success)
            isOnBreak -> HeroBadge("On break", h.warning)
            isLate -> HeroBadge("Working · Late", h.warning)
            else -> HeroBadge("Working · On time", h.success)
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            val shiftLine = when {
                !hasStarted && shift.start != null -> "${shift.name} · starts ${shift.start.format(TIME_12)}"
                shift.timesLabel != null -> "${shift.name} · ${shift.timesLabel}"
                else -> shift.name
            }
            Text(shiftLine, style = SkyType.subtitle, color = h.text2, maxLines = 1, overflow = TextOverflow.Ellipsis)
            when {
                !hasStarted -> {
                    Text("00:00:00", style = SkyType.clock, color = h.text3)
                    Text("Not checked in yet", style = SkyType.body, color = h.text2)
                }
                hasEnded -> {
                    Text(formatHoursMinutes(workedSeconds), style = SkyType.clock, color = h.text)
                    Text("Worked today · in $checkInTime · out ${displayTime(attendance?.logout)}", style = SkyType.body, color = h.text2)
                }
                isOnBreak -> {
                    val breakStart = attendance?.breakStartedAt?.let { ReminderRules.parseInstant(it) }
                    val breakSeconds = breakStart?.let { Duration.between(it, Instant.ofEpochMilli(nowMillis)).seconds.coerceAtLeast(0) } ?: 0
                    val elapsed = formatMinutesSeconds(breakSeconds)
                    Text(elapsed, style = SkyType.clock, color = h.warning, modifier = Modifier.semantics { contentDescription = "Break time $elapsed" })
                    Text("On break · $elapsed elapsed", style = SkyType.body, color = h.text2)
                }
                else -> {
                    val clock = formatClock(workedSeconds)
                    Text(clock, style = SkyType.clock, color = h.text, modifier = Modifier.semantics { contentDescription = "Worked $clock" })
                    Text("Working since $checkInTime", style = SkyType.body, color = h.text2)
                }
            }
        }

        // Result line
        when {
            hasEnded -> ResultLine(SkyIcons.check, h.success, "Checked out at ${displayTime(attendance?.logout)}. See you tomorrow.")
            hasStarted && !isOnBreak && isLate -> ResultLine(SkyIcons.alert, h.warning, "Checked in at $checkInTime. You were late today.")
            hasStarted && !isOnBreak -> ResultLine(SkyIcons.check, h.success, "Checked in at $checkInTime. You're on time.")
        }

        // Actions
        when {
            !hasStarted -> SkySlideButton("Check in", onClick = onCheckIn, loading = isStarting, enabled = !busy || isStarting)
            hasEnded -> if (canUndo) {
                HeroGlassButton("Undo check-out", onClick = onUndoCheckOut, icon = SkyIcons.undo, loading = busy, enabled = !busy, modifier = Modifier.fillMaxWidth())
                ResultLine(SkyIcons.info, h.text2, "Checked out by mistake? You can undo it for 15 minutes.")
            }
            isOnBreak -> {
                EndBreakButton(onClick = onToggleBreak, loading = busy)
                ResultLine(SkyIcons.info, h.text2, "End your break before checking out.")
            }
            else -> {
                SkySlideButton("Check out", onClick = onCheckOut, loading = isEnding, enabled = !busy || isEnding)
                HeroGlassButton("Start break", onClick = onToggleBreak, icon = SkyIcons.coffee, loading = busy && !isEnding, enabled = !busy, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

/** Light pill on the dark punch clock (Figma: Break action on "Home / On break") */
@Composable
private fun EndBreakButton(onClick: () -> Unit, loading: Boolean) {
    val h = HeroColors
    Row(
        Modifier
            .fillMaxWidth()
            .height(60.dp)
            .clip(CircleShape)
            .background(h.ink)
            .clickable(enabled = !loading, role = Role.Button, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (loading) {
            CircularProgressIndicator(Modifier.size(20.dp), color = h.onInk, strokeWidth = 2.dp)
        } else {
            SkyIcon(SkyIcons.coffee, h.onInk)
            Spacer(Modifier.width(8.dp))
            Text("End break", style = SkyType.button16, color = h.onInk)
        }
    }
}

@Composable
private fun ResultLine(icon: Int, color: Color, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
        SkyIcon(icon, color, size = 16.dp, modifier = Modifier.padding(top = 1.dp))
        Text(text, style = SkyType.subtitleMedium, color = color, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun TodayPanel(attendance: AttendanceDto?, shift: ShiftInfo, hasStarted: Boolean, hasEnded: Boolean, workedSeconds: Long, breakSeconds: Long) {
    SoftPanel(title = "Today", trailing = { SkyChip(shift.name, bordered = false, textColor = SkyTheme.colors.text2) }) {
        StatRow {
            StatTile("Check-in", if (hasStarted) displayTime(attendance?.login) else "—", Modifier.weight(1f), icon = SkyIcons.clock)
            StatTile("Breaks", if (breakSeconds > 0) formatShortDuration(breakSeconds) else "0m", Modifier.weight(1f), icon = SkyIcons.coffee)
        }
        StatRow {
            StatTile(if (hasEnded) "Worked" else "Worked so far", formatShortDuration(workedSeconds), Modifier.weight(1f), icon = SkyIcons.timer)
            StatTile("Check-out", if (hasEnded) displayTime(attendance?.logout) else "—", Modifier.weight(1f), icon = SkyIcons.logout)
        }
    }
}

@Composable
private fun LeaveBalanceCard(title: String, item: LeaveBalanceItemDto?, icon: Int, highlight: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = SkyTheme.colors
    val total = ((item?.allocated ?: 0f) + (item?.adjusted ?: 0f))
    val available = item?.balance ?: (total - (item?.used ?: 0f))
    SkyCard(modifier = modifier, onClick = onClick, verticalSpacing = 10.dp) {
        IconCircle(icon, if (highlight) c.redSoft else c.surface2, if (highlight) c.red else c.text, size = 44.dp)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = SkyType.subtitle, color = c.text2)
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(formatDays(available), style = SkyType.bigNumber, color = if (highlight) c.red else c.text)
                Text("of ${formatDays(total)} available", style = SkyType.caption, color = c.text2, modifier = Modifier.padding(bottom = 5.dp))
            }
        }
    }
}

@Composable
private fun MonthProgress(present: Int, workingDays: Int, late: Int, leave: Int, absent: Int, onClick: () -> Unit) {
    val c = SkyTheme.colors
    val monthName = LocalDate.now().format(DateTimeFormatter.ofPattern("MMMM", Locale.ENGLISH))
    SkyCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text("$monthName workdays", style = SkyType.bodyMedium, color = c.text, modifier = Modifier.weight(1f))
            Text(present.toString(), style = SkyType.number20, color = c.red)
            Text(" / $workingDays", style = SkyType.body, color = c.text2)
        }
        SkyProgressBar(if (workingDays > 0) present.toFloat() / workingDays else 0f)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SkyStatusBadge("$late late", if (late > 0) BadgeTone.WARNING else BadgeTone.NEUTRAL)
            SkyStatusBadge("$leave leave", BadgeTone.NEUTRAL)
            SkyStatusBadge("$absent absent", if (absent > 0) BadgeTone.DANGER else BadgeTone.NEUTRAL)
        }
    }
}

@Composable
private fun WeekDayRow(day: MonthlyAttendanceDto, todayLive: AttendanceDto?, workedSeconds: Long) {
    val c = SkyTheme.colors
    val date = runCatching { LocalDate.parse(day.date.take(10)) }.getOrNull()
    val isToday = todayLive != null
    val checkIn = todayLive?.login ?: day.login ?: day.rawCheckIn
    val checkOut = todayLive?.logout ?: day.logout ?: day.rawCheckOut
    // Today without a check-in is not an absence yet
    val status = day.status.lowercase().let {
        if (it == "absent" && checkIn.isNullOrBlank() && day.date.take(10) == com.skypass.skytrack.util.AttendanceDates.today()) "today" else it
    }
    val title = when {
        !checkIn.isNullOrBlank() && !checkOut.isNullOrBlank() -> "${displayTime(checkIn)} – ${displayTime(checkOut)}"
        !checkIn.isNullOrBlank() && isToday -> "${displayTime(checkIn)} – now"
        !checkIn.isNullOrBlank() -> displayTime(checkIn)
        status == "leave" -> "On leave"
        status == "holiday" -> "Holiday"
        status == "weekend" -> "Week off"
        status == "absent" -> "No check-in"
        status == "today" -> "Not checked in yet"
        else -> "—"
    }
    val subtitle = when {
        isToday && checkOut.isNullOrBlank() && !checkIn.isNullOrBlank() -> "${formatShortDuration(workedSeconds)} so far"
        day.workedMinutes != null && day.workedMinutes > 0 -> "${formatShortDuration(day.workedMinutes * 60L)} worked"
        !day.hours.isNullOrBlank() && day.hours != "—" -> "${day.hours} worked"
        else -> date?.format(DateTimeFormatter.ofPattern("d MMMM", Locale.ENGLISH)).orEmpty()
    }
    val (label, tone) = when {
        isToday && checkOut.isNullOrBlank() && !checkIn.isNullOrBlank() -> "Working" to BadgeTone.SUCCESS
        status == "late" -> "Late" to BadgeTone.WARNING
        status == "present" -> "On time" to BadgeTone.SUCCESS
        status == "absent" -> "Absent" to BadgeTone.DANGER
        status == "today" -> "Today" to BadgeTone.NEUTRAL
        status == "leave" -> "Leave" to BadgeTone.NEUTRAL
        status == "holiday" -> "Holiday" to BadgeTone.NEUTRAL
        status == "weekend" -> "Week off" to BadgeTone.NEUTRAL
        status == "incomplete" -> "Incomplete" to BadgeTone.WARNING
        else -> day.status.replaceFirstChar { it.uppercase() } to BadgeTone.NEUTRAL
    }
    SkyCard(radius = 22.dp, padding = androidx.compose.foundation.layout.PaddingValues(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(
                Modifier
                    .width(50.dp)
                    .height(54.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (isToday) c.ink else c.surface2),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(date?.format(DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH))?.uppercase().orEmpty(), style = SkyType.micro, color = if (isToday) c.onInk else c.text2)
                Text(date?.dayOfMonth?.toString().orEmpty(), style = SkyType.button17.copy(fontWeight = SkyType.number20.fontWeight), color = if (isToday) c.onInk else c.text)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = SkyType.rowTitle, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = SkyType.subtitle, color = c.text2, maxLines = 1)
            }
            SkyStatusBadge(label, tone)
        }
    }
}

/** Figma: Home / Loading — grey placeholders while today's attendance loads */
@Composable
private fun HomeSkeleton() {
    listOf(250.dp, 200.dp, 170.dp, 120.dp).forEach { height ->
        SkyShimmerBox(Modifier.fillMaxWidth().height(height), RoundedCornerShape(24.dp))
    }
    Spacer(Modifier.height(4.dp))
}

// ---------- formatting ----------

private fun formatDays(value: Float): String = if (value % 1f == 0f) value.toInt().toString() else String.format(Locale.ENGLISH, "%.1f", value)

private fun formatClock(seconds: Long): String {
    val s = seconds.coerceAtLeast(0)
    return String.format(Locale.ENGLISH, "%02d:%02d:%02d", s / 3600, (s % 3600) / 60, s % 60)
}

private fun formatMinutesSeconds(seconds: Long): String {
    val s = seconds.coerceAtLeast(0)
    return if (s >= 3600) formatClock(s) else String.format(Locale.ENGLISH, "%02d:%02d", s / 60, s % 60)
}

/** "8h 17m" */
private fun formatHoursMinutes(seconds: Long): String {
    val m = seconds.coerceAtLeast(0) / 60
    return "${m / 60}h ${m % 60}m"
}

/** "3h 12m", "45m" */
private fun formatShortDuration(seconds: Long): String {
    val m = seconds.coerceAtLeast(0) / 60
    return if (m >= 60) "${m / 60}h ${String.format(Locale.ENGLISH, "%02d", m % 60)}m" else "${m}m"
}

/** Matches UNDO_CHECKOUT_WINDOW_MINUTES on the server */
private const val UNDO_CHECKOUT_WINDOW_SECONDS = 15 * 60L

private fun parseInstant(timeStr: String?): Instant {
    if (timeStr.isNullOrBlank()) return Instant.now()
    val trimmed = timeStr.trim()
    ReminderRules.parseInstant(trimmed)?.let { return it }
    return runCatching {
        val time = when {
            trimmed.contains("AM", true) || trimmed.contains("PM", true) -> LocalTime.parse(trimmed.uppercase(), DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH))
            trimmed.count { it == ':' } == 2 -> LocalTime.parse(trimmed, DateTimeFormatter.ofPattern("HH:mm:ss"))
            else -> LocalTime.parse(trimmed, DateTimeFormatter.ofPattern("HH:mm"))
        }
        LocalDate.now(OFFICE_ZONE).atTime(time).atZone(OFFICE_ZONE).toInstant()
    }.getOrDefault(Instant.now())
}

/** "9:52 AM" in the phone's time zone; "—" when missing */
private fun displayTime(timeStr: String?): String {
    if (timeStr.isNullOrBlank()) return "—"
    return runCatching { parseInstant(timeStr).atZone(ZoneId.systemDefault()).format(TIME_12) }.getOrDefault(timeStr)
}
