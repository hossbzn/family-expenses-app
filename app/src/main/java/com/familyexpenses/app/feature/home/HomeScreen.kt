package com.familyexpenses.app.feature.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Contactless
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.familyexpenses.app.core.ui.CategoryAvatar
import com.familyexpenses.app.core.ui.FintechCard
import com.familyexpenses.app.core.ui.MoneyText
import com.familyexpenses.app.core.ui.resolveAppIcon
import com.familyexpenses.app.domain.model.HistoryItem
import com.familyexpenses.app.domain.model.MovementKind
import com.familyexpenses.app.ui.theme.FintechTheme
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.delay

@Composable
fun HomeRoute(
    onFamilyAccountClick: () -> Unit = {},
    onPersonalAccountClick: () -> Unit = {},
    onAddExpenseClick: () -> Unit,
    onAddIncomeClick: () -> Unit,
    onPendingSettlementClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onAnalysisClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onRecurringClick: () -> Unit = {},
    onDetectedPaymentsClick: () -> Unit = {},
    onMovementClick: (kind: MovementKind, id: String) -> Unit = { _, _ -> },
    savedTransactionId: String? = null,
    onClearSavedTransactionId: () -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val uiState = viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshCurrentMonth()
                viewModel.refreshPendingTime()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                delay(30_000L)
                viewModel.refreshPendingTime()
            }
        }
    }

    LaunchedEffect(uiState.value.currentMonthName) {
        val zoneId = ZoneId.systemDefault()
        val nextMonthStartMillis = YearMonth.now(zoneId)
            .plusMonths(1)
            .atDay(1)
            .atStartOfDay(zoneId)
            .toInstant()
            .toEpochMilli()
        val waitMillis = (nextMonthStartMillis - System.currentTimeMillis()).coerceAtLeast(1_000L)
        delay(waitMillis)
        viewModel.refreshCurrentMonth()
    }

    LaunchedEffect(savedTransactionId) {
        if (!savedTransactionId.isNullOrBlank()) {
            val result = snackbarHostState.showSnackbar(
                message = "Movimiento guardado",
                actionLabel = "DESHACER",
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.undoTransaction(savedTransactionId)
            }
            onClearSavedTransactionId()
        }
    }

    HomeScreen(
        uiState = uiState.value,
        snackbarHostState = snackbarHostState,
        onTogglePrivacyMode = viewModel::togglePrivacyMode,
        onFamilyAccountClick = onFamilyAccountClick,
        onPersonalAccountClick = onPersonalAccountClick,
        onAddExpenseClick = onAddExpenseClick,
        onAddIncomeClick = onAddIncomeClick,
        onPendingSettlementClick = onPendingSettlementClick,
        onHistoryClick = onHistoryClick,
        onAnalysisClick = onAnalysisClick,
        onSettingsClick = onSettingsClick,
        onRecurringClick = onRecurringClick,
        onDetectedPaymentsClick = onDetectedPaymentsClick,
        onMovementClick = onMovementClick,
    )
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun HomeScreen(
    uiState: HomeUiState,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onTogglePrivacyMode: () -> Unit = {},
    onFamilyAccountClick: () -> Unit = {},
    onPersonalAccountClick: () -> Unit = {},
    onAddExpenseClick: () -> Unit,
    onAddIncomeClick: () -> Unit,
    onPendingSettlementClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onAnalysisClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onRecurringClick: () -> Unit = {},
    onDetectedPaymentsClick: () -> Unit = {},
    onMovementClick: (kind: MovementKind, id: String) -> Unit = { _, _ -> },
) {
    val scrollState = rememberScrollState()
    val colors = FintechTheme.colors
    val haptics = LocalHapticFeedback.current

    Scaffold(
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = greetingForHour(LocalTime.now().hour),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary,
                        )
                        Text(
                            text = "Resumen familiar",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTogglePrivacyMode()
                        },
                    ) {
                        Icon(
                            imageVector = if (uiState.privacyModeEnabled) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = if (uiState.privacyModeEnabled) "Mostrar importes" else "Ocultar importes",
                            tint = colors.primary,
                        )
                    }
                    IconButton(onClick = onSettingsClick) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Ajustes",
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
            Column(modifier = Modifier.fillMaxWidth()) {
                // Acciones rápidas fijas abajo para uso con una sola mano: "Ingreso" (+) y "Gasto" (−)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = colors.background,
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            QuickActionButton(
                                label = "Ingreso",
                                icon = Icons.Default.Add,
                                containerColor = colors.incomeContainer,
                                borderColor = colors.incomeBorder,
                                contentColor = colors.onIncomeContainer,
                                avatarColor = colors.surface,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onAddIncomeClick()
                                },
                                modifier = Modifier.weight(1f),
                            )
                            QuickActionButton(
                                label = "Gasto",
                                icon = Icons.Default.Remove,
                                containerColor = colors.expenseContainer,
                                borderColor = colors.expenseBorder,
                                contentColor = colors.onExpenseContainer,
                                avatarColor = colors.surface,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onAddExpenseClick()
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                NavigationBar(
                    containerColor = colors.surface,
                    tonalElevation = if (colors.isDark) 0.dp else 4.dp,
                ) {
                    NavigationBarItem(
                        selected = true,
                        onClick = { /* Ya en Inicio */ },
                        icon = { Icon(Icons.Default.Home, contentDescription = "Inicio") },
                        label = { Text("Inicio") },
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
                        onClick = onHistoryClick,
                        icon = { Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = "Movimientos") },
                        label = { Text("Movimientos") },
                        colors = NavigationBarItemDefaults.colors(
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
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(scrollState, enabled = scrollState.maxValue > 0)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // 1. Tarjetas de saldo del mes actual: Familia y Personal con el mismo peso e igual jerarquía visual
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AccountSummaryCard(
                    accountName = uiState.familyAccountName,
                    monthlyNetMinor = uiState.familyMonthlyNetMinor,
                    monthName = uiState.currentMonthName,
                    icon = resolveAppIcon(uiState.familyAccountIcon),
                    privacyModeEnabled = uiState.privacyModeEnabled,
                    onClick = onFamilyAccountClick,
                    modifier = Modifier.weight(1f),
                )
                AccountSummaryCard(
                    accountName = uiState.personalAccountName,
                    monthlyNetMinor = uiState.personalMonthlyNetMinor,
                    monthName = uiState.currentMonthName,
                    icon = resolveAppIcon(uiState.personalAccountIcon),
                    privacyModeEnabled = uiState.privacyModeEnabled,
                    onClick = onPersonalAccountClick,
                    modifier = Modifier.weight(1f),
                )
            }

            // 2. Bloque de Adelantos siempre visible
            AdvancesBlock(
                netDebtMinor = uiState.netDebtMinor,
                privacyModeEnabled = uiState.privacyModeEnabled,
                onClick = onPendingSettlementClick,
            )

            // 4. Banner discreto de recurrentes pendientes
            if (uiState.pendingRecurrencesCount > 0) {
                PendingRecurrencesBanner(
                    count = uiState.pendingRecurrencesCount,
                    onClick = onRecurringClick,
                )
            }

            // 4b. Banner discreto de pagos detectados por notificación
            if (uiState.pendingDetectedPaymentsCount > 0) {
                DetectedPaymentsBanner(
                    count = uiState.pendingDetectedPaymentsCount,
                    onClick = onDetectedPaymentsClick,
                )
            }

            // 5. Sección de Últimos Movimientos (3 ítems más recientes)
            RecentMovementsSection(
                recentMovements = uiState.recentMovements,
                privacyModeEnabled = uiState.privacyModeEnabled,
                onMovementClick = onMovementClick,
                onViewAllClick = onHistoryClick,
            )
        }
    }
}

