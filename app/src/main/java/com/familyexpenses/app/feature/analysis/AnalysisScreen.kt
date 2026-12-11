package com.familyexpenses.app.feature.analysis

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.familyexpenses.app.core.ui.CategoryAvatar
import com.familyexpenses.app.core.ui.FintechCard
import com.familyexpenses.app.core.ui.MoneyText
import com.familyexpenses.app.data.local.entity.AccountEntity
import com.familyexpenses.app.domain.usecase.AnalysisCategorySlice
import com.familyexpenses.app.domain.usecase.AnalysisEvolutionBucket
import com.familyexpenses.app.domain.usecase.AnalysisSeriesType
import com.familyexpenses.app.domain.usecase.MovementAccountFilter
import com.familyexpenses.app.domain.usecase.MovementPeriodFilter
import com.familyexpenses.app.feature.expense.resolveCategoryIcon
import com.familyexpenses.app.ui.theme.FintechTheme
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale
import kotlin.math.abs

private val LightDonutShades = listOf(
    Color(0xFF1A3644),
    Color(0xFF2D5569),
    Color(0xFF47748B),
    Color(0xFF6994AA),
    Color(0xFF8FB4C7),
    Color(0xFFB5D0DE),
    Color(0xFFD5E5ED),
)

private val DarkDonutShades = listOf(
    Color(0xFF56B4D3),
    Color(0xFF74C6E0),
    Color(0xFF93D6EB),
    Color(0xFF3A8CA8),
    Color(0xFF2C6B82),
    Color(0xFF205063),
    Color(0xFF173A49),
)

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
) {
    val colors = FintechTheme.colors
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
            // Filtros compartidos: Cuenta
            AnalysisAccountFilter(
                accounts = uiState.accounts,
                selectedFilter = uiState.accountFilter,
                onFilterSelected = onAccountFilterSelected,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )

            // Selector exclusivo de serie única: Gastos OR Ingresos
            SeriesTypeSelector(
                selectedSeries = uiState.seriesType,
                onSeriesSelected = onSeriesTypeSelected,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )

            // Periodo compartido
            AnalysisPeriodSection(
                periodFilter = uiState.periodFilter,
                periodLabel = uiState.periodLabel,
                onSelectMonth = onSelectMonthPeriod,
                onSelectLast12Months = onSelectLast12MonthsPeriod,
                onSelectYear = onSelectYearPeriod,
                onOpenCustom = onOpenCustomPeriod,
                onPrevious = onPreviousPeriod,
                onNext = onNextPeriod,
            )

            // Pestañas: Categorías (predeterminada) / Evolución
            val selectedTabIndex = if (uiState.selectedTab == AnalysisTab.CATEGORIES) 0 else 1
            TabRow(
                selectedTabIndex = selectedTabIndex,
                containerColor = colors.surface,
                contentColor = colors.primary,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTabIndex]),
                        color = colors.primary,
                    )
                },
            ) {
                Tab(
                    selected = uiState.selectedTab == AnalysisTab.CATEGORIES,
                    onClick = { onTabSelected(AnalysisTab.CATEGORIES) },
                    text = {
                        Text(
                            text = "Categorías",
                            fontWeight = if (uiState.selectedTab == AnalysisTab.CATEGORIES) FontWeight.Bold else FontWeight.Medium,
                            color = if (uiState.selectedTab == AnalysisTab.CATEGORIES) colors.primary else colors.textSecondary,
                        )
                    },
                )
                Tab(
                    selected = uiState.selectedTab == AnalysisTab.EVOLUTION,
                    onClick = { onTabSelected(AnalysisTab.EVOLUTION) },
                    text = {
                        Text(
                            text = "Evolución",
                            fontWeight = if (uiState.selectedTab == AnalysisTab.EVOLUTION) FontWeight.Bold else FontWeight.Medium,
                            color = if (uiState.selectedTab == AnalysisTab.EVOLUTION) colors.primary else colors.textSecondary,
                        )
                    },
                )
            }

            when (uiState.selectedTab) {
                AnalysisTab.CATEGORIES -> CategoriesAnalysisContent(
                    uiState = uiState,
                    onCategoryClick = onCategoryClick,
                )
                AnalysisTab.EVOLUTION -> EvolutionAnalysisContent(
                    uiState = uiState,
                    onBucketClick = onBucketClick,
                )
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
private fun AnalysisAccountFilter(
    accounts: List<AccountEntity>,
    selectedFilter: MovementAccountFilter,
    onFilterSelected: (MovementAccountFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        AnalysisSegmentChip(
            label = "Todas",
            isSelected = selectedFilter is MovementAccountFilter.All,
            modifier = Modifier.weight(1f),
            onClick = { onFilterSelected(MovementAccountFilter.All) },
        )
        accounts.forEach { account ->
            val isSelected = selectedFilter is MovementAccountFilter.Account &&
                selectedFilter.accountId == account.id
            AnalysisSegmentChip(
                label = account.name,
                isSelected = isSelected,
                modifier = Modifier.weight(1f),
                onClick = { onFilterSelected(MovementAccountFilter.Account(account.id)) },
            )
        }
    }
}

@Composable
private fun SeriesTypeSelector(
    selectedSeries: AnalysisSeriesType,
    onSeriesSelected: (AnalysisSeriesType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FintechTheme.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        SemanticSeriesChip(
            label = "Saldo",
            icon = null,
            isSelected = selectedSeries == AnalysisSeriesType.BALANCE,
            selectedContainerColor = colors.primaryContainer,
            selectedContentColor = colors.onPrimaryContainer,
            selectedBorderColor = colors.primary,
            modifier = Modifier.weight(1f),
            onClick = { onSeriesSelected(AnalysisSeriesType.BALANCE) },
        )
        SemanticSeriesChip(
            label = "Ingresos",
            icon = Icons.Default.Add,
            isSelected = selectedSeries == AnalysisSeriesType.INCOMES,
            selectedContainerColor = colors.incomeContainer,
            selectedContentColor = colors.onIncomeContainer,
            selectedBorderColor = colors.incomeBorder,
            modifier = Modifier.weight(1f),
            onClick = { onSeriesSelected(AnalysisSeriesType.INCOMES) },
        )
        SemanticSeriesChip(
            label = "Gastos",
            icon = Icons.Default.Remove,
            isSelected = selectedSeries == AnalysisSeriesType.EXPENSES,
            selectedContainerColor = colors.expenseContainer,
            selectedContentColor = colors.onExpenseContainer,
            selectedBorderColor = colors.expenseBorder,
            modifier = Modifier.weight(1f),
            onClick = { onSeriesSelected(AnalysisSeriesType.EXPENSES) },
        )
    }
}

@Composable
private fun SemanticSeriesChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    isSelected: Boolean,
    selectedContainerColor: Color,
    selectedContentColor: Color,
    selectedBorderColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = FintechTheme.colors
    val contentColor = if (isSelected) selectedContentColor else colors.textPrimary
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        shape = CircleShape,
        color = if (isSelected) selectedContainerColor else colors.surface,
        border = BorderStroke(1.dp, if (isSelected) selectedBorderColor else colors.outline),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = contentColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AnalysisSegmentChip(
    label: String,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = FintechTheme.colors
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        shape = CircleShape,
        color = if (isSelected) colors.primary else colors.surface,
        border = if (isSelected) null else BorderStroke(1.dp, colors.outline),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (isSelected) colors.onPrimary else colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AnalysisPeriodSection(
    periodFilter: MovementPeriodFilter,
    periodLabel: String,
    onSelectMonth: () -> Unit,
    onSelectLast12Months: () -> Unit,
    onSelectYear: () -> Unit,
    onOpenCustom: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            item {
                AnalysisPeriodChip(
                    label = "Mes",
                    selected = periodFilter is MovementPeriodFilter.Month,
                    onClick = onSelectMonth,
                )
            }
            item {
                AnalysisPeriodChip(
                    label = "12 meses",
                    selected = periodFilter is MovementPeriodFilter.Last12Months,
                    onClick = onSelectLast12Months,
                )
            }
            item {
                AnalysisPeriodChip(
                    label = "Año",
                    selected = periodFilter is MovementPeriodFilter.Year,
                    onClick = onSelectYear,
                )
            }
            item {
                AnalysisPeriodChip(
                    label = "Personalizado",
                    selected = periodFilter is MovementPeriodFilter.Custom,
                    onClick = onOpenCustom,
                )
            }
        }

        val supportsStepping = periodFilter is MovementPeriodFilter.Month ||
            periodFilter is MovementPeriodFilter.Year

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            if (supportsStepping) {
                IconButton(onClick = onPrevious) {
                    Icon(Icons.Default.ChevronLeft, contentDescription = "Periodo anterior")
                }
            } else {
                Spacer(modifier = Modifier.size(48.dp))
            }

            val colors = FintechTheme.colors
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.CalendarMonth,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = periodLabel,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                )
            }

            if (supportsStepping) {
                IconButton(onClick = onNext) {
                    Icon(Icons.Default.ChevronRight, contentDescription = "Periodo siguiente")
                }
            } else if (periodFilter is MovementPeriodFilter.Custom) {
                TextButton(onClick = onOpenCustom) {
                    Text("Cambiar")
                }
            } else {
                Spacer(modifier = Modifier.size(48.dp))
            }
        }
    }
}

