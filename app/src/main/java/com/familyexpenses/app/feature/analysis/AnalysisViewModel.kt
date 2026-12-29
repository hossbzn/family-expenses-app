package com.familyexpenses.app.feature.analysis

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.familyexpenses.app.data.local.dao.TransferDao
import com.familyexpenses.app.data.local.entity.AccountEntity
import com.familyexpenses.app.data.local.entity.CategoryEntity
import com.familyexpenses.app.data.local.entity.TransactionEntity
import com.familyexpenses.app.data.local.entity.TransferEntity
import com.familyexpenses.app.data.repository.AccountRepository
import com.familyexpenses.app.data.repository.CategoryRepository
import com.familyexpenses.app.data.repository.ExpenseRepository
import com.familyexpenses.app.data.repository.UserPreferencesRepository
import com.familyexpenses.app.domain.usecase.AnalysisCategorySlice
import com.familyexpenses.app.domain.usecase.AnalysisEvolutionBucket
import com.familyexpenses.app.domain.usecase.AnalysisSeriesType
import com.familyexpenses.app.domain.usecase.ComputeAnalysisUseCase
import com.familyexpenses.app.domain.usecase.MovementAccountFilter
import com.familyexpenses.app.domain.usecase.MovementPeriodFilter
import com.familyexpenses.app.domain.usecase.MovementTypeFilter
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

enum class AnalysisTab {
    CATEGORIES,
    EVOLUTION,
}

data class AnalysisDrillDownRequest(
    val accountId: String,
    val typeFilterName: String,
    val categoryId: String,
    val periodTypeName: String,
    val periodStartIso: String,
    val periodEndIso: String,
)

