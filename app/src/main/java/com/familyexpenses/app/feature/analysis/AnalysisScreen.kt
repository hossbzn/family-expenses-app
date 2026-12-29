package com.familyexpenses.app.feature.analysis

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.familyexpenses.app.core.ui.CategoryAvatar
import com.familyexpenses.app.core.ui.FintechCard
import com.familyexpenses.app.core.ui.MoneyText
import com.familyexpenses.app.core.ui.formatCurrencyText
import com.familyexpenses.app.core.ui.resolveAppIcon
import com.familyexpenses.app.data.local.entity.AccountEntity
import com.familyexpenses.app.domain.usecase.AnalysisCategorySlice
import com.familyexpenses.app.domain.usecase.AnalysisEvolutionBucket
import com.familyexpenses.app.domain.usecase.AnalysisSeriesType
import com.familyexpenses.app.domain.usecase.MovementAccountFilter
import com.familyexpenses.app.domain.usecase.MovementPeriodFilter
import com.familyexpenses.app.domain.usecase.MovementTypeFilter
import com.familyexpenses.app.ui.theme.FintechTheme
import java.util.Locale
import kotlin.math.abs

@Composable
fun AnalysisRoute(
    onHomeClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onDrillDownToHistory: (AnalysisDrillDownRequest) -> Unit,
    viewModel: AnalysisViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    AnalysisScreen(
        uiState = uiState,
        onHomeClick = onHomeClick,
        onHistoryClick = onHistoryClick,
        onTabSelected = viewModel::onTabSelected,
        onAccountFilterSelected = viewModel::onAccountFilterSelected,
        onSeriesTypeSelected = viewModel::onSeriesTypeSelected,
        onSelectMonthPeriod = viewModel::onSelectMonthPeriod,
        onSelectLast12MonthsPeriod = viewModel::onSelectLast12MonthsPeriod,
        onSelectYearPeriod = viewModel::onSelectYearPeriod,
        onOpenCustomPeriod = viewModel::onOpenCustomPeriod,
        onDismissCustomPeriod = viewModel::onDismissCustomPeriod,
        onCustomPeriodSelected = viewModel::onCustomPeriodSelected,
        onPreviousPeriod = viewModel::onPreviousPeriod,
        onNextPeriod = viewModel::onNextPeriod,
        onCategoryClick = { categoryId ->
            onDrillDownToHistory(viewModel.buildCategoryDrillDown(categoryId))
        },
        onBucketClick = { bucket ->
            if (!bucket.isFuture) {
                onDrillDownToHistory(viewModel.buildBucketDrillDown(bucket))
            }
        },
        onTogglePrivacyMode = viewModel::onTogglePrivacyMode,
        onSelectCategorySlice = viewModel::onSelectCategorySlice,
        onSelectBucket = viewModel::onSelectBucket,
        onBalanceCategoryClick = { categoryId, isIncome ->
            val typeOverride = if (isIncome) MovementTypeFilter.INCOMES else MovementTypeFilter.EXPENSES
            onDrillDownToHistory(viewModel.buildCategoryDrillDown(categoryId, typeOverride))
        },
    )
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun AnalysisScreen(
    uiState: AnalysisUiState,
    onHomeClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onTabSelected: (AnalysisTab) -> Unit,
    onAccountFilterSelected: (MovementAccountFilter) -> Unit,
    onSeriesTypeSelected: (AnalysisSeriesType) -> Unit,
    onSelectMonthPeriod: () -> Unit,
    onSelectLast12MonthsPeriod: () -> Unit,
    onSelectYearPeriod: () -> Unit,
    onOpenCustomPeriod: () -> Unit,
    onDismissCustomPeriod: () -> Unit,
    onCustomPeriodSelected: (Long, Long) -> Unit,
    onPreviousPeriod: () -> Unit,
    onNextPeriod: () -> Unit,
    onCategoryClick: (String) -> Unit,
    onBucketClick: (AnalysisEvolutionBucket) -> Unit,
    onTogglePrivacyMode: () -> Unit = {},
    onSelectCategorySlice: (String?) -> Unit = {},
    onSelectBucket: (AnalysisEvolutionBucket?) -> Unit = {},
    onBalanceCategoryClick: (String, Boolean) -> Unit = { id, _ -> onCategoryClick(id) },
) {
    val colors = FintechTheme.colors
    val haptics = LocalHapticFeedback.current

    val selectedAccountLabel = when (val filter = uiState.accountFilter) {
        MovementAccountFilter.All -> "Todas"
        is MovementAccountFilter.Account -> uiState.accounts
            .firstOrNull { it.id == filter.accountId }
            ?.name
            ?: "Cuenta"
    }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Análisis",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                    )
                },
                actions = {
                    AccountFilterDropdown(
                        accounts = uiState.accounts,
                        selectedLabel = selectedAccountLabel,
                        selectedFilter = uiState.accountFilter,
                        onFilterSelected = onAccountFilterSelected,
                    )
                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTogglePrivacyMode()
                        },
                    ) {
                        Icon(
                            imageVector = if (uiState.privacyModeEnabled) {
                                Icons.Default.VisibilityOff
                            } else {
                                Icons.Default.Visibility
                            },
                            contentDescription = if (uiState.privacyModeEnabled) {
                                "Mostrar importes"
                            } else {
                                "Ocultar importes"
                            },
                            tint = colors.primary,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.background,
                    titleContentColor = colors.textPrimary,
                ),
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = colors.surface,
                tonalElevation = if (colors.isDark) 0.dp else 4.dp,
            ) {
                NavigationBarItem(
                    selected = false,
                    onClick = onHomeClick,
                    icon = { Icon(Icons.Default.Home, contentDescription = "Inicio") },
                    label = { Text("Inicio") },
                    colors = NavigationBarItemDefaults.colors(
                        unselectedIconColor = colors.textSecondary,
                        unselectedTextColor = colors.textSecondary,
                    ),
                )
                NavigationBarItem(
                    selected = false,
                    onClick = onHistoryClick,
                    icon = { Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = "Movimientos") },
                    label = { Text("Movimientos") },
                    colors = NavigationBarItemDefaults.colors(
                        unselectedIconColor = colors.textSecondary,
                        unselectedTextColor = colors.textSecondary,
                    ),
                )
                NavigationBarItem(
                    selected = true,
                    onClick = { /* Ya en Análisis */ },
                    icon = { Icon(Icons.Default.BarChart, contentDescription = "Análisis") },
                    label = { Text("Análisis") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = colors.onPrimary,
                        selectedTextColor = colors.primary,
                        indicatorColor = colors.primary,
                        unselectedIconColor = colors.textSecondary,
                        unselectedTextColor = colors.textSecondary,
                    ),
                )
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            // Barra única compacta de periodo + selector de granularidad
            CompactPeriodBar(
                periodFilter = uiState.periodFilter,
                periodLabel = uiState.periodLabel,
                canGoNext = uiState.canGoNextPeriod,
                onPrevious = onPreviousPeriod,
                onNext = onNextPeriod,
                onSelectMonth = onSelectMonthPeriod,
                onSelectLast12Months = onSelectLast12MonthsPeriod,
                onSelectYear = onSelectYearPeriod,
                onOpenCustom = onOpenCustomPeriod,
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("analysis_list"),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // 1. Hero KPI Card con selector de serie integrado
                item(key = "hero_kpi") {
                    HeroKpiCard(
                        uiState = uiState,
                        accountLabel = selectedAccountLabel,
                        onSeriesTypeSelected = onSeriesTypeSelected,
                    )
                }

                // 2. Selector pill de pestañas (Categorías / Evolución)
                item(key = "tab_switcher") {
                    AnalysisTabSwitcher(
                        selectedTab = uiState.selectedTab,
                        onTabSelected = onTabSelected,
                    )
                }

                when (uiState.selectedTab) {
                    AnalysisTab.CATEGORIES -> {
                        if (uiState.seriesType == AnalysisSeriesType.BALANCE) {
                            val hasBalanceData = uiState.expenseCategorySlices.isNotEmpty() ||
                                uiState.incomeCategorySlices.isNotEmpty() ||
                                uiState.totalIncomesMinor > 0L ||
                                uiState.totalExpensesMinor > 0L

                            if (!hasBalanceData) {
                                item(key = "empty_balance") {
                                    AnalysisEmptyStateCard(text = "No hay movimientos en este periodo.")
                                }
                            } else {
                                item(key = "balance_flow") {
                                    BalanceFlowCard(
                                        totalIncomesMinor = uiState.totalIncomesMinor,
                                        totalExpensesMinor = uiState.totalExpensesMinor,
                                        netMinor = uiState.totalMinor,
                                        savingsRatePercent = uiState.savingsRatePercent,
                                        privacyModeEnabled = uiState.privacyModeEnabled,
                                    )
                                }

                                if (uiState.expenseCategorySlices.isNotEmpty()) {
                                    item(key = "balance_expenses_group") {
                                        GroupedCategorySectionCard(
                                            title = "Desglose de gastos",
                                            slices = uiState.expenseCategorySlices,
                                            privacyModeEnabled = uiState.privacyModeEnabled,
                                            accentColor = colors.expenseRed,
                                            showMinusSign = true,
                                            showPlusSign = false,
                                            usePaletteColors = false,
                                            onSliceClick = { id -> onBalanceCategoryClick(id, false) },
                                        )
                                    }
                                }

                                if (uiState.incomeCategorySlices.isNotEmpty()) {
                                    item(key = "balance_incomes_group") {
                                        GroupedCategorySectionCard(
                                            title = "Desglose de ingresos",
                                            slices = uiState.incomeCategorySlices,
                                            privacyModeEnabled = uiState.privacyModeEnabled,
                                            accentColor = colors.incomeGreen,
                                            showMinusSign = false,
                                            showPlusSign = true,
                                            usePaletteColors = false,
                                            onSliceClick = { id -> onBalanceCategoryClick(id, true) },
                                        )
                                    }
                                }
                            }
                        } else {
                            if (uiState.categorySlices.isEmpty()) {
                                item(key = "empty_categories") {
                                    AnalysisEmptyStateCard(
                                        text = when (uiState.seriesType) {
                                            AnalysisSeriesType.INCOMES -> "No hay ingresos en este periodo."
                                            else -> "No hay gastos en este periodo."
                                        },
                                    )
                                }
                            } else {
                                item(key = "donut_card") {
                                    val seriesLabel = if (uiState.seriesType == AnalysisSeriesType.INCOMES) {
                                        "Total ingresos"
                                    } else {
                                        "Total gastos"
                                    }
                                    val selectedSlice = uiState.selectedCategoryId?.let { id ->
                                        uiState.categorySlices.firstOrNull { it.categoryId == id }
                                    }
                                    FintechCard(
                                        modifier = Modifier.fillMaxWidth(),
                                        cornerRadius = 20.dp,
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 10.dp, horizontal = 14.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            InteractiveDonutChart(
                                                slices = uiState.categorySlices,
                                                totalMinor = uiState.totalMinor,
                                                transactionCount = uiState.transactionCount,
                                                seriesLabel = seriesLabel,
                                                selectedSliceId = uiState.selectedCategoryId,
                                                privacyModeEnabled = uiState.privacyModeEnabled,
                                                onSliceSelected = onSelectCategorySlice,
                                            )
                                            if (uiState.selectedCategoryId == OTHER_SLICE_ID) {
                                                TextButton(onClick = { onSelectCategorySlice(null) }) {
                                                    Text("Quitar selección")
                                                }
                                            } else if (selectedSlice != null) {
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Surface(
                                                        onClick = { onCategoryClick(selectedSlice.categoryId) },
                                                        shape = CircleShape,
                                                        color = colors.primary,
                                                        modifier = Modifier.heightIn(min = 48.dp),
                                                    ) {
                                                        Box(
                                                            contentAlignment = Alignment.Center,
                                                            modifier = Modifier.padding(horizontal = 16.dp),
                                                        ) {
                                                            Text(
                                                                text = "Ver ${selectedSlice.categoryName}",
                                                                style = MaterialTheme.typography.labelLarge.copy(
                                                                    fontWeight = FontWeight.SemiBold,
                                                                ),
                                                                color = colors.onPrimary,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                            )
                                                        }
                                                    }
                                                    TextButton(
                                                        onClick = { onSelectCategorySlice(null) },
                                                        modifier = Modifier.heightIn(min = 48.dp),
                                                    ) {
                                                        Text("Quitar")
                                                    }
                                                }
                                            } else {
                                                Text(
                                                    text = "Toca un sector o categoría para ver detalle",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = colors.textSecondary,
                                                    textAlign = TextAlign.Center,
                                                )
                                            }
                                        }
                                    }
                                }

                                item(key = "categories_ranking_group") {
                                    GroupedCategorySectionCard(
                                        title = if (uiState.seriesType == AnalysisSeriesType.INCOMES) {
                                            "Categorías de ingreso"
                                        } else {
                                            "Categorías de gasto"
                                        },
                                        slices = uiState.categorySlices,
                                        privacyModeEnabled = uiState.privacyModeEnabled,
                                        accentColor = if (uiState.seriesType == AnalysisSeriesType.INCOMES) {
                                            colors.incomeGreen
                                        } else {
                                            colors.expenseRed
                                        },
                                        showMinusSign = false,
                                        showPlusSign = false,
                                        usePaletteColors = true,
                                        selectedCategoryId = uiState.selectedCategoryId,
                                        onSliceClick = onCategoryClick,
                                    )
                                }
                            }
                        }
                    }

                    AnalysisTab.EVOLUTION -> {
                        item(key = "evolution_kpis") {
                            val peakBucket = remember(uiState.evolutionBuckets) {
                                uiState.evolutionBuckets
                                    .filter { !it.isFuture && (it.amountMinor ?: 0L) != 0L }
                                    .maxByOrNull { abs(it.amountMinor ?: 0L) }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                EvolutionMiniKpiCard(
                                    title = uiState.averageLabel,
                                    amountMinor = uiState.averagePerBucketMinor,
                                    privacyModeEnabled = uiState.privacyModeEnabled,
                                    showPlusSign = uiState.seriesType == AnalysisSeriesType.BALANCE &&
                                        uiState.averagePerBucketMinor > 0L,
                                    amountColor = semanticAmountColor(
                                        seriesType = uiState.seriesType,
                                        amountMinor = uiState.averagePerBucketMinor,
                                        privacyModeEnabled = uiState.privacyModeEnabled,
                                    ),
                                    modifier = Modifier.weight(1f),
                                )
                                EvolutionPeakKpiCard(
                                    peakBucket = peakBucket,
                                    seriesType = uiState.seriesType,
                                    privacyModeEnabled = uiState.privacyModeEnabled,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }

                        item(key = "evolution_chart") {
                            FintechCard(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 20.dp,
                            ) {
                                EvolutionBarChart(
                                    buckets = uiState.evolutionBuckets,
                                    seriesType = uiState.seriesType,
                                    averagePerBucketMinor = uiState.averagePerBucketMinor,
                                    selectedBucketStartDate = uiState.selectedBucketStartDate,
                                    privacyModeEnabled = uiState.privacyModeEnabled,
                                    onSelectBucket = onSelectBucket,
                                    onInspectDrillDown = onBucketClick,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                )
                            }
                        }

                        val breakdownBuckets = if (uiState.evolutionBuckets.size > 12) {
                            uiState.evolutionBuckets
                                .filter { !it.isFuture && it.transactionCount > 0 }
                                .reversed()
                        } else {
                            uiState.evolutionBuckets
                                .filter { !it.isFuture }
                                .reversed()
                        }

                        if (breakdownBuckets.isNotEmpty()) {
                            item(key = "evolution_breakdown_group") {
                                GroupedBreakdownCard(
                                    title = "Desglose por periodo",
                                    buckets = breakdownBuckets,
                                    seriesType = uiState.seriesType,
                                    privacyModeEnabled = uiState.privacyModeEnabled,
                                    onBucketClick = onBucketClick,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (uiState.isCustomDateRangeOpen) {
        val rangePickerState = rememberDateRangePickerState()
        DatePickerDialog(
            onDismissRequest = onDismissCustomPeriod,
            confirmButton = {
                TextButton(
                    onClick = {
                        val start = rangePickerState.selectedStartDateMillis
                        val end = rangePickerState.selectedEndDateMillis ?: start
                        if (start != null && end != null) {
                            onCustomPeriodSelected(start, end)
                        }
                    },
                    enabled = rangePickerState.selectedStartDateMillis != null,
                ) {
                    Text("Aplicar")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissCustomPeriod) {
                    Text("Cancelar")
                }
            },
        ) {
            DateRangePicker(
                state = rangePickerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(420.dp),
            )
        }
    }
}

@Composable
private fun AccountFilterDropdown(
    accounts: List<AccountEntity>,
    selectedLabel: String,
    selectedFilter: MovementAccountFilter,
    onFilterSelected: (MovementAccountFilter) -> Unit,
) {
    val colors = FintechTheme.colors
    var expanded by remember { mutableStateOf(false) }

    Box {
        Surface(
            onClick = { expanded = true },
            shape = CircleShape,
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outline),
            modifier = Modifier
                .padding(end = 4.dp)
                .heightIn(min = 48.dp),
        ) {
            Row(
                modifier = Modifier.padding(start = 14.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = selectedLabel,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = "Cambiar cuenta",
                    tint = colors.textSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = colors.surface,
        ) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = "Todas las cuentas",
                        fontWeight = if (selectedFilter is MovementAccountFilter.All) FontWeight.Bold else FontWeight.Normal,
                        color = if (selectedFilter is MovementAccountFilter.All) colors.primary else colors.textPrimary,
                    )
                },
                onClick = {
                    expanded = false
                    onFilterSelected(MovementAccountFilter.All)
                },
            )
            accounts.forEach { account ->
                val isSelected = selectedFilter is MovementAccountFilter.Account &&
                    selectedFilter.accountId == account.id
                DropdownMenuItem(
                    text = {
                        Text(
                            text = account.name,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) colors.primary else colors.textPrimary,
                        )
                    },
                    onClick = {
                        expanded = false
                        onFilterSelected(MovementAccountFilter.Account(account.id))
                    },
                )
            }
        }
    }
}

@Composable
private fun CompactPeriodBar(
    periodFilter: MovementPeriodFilter,
    periodLabel: String,
    canGoNext: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSelectMonth: () -> Unit,
    onSelectLast12Months: () -> Unit,
    onSelectYear: () -> Unit,
    onOpenCustom: () -> Unit,
) {
    val colors = FintechTheme.colors
    val supportsStepping = periodFilter is MovementPeriodFilter.Month ||
        periodFilter is MovementPeriodFilter.Year
    var menuExpanded by remember { mutableStateOf(false) }

    val granularityLabel = when (periodFilter) {
        is MovementPeriodFilter.Month -> "Mes"
        is MovementPeriodFilter.Last12Months -> "12 m"
        is MovementPeriodFilter.Year -> "Año"
        is MovementPeriodFilter.Custom -> "Rango"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start,
        ) {
            if (supportsStepping) {
                IconButton(onClick = onPrevious) {
                    Icon(
                        imageVector = Icons.Default.ChevronLeft,
                        contentDescription = "Periodo anterior",
                        tint = colors.textPrimary,
                    )
                }
            }
            Text(
                text = periodLabel,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .weight(1f)
                    .then(
                        if (periodFilter is MovementPeriodFilter.Custom) {
                            Modifier
                                .heightIn(min = 48.dp)
                                .clickable(onClick = onOpenCustom)
                                .padding(horizontal = 8.dp)
                        } else {
                            Modifier.padding(horizontal = 4.dp)
                        },
                    ),
            )
            if (supportsStepping) {
                IconButton(
                    onClick = onNext,
                    enabled = canGoNext,
                ) {
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = "Periodo siguiente",
                        tint = if (canGoNext) colors.textPrimary else colors.outline,
                    )
                }
            }
        }

        Box {
            Surface(
                onClick = { menuExpanded = true },
                shape = CircleShape,
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outline),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Row(
                    modifier = Modifier.padding(start = 14.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = granularityLabel,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.primary,
                        maxLines = 1,
                    )
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = "Cambiar periodo",
                        tint = colors.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                containerColor = colors.surface,
            ) {
                DropdownMenuItem(
                    text = { Text("Mes") },
                    onClick = {
                        menuExpanded = false
                        onSelectMonth()
                    },
                )
                DropdownMenuItem(
                    text = { Text("Últimos 12 meses") },
                    onClick = {
                        menuExpanded = false
                        onSelectLast12Months()
                    },
                )
                DropdownMenuItem(
                    text = { Text("Año natural") },
                    onClick = {
                        menuExpanded = false
                        onSelectYear()
                    },
                )
                DropdownMenuItem(
                    text = { Text("Personalizado…") },
                    onClick = {
                        menuExpanded = false
                        onOpenCustom()
                    },
                )
            }
        }
    }
}