@Composable
private fun AnalysisPeriodChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = FintechTheme.colors
    FilterChip(
        selected = selected,
        onClick = onClick,
        shape = CircleShape,
        label = { Text(label) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = colors.primary,
            selectedLabelColor = colors.onPrimary,
            containerColor = colors.surface,
            labelColor = colors.textPrimary,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = colors.outline,
            selectedBorderColor = colors.primary,
        ),
    )
}

@Composable
private fun CategoriesAnalysisContent(
    uiState: AnalysisUiState,
    onCategoryClick: (String) -> Unit,
) {
    val colors = FintechTheme.colors
    val shades = if (colors.isDark) DarkDonutShades else LightDonutShades
    val seriesLabel = when (uiState.seriesType) {
        AnalysisSeriesType.BALANCE -> "Saldo periodo"
        AnalysisSeriesType.INCOMES -> "Total ingresos"
        AnalysisSeriesType.EXPENSES -> "Total gastos"
    }

    if (uiState.categorySlices.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = when (uiState.seriesType) {
                    AnalysisSeriesType.BALANCE -> "No hay movimientos en este periodo."
                    AnalysisSeriesType.INCOMES -> "No hay ingresos en este periodo."
                    AnalysisSeriesType.EXPENSES -> "No hay gastos en este periodo."
                },
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            FintechCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp, horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MonochromeDonutChart(
                        slices = uiState.categorySlices,
                        totalMinor = uiState.totalMinor,
                        seriesType = uiState.seriesType,
                        seriesLabel = seriesLabel,
                        privacyModeEnabled = uiState.privacyModeEnabled,
                    )
                    Text(
                        text = "${uiState.transactionCount} movimientos · Pulsa una categoría para ver su detalle",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        if (uiState.seriesType == AnalysisSeriesType.BALANCE) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SummaryMiniCard(
                        title = "Ingresos",
                        amountMinor = uiState.totalIncomesMinor,
                        privacyModeEnabled = uiState.privacyModeEnabled,
                        amountColor = colors.onIncomeContainer,
                        modifier = Modifier.weight(1f),
                    )
                    SummaryMiniCard(
                        title = "Gastos",
                        amountMinor = uiState.totalExpensesMinor,
                        privacyModeEnabled = uiState.privacyModeEnabled,
                        amountColor = colors.onExpenseContainer,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        itemsIndexed(
            items = uiState.categorySlices,
            key = { _, slice -> slice.categoryId },
        ) { index, slice ->
            val shade = shades[index % shades.size]
            CategoryRankingRow(
                slice = slice,
                shade = shade,
                seriesType = uiState.seriesType,
                privacyModeEnabled = uiState.privacyModeEnabled,
                onClick = { onCategoryClick(slice.categoryId) },
            )
        }
    }
}

@Composable
private fun MonochromeDonutChart(
    slices: List<AnalysisCategorySlice>,
    totalMinor: Long,
    seriesType: AnalysisSeriesType,
    seriesLabel: String,
    privacyModeEnabled: Boolean,
) {
    val colors = FintechTheme.colors
    val shades = if (colors.isDark) DarkDonutShades else LightDonutShades
    val grossMagnitude = slices.sumOf { abs(it.amountMinor) }
    val totalColor = when {
        privacyModeEnabled -> colors.textPrimary
        seriesType == AnalysisSeriesType.BALANCE && totalMinor > 0L -> colors.onIncomeContainer
        seriesType == AnalysisSeriesType.BALANCE && totalMinor < 0L -> colors.onExpenseContainer
        else -> colors.textPrimary
    }

    Box(
        modifier = Modifier.size(200.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 30.dp.toPx()
            val diameter = size.minDimension - strokeWidth
            val topLeft = Offset(
                (size.width - diameter) / 2f,
                (size.height - diameter) / 2f,
            )
            val arcSize = Size(diameter, diameter)

            if (grossMagnitude <= 0L) {
                drawArc(
                    color = colors.outline,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth),
                )
            } else {
                var startAngle = -90f
                val gapDegrees = if (slices.size > 1) 1.5f else 0f
                slices.forEachIndexed { index, slice ->
                    val rawSweep = (abs(slice.amountMinor).toFloat() / grossMagnitude.toFloat()) * 360f
                    val sweep = (rawSweep - gapDegrees).coerceAtLeast(1f)
                    val color = shades[index % shades.size]
                    drawArc(
                        color = color,
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
                    )
                    startAngle += rawSweep
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 24.dp),
        ) {
            Text(
                text = seriesLabel,
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary,
            )
            MoneyText(
                amountMinor = totalMinor,
                isPrivacyModeEnabled = privacyModeEnabled,
                showPlusSign = false,
                scaleCents = true,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = totalColor,
            )
        }
    }
}

@Composable
private fun CategoryRankingRow(
    slice: AnalysisCategorySlice,
    shade: Color,
    seriesType: AnalysisSeriesType,
    privacyModeEnabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = FintechTheme.colors
    val amountColor = when {
        privacyModeEnabled -> colors.textPrimary
        seriesType == AnalysisSeriesType.BALANCE && slice.amountMinor > 0L -> colors.onIncomeContainer
        seriesType == AnalysisSeriesType.BALANCE && slice.amountMinor < 0L -> colors.onExpenseContainer
        else -> colors.textPrimary
    }
    FintechCard(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp),
        cornerRadius = 20.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(shade),
                )
                Spacer(modifier = Modifier.width(10.dp))
                CategoryAvatar(
                    icon = resolveCategoryIcon(slice.categoryIcon),
                    containerColor = colors.primaryContainer,
                    contentColor = colors.primary,
                    size = 36.dp,
                    iconSize = 18.dp,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = slice.categoryName,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${slice.transactionCount} movimientos",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    MoneyText(
                        amountMinor = slice.amountMinor,
                        isPrivacyModeEnabled = privacyModeEnabled,
                        showPlusSign = false,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = amountColor,
                    )
                    Text(
                        text = String.format(Locale("es", "ES"), "%.1f %%", slice.percentage),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
            }

            // Barra de proporción
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceElevated),
            ) {
                val fraction = (slice.percentage / 100f).coerceIn(0.02f, 1f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(shade),
                )
            }
        }
    }
}

