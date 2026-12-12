@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.skypass.skytrack.ui.leave

import com.skypass.skytrack.ui.components.buttonNavigationBarHeight
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.skypass.skytrack.data.local.Session
import com.skypass.skytrack.data.remote.LeaveBalanceHistoryDto
import com.skypass.skytrack.data.remote.LeaveBalanceItemDto
import com.skypass.skytrack.data.remote.LeaveDto
import com.skypass.skytrack.data.remote.PublicHoliday
import com.skypass.skytrack.ui.components.SkyShimmerList
import com.skypass.skytrack.ui.components.BadgeTone
import com.skypass.skytrack.ui.components.HeroCard
import com.skypass.skytrack.ui.components.IconCircle
import com.skypass.skytrack.ui.components.SkyCard
import com.skypass.skytrack.ui.components.SkyDivider
import com.skypass.skytrack.ui.components.SkyIcon
import com.skypass.skytrack.ui.components.SkyIcons
import com.skypass.skytrack.ui.components.SkyOutlineButton
import com.skypass.skytrack.ui.components.SkyPrimaryButton
import com.skypass.skytrack.ui.components.SkyProgressBar
import com.skypass.skytrack.ui.components.SkyScreenTitle
import com.skypass.skytrack.ui.components.SkySectionTitle
import com.skypass.skytrack.ui.components.SkyStatusBadge
import com.skypass.skytrack.ui.components.SkyTextField
import com.skypass.skytrack.ui.components.SkyTopBar
import com.skypass.skytrack.ui.components.SkyTrackBottomNavigationDock
import com.skypass.skytrack.ui.components.SkyTrackDialog
import com.skypass.skytrack.ui.components.SkyTrackDialogType
import com.skypass.skytrack.ui.components.SkyTrackNavTab
import com.skypass.skytrack.ui.components.SoftPanel
import com.skypass.skytrack.ui.theme.HeroColors
import com.skypass.skytrack.ui.theme.HeroGlass
import com.skypass.skytrack.ui.theme.HeroGlassBorder
import com.skypass.skytrack.ui.theme.SkyTheme
import com.skypass.skytrack.ui.theme.SkyType
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DAY_LABEL: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH)

/** Leave types as the server knows them; the label is what the employee sees */
private enum class LeaveKind(val apiName: String, val label: String, @DrawableRes val icon: Int) {
    CASUAL("Casual Leave", "Casual leave", SkyIcons.umbrella),
    SICK("Sick Leave", "Sick leave", SkyIcons.medical),
    LOP("Loss of Pay", "Loss of pay", SkyIcons.wallet)
}

