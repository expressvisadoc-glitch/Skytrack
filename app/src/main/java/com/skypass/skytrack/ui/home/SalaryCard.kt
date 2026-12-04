package com.skypass.skytrack.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.skypass.skytrack.data.remote.SalaryDto
import com.skypass.skytrack.ui.components.BadgeTone
import com.skypass.skytrack.ui.components.IconCircle
import com.skypass.skytrack.ui.components.SkyBottomSheet
import com.skypass.skytrack.ui.components.SkyCard
import com.skypass.skytrack.ui.components.SkyDivider
import com.skypass.skytrack.ui.components.SkyIcons
import com.skypass.skytrack.ui.components.SkyInkButton
import com.skypass.skytrack.ui.components.SkyOutlineButton
import com.skypass.skytrack.ui.components.SkyStatusBadge
import com.skypass.skytrack.ui.theme.SkyTheme
import com.skypass.skytrack.ui.theme.SkyType
import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val rupeeFormat: NumberFormat = NumberFormat.getCurrencyInstance(Locale("en", "IN")).apply {
    maximumFractionDigits = 0
}

internal fun formatRupees(amount: Double?): String = amount?.let { rupeeFormat.format(it) } ?: "—"

/** "45 min" / "1 hr 5 min" for late minutes on the salary card. */
internal fun formatMinutesLate(minutes: Int?): String {
    val m = (minutes ?: 0).coerceAtLeast(0)
    if (m < 60) return "$m min"
    val hours = m / 60
    val rest = m % 60
    return if (rest == 0) "$hours hr" else "$hours hr $rest min"
}

internal fun formatDayCount(days: Double?): String {
    val d = days ?: 0.0
    return if (d % 1.0 == 0.0) d.toInt().toString() else String.format(Locale.ENGLISH, "%.2f", d).trimEnd('0').trimEnd('.')
}

internal fun salaryStatusMessage(salary: SalaryDto): String? = when (salary.status) {
    "ok" -> null
    "no_salary" -> "Salary not set yet. Please contact your administrator."
    "not_employed" -> "You were not employed during this month."
    "no_working_days" -> "This month has no working days."
    else -> "Salary could not be calculated."
}

private fun monthLabel(salary: SalaryDto?): String =
    (salary?.month?.let { runCatching { YearMonth.parse(it.take(7)) }.getOrNull() } ?: YearMonth.now())
        .format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH))

/** "−₹45" for a deduction, "₹0" when nothing was deducted */
private fun deduction(amount: Double?): String = if ((amount ?: 0.0) > 0.0) "−${formatRupees(amount)}" else formatRupees(0.0)

/**
 * "This month's salary" (Figma: Home / Salary card). The full monthly salary minus what has been deducted so far
 * (absences, unpaid leave, late check-ins); remaining working days are assumed worked. Hidden until the eye button is
 * tapped; figures are fetched only while shown.
 */