@Composable
private fun HeroKpiCard(
    uiState: AnalysisUiState,
    accountLabel: String,
    onSeriesTypeSelected: (AnalysisSeriesType) -> Unit,
) {
    val colors = FintechTheme.colors
    val haptics = LocalHapticFeedback.current

    val subtitle = when (uiState.seriesType) {
        AnalysisSeriesType.EXPENSES -> "Gastos · $accountLabel"
        AnalysisSeriesType.INCOMES -> "Ingresos · $accountLabel"
        AnalysisSeriesType.BALANCE -> "Saldo neto · $accountLabel"
    }

    val heroColor = semanticAmountColor(
        seriesType = uiState.seriesType,
        amountMinor = uiState.totalMinor,
        privacyModeEnabled = uiState.privacyModeEnabled,
    )

    FintechCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                )
                Text(
                    text = "${uiState.transactionCount} mov.",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MoneyText(
                    amountMinor = uiState.totalMinor,
                    isPrivacyModeEnabled = uiState.privacyModeEnabled,
                    showPlusSign = uiState.seriesType == AnalysisSeriesType.BALANCE && uiState.totalMinor > 0L,
                    scaleCents = true,
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = heroColor,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Spacer(modifier = Modifier.width(8.dp))
                ComparisonBadge(
                    seriesType = uiState.seriesType,
                    deltaMinor = uiState.deltaMinor,
                    deltaPercentage = uiState.deltaPercentage,
                    comparisonLabel = uiState.comparisonPeriodLabel,
                    privacyModeEnabled = uiState.privacyModeEnabled,
                )
            }

            // Segmented control compacto de serie
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(colors.surfaceElevated)
                    .padding(2.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                SeriesSegmentItem(
                    label = "Gastos",
                    selected = uiState.seriesType == AnalysisSeriesType.EXPENSES,
                    selectedContainer = colors.expenseContainer,
                    selectedContent = colors.onExpenseContainer,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSeriesTypeSelected(AnalysisSeriesType.EXPENSES)
                    },
                )
                SeriesSegmentItem(
                    label = "Ingresos",
                    selected = uiState.seriesType == AnalysisSeriesType.INCOMES,
                    selectedContainer = colors.incomeContainer,
                    selectedContent = colors.onIncomeContainer,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSeriesTypeSelected(AnalysisSeriesType.INCOMES)
                    },
                )
                SeriesSegmentItem(
                    label = "Saldo",
                    selected = uiState.seriesType == AnalysisSeriesType.BALANCE,
                    selectedContainer = colors.primaryContainer,
                    selectedContent = colors.onPrimaryContainer,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSeriesTypeSelected(AnalysisSeriesType.BALANCE)
                    },
                )
            }
        }
    }
}

