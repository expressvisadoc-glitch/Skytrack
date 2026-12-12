package com.skypass.skytrack.ui.monthly

import com.skypass.skytrack.ui.components.buttonNavigationBarHeight
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.skypass.skytrack.data.local.Session
import com.skypass.skytrack.data.remote.LeaveDto
import com.skypass.skytrack.data.remote.MonthlyAttendanceDto
import com.skypass.skytrack.ui.components.BadgeTone
import com.skypass.skytrack.ui.components.HeroBadge
import com.skypass.skytrack.ui.components.HeroCard
import com.skypass.skytrack.ui.components.IconCircle
import com.skypass.skytrack.ui.components.SkyCard
import com.skypass.skytrack.ui.components.SkyDivider
import com.skypass.skytrack.ui.components.SkyErrorBanner
import com.skypass.skytrack.ui.components.SkyIcon
import com.skypass.skytrack.ui.components.SkyIcons
import com.skypass.skytrack.ui.components.SkyInkButton
import com.skypass.skytrack.ui.components.SkyOutlineButton
import com.skypass.skytrack.ui.components.SkyProgressBar
import com.skypass.skytrack.ui.components.SkyScreenTitle
import com.skypass.skytrack.ui.components.SkySegmented
import com.skypass.skytrack.ui.components.SkyStatusBadge
import com.skypass.skytrack.ui.components.SkyTrackBottomNavigationDock
import com.skypass.skytrack.ui.components.SkyShimmerBox
import com.skypass.skytrack.ui.components.SkyShimmerLine
import com.skypass.skytrack.ui.components.SkyTrackNavTab
import com.skypass.skytrack.ui.components.SoftPanel
import com.skypass.skytrack.ui.components.StatRow
import com.skypass.skytrack.ui.components.StatTile
import com.skypass.skytrack.ui.theme.HeroColors
import com.skypass.skytrack.ui.theme.HeroGlass
import com.skypass.skytrack.ui.theme.SkyColors
import com.skypass.skytrack.ui.theme.SkyTheme
import com.skypass.skytrack.ui.theme.SkyType
import com.skypass.skytrack.util.AttendanceDates
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val MONTH_TITLE = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)
private val DAY_TITLE = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH)
private val TIME = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonthlyStatisticsScreen(
    viewModel: MonthlyStatisticsViewModel,
    session: Session? = null,
    onBack: () -> Unit,
    onOpenLeave: () -> Unit = {},
    onOpenProfile: () -> Unit = {},
    payslipsViewModel: PayslipsViewModel? = null
) {
    val c = SkyTheme.colors
    val state by viewModel.uiState.collectAsState()
    val payslipsState = payslipsViewModel?.state?.collectAsState()?.value
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var view by rememberSaveable { mutableIntStateOf(0) } // 0 Calendar, 1 Daily log
    var logFilter by rememberSaveable { mutableIntStateOf(0) }
    var selectedDate by rememberSaveable { mutableStateOf<String?>(null) }
    var showPayslips by rememberSaveable { mutableStateOf(false) }
    var pulling by remember { mutableStateOf(false) }

    var pdfFileToShow by remember { mutableStateOf<File?>(null) }
    var pdfBusy by remember { mutableStateOf<PdfAction?>(null) }
    var payslipFile by remember { mutableStateOf<File?>(null) }
    var payslipTitle by remember { mutableStateOf("") }

    LaunchedEffect(session?.token) {
        if (session != null) {
            viewModel.open(session.token)
            payslipsViewModel?.load(session)
        }
    }
    LaunchedEffect(state.isLoading) { if (!state.isLoading) pulling = false }

    val month = remember(state.selectedMonthRaw) {
        runCatching { YearMonth.parse(state.selectedMonthRaw.take(7)) }.getOrDefault(YearMonth.now())
    }
    val monthTitle = month.format(MONTH_TITLE)
    val today = remember { LocalDate.parse(AttendanceDates.today()) }
    val isCurrentMonth = month == YearMonth.from(today)
    val model = remember(state.attendance, state.leaves, month) { MonthModel.build(month, today, state.attendance, state.leaves) }

    // Default selection: today in the current month, otherwise the latest day with a record
    LaunchedEffect(month, model) {
        val current = selectedDate
        if (current == null || !current.startsWith(month.toString())) {
            selectedDate = if (isCurrentMonth) today.toString() else model.days.keys.maxOrNull()
        }
    }

    fun exportTimesheet(action: PdfAction, then: (File) -> Unit) {
        if (pdfBusy != null) return
        pdfBusy = action
        scope.launch {
            try {
                val file = withContext(Dispatchers.IO) {
                    TimesheetPdfGenerator.generateTimesheetPdf(
                        context = context,
                        monthRaw = state.summary?.month ?: month.toString(),
                        monthTitle = monthTitle,
                        session = session,
                        summary = state.summary,
                        attendance = state.attendance,
                        totalActiveHoursStr = state.totalActiveHoursStr
                    )
                }
                then(file)
            } catch (e: Exception) {
                Toast.makeText(context, "Couldn't create the timesheet: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                pdfBusy = null
            }
        }
    }

    if (showPayslips && payslipsState != null && payslipsViewModel != null && session != null) {
        PayslipsScreen(
            state = payslipsState,
            onBack = { showPayslips = false },
            onOpen = { m ->
                payslipsViewModel.open(session, m) { payslip ->
                    scope.launch {
                        try {
                            val file = withContext(Dispatchers.IO) { PayslipPdfGenerator.generate(context, payslip) }
                            payslipTitle = runCatching { YearMonth.parse(payslip.month).format(MONTH_TITLE) }.getOrDefault(payslip.month)
                            payslipFile = file
                        } catch (e: Exception) {
                            Toast.makeText(context, "Couldn't create the payslip: ${e.message}", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            },
            onRetry = { payslipsViewModel.load(session) }
        )
    } else {
        Box(Modifier.fillMaxSize().background(c.bg)) {
            PullToRefreshBox(
                isRefreshing = pulling,
                onRefresh = {
                    pulling = true
                    viewModel.retry()  // attendance_monthly (+ approved leave, today's late status)
                    if (session != null) payslipsViewModel?.load(session)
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
                    SkyScreenTitle("Monthly")
                    MonthSelector(
                        title = monthTitle,
                        canGoNext = !isCurrentMonth && month.isBefore(YearMonth.from(today)),
                        onPrevious = viewModel::loadPreviousMonth,
                        onNext = viewModel::loadNextMonth
                    )
                    SkySegmented(listOf("Calendar", "Daily log"), view, { view = it })

                    if (state.error != null && !state.isLoading) {
                        SkyErrorBanner(state.error ?: "Unable to load attendance.")
                        SkyOutlineButton("Try again", onClick = viewModel::retry)
                    }

                    if (state.isLoading && state.summary == null && state.attendance.isEmpty()) {
                        // First load of a month: shimmer placeholders where the month will appear
                        MonthlySkeleton()
                    } else {
                    MonthHero(model, state.totalActiveHoursStr, state.actualHoursNeededStr, isCurrentMonth)

                    if (view == 0) {
                        MonthFigures(model, state.totalActiveHoursStr, state.summary?.averageHours ?: "0h 00m")
                        CalendarCard(model, month, today, selectedDate) { selectedDate = it }
                        selectedDate?.let { date -> DayDetail(model, date, today) }
                        TimesheetCard(
                            monthTitle = monthTitle,
                            busy = pdfBusy,
                            onPreview = { exportTimesheet(PdfAction.PREVIEW) { pdfFileToShow = it } },
                            onShare = {
                                exportTimesheet(PdfAction.SHARE) {
                                    sharePdfFile(context, it, "Monthly Timesheet - $monthTitle")
                                }
                            },
                            onOpenExternal = { exportTimesheet(PdfAction.OPEN) { openPdfInExternalViewer(context, it) } }
                        )
                        if (payslipsViewModel != null && session != null) {
                            PayslipsEntry(onClick = { showPayslips = true })
                        }
                        SomethingWrongCard()
                    } else {
                        DailyLog(model, today, logFilter) { logFilter = it }
                    }
                    }

                    state.loadedAt?.let {
                        Text(
                            "Last updated ${it.format(TIME)} · Pull down to refresh",
                            style = SkyType.caption,
                            color = c.text3,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            SkyTrackBottomNavigationDock(
                currentTab = SkyTrackNavTab.STATISTICS,
                modifier = Modifier.align(Alignment.BottomCenter),
                onHomeClick = onBack,
                onLeavesClick = onOpenLeave,
                onAnalyticsClick = { },
                onProfileClick = onOpenProfile
            )
        }
    }

    // Payslip PDF; it holds salary data, so the file is deleted when the viewer closes
    payslipFile?.let { file ->
        TimesheetPdfViewerDialog(
            pdfFile = file,
            monthTitle = payslipTitle,
            employeeName = session?.name ?: "Employee",
            onDismiss = {
                file.delete()
                payslipFile = null
            },
            documentLabel = "Payslip",
            shareSubject = "Payslip - $payslipTitle"
        )
    }

    pdfFileToShow?.let { file ->
        TimesheetPdfViewerDialog(
            pdfFile = file,
            monthTitle = monthTitle,
            employeeName = session?.name ?: "Employee",
            onDismiss = { pdfFileToShow = null }
        )
    }
}

private enum class PdfAction { PREVIEW, SHARE, OPEN }

// ---------------------------------------------------------------------------------------------
// Day classification
// ---------------------------------------------------------------------------------------------

/** What a calendar day was, in the terms of the legend */
internal enum class DayKind(val label: String) {
    WORKING("Working"),
    WORKED("Present"),
    LATE("Late"),
    HALF_DAY("Half day"),
    ABSENT("Absent"),
    PAID_LEAVE("Paid leave"),
    UNPAID_LEAVE("Unpaid leave"),
    HOLIDAY("Public holiday"),
    WEEK_OFF("Week off"),
    NOT_YET("Not checked in"),
    FUTURE("Upcoming"),
    NONE("No record");

    val isPresent get() = this == WORKING || this == WORKED || this == LATE || this == HALF_DAY
    val isLeave get() = this == PAID_LEAVE || this == UNPAID_LEAVE
}

internal data class LeaveDay(val paid: Boolean, val weight: Float)

internal data class DayInfo(val date: LocalDate, val kind: DayKind, val record: MonthlyAttendanceDto?, val leave: LeaveDay?)

/** Everything the screen shows for one month, worked out once from the attendance and approved leaves */
internal class MonthModel(
    val days: Map<String, DayInfo>,
    /** Approved leave falling in this month, including days still ahead */
    val leaveDays: Map<String, LeaveDay>,
    val today: LocalDate
) {
    val present = days.values.count { it.kind.isPresent }
    val late = days.values.count { it.kind == DayKind.LATE }
    val absent = days.values.count { it.kind == DayKind.ABSENT }
    /** Working days so far: present or absent (leave, holidays, week-offs and today before check-in are left out) */
    val elapsed = present + absent
    val paidLeave = leaveDays.values.filter { it.paid }.sumOf { it.weight.toDouble() }
    val unpaidLeave = leaveDays.values.filter { !it.paid }.sumOf { it.weight.toDouble() }

    fun kindOn(date: LocalDate): DayKind {
        days[date.toString()]?.let { return it.kind }
        if (date.isAfter(today)) {
            leaveDays[date.toString()]?.let { return leaveKind(it) }
            return DayKind.FUTURE
        }
        return DayKind.NONE
    }

    companion object {
        fun build(month: YearMonth, today: LocalDate, attendance: List<MonthlyAttendanceDto>, leaves: List<LeaveDto>): MonthModel {
            val byDate = attendance.associateBy { it.date.take(10) }
            val allocation = allocateLeave(leaves, byDate)
            val inMonth = allocation.filterKeys { it.startsWith(month.toString()) }
            val days = byDate.mapNotNull { (date, item) ->
                val d = runCatching { LocalDate.parse(date) }.getOrNull() ?: return@mapNotNull null
                if (YearMonth.from(d) != month) return@mapNotNull null
                date to DayInfo(d, classify(item, d, today, inMonth[date]), item, inMonth[date])
            }.toMap()
            return MonthModel(days, inMonth, today)
        }

        private fun leaveKind(leave: LeaveDay) = when {
            leave.weight < 0.99f -> DayKind.HALF_DAY
            leave.paid -> DayKind.PAID_LEAVE
            else -> DayKind.UNPAID_LEAVE
        }

        private fun classify(item: MonthlyAttendanceDto, date: LocalDate, today: LocalDate, leave: LeaveDay?): DayKind {
            val s = item.status.lowercase()
            val punched = !item.login.isNullOrBlank() || !item.rawCheckIn.isNullOrBlank()
            return when {
                s.contains("working") -> if (s.contains("late")) DayKind.LATE else DayKind.WORKING
                punched && s.contains("late") -> DayKind.LATE
                punched && s.contains("half") -> DayKind.HALF_DAY
                punched -> DayKind.WORKED
                s.contains("leave") || s.contains("sick") || s.contains("casual") ->
                    leave?.let { leaveKind(it) } ?: DayKind.PAID_LEAVE
                s.contains("holiday") -> DayKind.HOLIDAY
                s.contains("weekend") || s.contains("week_off") || s.contains("off") -> DayKind.WEEK_OFF
                s.contains("absent") -> if (date == today) DayKind.NOT_YET else DayKind.ABSENT
                else -> DayKind.NONE
            }
        }

        /**
         * Spreads each approved leave's paid / loss-of-pay days over its dates, paid days first. Week-offs and
         * holidays inside the range (as the attendance list reports them) are not leave days.
         */
        private fun allocateLeave(leaves: List<LeaveDto>, byDate: Map<String, MonthlyAttendanceDto>): Map<String, LeaveDay> {
            val out = HashMap<String, LeaveDay>()
            for (leave in leaves) {
                val from = leave.from?.take(10)?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: continue
                val to = leave.to?.take(10)?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: from
                val dates = generateSequence(from) { it.plusDays(1) }.takeWhile { !it.isAfter(to) }
                    .filter { d ->
                        val s = byDate[d.toString()]?.status?.lowercase().orEmpty()
                        !s.contains("weekend") && !s.contains("holiday")
                    }
                    .toList()
                if (dates.isEmpty()) continue
                val total = leave.leaveDays?.takeIf { it > 0f } ?: dates.size.toFloat()
                val weight = (total / dates.size).coerceAtMost(1f)
                var paidLeft = leave.paidLeaveDays ?: (total - (leave.lopDays ?: 0f)).coerceAtLeast(0f)
                for (d in dates) {
                    val paid = paidLeft >= weight - 0.001f
                    if (paid) paidLeft -= weight
                    out[d.toString()] = LeaveDay(paid, weight)
                }
            }
            return out
        }
    }
}

@Composable
private fun dotColor(kind: DayKind, c: SkyColors): Color? = when (kind) {
    DayKind.WORKING, DayKind.WORKED -> c.success
    DayKind.LATE -> c.warning
    DayKind.ABSENT -> absentColor(c)
    DayKind.PAID_LEAVE -> paidLeaveColor(c)
    DayKind.UNPAID_LEAVE -> unpaidColor(c)
    DayKind.HALF_DAY -> c.text
    DayKind.HOLIDAY -> c.text2
    DayKind.WEEK_OFF -> c.text3
    DayKind.FUTURE -> c.border
    DayKind.NOT_YET, DayKind.NONE -> null
}

private fun absentColor(c: SkyColors) = if (c.isDark) Color(0xFFEF5350) else Color(0xFFC62828)
// Absent, paid leave and unpaid leave need clearly different hues: three reds can't be told apart on a 6 dp dot
private fun unpaidColor(c: SkyColors) = if (c.isDark) Color(0xFFB39DDB) else Color(0xFF6A3FB5)
private fun paidLeaveColor(c: SkyColors) = if (c.isDark) Color(0xFF64B5F6) else Color(0xFF1E6FD9)

private fun badgeTone(kind: DayKind) = when (kind) {
    DayKind.WORKING, DayKind.WORKED -> BadgeTone.SUCCESS
    DayKind.LATE, DayKind.HALF_DAY -> BadgeTone.WARNING
    DayKind.ABSENT, DayKind.UNPAID_LEAVE -> BadgeTone.DANGER
    else -> BadgeTone.NEUTRAL
}

// ---------------------------------------------------------------------------------------------
// Top of the screen
// ---------------------------------------------------------------------------------------------

@Composable
private fun MonthSelector(title: String, canGoNext: Boolean, onPrevious: () -> Unit, onNext: () -> Unit) {
    val c = SkyTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(10.dp, CircleShape, ambientColor = Color(0x12000000), spotColor = Color(0x12000000))
            .clip(CircleShape)
            .background(c.surface)
            .border(1.dp, c.border, CircleShape)
            .padding(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MonthArrow(SkyIcons.chevLeft, "Previous month", true, onPrevious)
        Text(title, style = SkyType.sectionTitle, color = c.text, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
        MonthArrow(SkyIcons.chevRight, "Next month", canGoNext, onNext)
    }
}

@Composable
private fun MonthArrow(icon: Int, description: String, enabled: Boolean, onClick: () -> Unit) {
    val c = SkyTheme.colors
    Box(
        Modifier
            .size(40.dp)
            .alpha(if (enabled) 1f else 0.4f)
            .clip(CircleShape)
            .background(c.surface2)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) { SkyIcon(icon, c.text, size = 18.dp, contentDescription = description) }
}

@Composable
private fun MonthHero(model: MonthModel, totalHours: String, targetHours: String, isCurrentMonth: Boolean) {
    val h = HeroColors
    val rate = if (model.elapsed > 0) model.present * 100 / model.elapsed else null
    val worked = parseMinutes(totalHours)
    val target = parseMinutes(targetHours)
    HeroCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            HeroBadge("${model.present} of ${model.elapsed} days", if (rate == null || rate >= 90) h.success else h.warning)
            Spacer(Modifier.weight(1f))
            Text(if (isCurrentMonth) "This month so far" else "Whole month", style = SkyType.subtitle, color = h.text2)
        }
        Column {
            Text("Attendance rate", style = SkyType.subtitle, color = h.text2)
            Text(
                rate?.let { "$it%" } ?: "—",
                style = SkyType.clock.copy(fontSize = 52.sp, letterSpacing = (-0.02).em),
                color = h.text
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SkyProgressBar(
                fraction = if (target > 0) worked.toFloat() / target else 0f,
                color = h.red,
                track = HeroGlass
            )
            Row(Modifier.fillMaxWidth()) {
                Text("Hours vs target", style = SkyType.caption, color = h.text2, modifier = Modifier.weight(1f))
                Text("${formatMinutes(worked)} of ${formatTarget(target)}", style = SkyType.badge, color = h.text)
            }
        }
    }
}

@Composable
private fun MonthFigures(model: MonthModel, totalHours: String, averageHours: String) {
    val c = SkyTheme.colors
    SoftPanel("Month figures") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            StatRow {
                StatTile("Days present", model.present.toString(), Modifier.weight(1f), SkyIcons.check, valueStyle = SkyType.button17.copy(fontWeight = FontWeight.Bold))
                StatTile(
                    "Late days", model.late.toString(), Modifier.weight(1f), SkyIcons.clock,
                    valueColor = if (model.late > 0) c.warning else c.text,
                    valueStyle = SkyType.button17.copy(fontWeight = FontWeight.Bold)
                )
            }
            StatRow {
                StatTile("Absences", model.absent.toString(), Modifier.weight(1f), SkyIcons.close, valueStyle = SkyType.button17.copy(fontWeight = FontWeight.Bold))
                StatTile(
                    "Leaves", "${formatDays(model.paidLeave)} paid · ${formatDays(model.unpaidLeave)} unpaid", Modifier.weight(1f), SkyIcons.umbrella,
                    valueStyle = SkyType.button14.copy(fontWeight = FontWeight.Bold)
                )
            }
            StatRow {
                StatTile("Total active hours", totalHours, Modifier.weight(1f), SkyIcons.timer, valueStyle = SkyType.button17.copy(fontWeight = FontWeight.Bold))
                StatTile("Daily average", averageHours, Modifier.weight(1f), SkyIcons.chart, valueStyle = SkyType.button17.copy(fontWeight = FontWeight.Bold))
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Calendar
// ---------------------------------------------------------------------------------------------

@Composable
private fun CalendarCard(model: MonthModel, month: YearMonth, today: LocalDate, selected: String?, onSelect: (String) -> Unit) {
    val c = SkyTheme.colors
    SkyCard {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(Modifier.fillMaxWidth()) {
                listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEachIndexed { i, d ->
                    Box(Modifier.weight(1f).height(24.dp), contentAlignment = Alignment.Center) {
                        Text(d, style = SkyType.captionMedium.copy(fontSize = 11.sp), color = if (i == 6) c.text3 else c.text2)
                    }
                }
            }
            val lead = month.atDay(1).dayOfWeek.value - 1
            val cells = List(lead) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
            cells.chunked(7).forEach { week ->
                Row(Modifier.fillMaxWidth()) {
                    week.forEach { date ->
                        if (date == null) Spacer(Modifier.weight(1f).height(46.dp))
                        else CalendarDay(date, model.kindOn(date), date == today, date.toString() == selected, Modifier.weight(1f)) { onSelect(date.toString()) }
                    }
                    repeat(7 - week.size) { Spacer(Modifier.weight(1f).height(46.dp)) }
                }
            }
        }
        SkyDivider()
        Legend()
    }
}

@Composable
private fun CalendarDay(date: LocalDate, kind: DayKind, isToday: Boolean, isSelected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = SkyTheme.colors
    val shape = RoundedCornerShape(14.dp)
    val textColor = when {
        isSelected -> c.onInk
        kind == DayKind.WEEK_OFF || kind == DayKind.NONE -> c.text3
        kind == DayKind.FUTURE -> if (date.dayOfWeek == DayOfWeek.SUNDAY) c.text3 else c.text2
        else -> c.text
    }
    Column(
        modifier = modifier
            .height(46.dp)
            .clip(shape)
            .background(if (isSelected) c.ink else Color.Transparent)
            .then(if (isToday && !isSelected) Modifier.border(1.5.dp, c.red, shape) else Modifier)
            .clickable(role = Role.Button, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)
    ) {
        Text(
            date.dayOfMonth.toString(),
            style = SkyType.bodyMedium.copy(fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Medium),
            color = textColor
        )
        val dot = dotColor(kind, c)
        Box(Modifier.size(5.dp).clip(CircleShape).background(dot ?: Color.Transparent))
    }
}

@Composable
private fun Legend() {
    val c = SkyTheme.colors
    val rows = listOf(
        listOf(DayKind.WORKED to "Worked", DayKind.LATE to "Late", DayKind.ABSENT to "Absent"),
        listOf(DayKind.PAID_LEAVE to "Paid leave", DayKind.UNPAID_LEAVE to "Unpaid leave", DayKind.HALF_DAY to "Half day"),
        listOf(DayKind.HOLIDAY to "Public holiday", DayKind.WEEK_OFF to "Week off", null to "Today", DayKind.FUTURE to "Future")
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { row ->
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                row.forEach { (kind, label) ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (kind == null) {
                            Box(Modifier.size(9.dp).border(1.5.dp, c.red, RoundedCornerShape(5.dp)))
                        } else {
                            Box(Modifier.size(8.dp).clip(CircleShape).background(dotColor(kind, c) ?: Color.Transparent))
                        }
                        Text(label, style = SkyType.caption, color = c.text2)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Selected day
// ---------------------------------------------------------------------------------------------

@Composable
private fun DayDetail(model: MonthModel, dateStr: String, today: LocalDate) {
    val c = SkyTheme.colors
    val date = runCatching { LocalDate.parse(dateStr) }.getOrNull() ?: return
    val info = model.days[dateStr]
    val kind = model.kindOn(date)
    val record = info?.record
    SkyCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DateBox(date, dark = true)
            Text(date.format(DAY_TITLE), style = SkyType.sectionTitle, color = c.text, modifier = Modifier.weight(1f))
            if (kind != DayKind.NONE) SkyStatusBadge(kind.label, badgeTone(kind))
        }
        val punchedIn = record?.let { punchIn(it) }
        if (record != null && punchedIn != null) {
            val out = punchOut(record, today)
            DetailRow("Check-in", punchedIn)
            DetailRow("Check-out", out ?: if (date == today) "Still working" else "—")
            DetailRow("Breaks", record.breakFormatted?.takeIf { it.isNotBlank() } ?: "0m")
            DetailRow("Worked", record.hours?.takeIf { it.isNotBlank() } ?: "0h 00m")
        } else {
            val leave = model.leaveDays[dateStr]
            val message = when (kind) {
                DayKind.PAID_LEAVE -> "Approved leave · paid"
                DayKind.UNPAID_LEAVE -> "Approved leave · loss of pay"
                DayKind.HALF_DAY -> if (leave != null) "Approved half-day leave · ${if (leave.paid) "paid" else "loss of pay"}" else "Half day"
                DayKind.ABSENT -> "No check-in was recorded on this day."
                DayKind.HOLIDAY -> "Public holiday"
                DayKind.WEEK_OFF -> "Week off"
                DayKind.NOT_YET -> "You haven't checked in yet today."
                DayKind.FUTURE -> "This day is still ahead."
                else -> "Nothing recorded for this day."
            }
            Text(message, style = SkyType.body, color = c.text2)
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String, valueColor: Color = SkyTheme.colors.text) {
    val c = SkyTheme.colors
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = SkyType.body, color = c.text2, modifier = Modifier.weight(1f))
        Text(value, style = SkyType.bodyMedium, color = valueColor, textAlign = TextAlign.End)
    }
}

@Composable
private fun DateBox(date: LocalDate, dark: Boolean) {
    val c = SkyTheme.colors
    Column(
        Modifier
            .size(width = 46.dp, height = 50.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (dark) c.ink else c.surface2),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp, Alignment.CenterVertically)
    ) {
        Text(
            date.dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT, Locale.ENGLISH).uppercase(),
            style = SkyType.micro,
            color = if (dark) c.onInk else c.text2
        )
        Text(date.dayOfMonth.toString(), style = SkyType.sectionTitle, color = if (dark) c.onInk else c.text)
    }
}

// ---------------------------------------------------------------------------------------------
// Timesheet, payslips, help
// ---------------------------------------------------------------------------------------------

@Composable
private fun TimesheetCard(monthTitle: String, busy: PdfAction?, onPreview: () -> Unit, onShare: () -> Unit, onOpenExternal: () -> Unit) {
    val c = SkyTheme.colors
    SkyCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconCircle(SkyIcons.file, c.redSoft, c.red, size = 44.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Monthly timesheet (PDF)", style = SkyType.cardTitle, color = c.text)
                Text(monthTitle, style = SkyType.subtitle, color = c.text2)
            }
        }
        SkyInkButton(
            "Preview", onClick = onPreview, modifier = Modifier.fillMaxWidth(),
            enabled = busy == null, loading = busy == PdfAction.PREVIEW
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SkyOutlineButton(
                "Share", onClick = onShare, modifier = Modifier.weight(1f), icon = SkyIcons.share,
                enabled = busy == null, loading = busy == PdfAction.SHARE
            )
            SkyOutlineButton(
                "Open with…", onClick = onOpenExternal, modifier = Modifier.weight(1f),
                enabled = busy == null, loading = busy == PdfAction.OPEN
            )
        }
    }
}

@Composable
private fun PayslipsEntry(onClick: () -> Unit) {
    val c = SkyTheme.colors
    SkyCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconCircle(SkyIcons.wallet, c.ink, c.onInk, size = 44.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Payslips", style = SkyType.cardTitle, color = c.text)
                Text("Issued when payroll for a month is locked", style = SkyType.subtitleMedium.copy(fontWeight = FontWeight.Normal), color = c.text2)
            }
            SkyIcon(SkyIcons.chevRight, c.text2, size = 18.dp)
        }
    }
}

@Composable
internal fun SomethingWrongCard(modifier: Modifier = Modifier, bordered: Boolean = true) {
    val c = SkyTheme.colors
    SkyCard(modifier = modifier, padding = androidx.compose.foundation.layout.PaddingValues(14.dp), border = bordered) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconCircle(SkyIcons.info, c.surface2, c.text)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Something wrong?", style = SkyType.button14, color = c.text)
                Text(
                    "Tell your administrator before the month is locked.",
                    style = SkyType.subtitleMedium.copy(fontWeight = FontWeight.Normal),
                    color = c.text2
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Daily log
// ---------------------------------------------------------------------------------------------

private val LOG_FILTERS = listOf("All", "Present", "Late", "Absent", "Leave", "Holidays & week offs")

private fun matchesFilter(kind: DayKind, filter: Int) = when (filter) {
    1 -> kind.isPresent
    2 -> kind == DayKind.LATE
    3 -> kind == DayKind.ABSENT
    4 -> kind.isLeave || (kind == DayKind.HALF_DAY)
    5 -> kind == DayKind.HOLIDAY || kind == DayKind.WEEK_OFF
    else -> true
}

@Composable
private fun DailyLog(model: MonthModel, today: LocalDate, filter: Int, onFilter: (Int) -> Unit) {
    val c = SkyTheme.colors
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        LOG_FILTERS.forEachIndexed { i, label ->
            val active = i == filter
            Box(
                Modifier
                    .clip(CircleShape)
                    .background(if (active) c.ink else c.surface)
                    .then(if (active) Modifier else Modifier.border(1.dp, c.border, CircleShape))
                    .clickable(role = Role.Tab) { onFilter(i) }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(label, style = SkyType.bodyMedium, color = if (active) c.onInk else c.text)
            }
        }
    }
    val items = model.days.values
        .filter { matchesFilter(it.kind, filter) }
        .sortedByDescending { it.date }
    if (items.isEmpty()) {
        SkyCard {
            Text(
                "No days match this filter.",
                style = SkyType.body,
                color = c.text2,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
            )
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items.forEach { LogCard(it, model.leaveDays[it.date.toString()], today) }
        }
    }
}

@Composable
private fun LogCard(info: DayInfo, leave: LeaveDay?, today: LocalDate) {
    val c = SkyTheme.colors
    val record = info.record
    val inTime = record?.let { punchIn(it) }
    val punched = record != null && inTime != null
    val title = when {
        record != null && inTime != null -> {
            val out = punchOut(record, today)
            "$inTime – ${out ?: if (info.date == today) "now" else "—"}"
        }
        info.kind == DayKind.HALF_DAY && leave != null -> "Half-day leave"
        info.kind == DayKind.NOT_YET -> "Not checked in yet"
        else -> info.kind.label
    }
    val subtitle = when {
        record != null && punched -> "Breaks ${record.breakFormatted?.takeIf { it.isNotBlank() } ?: "0m"} · Worked ${record.hours?.takeIf { it.isNotBlank() } ?: "0h 00m"}"
        info.kind.isLeave || info.kind == DayKind.HALF_DAY -> if (leave?.paid == false) "Loss of pay" else "Approved leave"
        info.kind == DayKind.ABSENT -> "No check-in recorded"
        info.kind == DayKind.NOT_YET -> "Not counted until the day is over"
        else -> "No work expected"
    }
    SkyCard(padding = androidx.compose.foundation.layout.PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DateBox(info.date, dark = info.date == today)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, style = SkyType.sectionTitle.copy(fontWeight = FontWeight.SemiBold), color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = SkyType.caption, color = c.text2)
            }
            if (info.kind != DayKind.NONE) {
                SkyStatusBadge(if (info.kind == DayKind.NOT_YET) "Today" else info.kind.label, badgeTone(info.kind))
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Formatting
// ---------------------------------------------------------------------------------------------

/** Check-in time in the phone's time zone, or null when there was no check-in */
private fun punchIn(item: MonthlyAttendanceDto): String? =
    formatPunch(item.rawCheckIn?.takeIf { it.isNotBlank() } ?: item.login?.takeIf { it.isNotBlank() })

/** Check-out time; past days without one end at 6:00 PM, as the server records them */
private fun punchOut(item: MonthlyAttendanceDto, today: LocalDate): String? {
    val raw = item.rawCheckOut?.takeIf { it.isNotBlank() } ?: item.logout?.takeIf { it.isNotBlank() }
    if (raw != null) return formatPunch(raw)
    val date = runCatching { LocalDate.parse(item.date.take(10)) }.getOrNull()
    return if (date != null && date.isBefore(today)) "6:00 PM" else null
}

private fun formatPunch(raw: String?): String? {
    if (raw.isNullOrBlank()) return null
    val t = raw.trim()
    Regex("""^(\d{1,2}):(\d{2})\s*([AaPp][Mm])$""").find(t)?.let { m ->
        return "${m.groupValues[1].toInt()}:${m.groupValues[2]} ${m.groupValues[3].uppercase()}"
    }
    Regex("""^(\d{1,2}):(\d{2})$""").find(t)?.let { m ->
        return runCatching { java.time.LocalTime.of(m.groupValues[1].toInt(), m.groupValues[2].toInt()).format(TIME) }.getOrDefault(t)
    }
    runCatching {
        val instant = runCatching { Instant.parse(t) }.getOrElse { OffsetDateTime.parse(t).toInstant() }
        return instant.atZone(ZoneId.systemDefault()).format(TIME)
    }
    runCatching { return LocalDateTime.parse(t.take(19)).format(TIME) }
    return t
}

/** "112h 56m", "8h", "45m" or "1:30" -> minutes */
internal fun parseMinutes(value: String?): Int {
    if (value.isNullOrBlank()) return 0
    Regex("""(\d+)\s*h\s*(\d+)\s*m""").find(value)?.let { return it.groupValues[1].toInt() * 60 + it.groupValues[2].toInt() }
    Regex("""^(\d+):(\d{2})$""").find(value.trim())?.let { return it.groupValues[1].toInt() * 60 + it.groupValues[2].toInt() }
    Regex("""(\d+)\s*h""").find(value)?.let { return it.groupValues[1].toInt() * 60 }
    Regex("""(\d+)\s*m""").find(value)?.let { return it.groupValues[1].toInt() }
    return 0
}

private fun formatMinutes(minutes: Int) = "${minutes / 60}h ${"%02d".format(Locale.ENGLISH, minutes % 60)}m"

private fun formatTarget(minutes: Int) = if (minutes % 60 == 0) "${minutes / 60}h" else formatMinutes(minutes)

private fun formatDays(days: Double): String =
    if (days % 1.0 == 0.0) days.toInt().toString() else "%.1f".format(Locale.ENGLISH, days)

/** Shimmer placeholders shaped like the month hero, the month figures and the calendar */
@Composable
private fun MonthlySkeleton() {
    val c = SkyTheme.colors
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.semantics { contentDescription = "Loading month" }
    ) {
        SkyShimmerBox(Modifier.fillMaxWidth().height(230.dp), RoundedCornerShape(28.dp))
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(c.surface).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SkyShimmerLine(120.dp, 16.dp)
            repeat(3) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SkyShimmerBox(Modifier.weight(1f).height(84.dp), RoundedCornerShape(18.dp))
                    SkyShimmerBox(Modifier.weight(1f).height(84.dp), RoundedCornerShape(18.dp))
                }
            }
        }
        SkyShimmerBox(Modifier.fillMaxWidth().height(320.dp), RoundedCornerShape(28.dp))
    }
}