/**
 * Leave (Figma: Leave · Requested · Request cancelled · Apply 1 · Apply 2 · Overlay / Cancel leave).
 * Overview with balances, holidays and requests; applying is two steps (type and dates, then reason and submit).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeaveScreen(
    session: Session,
    viewModel: LeaveViewModel,
    onBack: () -> Unit,
    onNavigateHome: () -> Unit = onBack,
    onNavigateStatistics: () -> Unit = {},
    onNavigateProfile: () -> Unit = {}
) {
    val c = SkyTheme.colors
    val state by viewModel.state.collectAsState()
    val today = remember { LocalDate.now() }

    var step by rememberSaveable { mutableIntStateOf(0) }
    var kind by rememberSaveable { mutableStateOf(LeaveKind.CASUAL) }
    var startDate by rememberSaveable { mutableStateOf(today.plusDays(1).toString()) }
    var endDate by rememberSaveable { mutableStateOf(today.plusDays(1).toString()) }
    var isHalfDay by rememberSaveable { mutableStateOf(false) }
    var firstHalf by rememberSaveable { mutableStateOf(true) }
    var reason by rememberSaveable { mutableStateOf("") }
    var holidayConflict by remember { mutableStateOf<String?>(null) }
    var showPastDateDialog by remember { mutableStateOf(false) }
    var leaveToCancel by remember { mutableStateOf<LeaveDto?>(null) }

    val start = LocalDate.parse(startDate)
    val end = if (isHalfDay) start else LocalDate.parse(endDate)
    val managerName = state.managerName?.takeIf { it.isNotBlank() } ?: session.managerName.takeIf { it.isNotBlank() }

    LaunchedEffect(session.token) { viewModel.loadHistory(session) }
    var pulling by remember { mutableStateOf(false) }
    LaunchedEffect(state.isLoading) { if (!state.isLoading) pulling = false }

    // Default to a type that still has days left
    LaunchedEffect(state.balance) {
        val b = state.balance ?: return@LaunchedEffect
        val casual = b.casual?.balance ?: 0f
        val sick = b.sick?.balance ?: 0f
        kind = when {
            kind == LeaveKind.CASUAL && casual > 0f -> LeaveKind.CASUAL
            kind == LeaveKind.SICK && sick > 0f -> LeaveKind.SICK
            casual > 0f -> LeaveKind.CASUAL
            sick > 0f -> LeaveKind.SICK
            else -> LeaveKind.LOP
        }
    }

    // After a successful request: back to the overview with a fresh form
    LaunchedEffect(state.successMessage) {
        if (state.successMessage != null && step != 0) {
            step = 0
            startDate = today.plusDays(1).toString()
            endDate = today.plusDays(1).toString()
            isHalfDay = false
            firstHalf = true
            reason = ""
        }
    }

    val performSubmit = {
        val session0 = if (firstHalf) "First Half" else "Second Half"
        val finalReason = if (isHalfDay) {
            if (reason.isBlank()) "Half Day ($session0)" else "${reason.trim()} ($session0)"
        } else {
            reason.trim().ifBlank { "Leave Application" }
        }
        viewModel.submit(
            session = session,
            from = start.toString(),
            to = end.toString(),
            type = if (isHalfDay) "${kind.apiName} (Half Day)" else kind.apiName,
            reason = finalReason
        )
    }

    // Dialogs
    holidayConflict?.let { message ->
        SkyTrackDialog(
            title = "Public holiday selected",
            message = message,
            type = SkyTrackDialogType.WARNING,
            confirmText = "Change dates",
            onConfirm = { holidayConflict = null },
            onDismissRequest = { holidayConflict = null }
        )
    }
    if (showPastDateDialog) {
        SkyTrackDialog(
            title = "Past date selected",
            message = "You are applying for leave on a past date. Do you want to send it?",
            type = SkyTrackDialogType.WARNING,
            confirmText = "Submit request",
            dismissText = "Cancel",
            onConfirm = { showPastDateDialog = false; performSubmit() },
            onDismiss = { showPastDateDialog = false }
        )
    }
    if (state.error != null) {
        SkyTrackDialog(
            title = "SkyTrack",
            message = state.error.orEmpty(),
            type = SkyTrackDialogType.ERROR,
            onConfirm = viewModel::clearMessages,
            onDismissRequest = viewModel::clearMessages
        )
    }
    leaveToCancel?.let { target ->
        SkyTrackDialog(
            title = "Cancel this leave request?",
            message = "${typeLabel(target.type)} · ${rangeLabel(target)} · ${daysLabel(dayCount(target, state.holidays))}",
            confirmText = "Yes, cancel",
            dismissText = "Keep request",
            onConfirm = { viewModel.cancelLeave(session, target); leaveToCancel = null },
            onDismiss = { leaveToCancel = null }
        )
    }

    when (step) {
        1 -> {
            BackHandler { step = 0 }
            ApplyStepOne(
                kind = kind,
                onKind = { kind = it },
                balance = state.balance,
                start = start,
                end = end,
                isHalfDay = isHalfDay,
                firstHalf = firstHalf,
                holidays = state.holidays,
                onDates = { s, e -> startDate = s.toString(); endDate = e.toString() },
                onHalfDay = { isHalfDay = it; if (it) endDate = startDate },
                onFirstHalf = { firstHalf = it },
                onBack = { step = 0 },
                onContinue = {
                    val conflicts = state.holidays.filter { it.date in start..end }
                    if (conflicts.isNotEmpty()) {
                        holidayConflict = "Leave can't include a public holiday: " +
                            conflicts.joinToString { "${it.name} (${it.date.format(DAY_LABEL)})" } + ". Please change your dates."
                    } else {
                        step = 2
                    }
                }
            )
            return
        }
        2 -> {
            BackHandler { step = 1 }
            ApplyStepTwo(
                kind = kind,
                start = start,
                end = end,
                days = workingDays(start, end, state.holidays, isHalfDay),
                isHalfDay = isHalfDay,
                firstHalf = firstHalf,
                reason = reason,
                onReason = { reason = it },
                managerName = managerName,
                submitting = state.isSubmitting,
                onBack = { step = 1 },
                onSubmit = { if (start.isBefore(today)) showPastDateDialog = true else performSubmit() }
            )
            return
        }
    }

    // Overview
    Box(Modifier.fillMaxSize().background(c.bg)) {
        PullToRefreshBox(
            isRefreshing = pulling && state.isLoading,
            onRefresh = { pulling = true; viewModel.loadHistory(session) },  // leave_history, leave_balance, holidays, get_profile
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(top = 12.dp, bottom = 180.dp + buttonNavigationBarHeight()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                SkyScreenTitle("Leave")

                state.successMessage?.let { msg ->
                    val submitted = msg.contains("submitted", ignoreCase = true)
                    Notice(
                        title = if (submitted) "Leave requested. You'll be notified when it's decided." else "Leave request cancelled.",
                        subtitle = if (submitted) managerName?.let { "$it has been notified." } else "Your balance has been updated.",
                        onDismiss = viewModel::clearMessages
                    )
                }

                LeaveAvailableHero(state.balance)

                SkySectionTitle("Balances")
                BalanceCard(LeaveKind.CASUAL, state.balance?.casual, highlight = true)
                BalanceCard(LeaveKind.SICK, state.balance?.sick, highlight = false)
                SkyCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        IconCircle(SkyIcons.wallet, c.surface2, c.text, size = 44.dp)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Loss of pay", style = SkyType.sectionTitle, color = c.text)
                            Text("Unpaid. Always available.", style = SkyType.subtitle, color = c.text2)
                        }
                    }
                }

                // Leave added each month (and admin adjustments, returned days) and leave used
                state.balanceHistory?.let { BalanceHistory(it) }

                HolidaysPanel(state.holidays)

                SkySectionTitle("My requests")
                when {
                    state.isLoading && state.leaves.isEmpty() -> SkyShimmerList(rows = 3)
                    state.leaves.isEmpty() -> SkyCard {
                        Text("No leave requests yet.", style = SkyType.body, color = c.text2)
                    }
                    else -> state.leaves.forEach { leave ->
                        RequestCard(
                            leave = leave,
                            days = dayCount(leave, state.holidays),
                            managerName = managerName,
                            cancelling = state.isCancelling && state.cancellingLeaveId == (leave.requestId ?: leave.id),
                            onCancel = { leaveToCancel = leave }
                        )
                    }
                }
                Text("Pull down to refresh", style = SkyType.caption, color = c.text3, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
        }

        // Footer action above the navigation pill
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
            Box(Modifier.fillMaxWidth().background(c.bg).padding(start = 16.dp, end = 16.dp, top = 12.dp)) {
                SkyPrimaryButton("Apply for leave", onClick = { viewModel.clearMessages(); step = 1 }, icon = SkyIcons.plus, height = 56.dp)
            }
            SkyTrackBottomNavigationDock(
                currentTab = SkyTrackNavTab.LEAVES,
                modifier = Modifier.background(c.bg),
                onHomeClick = onNavigateHome,
                onLeavesClick = { },
                onAnalyticsClick = onNavigateStatistics,
                onProfileClick = onNavigateProfile
            )
        }
    }
}

// ---------------- Overview parts ----------------

@Composable
private fun Notice(title: String, subtitle: String?, onDismiss: () -> Unit) {
    val c = SkyTheme.colors
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.successSoft).clickable(onClick = onDismiss).padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SkyIcon(SkyIcons.check, c.success)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = SkyType.button14, color = c.text)
            if (subtitle != null) Text(subtitle, style = SkyType.subtitleMedium.copy(fontWeight = FontWeight.Normal), color = c.text2)
        }
    }
}

@Composable
private fun LeaveAvailableHero(balance: com.skypass.skytrack.data.remote.LeaveBalanceDataDto?) {
    val h = HeroColors
    val casual = balance?.casual
    val sick = balance?.sick
    val available = (casual?.balance ?: 0f) + (sick?.balance ?: 0f)
    HeroCard {
        Text("Leave available", style = SkyType.subtitle, color = h.text2)
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(if (balance == null) "—" else formatDays(available), style = SkyType.clock.copy(fontSize = SkyType.clock.fontSize * 1.13f), color = h.text)
            Text("paid days", style = SkyType.body.copy(fontSize = SkyType.sectionTitle.fontSize), color = h.text2, modifier = Modifier.padding(bottom = 9.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HeroMini("Casual", casual, Modifier.weight(1f))
            HeroMini("Sick", sick, Modifier.weight(1f))
        }
    }
}

@Composable
private fun HeroMini(label: String, item: LeaveBalanceItemDto?, modifier: Modifier) {
    val h = HeroColors
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(HeroGlass)
            .border(1.dp, HeroGlassBorder, RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(label, style = SkyType.caption, color = h.text2)
        Text(if (item == null) "—" else "${formatDays(item.balance ?: 0f)} of ${formatDays(totalOf(item))}", style = SkyType.button17.copy(fontWeight = FontWeight.Bold), color = h.text)
    }
}

@Composable
private fun BalanceCard(kind: LeaveKind, item: LeaveBalanceItemDto?, highlight: Boolean) {
    val c = SkyTheme.colors
    val total = totalOf(item)
    val used = item?.used ?: 0f
    val left = item?.balance ?: (total - used)
    SkyCard(verticalSpacing = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconCircle(kind.icon, if (highlight) c.redSoft else c.surface2, if (highlight) c.red else c.text, size = 44.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(kind.label, style = SkyType.sectionTitle, color = c.text)
                Text(if (item == null) "Loading…" else "${formatDays(used)} of ${formatDays(total)} used", style = SkyType.subtitle, color = c.text2)
            }
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(if (item == null) "—" else formatDays(left), style = SkyType.screenTitle, color = if (highlight) c.red else c.text)
                Text("left", style = SkyType.caption, color = c.text2, modifier = Modifier.padding(bottom = 5.dp))
            }
        }
        SkyProgressBar(if (total > 0f) used / total else 0f)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            // Until the balance arrives show dashes, not zeros that read as real numbers
            val shown = { v: Float -> if (item == null) "—" else formatDays(v) }
            MiniStat("Total", shown(total), Modifier.weight(1f))
            MiniStat("Used", shown(used), Modifier.weight(1f))
            MiniStat("Available", shown(left), Modifier.weight(1f), valueColor = if (highlight) c.red else c.text)
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String, modifier: Modifier, valueColor: Color = SkyTheme.colors.text) {
    val c = SkyTheme.colors
    Column(
        modifier.clip(RoundedCornerShape(14.dp)).background(c.surface2).padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(label, style = SkyType.caption, color = c.text2)
        Text(value, style = SkyType.stat, color = valueColor)
    }
}

private const val BALANCE_HISTORY_PREVIEW = 5

@Composable
private fun BalanceHistory(items: List<LeaveBalanceHistoryDto>) {
    val c = SkyTheme.colors
    var showAll by rememberSaveable { mutableStateOf(false) }
    val visible = if (showAll) items else items.take(BALANCE_HISTORY_PREVIEW)
    SkySectionTitle(
        "Balance history",
        action = if (items.size > BALANCE_HISTORY_PREVIEW) (if (showAll) "Show less" else "Show all") else null,
        onAction = { showAll = !showAll }
    )
    SkyCard(padding = PaddingValues(horizontal = 16.dp, vertical = 4.dp), verticalSpacing = 0.dp) {
        if (items.isEmpty()) {
            Text(
                "Leave added to your balance each month will appear here.",
                style = SkyType.body,
                color = c.text2,
                modifier = Modifier.padding(vertical = 14.dp)
            )
        } else {
            visible.forEachIndexed { index, item ->
                if (index > 0) SkyDivider()
                BalanceHistoryRow(item)
            }
        }
    }
}

@Composable
private fun BalanceHistoryRow(item: LeaveBalanceHistoryDto) {
    val c = SkyTheme.colors
    val days = item.days ?: 0f
    val added = days >= 0f
    val (icon, background, tint) = when (item.kind) {
        "credit" -> Triple(SkyIcons.plus, c.successSoft, c.success)
        "returned" -> Triple(SkyIcons.undo, c.successSoft, c.success)
        "used" -> Triple(SkyIcons.calendar, c.redSoft, c.red)
        else -> Triple(SkyIcons.wallet, c.surface2, c.text)
    }
    val leaveType = if (item.leaveType.equals("sick", ignoreCase = true)) "Sick" else "Casual"
    val amount = formatHistoryDays(days)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        IconCircle(icon, background, tint, size = 40.dp, iconSize = 18.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(item.title ?: if (added) "Leave added" else "Leave taken", style = SkyType.rowTitle, color = c.text)
            item.description?.takeIf { it.isNotBlank() }?.let {
                Text(it, style = SkyType.subtitle, color = c.text2, maxLines = 2)
            }
            Text(
                listOfNotNull("$leaveType leave", historyDate(item.date)).joinToString(" · "),
                style = SkyType.caption,
                color = c.text3
            )
        }
        Text(amount, style = SkyType.sectionTitle, color = if (added) c.success else c.red)
    }
}

/** "+1 day", "−0.5 days" */
private fun formatHistoryDays(days: Float): String {
    val abs = kotlin.math.abs(days)
    val number = if (abs % 1f == 0f) abs.toInt().toString() else abs.toString().trimEnd('0').trimEnd('.')
    return "${if (days >= 0f) "+" else "−"}$number ${if (abs == 1f) "day" else "days"}"
}

