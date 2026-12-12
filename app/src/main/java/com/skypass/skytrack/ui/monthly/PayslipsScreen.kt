package com.skypass.skytrack.ui.monthly

import com.skypass.skytrack.ui.components.buttonNavigationBarHeight
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.skypass.skytrack.data.remote.PayslipListItemDto
import com.skypass.skytrack.ui.components.SkyShimmerList
import com.skypass.skytrack.ui.components.SkyCard
import com.skypass.skytrack.ui.components.SkyErrorBanner
import com.skypass.skytrack.ui.components.SkyIcon
import com.skypass.skytrack.ui.components.SkyIcons
import com.skypass.skytrack.ui.components.SkyOutlineButton
import com.skypass.skytrack.ui.components.SkyTopBar
import com.skypass.skytrack.ui.theme.SkyTheme
import com.skypass.skytrack.ui.theme.SkyType
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private fun monthLabel(month: String): String = runCatching {
    YearMonth.parse(month).format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH))
}.getOrDefault(month)

/** Payslips for locked payroll months (opened from Monthly). Net amounts stay hidden until "Show amounts". */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun PayslipsScreen(
    state: PayslipsState,
    onBack: () -> Unit,
    onOpen: (String) -> Unit,
    onRetry: () -> Unit
) {
    val c = SkyTheme.colors
    var showAmounts by rememberSaveable { mutableStateOf(false) }
    BackHandler(onBack = onBack)
    var pulling by remember { mutableStateOf(false) }
    LaunchedEffect(state.isLoading) { if (!state.isLoading) pulling = false }

    PullToRefreshBox(
        isRefreshing = pulling && state.isLoading,
        onRefresh = { pulling = true; onRetry() },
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
            SkyTopBar("Payslips", onBack = onBack)
            Notice("Payslips are issued when payroll for a month is locked.")

            when {
                state.isLoading && state.payslips.isEmpty() -> SkyShimmerList(rows = 3)
                state.payslips.isEmpty() && state.error == null -> SkyCard {
                    Text("No payslips yet", style = SkyType.cardTitle, color = c.text)
                    Text("They appear here once payroll for a month is locked.", style = SkyType.body, color = c.text2)
                }
                else -> {
                    if (state.payslips.isNotEmpty()) {
                        SkyOutlineButton(
                            text = if (showAmounts) "Hide amounts" else "Show amounts",
                            onClick = { showAmounts = !showAmounts },
                            icon = if (showAmounts) SkyIcons.eyeOff else SkyIcons.eye,
                            height = 46.dp
                        )
                    }
                    state.payslips.forEach { item ->
                        PayslipCard(item, showAmounts, opening = state.openingMonth == item.month, enabled = state.openingMonth == null) { onOpen(item.month) }
                    }
                }
            }

            state.error?.let { message ->
                SkyErrorBanner(message)
                SkyOutlineButton("Try again", onClick = onRetry)
            }

            Notice("Something wrong?", "Tell your administrator before the month is locked.")
        }
    }
}

@Composable
private fun PayslipCard(item: PayslipListItemDto, showAmounts: Boolean, opening: Boolean, enabled: Boolean, onView: () -> Unit) {
    val c = SkyTheme.colors
    SkyCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(c.surface2), contentAlignment = Alignment.Center) {
                SkyIcon(SkyIcons.file, c.text)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(monthLabel(item.month), style = SkyType.rowTitle, color = c.text)
                if (item.version > 1) {
                    Text("Revised · v${item.version}", style = SkyType.subtitleMedium, color = c.warning)
                } else {
                    Text("v${item.version}", style = SkyType.subtitle, color = c.text2)
                }
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Net pay", style = SkyType.caption, color = c.text2)
                Text(
                    if (showAmounts) PayslipPdfGenerator.formatAmount(item.netPay) else "₹ • • • • •",
                    style = SkyType.sectionTitle,
                    color = if (showAmounts) c.text else c.text3
                )
            }
        }
        SkyOutlineButton("View", onClick = onView, enabled = enabled, loading = opening, height = 44.dp)
    }
}

@Composable
private fun Notice(title: String, body: String? = null) {
    val c = SkyTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(c.surface2)
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SkyIcon(SkyIcons.info, c.text2)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = SkyType.button14, color = c.text)
            if (body != null) Text(body, style = SkyType.subtitleMedium.copy(fontWeight = FontWeight.Normal), color = c.text2)
        }
    }
}