/**
 * Botón grande de acción rápida inferior con protagonismo en el signo (+ / −).
 */
@Composable
private fun QuickActionButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    containerColor: Color,
    borderColor: Color,
    contentColor: Color,
    avatarColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 66.dp),
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Surface(
                shape = CircleShape,
                color = avatarColor,
                modifier = Modifier.size(40.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier
                        .padding(8.dp)
                        .size(24.dp),
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Tarjeta de saldo del mes actual con la misma jerarquía para Familia y Personal.
 */
@Composable
private fun AccountSummaryCard(
    accountName: String,
    monthlyNetMinor: Long,
    monthName: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    privacyModeEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FintechTheme.colors
    val monthlyLabel = if (monthName.isNotBlank()) "Saldo de $monthName" else "Saldo del mes"
    val monthlyColor = when {
        privacyModeEnabled || monthlyNetMinor == 0L -> colors.textPrimary
        monthlyNetMinor > 0L -> colors.onIncomeContainer
        else -> colors.onExpenseContainer
    }

    FintechCard(
        onClick = onClick,
        modifier = modifier.heightIn(min = 122.dp),
        cornerRadius = 22.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CategoryAvatar(
                    icon = icon,
                    containerColor = colors.primaryContainer,
                    contentColor = colors.primary,
                    size = 36.dp,
                    iconSize = 18.dp,
                )
                Text(
                    text = accountName,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = monthlyLabel,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            MoneyText(
                amountMinor = monthlyNetMinor,
                isPrivacyModeEnabled = privacyModeEnabled,
                showPlusSign = false,
                scaleCents = true,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = monthlyColor,
            )
        }
    }
}

/**
 * Bloque de Adelantos siempre visible con soporte de privacidad.
 */
@Composable
private fun AdvancesBlock(
    netDebtMinor: Long,
    privacyModeEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FintechTheme.colors
    FintechCard(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CategoryAvatar(
                icon = Icons.Default.SwapHoriz,
                containerColor = colors.primaryContainer,
                contentColor = colors.primary,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Adelantos entre cuentas",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                )
                Spacer(modifier = Modifier.height(2.dp))
                if (netDebtMinor == 0L) {
                    Text(
                        text = "Sin adelantos pendientes",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val prefix = if (netDebtMinor > 0L) "Familia te debe " else "Personal debe a Familia "
                        Text(
                            text = prefix,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                        MoneyText(
                            amountMinor = abs(netDebtMinor),
                            isPrivacyModeEnabled = privacyModeEnabled,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.primary,
                        )
                    }
                }
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = "Ver adelantos",
                tint = colors.textSecondary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/**
 * Sección de los 3 últimos movimientos en Inicio.
 */
@Composable
private fun RecentMovementsSection(
    recentMovements: List<HistoryItem>,
    privacyModeEnabled: Boolean,
    onMovementClick: (kind: MovementKind, id: String) -> Unit,
    onViewAllClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FintechTheme.colors
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Últimos movimientos",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary,
            )
            TextButton(onClick = onViewAllClick) {
                Text(
                    text = "Ver todos",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.primary,
                )
            }
        }

        FintechCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 20.dp,
        ) {
            if (recentMovements.isEmpty()) {
                Text(
                    text = "No hay movimientos registrados.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(16.dp),
                )
            } else {
                Column {
                    recentMovements.forEachIndexed { index, item ->
                        RecentMovementRow(
                            item = item,
                            privacyModeEnabled = privacyModeEnabled,
                            onClick = { onMovementClick(item.kind, item.id) },
                        )
                        if (index < recentMovements.size - 1) {
                            HorizontalDivider(
                                color = colors.divider,
                                thickness = 0.5.dp,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Fila individual de movimiento reciente en Inicio.
 */
@Composable
private fun RecentMovementRow(
    item: HistoryItem,
    privacyModeEnabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = FintechTheme.colors
    val badgeContainerColor = when (item.kind) {
        MovementKind.INCOME -> colors.incomeContainer
        MovementKind.EXPENSE -> colors.expenseContainer
        MovementKind.NORMAL_TRANSFER, MovementKind.REIMBURSEMENT -> colors.primaryContainer
    }
    val badgeIconTint = when (item.kind) {
        MovementKind.INCOME -> colors.onIncomeContainer
        MovementKind.EXPENSE -> colors.onExpenseContainer
        MovementKind.NORMAL_TRANSFER, MovementKind.REIMBURSEMENT -> colors.primary
    }
    val badgeIcon = when (item.kind) {
        MovementKind.INCOME -> item.categoryIcon?.takeIf { it.isNotBlank() }?.let(::resolveAppIcon) ?: Icons.Default.Add
        MovementKind.EXPENSE -> item.categoryIcon?.takeIf { it.isNotBlank() }?.let(::resolveAppIcon) ?: Icons.Default.Remove
        MovementKind.NORMAL_TRANSFER, MovementKind.REIMBURSEMENT -> Icons.Default.SwapHoriz
    }
    val amountColor = when (item.kind) {
        MovementKind.INCOME -> colors.onIncomeContainer
        MovementKind.EXPENSE -> colors.onExpenseContainer
        MovementKind.NORMAL_TRANSFER, MovementKind.REIMBURSEMENT -> colors.textPrimary
    }
    val titleText = item.note?.takeIf { it.isNotBlank() } ?: item.categoryName ?: when (item.kind) {
        MovementKind.NORMAL_TRANSFER -> "Transferencia"
        MovementKind.REIMBURSEMENT -> "Devolución"
        else -> "Movimiento"
    }
    val categoryPart = item.categoryName?.takeIf { it.isNotBlank() && !it.equals(titleText, ignoreCase = true) }
    val dateLabel = item.occurredAt.toRelativeDateText()
    val accountPart = when {
        item.isAdvance || item.kind == MovementKind.NORMAL_TRANSFER || item.kind == MovementKind.REIMBURSEMENT ->
            "${item.payingAccountName} → ${item.responsibleAccountName}"
        item.kind == MovementKind.EXPENSE -> item.responsibleAccountName
        else -> item.payingAccountName
    }
    val subtitleText = listOfNotNull(categoryPart, dateLabel, accountPart).joinToString(" · ")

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
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CategoryAvatar(
                icon = badgeIcon,
                containerColor = badgeContainerColor,
                contentColor = badgeIconTint,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = titleText,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            MoneyText(
                amountMinor = item.amountMinor,
                isPrivacyModeEnabled = privacyModeEnabled,
                showPlusSign = item.kind == MovementKind.INCOME,
                showMinusSign = item.kind == MovementKind.EXPENSE,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = amountColor,
            )
        }
    }
}

internal fun greetingForHour(hour: Int): String = when (hour) {
    in 6..12 -> "Buenos días"
    in 13..20 -> "Buenas tardes"
    else -> "Buenas noches"
}

@Composable
private fun PendingRecurrencesBanner(
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FintechTheme.colors
    FintechCard(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CategoryAvatar(
                    icon = Icons.Default.CalendarMonth,
                    containerColor = colors.primaryContainer,
                    contentColor = colors.primary,
                    size = 36.dp,
                    iconSize = 18.dp,
                )
                Text(
                    text = if (count == 1) "1 recurrente pendiente" else "$count recurrentes pendientes",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                )
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun DetectedPaymentsBanner(
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FintechTheme.colors
    FintechCard(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CategoryAvatar(
                    icon = Icons.Default.Contactless,
                    containerColor = colors.expenseContainer,
                    contentColor = colors.onExpenseContainer,
                    size = 36.dp,
                    iconSize = 18.dp,
                )
                Text(
                    text = if (count == 1) "1 pago detectado por confirmar" else "$count pagos detectados por confirmar",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                )
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

private fun Long.toRelativeDateText(): String {
    val zoneId = ZoneId.systemDefault()
    val today = LocalDate.now(zoneId)
    val movementDate = Instant.ofEpochMilli(this).atZone(zoneId).toLocalDate()

    return when {
        movementDate == today -> "Hoy"
        movementDate == today.minusDays(1) -> "Ayer"
        else -> movementDate.format(DateTimeFormatter.ofPattern("d MMM", Locale("es", "ES")))
    }
}