private fun historyDate(raw: String?): String? {
    if (raw.isNullOrBlank()) return null
    val date = runCatching { java.time.OffsetDateTime.parse(raw).atZoneSameInstant(java.time.ZoneId.systemDefault()).toLocalDate() }
        .recoverCatching { LocalDate.parse(raw.take(10)) }
        .getOrNull() ?: return null
    return date.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH))
}

@Composable
private fun HolidaysPanel(holidays: List<PublicHoliday>) {
    val c = SkyTheme.colors
    val today = LocalDate.now()
    val next = holidays.filter { !it.date.isBefore(today) }.minByOrNull { it.date }
    val previous = holidays.filter { it.date.isBefore(today) }.maxByOrNull { it.date }
    val thisMonth = holidays.filter { YearMonth.from(it.date) == YearMonth.from(today) }
    SoftPanel(title = "Public holidays", trailing = { SkyIcon(SkyIcons.calendar, c.red, size = 18.dp) }) {
        if (next == null && previous == null) {
            Text("No public holidays published yet.", style = SkyType.body, color = c.text2)
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HolidayTile("Next", next, Modifier.weight(1f))
                HolidayTile("Previous", previous, Modifier.weight(1f))
            }
        }
        if (thisMonth.size > 1) {
            Text(
                "This month: " + thisMonth.sortedBy { it.date }.joinToString { "${it.name} (${it.date.format(DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH))})" },
                style = SkyType.caption,
                color = c.text2
            )
        }
    }
}