@HiltViewModel
class AnalysisViewModel @Inject constructor(
    accountRepository: AccountRepository,
    expenseRepository: ExpenseRepository,
    transferDao: TransferDao,
    categoryRepository: CategoryRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val computeAnalysisUseCase: ComputeAnalysisUseCase,
) : ViewModel() {

    private val filterState = MutableStateFlow(AnalysisFilterState())

    @Suppress("UNCHECKED_CAST")
    val uiState: StateFlow<AnalysisUiState> = combine(
        accountRepository.observeAccounts(),
        expenseRepository.observeTransactions(),
        transferDao.observeTransfers(),
        categoryRepository.observeCategories(),
        userPreferencesRepository.observePrivacyModeEnabled(),
        filterState,
    ) { flowArray ->
        val accounts = flowArray[0] as List<AccountEntity>
        val transactions = flowArray[1] as List<TransactionEntity>
        val transfers = flowArray[2] as List<TransferEntity>
        val categories = flowArray[3] as List<CategoryEntity>
        val privacyEnabled = flowArray[4] as Boolean
        val state = flowArray[5] as AnalysisFilterState
        val today = LocalDate.now()

        val activeAccounts = accounts.filter { !it.isArchived }
        val result = computeAnalysisUseCase.compute(
            transactions = transactions,
            categories = categories,
            accountFilter = state.accountFilter,
            periodFilter = state.periodFilter,
            seriesType = state.seriesType,
            today = today,
            transfers = transfers,
        )

        AnalysisUiState(
            selectedTab = state.selectedTab,
            accounts = activeAccounts,
            accountFilter = state.accountFilter,
            periodFilter = state.periodFilter,
            periodLabel = formatPeriodLabel(state.periodFilter),
            comparisonPeriodLabel = formatComparisonPeriodLabel(state.periodFilter),
            averageLabel = formatAverageLabel(state.periodFilter),
            canGoNextPeriod = canGoNextPeriod(state.periodFilter, today),
            seriesType = state.seriesType,
            totalMinor = result.totalMinor,
            totalIncomesMinor = result.totalIncomesMinor,
            totalExpensesMinor = result.totalExpensesMinor,
            previousTotalMinor = result.previousTotalMinor,
            deltaMinor = result.deltaMinor,
            deltaPercentage = result.deltaPercentage,
            savingsRatePercent = result.savingsRatePercent,
            averagePerBucketMinor = result.averagePerBucketMinor,
            transactionCount = result.transactionCount,
            categorySlices = result.categorySlices,
            incomeCategorySlices = result.incomeCategorySlices,
            expenseCategorySlices = result.expenseCategorySlices,
            evolutionBuckets = result.evolutionBuckets,
            selectedCategoryId = state.selectedCategoryId,
            selectedBucketStartDate = state.selectedBucketStartDate,
            isCustomDateRangeOpen = state.isCustomDateRangeOpen,
            privacyModeEnabled = privacyEnabled,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AnalysisUiState(),
    )

    fun onTogglePrivacyMode() {
        userPreferencesRepository.setPrivacyModeEnabled(!uiState.value.privacyModeEnabled)
    }

    fun onTabSelected(tab: AnalysisTab) {
        filterState.update {
            it.copy(
                selectedTab = tab,
                selectedCategoryId = null,
                selectedBucketStartDate = null,
            )
        }
    }

    fun onAccountFilterSelected(accountFilter: MovementAccountFilter) {
        filterState.update {
            it.copy(
                accountFilter = accountFilter,
                selectedCategoryId = null,
                selectedBucketStartDate = null,
            )
        }
    }

    fun onSeriesTypeSelected(seriesType: AnalysisSeriesType) {
        filterState.update {
            it.copy(
                seriesType = seriesType,
                selectedCategoryId = null,
                selectedBucketStartDate = null,
            )
        }
    }

    fun onSelectCategorySlice(categoryId: String?) {
        filterState.update { state ->
            val next = if (categoryId == null || state.selectedCategoryId == categoryId) null else categoryId
            state.copy(selectedCategoryId = next)
        }
    }

    fun onSelectBucket(bucket: AnalysisEvolutionBucket?) {
        if (bucket?.isFuture == true) return
        filterState.update { state ->
            val nextDate = bucket?.startDate?.takeIf { it != state.selectedBucketStartDate }
            state.copy(selectedBucketStartDate = nextDate)
        }
    }

    fun onSelectMonthPeriod() {
        filterState.update {
            it.copy(
                periodFilter = MovementPeriodFilter.Month(YearMonth.now()),
                selectedCategoryId = null,
                selectedBucketStartDate = null,
            )
        }
    }

    fun onSelectLast12MonthsPeriod() {
        filterState.update {
            it.copy(
                periodFilter = MovementPeriodFilter.Last12Months(LocalDate.now()),
                selectedCategoryId = null,
                selectedBucketStartDate = null,
            )
        }
    }

    fun onSelectYearPeriod() {
        filterState.update {
            it.copy(
                periodFilter = MovementPeriodFilter.Year(LocalDate.now().year),
                selectedCategoryId = null,
                selectedBucketStartDate = null,
            )
        }
    }

    fun onOpenCustomPeriod() {
        filterState.update { it.copy(isCustomDateRangeOpen = true) }
    }

    fun onDismissCustomPeriod() {
        filterState.update { it.copy(isCustomDateRangeOpen = false) }
    }

    fun onCustomPeriodSelected(startMillis: Long, endMillis: Long) {
        val zoneId = ZoneId.systemDefault()
        val startDate = Instant.ofEpochMilli(startMillis).atZone(zoneId).toLocalDate()
        val endDate = Instant.ofEpochMilli(endMillis).atZone(zoneId).toLocalDate()
        filterState.update {
            it.copy(
                periodFilter = MovementPeriodFilter.Custom(startDate, endDate),
                isCustomDateRangeOpen = false,
                selectedCategoryId = null,
                selectedBucketStartDate = null,
            )
        }
    }

    fun onPreviousPeriod() {
        filterState.update { state ->
            val updated = when (val current = state.periodFilter) {
                is MovementPeriodFilter.Month -> MovementPeriodFilter.Month(current.yearMonth.minusMonths(1))
                is MovementPeriodFilter.Year -> MovementPeriodFilter.Year(current.year - 1)
                is MovementPeriodFilter.Last12Months -> current
                is MovementPeriodFilter.Custom -> current
            }
            state.copy(
                periodFilter = updated,
                selectedCategoryId = null,
                selectedBucketStartDate = null,
            )
        }
    }

    fun onNextPeriod() {
        val today = LocalDate.now()
        filterState.update { state ->
            if (!canGoNextPeriod(state.periodFilter, today)) return@update state
            val updated = when (val current = state.periodFilter) {
                is MovementPeriodFilter.Month -> MovementPeriodFilter.Month(current.yearMonth.plusMonths(1))
                is MovementPeriodFilter.Year -> MovementPeriodFilter.Year(current.year + 1)
                is MovementPeriodFilter.Last12Months -> current
                is MovementPeriodFilter.Custom -> current
            }
            state.copy(
                periodFilter = updated,
                selectedCategoryId = null,
                selectedBucketStartDate = null,
            )
        }
    }

    fun buildCategoryDrillDown(
        categoryId: String,
        typeOverride: MovementTypeFilter? = null,
    ): AnalysisDrillDownRequest {
        val state = filterState.value
        val (periodType, startIso, endIso) = encodePeriod(state.periodFilter)
        val isTransfersSlice = categoryId == ComputeAnalysisUseCase.TRANSFERS_SLICE_CATEGORY_ID
        val resolvedType = if (isTransfersSlice) {
            MovementTypeFilter.TRANSFERS.name
        } else {
            (typeOverride ?: encodeTypeFilterEnum(state.seriesType)).name
        }
        return AnalysisDrillDownRequest(
            accountId = encodeAccountId(state.accountFilter),
            typeFilterName = resolvedType,
            categoryId = if (isTransfersSlice) "" else categoryId,
            periodTypeName = periodType,
            periodStartIso = startIso,
            periodEndIso = endIso,
        )
    }

    fun buildBucketDrillDown(bucket: AnalysisEvolutionBucket): AnalysisDrillDownRequest {
        val state = filterState.value
        val startYm = YearMonth.from(bucket.startDate)
        val isFullMonth = bucket.startDate.dayOfMonth == 1 &&
            bucket.endDate == startYm.atEndOfMonth()

        val (periodType, startIso, endIso) = if (isFullMonth) {
            Triple("MONTH", bucket.startDate.toString(), bucket.endDate.toString())
        } else {
            Triple("CUSTOM", bucket.startDate.toString(), bucket.endDate.toString())
        }

        return AnalysisDrillDownRequest(
            accountId = encodeAccountId(state.accountFilter),
            typeFilterName = encodeTypeFilterEnum(state.seriesType).name,
            categoryId = "",
            periodTypeName = periodType,
            periodStartIso = startIso,
            periodEndIso = endIso,
        )
    }

    private fun canGoNextPeriod(periodFilter: MovementPeriodFilter, today: LocalDate): Boolean =
        when (periodFilter) {
            is MovementPeriodFilter.Month -> periodFilter.yearMonth < YearMonth.from(today)
            is MovementPeriodFilter.Year -> periodFilter.year < today.year
            is MovementPeriodFilter.Last12Months -> false
            is MovementPeriodFilter.Custom -> false
        }

    private fun encodeAccountId(accountFilter: MovementAccountFilter): String = when (accountFilter) {
        MovementAccountFilter.All -> ""
        is MovementAccountFilter.Account -> accountFilter.accountId
    }

    private fun encodeTypeFilterEnum(seriesType: AnalysisSeriesType): MovementTypeFilter = when (seriesType) {
        AnalysisSeriesType.BALANCE -> MovementTypeFilter.ANALYSIS_BALANCE
        AnalysisSeriesType.INCOMES -> MovementTypeFilter.INCOMES
        AnalysisSeriesType.EXPENSES -> MovementTypeFilter.EXPENSES
    }

    private fun encodePeriod(periodFilter: MovementPeriodFilter): Triple<String, String, String> =
        when (periodFilter) {
            is MovementPeriodFilter.Month -> Triple(
                "MONTH",
                periodFilter.yearMonth.atDay(1).toString(),
                periodFilter.yearMonth.atEndOfMonth().toString(),
            )
            is MovementPeriodFilter.Last12Months -> Triple(
                "LAST_12_MONTHS",
                YearMonth.from(periodFilter.referenceDate).minusMonths(11).atDay(1).toString(),
                periodFilter.referenceDate.toString(),
            )
            is MovementPeriodFilter.Year -> Triple(
                "YEAR",
                LocalDate.of(periodFilter.year, 1, 1).toString(),
                LocalDate.of(periodFilter.year, 12, 31).toString(),
            )
            is MovementPeriodFilter.Custom -> Triple(
                "CUSTOM",
                periodFilter.startDate.toString(),
                periodFilter.endDate.toString(),
            )
        }

    private fun formatPeriodLabel(periodFilter: MovementPeriodFilter): String = when (periodFilter) {
        is MovementPeriodFilter.Month -> {
            periodFilter.yearMonth
                .format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale("es", "ES")))
                .replaceFirstChar { it.uppercase() }
        }
        is MovementPeriodFilter.Last12Months -> "Últimos 12 meses"
        is MovementPeriodFilter.Year -> "Año ${periodFilter.year}"
        is MovementPeriodFilter.Custom -> {
            val fmt = DateTimeFormatter.ofPattern("d MMM yy", Locale("es", "ES"))
            "${periodFilter.startDate.format(fmt)} – ${periodFilter.endDate.format(fmt)}"
        }
    }

    private fun formatComparisonPeriodLabel(periodFilter: MovementPeriodFilter): String = when (periodFilter) {
        is MovementPeriodFilter.Month -> {
            val prevMonth = periodFilter.yearMonth.minusMonths(1)
            val shortName = prevMonth
                .format(DateTimeFormatter.ofPattern("MMM", Locale("es", "ES")))
                .replace(".", "")
                .lowercase(Locale("es", "ES"))
            "vs $shortName"
        }
        is MovementPeriodFilter.Year -> "vs ${periodFilter.year - 1}"
        is MovementPeriodFilter.Last12Months -> "vs 12m ant."
        is MovementPeriodFilter.Custom -> "vs periodo ant."
    }

    private fun formatAverageLabel(periodFilter: MovementPeriodFilter): String = when (periodFilter) {
        is MovementPeriodFilter.Month -> "Media diaria"
        is MovementPeriodFilter.Year, is MovementPeriodFilter.Last12Months -> "Media mensual"
        is MovementPeriodFilter.Custom -> {
            val (start, end) = if (periodFilter.startDate.isAfter(periodFilter.endDate)) {
                periodFilter.endDate to periodFilter.startDate
            } else {
                periodFilter.startDate to periodFilter.endDate
            }
            val spanDays = ChronoUnit.DAYS.between(start, end) + 1
            when {
                spanDays <= 31L -> "Media diaria"
                spanDays <= 120L -> "Media semanal"
                spanDays <= 730L -> "Media mensual"
                else -> "Media anual"
            }
        }
    }
}

