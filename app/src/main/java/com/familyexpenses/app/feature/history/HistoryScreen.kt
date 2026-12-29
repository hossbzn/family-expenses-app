package com.familyexpenses.app.feature.history

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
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
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.familyexpenses.app.core.model.CategoryType
import com.familyexpenses.app.core.ui.AccountFilterDropdown
import com.familyexpenses.app.core.ui.CategoryAvatar
import com.familyexpenses.app.core.ui.CompactPeriodBar
import com.familyexpenses.app.core.ui.FintechCard
import com.familyexpenses.app.core.ui.MoneyText
import com.familyexpenses.app.core.ui.resolveAppIcon
import com.familyexpenses.app.data.local.entity.CategoryEntity
import com.familyexpenses.app.domain.model.MovementKind
import com.familyexpenses.app.domain.usecase.MovementAccountFilter
import com.familyexpenses.app.domain.usecase.MovementTypeFilter
import com.familyexpenses.app.ui.theme.FintechTheme

@Composable
fun HistoryRoute(
    onBack: () -> Unit,
    onHomeClick: () -> Unit = onBack,
    onAnalysisClick: () -> Unit = {},
    onMovementClick: (kind: MovementKind, id: String) -> Unit = { _, _ -> },
    showBottomBar: Boolean = true,
    viewModel: HistoryViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    HistoryScreen(
        uiState = uiState,
        showBottomBar = showBottomBar,
        onBack = onBack,
        onHomeClick = onHomeClick,
        onAnalysisClick = onAnalysisClick,
        onMovementClick = onMovementClick,
        onAccountFilterSelected = viewModel::onAccountFilterSelected,
        onTypeFilterSelected = viewModel::onTypeFilterSelected,
        onCategorySelected = viewModel::onCategorySelected,
        onSearchQueryChanged = viewModel::onSearchQueryChanged,
        onToggleSearch = viewModel::onToggleSearch,
        onTogglePrivacyMode = viewModel::onTogglePrivacyMode,
        onOpenCategorySheet = viewModel::onOpenCategorySheet,
        onDismissCategorySheet = viewModel::onDismissCategorySheet,
        onSelectMonthPeriod = viewModel::onSelectMonthPeriod,
        onSelectLast12MonthsPeriod = viewModel::onSelectLast12MonthsPeriod,
        onSelectYearPeriod = viewModel::onSelectYearPeriod,
        onOpenCustomPeriod = viewModel::onOpenCustomPeriod,
        onDismissCustomPeriod = viewModel::onDismissCustomPeriod,
        onCustomPeriodSelected = viewModel::onCustomPeriodSelected,
        onPreviousPeriod = viewModel::onPreviousPeriod,
        onNextPeriod = viewModel::onNextPeriod,
        onResetFilters = viewModel::onResetFilters,
    )
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun HistoryScreen(
    uiState: HistoryUiState,
    showBottomBar: Boolean = true,
    onBack: () -> Unit,
    onHomeClick: () -> Unit,
    onAnalysisClick: () -> Unit,
    onMovementClick: (kind: MovementKind, id: String) -> Unit,
    onAccountFilterSelected: (MovementAccountFilter) -> Unit,
    onTypeFilterSelected: (MovementTypeFilter) -> Unit,
    onCategorySelected: (String?) -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onToggleSearch: () -> Unit,
    onTogglePrivacyMode: () -> Unit = {},
    onOpenCategorySheet: () -> Unit,
    onDismissCategorySheet: () -> Unit,
    onSelectMonthPeriod: () -> Unit,
    onSelectLast12MonthsPeriod: () -> Unit,
    onSelectYearPeriod: () -> Unit,
    onOpenCustomPeriod: () -> Unit,
    onDismissCustomPeriod: () -> Unit,
    onCustomPeriodSelected: (Long, Long) -> Unit,
    onPreviousPeriod: () -> Unit,
    onNextPeriod: () -> Unit,
    onResetFilters: () -> Unit,
) {
    val listState = rememberLazyListState()
    val colors = FintechTheme.colors
    val haptics = LocalHapticFeedback.current
    val searchFocusRequester = remember { FocusRequester() }

    LaunchedEffect(uiState.isSearchExpanded) {
        if (uiState.isSearchExpanded) {
            runCatching { searchFocusRequester.requestFocus() }
        }
    }

    val selectedAccountLabel = when (val filter = uiState.criteria.accountFilter) {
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
                        text = "Movimientos",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    if (!showBottomBar) {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Volver",
                                tint = colors.primary,
                            )
                        }
                    }
                },
                actions = {
                    AccountFilterDropdown(
                        accounts = uiState.accounts,
                        selectedLabel = selectedAccountLabel,
                        selectedFilter = uiState.criteria.accountFilter,
                        onFilterSelected = onAccountFilterSelected,
                    )
                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleSearch()
                        },
                    ) {
                        Icon(
                            imageVector = if (uiState.isSearchExpanded) Icons.Default.Close else Icons.Default.Search,
                            contentDescription = if (uiState.isSearchExpanded) "Cerrar búsqueda" else "Buscar movimientos",
                            tint = colors.primary,
                        )
                    }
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
            if (showBottomBar) {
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
                        selected = true,
                        onClick = { /* Ya en Movimientos */ },
                        icon = { Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = "Movimientos") },
                        label = { Text("Movimientos") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = colors.onPrimary,
                            selectedTextColor = colors.primary,
                            indicatorColor = colors.primary,
                            unselectedIconColor = colors.textSecondary,
                            unselectedTextColor = colors.textSecondary,
                        ),
                    )
                    NavigationBarItem(
                        selected = false,
                        onClick = onAnalysisClick,
                        icon = { Icon(Icons.Default.BarChart, contentDescription = "Análisis") },
                        label = { Text("Análisis") },
                        colors = NavigationBarItemDefaults.colors(
                            unselectedIconColor = colors.textSecondary,
                            unselectedTextColor = colors.textSecondary,
                        ),
                    )
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            // Barra de búsqueda plegable
            AnimatedVisibility(visible = uiState.isSearchExpanded) {
                OutlinedTextField(
                    value = uiState.criteria.searchQuery,
                    onValueChange = onSearchQueryChanged,
                    placeholder = { Text("Buscar por concepto, categoría o importe...") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    trailingIcon = {
                        if (uiState.criteria.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChanged("") }) {
                                Icon(Icons.Default.Close, contentDescription = "Limpiar búsqueda")
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .focusRequester(searchFocusRequester),
                )
            }

            // Barra única compacta de periodo + selector de granularidad
            CompactPeriodBar(
                periodFilter = uiState.criteria.periodFilter,
                periodLabel = uiState.periodLabel,
                canGoNext = uiState.canGoNextPeriod,
                onPrevious = onPreviousPeriod,
                onNext = onNextPeriod,
                onSelectMonth = onSelectMonthPeriod,
                onSelectLast12Months = onSelectLast12MonthsPeriod,
                onSelectYear = onSelectYearPeriod,
                onOpenCustom = onOpenCustomPeriod,
            )

            // Filtros secundarios: Categoría y Tipo
            SecondaryFiltersRow(
                selectedType = uiState.criteria.typeFilter,
                selectedCategoryName = uiState.selectedCategoryName,
                onTypeSelected = onTypeFilterSelected,
                onOpenCategorySheet = onOpenCategorySheet,
            )

            HorizontalDivider(color = colors.divider, thickness = 0.5.dp)

            val totalMovements = uiState.dayGroups.sumOf { it.rows.size }
            val hasActiveFilters = uiState.criteria.accountFilter !is MovementAccountFilter.All ||
                uiState.criteria.typeFilter != MovementTypeFilter.ALL ||
                uiState.criteria.categoryId != null ||
                uiState.criteria.searchQuery.isNotBlank()

            // Lista compacta de dos líneas agrupada por día descendente en tarjetas Fintech
            if (uiState.dayGroups.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "No hay movimientos en este periodo",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textSecondary,
                        )
                        TextButton(onClick = onResetFilters) {
                            Text("Restablecer filtros", color = colors.primary)
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("history_list"),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(key = "results_meta") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (totalMovements == 1) "1 movimiento" else "$totalMovements movimientos",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary,
                            )
                            if (hasActiveFilters) {
                                Surface(
                                    onClick = onResetFilters,
                                    shape = CircleShape,
                                    color = colors.surfaceElevated,
                                    border = BorderStroke(1.dp, colors.outline),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = null,
                                            tint = colors.primary,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = "Limpiar filtros",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.primary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    items(
                        items = uiState.dayGroups,
                        key = { "group_${it.date}" },
                    ) { group ->
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = group.headerLabel,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = colors.textSecondary,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                            FintechCard(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 20.dp,
                            ) {
                                group.rows.forEachIndexed { idx, row ->
                                    CompactMovementRow(
                                        row = row,
                                        privacyModeEnabled = uiState.privacyModeEnabled,
                                        onClick = { onMovementClick(row.kind, row.id) },
                                    )
                                    if (idx < group.rows.size - 1) {
                                        HorizontalDivider(
                                            color = colors.divider,
                                            thickness = 0.5.dp,
                                            modifier = Modifier.padding(start = 68.dp, end = 16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Sheet de selección de categoría
    if (uiState.isCategorySheetOpen) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onDismissCategorySheet,
            sheetState = sheetState,
            containerColor = colors.surface,
        ) {
            CategoryFilterSheetContent(
                categories = uiState.categories,
                selectedType = uiState.criteria.typeFilter,
                selectedCategoryId = uiState.criteria.categoryId,
                onCategorySelected = onCategorySelected,
            )
        }
    }

    // Selector de rango de fechas personalizado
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
private fun SecondaryFiltersRow(
    selectedType: MovementTypeFilter,
    selectedCategoryName: String?,
    onTypeSelected: (MovementTypeFilter) -> Unit,
    onOpenCategorySheet: () -> Unit,
) {
    val colors = FintechTheme.colors
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        item {
            FilterChip(
                selected = selectedCategoryName != null,
                onClick = onOpenCategorySheet,
                shape = CircleShape,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.FilterList,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                },
                label = {
                    Text(selectedCategoryName ?: "Categoría")
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = colors.primary,
                    selectedLabelColor = colors.onPrimary,
                    selectedLeadingIconColor = colors.onPrimary,
                    containerColor = colors.surface,
                    labelColor = colors.textPrimary,
                    iconColor = colors.textSecondary,
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selectedCategoryName != null,
                    borderColor = colors.outline,
                    selectedBorderColor = colors.primary,
                ),
            )
        }
        val typeItems = buildList {
            add(MovementTypeFilter.ALL to "Todos")
            if (selectedType == MovementTypeFilter.ANALYSIS_BALANCE) {
                add(MovementTypeFilter.ANALYSIS_BALANCE to "Saldo")
            }
            add(MovementTypeFilter.EXPENSES to "Gastos")
            add(MovementTypeFilter.INCOMES to "Ingresos")
            add(MovementTypeFilter.ADVANCES to "Adelantos")
            add(MovementTypeFilter.TRANSFERS to "Transferencias")
            add(MovementTypeFilter.REIMBURSEMENTS to "Devoluciones")
        }
        items(typeItems) { (typeFilter, label) ->
            val selectedContainer = when (typeFilter) {
                MovementTypeFilter.INCOMES -> colors.incomeContainer
                MovementTypeFilter.EXPENSES -> colors.expenseContainer
                else -> colors.primary
            }
            val selectedLabel = when (typeFilter) {
                MovementTypeFilter.INCOMES -> colors.onIncomeContainer
                MovementTypeFilter.EXPENSES -> colors.onExpenseContainer
                else -> colors.onPrimary
            }
            FilterChip(
                selected = selectedType == typeFilter,
                onClick = { onTypeSelected(typeFilter) },
                shape = CircleShape,
                label = { Text(label) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = selectedContainer,
                    selectedLabelColor = selectedLabel,
                    containerColor = colors.surface,
                    labelColor = colors.textPrimary,
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selectedType == typeFilter,
                    borderColor = colors.outline,
                    selectedBorderColor = selectedContainer,
                ),
            )
        }
    }
}

/**
 * Fila compacta estrictamente de DOS líneas:
 * Línea 1: Título/Nota + Importe
 * Línea 2: Categoría / Cuenta(s) origen→destino / Indicador de adelanto o devolución
 */
@Composable
private fun CompactMovementRow(
    row: MovementRowUiModel,
    privacyModeEnabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = FintechTheme.colors
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp),
        color = Color.Transparent,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val iconContainerColor = when (row.kind) {
                MovementKind.INCOME -> colors.incomeContainer
                MovementKind.EXPENSE -> colors.expenseContainer
                MovementKind.NORMAL_TRANSFER, MovementKind.REIMBURSEMENT -> colors.primaryContainer
            }
            val iconTint = when (row.kind) {
                MovementKind.INCOME -> colors.onIncomeContainer
                MovementKind.EXPENSE -> colors.onExpenseContainer
                MovementKind.NORMAL_TRANSFER, MovementKind.REIMBURSEMENT -> colors.primary
            }
            val amountColor = when (row.kind) {
                MovementKind.INCOME -> colors.onIncomeContainer
                MovementKind.EXPENSE -> colors.onExpenseContainer
                MovementKind.NORMAL_TRANSFER, MovementKind.REIMBURSEMENT -> colors.textPrimary
            }

            val icon = when (row.kind) {
                MovementKind.NORMAL_TRANSFER, MovementKind.REIMBURSEMENT -> Icons.Default.SwapHoriz
                MovementKind.EXPENSE, MovementKind.INCOME -> resolveAppIcon(row.categoryIcon ?: "")
            }

            CategoryAvatar(
                icon = icon,
                containerColor = iconContainerColor,
                contentColor = iconTint,
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = row.line1Title,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                    )
                    MoneyText(
                        amountMinor = row.amountMinor,
                        isPrivacyModeEnabled = privacyModeEnabled,
                        showPlusSign = row.kind == MovementKind.INCOME,
                        showMinusSign = row.kind == MovementKind.EXPENSE,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = amountColor,
                    )
                }

                Text(
                    text = row.line2Subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun CategoryFilterSheetContent(
    categories: List<CategoryEntity>,
    selectedType: MovementTypeFilter,
    selectedCategoryId: String?,
    onCategorySelected: (String?) -> Unit,
) {
    val colors = FintechTheme.colors
    val comparator = remember { compareBy<CategoryEntity>({ it.isArchived }, { it.orderIndex }) }
    val expenseCategories = remember(categories) {
        categories.filter { it.type == CategoryType.EXPENSE }.sortedWith(comparator)
    }
    val incomeCategories = remember(categories) {
        categories.filter { it.type == CategoryType.INCOME }.sortedWith(comparator)
    }

    val sections: List<Pair<String?, List<CategoryEntity>>> = when (selectedType) {
        MovementTypeFilter.EXPENSES, MovementTypeFilter.ADVANCES ->
            listOf(null to expenseCategories)
        MovementTypeFilter.INCOMES ->
            listOf(null to incomeCategories)
        else -> buildList {
            if (expenseCategories.isNotEmpty()) add("Gastos" to expenseCategories)
            if (incomeCategories.isNotEmpty()) add("Ingresos" to incomeCategories)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = "Filtrar por categoría",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = colors.textPrimary,
            modifier = Modifier.padding(bottom = 4.dp),
        )

        Card(
            onClick = { onCategorySelected(null) },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (selectedCategoryId == null) colors.primary else colors.surfaceElevated,
            ),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    text = "Todas las categorías",
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = if (selectedCategoryId == null) colors.onPrimary else colors.textPrimary,
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 340.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            sections.forEach { (header, sectionCategories) ->
                if (header != null) {
                    item(key = "header_$header") {
                        Text(
                            text = header,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = colors.textSecondary,
                            modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 2.dp),
                        )
                    }
                }
                items(
                    items = sectionCategories,
                    key = { it.id },
                ) { category ->
                    val isSelected = category.id == selectedCategoryId
                    Card(
                        onClick = { onCategorySelected(category.id) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) colors.primary else colors.surfaceElevated,
                        ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = resolveAppIcon(category.icon),
                                contentDescription = category.name,
                                tint = if (isSelected) colors.onPrimary else colors.textPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = category.name,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (isSelected) colors.onPrimary else colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (category.isArchived) {
                                Text(
                                    text = "Archivada",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) {
                                        colors.onPrimary.copy(alpha = 0.8f)
                                    } else {
                                        colors.textSecondary
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}