@Composable
private fun HolidayTile(label: String, holiday: PublicHoliday?, modifier: Modifier) {
    val c = SkyTheme.colors
    Column(modifier.clip(RoundedCornerShape(16.dp)).background(c.surface).padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label, style = SkyType.caption, color = c.text2)
        Text(holiday?.name ?: "—", style = SkyType.sectionTitle, color = c.text, maxLines = 2)
        Text(holiday?.date?.format(DAY_LABEL) ?: "", style = SkyType.subtitle, color = c.text2)
    }
}

@Composable
private fun RequestCard(leave: LeaveDto, days: Float, managerName: String?, cancelling: Boolean, onCancel: () -> Unit) {
    val c = SkyTheme.colors
    val status = leave.status?.trim()?.lowercase().orEmpty()
    val (label, tone) = when {
        status.contains("approved") -> "Approved" to BadgeTone.SUCCESS
        status.contains("reject") -> "Rejected" to BadgeTone.DANGER
        status.contains("cancel") -> "Cancelled" to BadgeTone.NEUTRAL
        else -> "Pending" to BadgeTone.WARNING
    }
    val isPending = status.isBlank() || status.contains("pending")
    SkyCard(verticalSpacing = 10.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(typeLabel(leave.type), style = SkyType.rowTitle, color = c.text, modifier = Modifier.weight(1f))
            SkyStatusBadge(label, tone)
        }
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(rangeLabel(leave), style = SkyType.cardTitle.copy(letterSpacing = SkyType.body.letterSpacing), color = c.text)
            Text("${daysLabel(days)} · ${partLabel(leave)}", style = SkyType.subtitle, color = c.text2)
        }
        val details = buildList {
            if (status.contains("approved") && (leave.paidLeaveDays != null || leave.lopDays != null)) {
                add("${formatDays(leave.paidLeaveDays ?: 0f)} ${dayWord(leave.paidLeaveDays)} paid · ${formatDays(leave.lopDays ?: 0f)} unpaid")
            }
            leave.managerComment?.takeIf { it.isNotBlank() }?.let { add("${managerName ?: "Admin"}: \"${it.trim()}\"") }
            leave.reason?.takeIf { it.isNotBlank() && it != "Leave Application" }?.let { add("Reason: ${it.trim()}") }
        }
        if (details.isNotEmpty()) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.surface2).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                details.forEach { Text(it, style = SkyType.subtitle.copy(lineHeight = SkyType.subtitleMedium.lineHeight), color = c.text2) }
            }
        }
        if (isPending) {
            SkyOutlineButton(
                if (cancelling) "Cancelling…" else "Cancel request",
                onClick = onCancel,
                loading = cancelling,
                textColor = c.red,
                height = 46.dp,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// ---------------- Apply: step 1 ----------------

@Composable
private fun ApplyScaffold(
    step: Int,
    stepLabel: String,
    onBack: () -> Unit,
    footer: @Composable () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = SkyTheme.colors
    Box(Modifier.fillMaxSize().background(c.bg).imePadding()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(top = 12.dp, bottom = 110.dp + buttonNavigationBarHeight()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SkyTopBar("Apply for leave", onBack = onBack)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stepLabel, style = SkyType.subtitleMedium, color = c.text2)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(c.red))
                    Box(Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(if (step >= 2) c.red else c.border))
                }
            }
            content()
        }
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(c.bg)
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 20.dp)
                .navigationBarsPadding()
        ) { footer() }
    }
}