@Composable
private fun SeriesSegmentItem(
    label: String,
    selected: Boolean,
    selectedContainer: Color,
    selectedContent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = FintechTheme.colors
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        shape = CircleShape,
        color = if (selected) selectedContainer else Color.Transparent,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (selected) selectedContent else colors.textSecondary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ComparisonBadge(
    seriesType: AnalysisSeriesType,
    deltaMinor: Long?,
    deltaPercentage: Float?,
    comparisonLabel: String,
    privacyModeEnabled: Boolean,
) {
    val colors = FintechTheme.colors

    if (privacyModeEnabled) {
        val text = if (comparisonLabel.isNotBlank()) "•• % $comparisonLabel" else "•• %"
        Surface(
            shape = CircleShape,
            color = colors.surfaceElevated,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textSecondary,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            )
        }
        return
    }

    if (deltaMinor == null || comparisonLabel.isBlank()) {
        Text(
            text = "Sin datos previos para comparar",
            style = MaterialTheme.typography.labelSmall,
            color = colors.textSecondary,
        )
        return
    }

    val isUp = deltaMinor > 0L
    val isDown = deltaMinor < 0L
    val isGood = when (seriesType) {
        AnalysisSeriesType.EXPENSES -> isDown
        AnalysisSeriesType.INCOMES, AnalysisSeriesType.BALANCE -> isUp
    }
    val isBad = when (seriesType) {
        AnalysisSeriesType.EXPENSES -> isUp
        AnalysisSeriesType.INCOMES, AnalysisSeriesType.BALANCE -> isDown
    }

    val containerColor = when {
        isGood -> colors.incomeContainer
        isBad -> colors.expenseContainer
        else -> colors.surfaceElevated
    }
    val contentColor = when {
        isGood -> colors.onIncomeContainer
        isBad -> colors.onExpenseContainer
        else -> colors.textSecondary
    }
    val formattedValue = if (deltaPercentage != null) {
        val sign = if (deltaPercentage > 0f) "+" else if (deltaPercentage < 0f) "−" else ""
        String.format(Locale("es", "ES"), "%s%.1f %%", sign, abs(deltaPercentage))
    } else {
        formatSignedCurrency(deltaMinor)
    }

    Surface(
        shape = CircleShape,
        color = containerColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (isUp || isDown) {
                Icon(
                    imageVector = if (isUp) {
                        Icons.AutoMirrored.Filled.TrendingUp
                    } else {
                        Icons.AutoMirrored.Filled.TrendingDown
                    },
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(14.dp),
                )
            }
            Text(
                text = "$formattedValue $comparisonLabel",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = contentColor,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun AnalysisTabSwitcher(
    selectedTab: AnalysisTab,
    onTabSelected: (AnalysisTab) -> Unit,
) {
    val colors = FintechTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(colors.surface)
            .padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        TabPillItem(
            label = "Categorías",
            selected = selectedTab == AnalysisTab.CATEGORIES,
            modifier = Modifier.weight(1f),
            onClick = { onTabSelected(AnalysisTab.CATEGORIES) },
        )
        TabPillItem(
            label = "Evolución",
            selected = selectedTab == AnalysisTab.EVOLUTION,
            modifier = Modifier.weight(1f),
            onClick = { onTabSelected(AnalysisTab.EVOLUTION) },
        )
    }
}

@Composable
private fun TabPillItem(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = FintechTheme.colors
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        shape = CircleShape,
        color = if (selected) colors.primary else Color.Transparent,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (selected) colors.onPrimary else colors.textSecondary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun GroupedCategorySectionCard(
    title: String,
    slices: List<AnalysisCategorySlice>,
    privacyModeEnabled: Boolean,
    accentColor: Color,
    showMinusSign: Boolean,
    showPlusSign: Boolean,
    usePaletteColors: Boolean,
    selectedCategoryId: String? = null,
    onSliceClick: (String) -> Unit,
) {
    val colors = FintechTheme.colors
    FintechCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
            )
            slices.forEachIndexed { index, slice ->
                val rowColor = if (privacyModeEnabled) {
                    colors.outline
                } else if (usePaletteColors) {
                    analysisSliceColor(index, colors.isDark, isOther = index >= 6 && slices.size > 7)
                } else {
                    accentColor
                }
                val isSelected = selectedCategoryId == slice.categoryId
                CategoryRankingItemRow(
                    slice = slice,
                    rowColor = rowColor,
                    amountColor = if (privacyModeEnabled) {
                        colors.textPrimary
                    } else if (showPlusSign) {
                        colors.incomeGreen
                    } else if (showMinusSign) {
                        colors.expenseRed
                    } else {
                        colors.textPrimary
                    },
                    showMinusSign = showMinusSign,
                    showPlusSign = showPlusSign,
                    isSelected = isSelected,
                    privacyModeEnabled = privacyModeEnabled,
                    onClick = { onSliceClick(slice.categoryId) },
                )
                if (index < slices.lastIndex) {
                    HorizontalDivider(
                        color = colors.divider,
                        thickness = 0.5.dp,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

@Composable
private fun CategoryRankingItemRow(
    slice: AnalysisCategorySlice,
    rowColor: Color,
    amountColor: Color,
    showMinusSign: Boolean,
    showPlusSign: Boolean,
    isSelected: Boolean,
    privacyModeEnabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = FintechTheme.colors
    val rowBackground = if (isSelected) colors.surfaceElevated else Color.Transparent
    val prevDeltaMinor = slice.previousAmountMinor?.let { slice.amountMinor - it }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(rowBackground)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CategoryAvatar(
                icon = resolveAppIcon(slice.categoryIcon),
                containerColor = if (privacyModeEnabled) {
                    colors.surfaceElevated
                } else {
                    rowColor.copy(alpha = if (colors.isDark) 0.22f else 0.14f)
                },
                contentColor = if (privacyModeEnabled) colors.textSecondary else rowColor,
                size = 36.dp,
                iconSize = 18.dp,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = slice.categoryName,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "${slice.transactionCount} mov.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                    if (!privacyModeEnabled && prevDeltaMinor != null && prevDeltaMinor != 0L) {
                        Text(
                            text = "· ${formatSignedCurrency(prevDeltaMinor)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary,
                            maxLines = 1,
                        )
                    }
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                MoneyText(
                    amountMinor = slice.amountMinor,
                    isPrivacyModeEnabled = privacyModeEnabled,
                    showPlusSign = showPlusSign && slice.amountMinor > 0L,
                    showMinusSign = showMinusSign && slice.amountMinor > 0L,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = amountColor,
                )
                Text(
                    text = if (privacyModeEnabled) {
                        "•• %"
                    } else {
                        String.format(Locale("es", "ES"), "%.1f %%", slice.percentage)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape)
                .background(colors.surfaceElevated),
        ) {
            val fraction = if (privacyModeEnabled) {
                0.5f
            } else {
                (slice.percentage / 100f).coerceIn(0.02f, 1f)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(rowColor),
            )
        }
    }
}

@Composable
private fun EvolutionMiniKpiCard(
    title: String,
    amountMinor: Long,
    privacyModeEnabled: Boolean,
    showPlusSign: Boolean,
    amountColor: Color,
    modifier: Modifier = Modifier,
) {
    val colors = FintechTheme.colors
    FintechCard(
        modifier = modifier,
        cornerRadius = 18.dp,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            MoneyText(
                amountMinor = amountMinor,
                isPrivacyModeEnabled = privacyModeEnabled,
                showPlusSign = showPlusSign,
                scaleCents = true,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = amountColor,
            )
        }
    }
}

@Composable
private fun EvolutionPeakKpiCard(
    peakBucket: AnalysisEvolutionBucket?,
    seriesType: AnalysisSeriesType,
    privacyModeEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = FintechTheme.colors
    val title = when {
        peakBucket == null -> "Máximo"
        privacyModeEnabled -> "Máximo"
        else -> "Máximo · ${peakBucket.label}"
    }
    FintechCard(
        modifier = modifier,
        cornerRadius = 18.dp,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (peakBucket == null) {
                Text(
                    text = "Sin datos",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.textSecondary,
                )
            } else {
                val peakAmount = peakBucket.amountMinor ?: 0L
                MoneyText(
                    amountMinor = peakAmount,
                    isPrivacyModeEnabled = privacyModeEnabled,
                    showPlusSign = seriesType == AnalysisSeriesType.BALANCE && peakAmount > 0L,
                    scaleCents = true,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = semanticAmountColor(
                        seriesType = seriesType,
                        amountMinor = peakAmount,
                        privacyModeEnabled = privacyModeEnabled,
                    ),
                )
            }
        }
    }
}

@Composable
private fun GroupedBreakdownCard(
    title: String,
    buckets: List<AnalysisEvolutionBucket>,
    seriesType: AnalysisSeriesType,
    privacyModeEnabled: Boolean,
    onBucketClick: (AnalysisEvolutionBucket) -> Unit,
) {
    val colors = FintechTheme.colors
    FintechCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
            )
            buckets.forEachIndexed { index, bucket ->
                val amount = bucket.amountMinor ?: 0L
                val amountColor = semanticAmountColor(
                    seriesType = seriesType,
                    amountMinor = amount,
                    privacyModeEnabled = privacyModeEnabled,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clickable { onBucketClick(bucket) }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = bucket.fullLabel,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary,
                        )
                        Text(
                            text = "${bucket.transactionCount} mov.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                    }
                    MoneyText(
                        amountMinor = amount,
                        isPrivacyModeEnabled = privacyModeEnabled,
                        showPlusSign = seriesType == AnalysisSeriesType.BALANCE && amount > 0L,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = amountColor,
                    )
                }
                if (index < buckets.lastIndex) {
                    HorizontalDivider(
                        color = colors.divider,
                        thickness = 0.5.dp,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

@Composable
private fun AnalysisEmptyStateCard(text: String) {
    val colors = FintechTheme.colors
    FintechCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 22.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 40.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun semanticAmountColor(
    seriesType: AnalysisSeriesType,
    amountMinor: Long,
    privacyModeEnabled: Boolean,
): Color {
    val colors = FintechTheme.colors
    return when {
        privacyModeEnabled -> colors.textPrimary
        seriesType == AnalysisSeriesType.INCOMES && amountMinor > 0L -> colors.incomeGreen
        seriesType == AnalysisSeriesType.EXPENSES && amountMinor > 0L -> colors.expenseRed
        seriesType == AnalysisSeriesType.BALANCE && amountMinor > 0L -> colors.incomeGreen
        seriesType == AnalysisSeriesType.BALANCE && amountMinor < 0L -> colors.expenseRed
        else -> colors.textPrimary
    }
}

private fun formatSignedCurrency(amountMinor: Long): String {
    if (amountMinor > 0L) return "+${formatCurrencyText(amountMinor)}"
    if (amountMinor < 0L) return "−${formatCurrencyText(abs(amountMinor))}"
    return formatCurrencyText(0L)
}
