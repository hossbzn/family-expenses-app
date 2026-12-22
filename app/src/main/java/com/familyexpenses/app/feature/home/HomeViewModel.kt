package com.familyexpenses.app.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.familyexpenses.app.data.local.dao.DetectedPaymentDao
import com.familyexpenses.app.data.local.dao.RecurrenceOccurrenceDao
import com.familyexpenses.app.data.repository.ExpenseRepository
import com.familyexpenses.app.data.repository.UserPreferencesRepository
import com.familyexpenses.app.domain.model.HistoryItem
import com.familyexpenses.app.domain.usecase.GetDashboardSummaryUseCase
import com.familyexpenses.app.domain.usecase.GetHistoryUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.YearMonth
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HomeViewModel @Inject constructor(
    getDashboardSummaryUseCase: GetDashboardSummaryUseCase,
    getHistoryUseCase: GetHistoryUseCase,
    recurrenceOccurrenceDao: RecurrenceOccurrenceDao,
    detectedPaymentDao: DetectedPaymentDao,
    private val expenseRepository: ExpenseRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
) : ViewModel() {

    private val currentMonth = MutableStateFlow(YearMonth.now(ZoneId.systemDefault()))
    private val pendingClockTick = MutableStateFlow(System.currentTimeMillis())

    val uiState: StateFlow<HomeUiState> = combine(
        getDashboardSummaryUseCase(currentMonth),
        pendingClockTick.flatMapLatest { now -> recurrenceOccurrenceDao.observePendingOccurrences(now) },
        detectedPaymentDao.observePendingCount(),
        getHistoryUseCase(),
        userPreferencesRepository.observePrivacyModeEnabled(),
        userPreferencesRepository.observeAccountIcons(),
    ) { flowArray ->
        val summary = flowArray[0] as com.familyexpenses.app.domain.model.DashboardSummary
        @Suppress("UNCHECKED_CAST")
        val pendingOccurrences = flowArray[1] as List<com.familyexpenses.app.data.local.entity.RecurrenceOccurrenceEntity>
        val pendingDetectedCount = flowArray[2] as Int
        @Suppress("UNCHECKED_CAST")
        val history = flowArray[3] as List<HistoryItem>
        val privacyEnabled = flowArray[4] as Boolean
        @Suppress("UNCHECKED_CAST")
        val accountIcons = flowArray[5] as Map<String, String>

        val familyIcon = accountIcons[summary.familyAccountId]
            ?: userPreferencesRepository.getAccountIcon(summary.familyAccountId)
            ?: "home_work"
        val personalIcon = accountIcons[summary.personalAccountId]
            ?: userPreferencesRepository.getAccountIcon(summary.personalAccountId)
            ?: "person"

        HomeUiState(
            personalCashBalanceMinor = summary.personalCashBalanceMinor,
            familyCashBalanceMinor = summary.familyCashBalanceMinor,
            netDebtMinor = summary.netDebtMinor,
            personalMonthlyNetMinor = summary.personalMonthlyNetMinor,
            familyMonthlyNetMinor = summary.familyMonthlyNetMinor,
            currentMonthName = summary.currentMonthName,
            familyAccountName = summary.familyAccountName,
            personalAccountName = summary.personalAccountName,
            familyAccountIcon = familyIcon,
            personalAccountIcon = personalIcon,
            pendingRecurrencesCount = pendingOccurrences.size,
            pendingDetectedPaymentsCount = pendingDetectedCount,
            recentMovements = history.take(3),
            privacyModeEnabled = privacyEnabled,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(),
    )

    fun refreshCurrentMonth(targetMonth: YearMonth = YearMonth.now(ZoneId.systemDefault())) {
        if (currentMonth.value != targetMonth) {
            currentMonth.value = targetMonth
        }
    }

    fun refreshPendingTime(now: Long = System.currentTimeMillis()) {
        pendingClockTick.value = now
    }

    fun togglePrivacyMode() {
        val current = uiState.value.privacyModeEnabled
        userPreferencesRepository.setPrivacyModeEnabled(!current)
    }

    fun undoTransaction(transactionId: String) {
        viewModelScope.launch {
            expenseRepository.deleteTransaction(transactionId)
        }
    }
}

data class HomeUiState(
    val personalCashBalanceMinor: Long = 0L,
    val familyCashBalanceMinor: Long = 0L,
    val netDebtMinor: Long = 0L,
    val personalMonthlyNetMinor: Long = 0L,
    val familyMonthlyNetMinor: Long = 0L,
    val currentMonthName: String = "",
    val familyAccountName: String = "Familia",
    val personalAccountName: String = "Personal",
    val familyAccountIcon: String = "home_work",
    val personalAccountIcon: String = "person",
    val pendingRecurrencesCount: Int = 0,
    val pendingDetectedPaymentsCount: Int = 0,
    val recentMovements: List<HistoryItem> = emptyList(),
    val privacyModeEnabled: Boolean = false,
)