@Composable
private fun ApplyStepOne(
    kind: LeaveKind,
    onKind: (LeaveKind) -> Unit,
    balance: com.skypass.skytrack.data.remote.LeaveBalanceDataDto?,
    start: LocalDate,
    end: LocalDate,
    isHalfDay: Boolean,
    firstHalf: Boolean,
    holidays: List<PublicHoliday>,
    onDates: (LocalDate, LocalDate) -> Unit,
    onHalfDay: (Boolean) -> Unit,
    onFirstHalf: (Boolean) -> Unit,
    onBack: () -> Unit,
    onContinue: () -> Unit
) {
    val c = SkyTheme.colors
    val days = workingDays(start, end, holidays, isHalfDay)
    val available = when (kind) {
        LeaveKind.CASUAL -> balance?.casual?.balance
        LeaveKind.SICK -> balance?.sick?.balance
        LeaveKind.LOP -> 0f
    } ?: 0f
    val paid = if (kind == LeaveKind.LOP) 0f else minOf(days, available.coerceAtLeast(0f))
    val unpaid = (days - paid).coerceAtLeast(0f)

    ApplyScaffold(
        step = 1,
        stepLabel = "Step 1 of 2: Type and dates",
        onBack = onBack,
        footer = { SkyPrimaryButton("Continue", onClick = onContinue, enabled = days > 0f) }
    ) {
        SkySectionTitle("Leave type")
        LeaveKind.entries.forEach { k ->
            val left = when (k) {
                LeaveKind.CASUAL -> balance?.casual?.balance
                LeaveKind.SICK -> balance?.sick?.balance
                LeaveKind.LOP -> null
            }
            val subtitle = when {
                k == LeaveKind.LOP -> "Unpaid. Always available."
                left == null -> "Balance loading…"
                left <= 0f -> "No days left"
                else -> "${formatDays(left)} ${dayWord(left)} available"
            }
            TypeOption(k.label.substringBefore(" leave").replaceFirstChar { it.uppercase() }, subtitle, selected = kind == k, onClick = { onKind(k) })
        }

        SkySectionTitle("Dates")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DateBox("From", start, Modifier.weight(1f))
            DateBox("To", end, Modifier.weight(1f))
        }
        LeaveCalendar(start, end, isHalfDay, holidays, onDates)

        SkyCard(verticalSpacing = 10.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Half day", style = SkyType.rowTitle, color = c.text, modifier = Modifier.weight(1f))
                Switch(
                    checked = isHalfDay,
                    onCheckedChange = onHalfDay,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = c.onRed, checkedTrackColor = c.red,
                        uncheckedThumbColor = c.surface, uncheckedTrackColor = c.border, uncheckedBorderColor = c.border
                    )
                )
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("First half (morning)", selected = isHalfDay && firstHalf, enabled = isHalfDay) { onFirstHalf(true) }
                Chip("Second half (afternoon)", selected = isHalfDay && !firstHalf, enabled = isHalfDay) { onFirstHalf(false) }
            }
        }

        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(c.redSoft).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Preview", style = SkyType.subtitleMedium.copy(fontWeight = FontWeight.SemiBold), color = c.red)
            val sentence = when {
                days <= 0f -> "No working days in these dates."
                kind == LeaveKind.LOP -> "${daysLabel(days)} · unpaid (loss of pay)."
                unpaid > 0f -> "${daysLabel(days)} · ${formatDays(paid)} paid · ${formatDays(unpaid)} unpaid (loss of pay)."
                else -> "${daysLabel(days)} · all paid."
            }
            Text(sentence, style = SkyType.sectionTitle.copy(lineHeight = SkyType.body.lineHeight), color = c.text)
            PreviewRow("Days requested", daysLabel(days))
            PreviewRow("Paid if approved", daysLabel(paid))
            PreviewRow("Unpaid if approved", daysLabel(unpaid))
            Text("Sundays and holidays are not counted.", style = SkyType.subtitle, color = c.text2)
        }
    }
}