private data class AnalysisFilterState(
    val selectedTab: AnalysisTab = AnalysisTab.CATEGORIES,
    val accountFilter: MovementAccountFilter = MovementAccountFilter.All,
    val periodFilter: MovementPeriodFilter = MovementPeriodFilter.Month(YearMonth.now()),
    val seriesType: AnalysisSeriesType = AnalysisSeriesType.EXPENSES,
    val selectedCategoryId: String? = null,
    val selectedBucketStartDate: LocalDate? = null,
    val isCustomDateRangeOpen: Boolean = false,
)

data class AnalysisUiState(
    val selectedTab: AnalysisTab = AnalysisTab.CATEGORIES,
    val accounts: List<AccountEntity> = emptyList(),
    val accountFilter: MovementAccountFilter = MovementAccountFilter.All,
    val periodFilter: MovementPeriodFilter = MovementPeriodFilter.Month(YearMonth.now()),
    val periodLabel: String = "",
    val comparisonPeriodLabel: String = "",
    val averageLabel: String = "Media periodo",
    val canGoNextPeriod: Boolean = false,
    val seriesType: AnalysisSeriesType = AnalysisSeriesType.EXPENSES,
    val totalMinor: Long = 0L,
    val totalIncomesMinor: Long = 0L,
    val totalExpensesMinor: Long = 0L,
    val previousTotalMinor: Long? = null,
    val deltaMinor: Long? = null,
    val deltaPercentage: Float? = null,
    val savingsRatePercent: Float? = null,
    val averagePerBucketMinor: Long = 0L,
    val transactionCount: Int = 0,
    val categorySlices: List<AnalysisCategorySlice> = emptyList(),
    val incomeCategorySlices: List<AnalysisCategorySlice> = emptyList(),
    val expenseCategorySlices: List<AnalysisCategorySlice> = emptyList(),
    val evolutionBuckets: List<AnalysisEvolutionBucket> = emptyList(),
    val selectedCategoryId: String? = null,
    val selectedBucketStartDate: LocalDate? = null,
    val isCustomDateRangeOpen: Boolean = false,
    val privacyModeEnabled: Boolean = false,
)