@Composable
private fun EvolutionAnalysisContent(
    uiState: AnalysisUiState,
    onBucketClick: (AnalysisEvolutionBucket) -> Unit,
) {
    val colors = FintechTheme.colors
    val maxMinor = uiState.evolutionBuckets
        .mapNotNull { it.amountMinor?.let(::abs) }
        .maxOrNull()
        ?.coerceAtLeast(1L)
        ?: 1L

    val seriesLabel = when (uiState.seriesType) {
        AnalysisSeriesType.BALANCE -> "Saldo"
        AnalysisSeriesType.INCOMES -> "Ingresos"
        AnalysisSeriesType.EXPENSES -> "Gastos"
    }
    val totalTitle = when (uiState.seriesType) {
        AnalysisSeriesType.BALANCE -> "Saldo periodo"
        AnalysisSeriesType.INCOMES -> "Total Ingresos"
        AnalysisSeriesType.EXPENSES -> "Total Gastos"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SummaryMiniCard(
                    title = totalTitle,
                    amountMinor = uiState.totalMinor,
                    privacyModeEnabled = uiState.privacyModeEnabled,
                    modifier = Modifier.weight(1f),
                )
                SummaryMiniCard(
                    title = "Media periodo",
                    amountMinor = uiState.averagePerBucketMinor,
                    privacyModeEnabled = uiState.privacyModeEnabled,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item {
            FintechCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "$seriesLabel por tramo · Pulsa una barra para ver movimientos",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )

                    EvolutionBarChart(
                        buckets = uiState.evolutionBuckets,
                        maxMinor = maxMinor,
                        seriesType = uiState.seriesType,
                        onBucketClick = onBucketClick,
                    )
                }
            }
        }

        val elapsedBucketsWithDataOrPast = uiState.evolutionBuckets
            .filter { !it.isFuture }
            .reversed()

        if (elapsedBucketsWithDataOrPast.isNotEmpty()) {
            item {
                Text(
                    text = "Desglose por periodo",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            items(
                items = elapsedBucketsWithDataOrPast,
                key = { "${it.startDate}_${it.endDate}" },
            ) { bucket ->
                FintechCard(
                    onClick = { onBucketClick(bucket) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp),
                    cornerRadius = 18.dp,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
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
                                text = "${bucket.transactionCount} movimientos",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                            )
                        }
                        MoneyText(
                            amountMinor = bucket.amountMinor ?: 0L,
                            isPrivacyModeEnabled = uiState.privacyModeEnabled,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.primary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryMiniCard(
    title: String,
    amountMinor: Long,
    privacyModeEnabled: Boolean,
    modifier: Modifier = Modifier,
    amountColor: Color = FintechTheme.colors.textPrimary,
) {
    val colors = FintechTheme.colors
    FintechCard(
        modifier = modifier,
        cornerRadius = 20.dp,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary,
            )
            MoneyText(
                amountMinor = amountMinor,
                isPrivacyModeEnabled = privacyModeEnabled,
                showPlusSign = false,
                scaleCents = true,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = if (privacyModeEnabled) colors.textPrimary else amountColor,
            )
        }
    }
}

@Composable
private fun EvolutionBarChart(
    buckets: List<AnalysisEvolutionBucket>,
    maxMinor: Long,
    seriesType: AnalysisSeriesType,
    onBucketClick: (AnalysisEvolutionBucket) -> Unit,
) {
    val chartHeight = 160.dp

    if (buckets.size <= 12) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight + 28.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            buckets.forEach { bucket ->
                EvolutionBarColumn(
                    bucket = bucket,
                    maxMinor = maxMinor,
                    seriesType = seriesType,
                    chartHeight = chartHeight,
                    modifier = Modifier.weight(1f),
                    onClick = { onBucketClick(bucket) },
                )
            }
        }
    } else {
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight + 28.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            items(
                items = buckets,
                key = { "${it.startDate}_${it.endDate}" },
            ) { bucket ->
                EvolutionBarColumn(
                    bucket = bucket,
                    maxMinor = maxMinor,
                    seriesType = seriesType,
                    chartHeight = chartHeight,
                    modifier = Modifier.width(28.dp),
                    onClick = { onBucketClick(bucket) },
                )
            }
        }
    }
}