@Composable
private fun TypeOption(title: String, subtitle: String, selected: Boolean, onClick: () -> Unit) {
    val c = SkyTheme.colors
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(c.surface)
            .border(if (selected) 1.5.dp else 1.dp, if (selected) c.red else c.border, shape)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(c.surface)
                .border(if (selected) 6.dp else 1.5.dp, if (selected) c.red else c.text3, CircleShape)
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = SkyType.rowTitle, color = c.text)
            Text(subtitle, style = SkyType.subtitle, color = c.text2)
        }
    }
}

@Composable
private fun DateBox(label: String, date: LocalDate, modifier: Modifier) {
    val c = SkyTheme.colors
    Column(
        modifier.clip(RoundedCornerShape(14.dp)).background(c.surface).border(1.dp, c.border, RoundedCornerShape(14.dp)).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(label, style = SkyType.caption, color = c.text2)
        Text(date.format(DAY_LABEL), style = SkyType.rowTitle, color = c.text)
    }
}

/** Month grid: tap once for a single day, tap a later day to end the range; Sundays are week-off. */
@Composable
private fun LeaveCalendar(start: LocalDate, end: LocalDate, isHalfDay: Boolean, holidays: List<PublicHoliday>, onDates: (LocalDate, LocalDate) -> Unit) {
    val c = SkyTheme.colors
    val today = LocalDate.now()
    var month by remember { mutableStateOf(YearMonth.from(start)) }
    var pickingEnd by remember { mutableStateOf(false) }
    val holidayDates = holidays.map { it.date }.toSet()

    SkyCard(verticalSpacing = 10.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.clip(CircleShape).clickable { month = month.minusMonths(1) }.padding(4.dp)) { SkyIcon(SkyIcons.chevLeft, c.text, contentDescription = "Previous month") }
            Text(
                month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)),
                style = SkyType.rowTitle,
                color = c.text,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
            Box(Modifier.clip(CircleShape).clickable { month = month.plusMonths(1) }.padding(4.dp)) { SkyIcon(SkyIcons.chevRight, c.text, contentDescription = "Next month") }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row {
                listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEachIndexed { i, d ->
                    Box(Modifier.weight(1f).height(24.dp), contentAlignment = Alignment.Center) {
                        Text(d, style = SkyType.tab.copy(fontSize = SkyType.tab.fontSize * 1.1f), color = if (i == 6) c.text3 else c.text2)
                    }
                }
            }
            val first = month.atDay(1)
            val leading = first.dayOfWeek.value - 1
            val cells = (0 until leading).map { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
            cells.chunked(7).forEach { week ->
                Row {
                    week.forEach { date ->
                        Box(Modifier.weight(1f).height(42.dp).padding(1.dp), contentAlignment = Alignment.Center) {
                            if (date != null) {
                                val inRange = !date.isBefore(start) && !date.isAfter(end)
                                val isEdge = date == start || date == end
                                val isSunday = date.dayOfWeek == DayOfWeek.SUNDAY
                                val isHoliday = date in holidayDates
                                val bg = when {
                                    isEdge -> c.red
                                    inRange -> c.redSoft
                                    else -> Color.Transparent
                                }
                                val fg = when {
                                    isEdge -> c.onRed
                                    isSunday || isHoliday -> c.text3
                                    else -> c.text
                                }
                                Column(
                                    Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(bg)
                                        .then(if (date == today && !isEdge) Modifier.border(1.dp, c.text, RoundedCornerShape(12.dp)) else Modifier)
                                        .clickable(role = Role.Button) {
                                            if (isHalfDay || !pickingEnd || date.isBefore(start)) {
                                                onDates(date, date)
                                                pickingEnd = !isHalfDay
                                            } else {
                                                onDates(start, date)
                                                pickingEnd = false
                                            }
                                        }
                                        .semantics { contentDescription = date.format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.ENGLISH)) + if (isHoliday) ", public holiday" else "" },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(date.dayOfMonth.toString(), style = SkyType.bodyMedium.copy(fontWeight = if (isEdge) FontWeight.Bold else FontWeight.Medium), color = fg)
                                    if (isHoliday) Box(Modifier.padding(top = 1.dp).size(4.dp).clip(CircleShape).background(if (isEdge) c.onRed else c.warning))
                                }
                            }
                        }
                    }
                    repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(c.warning))
                Text("Public holiday", style = SkyType.caption, color = c.text2)
            }
            Text("Sun · Week off", style = SkyType.caption, color = c.text3)
        }
    }
}