@Composable
fun SalaryCard(
    state: SalaryCardState,
    onToggle: () -> Unit,
    onRetry: () -> Unit
) {
    val c = SkyTheme.colors
    var showBreakdown by remember { mutableStateOf(false) }
    val salary = state.salary

    SkyCard(verticalSpacing = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            IconCircle(SkyIcons.wallet, c.ink, c.onInk)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("This month's salary", style = SkyType.cardTitle, color = c.text)
                Text(monthLabel(salary), style = SkyType.subtitle, color = c.text2)
            }
            SkyStatusBadge("Provisional", BadgeTone.WARNING, dot = false)
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Expected net pay", style = SkyType.subtitle, color = c.text2)
            when {
                !state.isRevealed -> {
                    Text("₹ • • • • •", style = SkyType.amount.copy(letterSpacing = SkyType.subtitle.letterSpacing), color = c.text3)
                    Text("Hidden until you choose to show it", style = SkyType.subtitle, color = c.text2)
                }
                state.isLoading && salary == null -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator(Modifier.size(22.dp), color = c.red, strokeWidth = 2.dp)
                        Text("Calculating…", style = SkyType.body, color = c.text2)
                    }
                }
                state.error != null -> {
                    Text(state.error, style = SkyType.body, color = c.red)
                }
                salary != null && salaryStatusMessage(salary) != null -> {
                    Text(salaryStatusMessage(salary).orEmpty(), style = SkyType.body, color = c.text2)
                }
                salary != null -> {
                    Text(formatRupees(salary.netPay), style = SkyType.amount, color = c.text)
                    // Net pay = pay for the month's working days − deductions. That is the monthly gross, except when the
                    // employee joined (or the salary changed) during the month, so show the figure the deductions come off.
                    val earned = salary.earnedGross
                    val partMonth = earned != null && salary.monthlyGross != null && kotlin.math.abs(earned - salary.monthlyGross) >= 0.5
                    Text(
                        if (partMonth) "Pay for days employed ${formatRupees(earned)} · gross ${formatRupees(salary.monthlyGross)}"
                        else "Monthly gross ${formatRupees(salary.monthlyGross)}",
                        style = SkyType.subtitle,
                        color = c.text2
                    )
                    if ((salary.totalDeductions ?: 0.0) > 0.0) {
                        Text("Deductions ${deduction(salary.totalDeductions)}", style = SkyType.subtitle, color = c.red)
                    }
                }
            }
        }

        if (!state.isRevealed) {
            SkyInkButton("Show salary", onClick = onToggle, icon = SkyIcons.eye, modifier = Modifier.fillMaxWidth())
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SkyOutlineButton("Hide salary", onClick = onToggle, icon = SkyIcons.eyeOff, modifier = Modifier.weight(1f))
                when {
                    state.error != null -> SkyInkButton("Retry", onClick = onRetry, modifier = Modifier.weight(1f))
                    else -> SkyInkButton(
                        "View breakdown",
                        onClick = { showBreakdown = true },
                        enabled = salary != null && salaryStatusMessage(salary) == null,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    if (showBreakdown && salary != null && state.isRevealed) {
        SalaryBreakdownSheet(salary, onDismiss = { showBreakdown = false })
    }
}

private val dayTypeLabels = mapOf(
    "absent" to "absent (no check-in)",
    "lop_leave" to "unpaid (LOP) leave",
    "late" to "late"
)

/** Figma: Overlay / Salary breakdown */
@Composable
private fun SalaryBreakdownSheet(salary: SalaryDto, onDismiss: () -> Unit) {
    val c = SkyTheme.colors
    val isPerMinute = salary.latePenaltyMode == "per_minute"
    SkyBottomSheet(onDismiss = onDismiss, title = "Salary breakdown", subtitle = "${monthLabel(salary)} · Provisional") {
        BreakdownRow("Monthly gross", formatRupees(salary.monthlyGross))
        if (salary.earnedGross != null && salary.monthlyGross != null && kotlin.math.abs(salary.earnedGross - salary.monthlyGross) >= 0.5) {
            BreakdownRow(
                "Payable for days employed · ${formatDayCount(salary.paidWorkingDays)} of ${formatDayCount(salary.workingDaysInMonth)} days",
                formatRupees(salary.earnedGross)
            )
        }
        SkyDivider()
        BreakdownRow("Absences (no check-in) · ${formatDayCount(salary.absenceDays)} days", deduction(salary.absenceAmount), isDeduction = (salary.absenceAmount ?: 0.0) > 0)
        BreakdownRow("Unpaid (LOP) leave · ${formatDayCount(salary.lopLeaveDays)} days", deduction(salary.lopLeaveAmount), isDeduction = (salary.lopLeaveAmount ?: 0.0) > 0)
        val lateLabel = if (isPerMinute) {
            "Late check-ins · ${formatMinutesLate(salary.lateMinutes)}"
        } else {
            val rule = if (salary.lateMarksPerUnit != null && salary.lateLopDaysPerUnit != null) {
                " (${salary.lateMarksPerUnit} = ${formatDayCount(salary.lateLopDaysPerUnit)} day)"
            } else ""
            "Late check-ins · ${salary.lateMarks ?: 0} marks$rule"
        }
        BreakdownRow(lateLabel, deduction(salary.lateAmount), isDeduction = (salary.lateAmount ?: 0.0) > 0)
        SkyDivider()
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.redSoft).padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Expected net pay", style = SkyType.rowTitle, color = c.text, modifier = Modifier.weight(1f))
            Text(formatRupees(salary.netPay), style = SkyType.greetingName.copy(letterSpacing = SkyType.body.letterSpacing), color = c.red)
        }

        val days = salary.days.orEmpty()
        if (days.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Days affecting pay", style = SkyType.button14, color = c.text)
                days.forEach { day ->
                    val dateLabel = runCatching {
                        LocalDate.parse(day.date).format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH))
                    }.getOrDefault(day.date)
                    val detail = when {
                        day.type == "late" && isPerMinute -> "late ${formatMinutesLate(day.minutes)} · ${deduction(day.amount)}"
                        day.type == "late" -> "late mark"
                        else -> "${dayTypeLabels[day.type] ?: day.type} · ${deduction(day.amount)}"
                    }
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(c.surface2).padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(if (day.type == "late") c.warning else c.red))
                        Text("$dateLabel · $detail", style = SkyType.body, color = c.text, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
        Text(
            "Provisional until payroll is locked. Approved unpaid leave and late check-ins are deducted straight away; a day with no check-in is deducted once that day is over.",
            style = SkyType.caption,
            color = c.text3
        )
        SkyOutlineButton("Close", onClick = onDismiss, modifier = Modifier.fillMaxWidth(), height = 52.dp)
    }
}

@Composable
private fun BreakdownRow(label: String, amount: String, isDeduction: Boolean = false) {
    val c = SkyTheme.colors
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, style = SkyType.body.copy(lineHeight = SkyType.subtitle.lineHeight), color = c.text2, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(amount, style = SkyType.bodyMedium, color = if (isDeduction) c.red else c.text)
    }
}