@Composable
private fun EvolutionBarColumn(
    bucket: AnalysisEvolutionBucket,
    maxMinor: Long,
    seriesType: AnalysisSeriesType,
    chartHeight: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val amountMinor = bucket.amountMinor
    Column(
        modifier = modifier
            .then(
                if (!bucket.isFuture) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                },
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight),
            contentAlignment = Alignment.BottomCenter,
        ) {
            if (amountMinor != null) {
                val magnitude = abs(amountMinor)
                val fraction = if (magnitude == 0L) {
                    0.02f
                } else {
                    (magnitude.toFloat() / maxMinor.toFloat()).coerceIn(0.04f, 1f)
                }
                val colors = FintechTheme.colors
                val barColor = when {
                    amountMinor == 0L -> colors.outline
                    seriesType == AnalysisSeriesType.BALANCE && amountMinor > 0L -> colors.onIncomeContainer
                    seriesType == AnalysisSeriesType.BALANCE && amountMinor < 0L -> colors.onExpenseContainer
                    else -> colors.primary
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.72f)
                        .fillMaxHeight(fraction)
                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                        .background(barColor),
                )
            } else {
                // Periodo futuro: sin barra (vacío, sin ceros ficticios)
                HorizontalDivider(
                    color = FintechTheme.colors.divider,
                    modifier = Modifier.fillMaxWidth(0.5f),
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = bucket.label,
            style = MaterialTheme.typography.labelSmall,
            color = if (bucket.isFuture) FintechTheme.colors.outline else FintechTheme.colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Clip,
            textAlign = TextAlign.Center,
        )
    }
}

private fun formatCurrency(minorAmount: Long): String {
    val formatter = NumberFormat.getCurrencyInstance(Locale("es", "ES")).apply {
        currency = Currency.getInstance("EUR")
    }
    return formatter.format(minorAmount / 100.0)
}
