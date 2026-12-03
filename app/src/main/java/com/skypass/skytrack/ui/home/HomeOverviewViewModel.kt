package com.skypass.skytrack.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.skypass.skytrack.data.local.Session
import com.skypass.skytrack.data.remote.LeaveBalanceDataDto
import com.skypass.skytrack.data.remote.MonthlyAttendanceDto
import com.skypass.skytrack.data.remote.MonthlyAttendanceSummary
import com.skypass.skytrack.data.repository.LeaveRepository
import com.skypass.skytrack.data.repository.MonthlyStatisticsRepository
import com.skypass.skytrack.util.AttendanceDates
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Leave balances, this month's progress and this week's days for Home (always the current month). */
data class HomeOverviewState(
    val balance: LeaveBalanceDataDto? = null,
    val summary: MonthlyAttendanceSummary? = null,
    val lateDays: Int = 0,
    /** Monday of this week up to today, newest first */
    val week: List<MonthlyAttendanceDto> = emptyList(),
    val updatedAt: LocalTime? = null,
    val isRefreshing: Boolean = false
)

@HiltViewModel
class HomeOverviewViewModel @Inject constructor(
    private val leaveRepository: LeaveRepository,
    private val monthlyRepository: MonthlyStatisticsRepository
) : ViewModel() {

    private val _state = MutableStateFlow(HomeOverviewState())
    val state: StateFlow<HomeOverviewState> = _state.asStateFlow()

    fun load(session: Session) {
        if (_state.value.isRefreshing) return
        _state.value = _state.value.copy(isRefreshing = true)
        viewModelScope.launch {
            val today = LocalDate.parse(AttendanceDates.today())
            val balance = async { leaveRepository.balance(session.token).getOrNull() }
            val month = async { monthlyRepository.getMonthlyAttendance(today.toString().take(7)).getOrNull() }

            val response = month.await()
            val days = response?.actualAttendance.orEmpty()
            val monday = today.with(DayOfWeek.MONDAY)
            val week = days
                .filter { d -> runCatching { LocalDate.parse(d.date.take(10)) }.getOrNull()?.let { !it.isBefore(monday) && !it.isAfter(today) } == true }
                .filter { d -> d.status.lowercase() !in setOf("upcoming", "future") }
                .sortedByDescending { it.date }

            _state.value = HomeOverviewState(
                balance = balance.await() ?: _state.value.balance,
                summary = response?.actualSummary ?: _state.value.summary,
                lateDays = days.count { it.status.equals("late", ignoreCase = true) },
                week = if (response != null) week else _state.value.week,
                updatedAt = LocalTime.now(),
                isRefreshing = false
            )
        }
    }

    companion object {
        val TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)
    }
}