@Composable
private fun Chip(text: String, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val c = SkyTheme.colors
    Box(
        Modifier
            .clip(CircleShape)
            .background(if (selected) c.ink else c.surface)
            .border(1.dp, if (selected) c.ink else c.border, CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(text, style = SkyType.subtitleMedium, color = when {
            selected -> c.onInk
            enabled -> c.text
            else -> c.text.copy(alpha = 0.45f)
        })
    }
}

@Composable
private fun PreviewRow(label: String, value: String) {
    val c = SkyTheme.colors
    Row(Modifier.fillMaxWidth()) {
        Text(label, style = SkyType.body, color = c.text2, modifier = Modifier.weight(1f))
        Text(value, style = SkyType.bodyMedium, color = c.text)
    }
}

// ---------------- Apply: step 2 ----------------

@Composable
private fun ApplyStepTwo(
    kind: LeaveKind,
    start: LocalDate,
    end: LocalDate,
    days: Float,
    isHalfDay: Boolean,
    firstHalf: Boolean,
    reason: String,
    onReason: (String) -> Unit,
    managerName: String?,
    submitting: Boolean,
    onBack: () -> Unit,
    onSubmit: () -> Unit
) {
    val c = SkyTheme.colors
    ApplyScaffold(
        step = 2,
        stepLabel = "Step 2 of 2: Reason and submit",
        onBack = onBack,
        footer = { SkyPrimaryButton(if (submitting) "Sending…" else "Submit request", onClick = onSubmit, enabled = reason.isNotBlank(), loading = submitting) }
    ) {
        SkyCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IconCircle(kind.icon, c.redSoft, c.red, size = 44.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("${kind.label} · ${daysLabel(days)}", style = SkyType.cardTitle, color = c.text)
                    val dates = if (start == end) start.format(DAY_LABEL) else "${start.format(DAY_LABEL)} – ${end.format(DAY_LABEL)}"
                    Text(if (isHalfDay) "$dates · ${if (firstHalf) "First half (morning)" else "Second half (afternoon)"}" else dates, style = SkyType.subtitle, color = c.text2)
                }
            }
        }
        SkyTextField(
            value = reason,
            onValueChange = { if (it.length <= 300) onReason(it) },
            label = "Reason (required)",
            placeholder = "e.g. Family event",
            singleLine = false,
            minHeight = 104.dp,
            enabled = !submitting
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Family event", "Medical appointment", "Personal matter").forEach { option ->
                Chip(option, selected = reason == option, enabled = !submitting) { onReason(option) }
            }
        }
        SkyCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IconCircle(SkyIcons.user, c.surface2, c.text, size = 40.dp)
                Text(
                    if (managerName != null) "Goes to $managerName, your reporting manager." else "Goes to your administrator for approval.",
                    style = SkyType.body,
                    color = c.text,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

// ---------------- helpers ----------------

private fun totalOf(item: LeaveBalanceItemDto?): Float = (item?.allocated ?: 0f) + (item?.adjusted ?: 0f)

private fun formatDays(value: Float): String = if (value % 1f == 0f) value.toInt().toString() else String.format(Locale.ENGLISH, "%.1f", value)

private fun dayWord(value: Float?): String = if (value != null && value == 1f) "day" else "days"

private fun daysLabel(value: Float?): String {
    val v = value ?: 0f
    return "${formatDays(v)} ${if (v == 1f || v == 0.5f) "day" else "days"}"
}

/** The server fills in leaveDays when a request is decided; until then count the working days in its range */
private fun dayCount(leave: LeaveDto, holidays: List<PublicHoliday>): Float {
    leave.leaveDays?.takeIf { it > 0f }?.let { return it }
    val from = leave.from?.take(10)?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: return 0f
    val to = leave.to?.take(10)?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: from
    return workingDays(from, to, holidays, halfDay = partLabel(leave) != "Full day")
}

/** Working days in the range: Sundays and public holidays are not counted; a half day is 0.5 */
private fun workingDays(start: LocalDate, end: LocalDate, holidays: List<PublicHoliday>, halfDay: Boolean): Float {
    if (end.isBefore(start)) return 0f
    val holidayDates = holidays.map { it.date }.toSet()
    var count = 0
    var d = start
    while (!d.isAfter(end)) {
        if (d.dayOfWeek != DayOfWeek.SUNDAY && d !in holidayDates) count++
        d = d.plusDays(1)
    }
    return if (halfDay) (if (count > 0) 0.5f else 0f) else count.toFloat()
}

private fun typeLabel(type: String?): String {
    val t = type?.trim().orEmpty()
    val base = t.replace("(Half Day)", "", ignoreCase = true).trim().lowercase()
    return when {
        base.isEmpty() -> "Leave"
        base == "lop" || base.contains("loss") -> "Loss of pay"
        base.startsWith("casual") -> "Casual leave"
        base.startsWith("sick") -> "Sick leave"
        else -> t.replace("(Half Day)", "", ignoreCase = true).trim()
    }
}

private fun parseDate(s: String?): LocalDate? = s?.take(10)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

private fun rangeLabel(leave: LeaveDto): String {
    val from = parseDate(leave.from)
    val to = parseDate(leave.to) ?: from
    return when {
        from == null -> leave.from.orEmpty()
        to == null || to == from -> from.format(DAY_LABEL)
        else -> "${from.format(DAY_LABEL)} – ${to.format(DAY_LABEL)}"
    }
}

private fun partLabel(leave: LeaveDto): String {
    val text = "${leave.type} ${leave.reason}".lowercase()
    return when {
        text.contains("first half") -> "First half (morning)"
        text.contains("second half") -> "Second half (afternoon)"
        text.contains("half day") -> "Half day"
        else -> "Full day"
    }
}
