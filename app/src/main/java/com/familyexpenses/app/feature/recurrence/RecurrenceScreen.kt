package com.familyexpenses.app.feature.recurrence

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.familyexpenses.app.core.model.OccurrenceStatus
import com.familyexpenses.app.core.model.RecurrenceRuleStatus
import com.familyexpenses.app.core.model.TransactionType
import com.familyexpenses.app.core.ui.CategoryAvatar
import com.familyexpenses.app.core.ui.FintechCard
import com.familyexpenses.app.core.ui.MoneyText
import com.familyexpenses.app.core.ui.resolveAppIcon
import com.familyexpenses.app.data.local.entity.AccountEntity
import com.familyexpenses.app.data.local.entity.CategoryEntity
import com.familyexpenses.app.data.local.entity.RecurrenceOccurrenceEntity
import com.familyexpenses.app.data.local.entity.RecurrenceRuleEntity
import com.familyexpenses.app.ui.theme.FintechTheme
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay

@Composable
fun RecurrenceRoute(
    onBack: () -> Unit,
    onCreateRule: () -> Unit,
    onEditRule: (String) -> Unit,
    viewModel: RecurrenceViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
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

    LaunchedEffect(uiState.errorMessage, uiState.feedbackMessage) {
        val message = uiState.errorMessage ?: uiState.feedbackMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearMessages()
        }
    }

    RecurrenceScreen(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onTabSelected = viewModel::onTabSelected,
        onStatusFilterSelected = viewModel::onStatusFilterSelected,
        onCreateRule = onCreateRule,
        onEditRule = onEditRule,
        onSelectRuleDetail = viewModel::onSelectRuleDetail,
        onPauseRule = viewModel::pauseRule,
        onResumeRule = viewModel::resumeRule,
        onArchiveRule = viewModel::archiveRule,
        onRestoreRule = viewModel::restoreRule,
        onConfirmOccurrence = viewModel::confirmOccurrence,
        onConfirmAllPending = viewModel::confirmAllPendingOccurrences,
        onSkipOccurrence = viewModel::skipOccurrence,
        onPostponeOccurrence = viewModel::postponeOccurrence,
    )
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun RecurrenceScreen(
    uiState: RecurrenceUiState,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onTabSelected: (Int) -> Unit,
    onStatusFilterSelected: (RecurrenceRuleStatus) -> Unit,
    onCreateRule: () -> Unit,
    onEditRule: (String) -> Unit,
    onSelectRuleDetail: (String?) -> Unit,
    onPauseRule: (String) -> Unit,
    onResumeRule: (String) -> Unit,
    onArchiveRule: (String) -> Unit,
    onRestoreRule: (String, Long?) -> Unit,
    onConfirmOccurrence: (String, Long?, Long?) -> Unit,
    onConfirmAllPending: () -> Unit,
    onSkipOccurrence: (String) -> Unit,
    onPostponeOccurrence: (String, Long) -> Unit,
) {
    var occurrenceToReview by remember { mutableStateOf<RecurrenceOccurrenceEntity?>(null) }
    var occurrenceToPostpone by remember { mutableStateOf<RecurrenceOccurrenceEntity?>(null) }
    var showConfirmAllSheet by remember { mutableStateOf(false) }
    var ruleToRestore by remember { mutableStateOf<RecurrenceRuleEntity?>(null) }
    val haptics = LocalHapticFeedback.current

    Scaffold(
        containerColor = FintechTheme.colors.background,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Text(
                            text = "Movimientos Recurrentes",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = FintechTheme.colors.textPrimary,
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Volver",
                                tint = FintechTheme.colors.primary,
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = FintechTheme.colors.surface),
                )
                TabRow(
                    selectedTabIndex = uiState.selectedTabIndex,
                    containerColor = FintechTheme.colors.surface,
                    contentColor = FintechTheme.colors.primary,
                    indicator = { tabPositions ->
                        if (uiState.selectedTabIndex < tabPositions.size) {
                            TabRowDefaults.SecondaryIndicator(
                                modifier = Modifier.tabIndicatorOffset(tabPositions[uiState.selectedTabIndex]),
                                color = FintechTheme.colors.primary,
                            )
                        }
                    },
                ) {
                    Tab(
                        selected = uiState.selectedTabIndex == 0,
                        onClick = { onTabSelected(0) },
                        text = {
                            Text(
                                text = if (uiState.pendingOccurrences.isNotEmpty()) {
                                    "Pendientes (${uiState.pendingOccurrences.size})"
                                } else {
                                    "Pendientes"
                                },
                                fontWeight = if (uiState.selectedTabIndex == 0) FontWeight.Bold else FontWeight.Normal,
                                color = if (uiState.selectedTabIndex == 0) FintechTheme.colors.primary else FintechTheme.colors.textSecondary,
                            )
                        },
                    )
                    Tab(
                        selected = uiState.selectedTabIndex == 1,
                        onClick = { onTabSelected(1) },
                        text = {
                            Text(
                                text = "Mis reglas (${uiState.rules.size})",
                                fontWeight = if (uiState.selectedTabIndex == 1) FontWeight.Bold else FontWeight.Normal,
                                color = if (uiState.selectedTabIndex == 1) FintechTheme.colors.primary else FintechTheme.colors.textSecondary,
                            )
                        },
                    )
                }
            }
        },
        floatingActionButton = {
            if (uiState.selectedTabIndex == 1) {
                FloatingActionButton(
                    onClick = onCreateRule,
                    containerColor = FintechTheme.colors.primary,
                    contentColor = FintechTheme.colors.surface,
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Nueva regla recurrente",
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (uiState.selectedTabIndex == 0) {
                PendingOccurrencesContent(
                    occurrences = uiState.pendingOccurrences,
                    accounts = uiState.accountOptions,
                    categories = uiState.categoryOptions,
                    privacyModeEnabled = uiState.privacyModeEnabled,
                    onConfirm = { id ->
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onConfirmOccurrence(id, null, null)
                    },
                    onEditBeforeConfirm = { occurrenceToReview = it },
                    onPostpone = { occurrenceToPostpone = it },
                    onOpenConfirmAllSheet = { showConfirmAllSheet = true },
                    onSkip = onSkipOccurrence,
                )
            } else {
                RulesListContent(
                    rules = uiState.rules,
                    selectedStatusFilter = uiState.selectedStatusFilter,
                    accounts = uiState.accountOptions,
                    categories = uiState.categoryOptions,
                    privacyModeEnabled = uiState.privacyModeEnabled,
                    onStatusFilterSelected = onStatusFilterSelected,
                    onSelectRule = { onSelectRuleDetail(it.id) },
                    onEditRule = { onEditRule(it.id) },
                    onPauseRule = onPauseRule,
                    onResumeRule = onResumeRule,
                    onArchiveRule = onArchiveRule,
                    onRestoreRuleClick = { ruleToRestore = it },
                )
            }
        }
    }

    // Hoja de detalle de regla
    uiState.selectedRuleForDetail?.let { rule ->
        val pendingCountForRule = uiState.pendingOccurrences.count { it.ruleId == rule.id }
        RuleDetailBottomSheet(
            rule = rule,
            occurrences = uiState.selectedRuleOccurrences,
            pendingCountForRule = pendingCountForRule,
            accounts = uiState.accountOptions,
            categories = uiState.categoryOptions,
            privacyModeEnabled = uiState.privacyModeEnabled,
            onDismiss = { onSelectRuleDetail(null) },
            onEdit = {
                onSelectRuleDetail(null)
                onEditRule(rule.id)
            },
            onPause = {
                onPauseRule(rule.id)
                onSelectRuleDetail(null)
            },
            onResume = {
                onResumeRule(rule.id)
                onSelectRuleDetail(null)
            },
            onArchive = {
                onArchiveRule(rule.id)
                onSelectRuleDetail(null)
            },
            onRestoreClick = {
                onSelectRuleDetail(null)
                ruleToRestore = rule
            },
        )
    }

    // Hoja de revisión individual (REC-UI-05)
    occurrenceToReview?.let { occurrence ->
        IndividualOccurrenceReviewSheet(
            occurrence = occurrence,
            accounts = uiState.accountOptions,
            categories = uiState.categoryOptions,
            onDismiss = { occurrenceToReview = null },
            onConfirm = { id, editedAmount, editedDate ->
                onConfirmOccurrence(id, editedAmount, editedDate)
                occurrenceToReview = null
            },
        )
    }

    // Hoja de posponer ocurrencia
    occurrenceToPostpone?.let { occurrence ->
        PostponeOccurrenceSheet(
            occurrence = occurrence,
            onDismiss = { occurrenceToPostpone = null },
            onPostpone = { id, newReviewAt ->
                onPostponeOccurrence(id, newReviewAt)
                occurrenceToPostpone = null
            },
        )
    }

    // Hoja de revisión y confirmación múltiple (REC-UI-06)
    if (showConfirmAllSheet && uiState.pendingOccurrences.isNotEmpty()) {
        ConfirmAllPendingSheet(
            occurrences = uiState.pendingOccurrences,
            categories = uiState.categoryOptions,
            privacyModeEnabled = uiState.privacyModeEnabled,
            onDismiss = { showConfirmAllSheet = false },
            onConfirmAll = {
                onConfirmAllPending()
                showConfirmAllSheet = false
            },
        )
    }

    // Hoja de restauración de regla archivada con nueva fecha de inicio
    ruleToRestore?.let { rule ->
        RestoreRuleSheet(
            rule = rule,
            onDismiss = { ruleToRestore = null },
            onRestore = { startAtMillis ->
                onRestoreRule(rule.id, startAtMillis)
                ruleToRestore = null
            },
        )
    }
}

@Composable
private fun PendingOccurrencesContent(
    occurrences: List<RecurrenceOccurrenceEntity>,
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    privacyModeEnabled: Boolean,
    onConfirm: (String) -> Unit,
    onEditBeforeConfirm: (RecurrenceOccurrenceEntity) -> Unit,
    onPostpone: (RecurrenceOccurrenceEntity) -> Unit,
    onOpenConfirmAllSheet: () -> Unit,
    onSkip: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (occurrences.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = FintechTheme.colors.surface),
                    border = BorderStroke(1.dp, FintechTheme.colors.outline),
                ) {
                    Text(
                        text = "No hay ejecuciones recurrentes pendientes de confirmar.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = FintechTheme.colors.textSecondary,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        } else {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Ejecuciones por revisar",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = FintechTheme.colors.primary,
                    )
                    Button(
                        onClick = onOpenConfirmAllSheet,
                        modifier = Modifier.heightIn(min = 48.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FintechTheme.colors.primary,
                            contentColor = FintechTheme.colors.surface,
                        ),
                    ) {
                        Text("Confirmar todas")
                    }
                }
            }

            items(occurrences, key = { it.id }) { occurrence ->
                val payingAccName = accounts.firstOrNull { it.id == occurrence.payingAccountId }?.name ?: "Cuenta"
                val respAccName = accounts.firstOrNull { it.id == occurrence.responsibleAccountId }?.name ?: "Cuenta"
                val cat = categories.firstOrNull { it.id == occurrence.categoryId }
                val catName = cat?.name ?: "Categoría"
                val catIcon = cat?.icon ?: "category"
                val isExpense = occurrence.type == TransactionType.EXPENSE

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = FintechTheme.colors.surface),
                    border = BorderStroke(1.dp, FintechTheme.colors.outline),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CategoryAvatar(
                                icon = resolveAppIcon(catIcon),
                                containerColor = if (isExpense) FintechTheme.colors.expenseContainer else FintechTheme.colors.incomeContainer,
                                contentColor = if (isExpense) FintechTheme.colors.onExpenseContainer else FintechTheme.colors.onIncomeContainer,
                                size = 38.dp,
                                iconSize = 18.dp,
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                TypePill(isExpense = isExpense)
                                Text(
                                    text = occurrence.note ?: catName,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = FintechTheme.colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            MoneyText(
                                amountMinor = occurrence.amountMinor,
                                isPrivacyModeEnabled = privacyModeEnabled,
                                showPlusSign = !isExpense,
                                showMinusSign = isExpense,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (isExpense) FintechTheme.colors.expenseRed else FintechTheme.colors.incomeGreen,
                            )
                        }

                        val accountSubtitle = if (isExpense) {
                            if (occurrence.payingAccountId != occurrence.responsibleAccountId) {
                                "$catName · $payingAccName → $respAccName (Adelanto)"
                            } else {
                                "$catName · $respAccName"
                            }
                        } else {
                            "$catName · $payingAccName"
                        }

                        Text(
                            text = accountSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = FintechTheme.colors.textSecondary,
                        )
                        val dateLabel = if (occurrence.reviewAt != null) {
                            "Revisión: ${occurrence.reviewAt.toRecurrenceDateText()} · Programada: ${occurrence.scheduledAt.toRecurrenceDateText()}"
                        } else {
                            "Fecha programada: ${occurrence.scheduledAt.toRecurrenceDateText()}"
                        }
                        Text(
                            text = dateLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = FintechTheme.colors.textPrimary,
                        )

                        HorizontalDivider(color = FintechTheme.colors.outline)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = { onEditBeforeConfirm(occurrence) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp),
                                shape = CircleShape,
                                border = BorderStroke(1.dp, FintechTheme.colors.primary),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = FintechTheme.colors.primary),
                            ) {
                                Text("Revisar")
                            }
                            Button(
                                onClick = { onConfirm(occurrence.id) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp),
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = FintechTheme.colors.primary,
                                    contentColor = FintechTheme.colors.surface,
                                ),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Confirmar")
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            TextButton(
                                onClick = { onPostpone(occurrence) },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text("Posponer", color = FintechTheme.colors.primary)
                            }
                            TextButton(
                                onClick = { onSkip(occurrence.id) },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text("Omitir", color = FintechTheme.colors.textSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RulesListContent(
    rules: List<RecurrenceRuleEntity>,
    selectedStatusFilter: RecurrenceRuleStatus,
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    privacyModeEnabled: Boolean,
    onStatusFilterSelected: (RecurrenceRuleStatus) -> Unit,
    onSelectRule: (RecurrenceRuleEntity) -> Unit,
    onEditRule: (RecurrenceRuleEntity) -> Unit,
    onPauseRule: (String) -> Unit,
    onResumeRule: (String) -> Unit,
    onArchiveRule: (String) -> Unit,
    onRestoreRuleClick: (RecurrenceRuleEntity) -> Unit,
) {
    val filteredRules = rules.filter { it.status == selectedStatusFilter }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(RecurrenceRuleStatus.entries.toTypedArray()) { status ->
                    val count = rules.count { it.status == status }
                    val label = when (status) {
                        RecurrenceRuleStatus.ACTIVE -> "Activas ($count)"
                        RecurrenceRuleStatus.PAUSED -> "Pausadas ($count)"
                        RecurrenceRuleStatus.ARCHIVED -> "Archivadas ($count)"
                        RecurrenceRuleStatus.COMPLETED -> "Finalizadas ($count)"
                    }
                    RecurrenceFilterChip(
                        label = label,
                        selected = selectedStatusFilter == status,
                        onClick = { onStatusFilterSelected(status) },
                    )
                }
            }
        }

        if (filteredRules.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = FintechTheme.colors.surface),
                    border = BorderStroke(1.dp, FintechTheme.colors.outline),
                ) {
                    Text(
                        text = "No hay reglas en este estado. Pulsa + para crear una nueva.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = FintechTheme.colors.textSecondary,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        } else {
            items(filteredRules, key = { it.id }) { rule ->
                RuleCard(
                    rule = rule,
                    accounts = accounts,
                    categories = categories,
                    privacyModeEnabled = privacyModeEnabled,
                    onClick = { onSelectRule(rule) },
                    onEdit = { onEditRule(rule) },
                    onPause = { onPauseRule(rule.id) },
                    onResume = { onResumeRule(rule.id) },
                    onArchive = { onArchiveRule(rule.id) },
                    onRestore = { onRestoreRuleClick(rule) },
                )
            }
        }
    }
}

@Composable
private fun RuleCard(
    rule: RecurrenceRuleEntity,
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    privacyModeEnabled: Boolean,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onArchive: () -> Unit,
    onRestore: () -> Unit,
) {
    val payingAccName = accounts.firstOrNull { it.id == rule.payingAccountId }?.name ?: "Cuenta"
    val respAccName = accounts.firstOrNull { it.id == rule.responsibleAccountId }?.name ?: "Cuenta"
    val cat = categories.firstOrNull { it.id == rule.categoryId }
    val catName = cat?.name ?: "Categoría"
    val catIcon = cat?.icon ?: "category"
    val isExpense = rule.type == TransactionType.EXPENSE

    val freqLabel = rule.frequency.toDisplayLabel(
        intervalCount = rule.intervalCount,
        dayOfWeek = rule.dayOfWeek,
        dayOfMonth = rule.dayOfMonth,
        monthOfYear = rule.monthOfYear,
    )
    val modeLabel = rule.mode.toDisplayLabel()

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = FintechTheme.colors.surface),
        border = BorderStroke(1.dp, FintechTheme.colors.outline),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CategoryAvatar(
                    icon = resolveAppIcon(catIcon),
                    containerColor = if (isExpense) FintechTheme.colors.expenseContainer else FintechTheme.colors.incomeContainer,
                    contentColor = if (isExpense) FintechTheme.colors.onExpenseContainer else FintechTheme.colors.onIncomeContainer,
                    size = 38.dp,
                    iconSize = 18.dp,
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    TypePill(isExpense = isExpense)
                    Text(
                        text = rule.note ?: catName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = FintechTheme.colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                MoneyText(
                    amountMinor = rule.amountMinor,
                    isPrivacyModeEnabled = privacyModeEnabled,
                    showPlusSign = !isExpense,
                    showMinusSign = isExpense,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (isExpense) FintechTheme.colors.expenseRed else FintechTheme.colors.incomeGreen,
                )
            }

            val subtitle = if (isExpense) {
                if (rule.payingAccountId != rule.responsibleAccountId) {
                    "$catName · $payingAccName → $respAccName"
                } else {
                    "$catName · $respAccName"
                }
            } else {
                "$catName · $payingAccName"
            }

            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = FintechTheme.colors.textSecondary)
            Text(text = "$freqLabel · $modeLabel", style = MaterialTheme.typography.bodySmall, color = FintechTheme.colors.textPrimary)
            Text(
                text = "Próxima ejecución: ${rule.nextOccurrenceAt.toRecurrenceDateText()}",
                style = MaterialTheme.typography.bodySmall,
                color = FintechTheme.colors.primary,
            )

            HorizontalDivider(color = FintechTheme.colors.outline)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Editar regla",
                        tint = FintechTheme.colors.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                when (rule.status) {
                    RecurrenceRuleStatus.ACTIVE -> {
                        TextButton(onClick = onPause, modifier = Modifier.heightIn(min = 48.dp)) {
                            Icon(Icons.Default.Pause, contentDescription = null, modifier = Modifier.size(16.dp), tint = FintechTheme.colors.primary)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Pausar", color = FintechTheme.colors.primary)
                        }
                        TextButton(onClick = onArchive, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("Archivar", color = FintechTheme.colors.textSecondary)
                        }
                    }
                    RecurrenceRuleStatus.PAUSED -> {
                        TextButton(onClick = onResume, modifier = Modifier.heightIn(min = 48.dp)) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp), tint = FintechTheme.colors.primary)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Reactivar", color = FintechTheme.colors.primary)
                        }
                        TextButton(onClick = onArchive, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("Archivar", color = FintechTheme.colors.textSecondary)
                        }
                    }
                    RecurrenceRuleStatus.ARCHIVED -> {
                        TextButton(onClick = onRestore, modifier = Modifier.heightIn(min = 48.dp)) {
                            Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp), tint = FintechTheme.colors.primary)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Restaurar", color = FintechTheme.colors.primary)
                        }
                    }
                    RecurrenceRuleStatus.COMPLETED -> {
                        TextButton(onClick = onArchive, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("Archivar", color = FintechTheme.colors.textSecondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TypePill(isExpense: Boolean) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (isExpense) FintechTheme.colors.expenseContainer else FintechTheme.colors.incomeContainer,
        border = BorderStroke(1.dp, if (isExpense) FintechTheme.colors.expenseBorder else FintechTheme.colors.incomeBorder),
    ) {
        Text(
            text = if (isExpense) "− Gasto" else "+ Ingreso",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = if (isExpense) FintechTheme.colors.onExpenseContainer else FintechTheme.colors.onIncomeContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun RuleDetailBottomSheet(
    rule: RecurrenceRuleEntity,
    occurrences: List<RecurrenceOccurrenceEntity>,
    pendingCountForRule: Int,
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    privacyModeEnabled: Boolean,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onArchive: () -> Unit,
    onRestoreClick: () -> Unit,
) {
    val payingAccName = accounts.firstOrNull { it.id == rule.payingAccountId }?.name ?: "Cuenta"
    val respAccName = accounts.firstOrNull { it.id == rule.responsibleAccountId }?.name ?: "Cuenta"
    val catName = categories.firstOrNull { it.id == rule.categoryId }?.name ?: "Categoría"
    val isExpense = rule.type == TransactionType.EXPENSE

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = FintechTheme.colors.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    TypePill(isExpense = isExpense)
                    Text(
                        text = rule.note ?: catName,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = FintechTheme.colors.textPrimary,
                    )
                }
                MoneyText(
                    amountMinor = rule.amountMinor,
                    isPrivacyModeEnabled = privacyModeEnabled,
                    showPlusSign = !isExpense,
                    showMinusSign = isExpense,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (isExpense) FintechTheme.colors.expenseRed else FintechTheme.colors.incomeGreen,
                )
            }

            Surface(
                color = FintechTheme.colors.background,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, FintechTheme.colors.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    DetailRow("Estado", rule.status.toDisplayLabel())
                    DetailRow("Categoría", catName)
                    if (isExpense) {
                        DetailRow("Pagado desde", payingAccName)
                        DetailRow("Gasto de", respAccName)
                    } else {
                        DetailRow("Cuenta destinataria", payingAccName)
                    }
                    DetailRow(
                        "Frecuencia",
                        rule.frequency.toDisplayLabel(
                            intervalCount = rule.intervalCount,
                            dayOfWeek = rule.dayOfWeek,
                            dayOfMonth = rule.dayOfMonth,
                            monthOfYear = rule.monthOfYear,
                        ),
                    )
                    DetailRow("Modo", rule.mode.toDisplayLabel())
                    DetailRow("Próxima ejecución", rule.nextOccurrenceAt.toRecurrenceDateText())
                    DetailRow("Inicio", rule.startAt.toRecurrenceDateText())
                    DetailRow("Fin", rule.endAt?.toRecurrenceDateText() ?: "Sin fin")
                }
            }

            if (pendingCountForRule > 0 && rule.status != RecurrenceRuleStatus.ARCHIVED) {
                Surface(
                    color = FintechTheme.colors.primaryContainer,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = FintechTheme.colors.onPrimaryContainer,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Esta regla tiene $pendingCountForRule ejecuciones pendientes que seguirán disponibles aunque la pauses o archives.",
                            style = MaterialTheme.typography.bodySmall,
                            color = FintechTheme.colors.onPrimaryContainer,
                        )
                    }
                }
            }

            // Acciones principales
            Button(
                onClick = onEdit,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = FintechTheme.colors.primary,
                    contentColor = FintechTheme.colors.surface,
                ),
            ) {
                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Editar regla")
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when (rule.status) {
                    RecurrenceRuleStatus.ACTIVE -> {
                        OutlinedButton(
                            onClick = onPause,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, FintechTheme.colors.primary),
                        ) {
                            Text("Pausar", color = FintechTheme.colors.primary)
                        }
                        OutlinedButton(
                            onClick = onArchive,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, FintechTheme.colors.outline),
                        ) {
                            Text("Archivar", color = FintechTheme.colors.textSecondary)
                        }
                    }
                    RecurrenceRuleStatus.PAUSED -> {
                        OutlinedButton(
                            onClick = onResume,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, FintechTheme.colors.primary),
                        ) {
                            Text("Reactivar", color = FintechTheme.colors.primary)
                        }
                        OutlinedButton(
                            onClick = onArchive,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, FintechTheme.colors.outline),
                        ) {
                            Text("Archivar", color = FintechTheme.colors.textSecondary)
                        }
                    }
                    RecurrenceRuleStatus.ARCHIVED -> {
                        OutlinedButton(
                            onClick = onRestoreClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, FintechTheme.colors.primary),
                        ) {
                            Text("Restaurar regla", color = FintechTheme.colors.primary)
                        }
                    }
                    RecurrenceRuleStatus.COMPLETED -> {
                        OutlinedButton(
                            onClick = onArchive,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, FintechTheme.colors.outline),
                        ) {
                            Text("Archivar", color = FintechTheme.colors.textSecondary)
                        }
                    }
                }
            }

            // Historial de ocurrencias de la regla
            Text(
                text = "Historial de ejecuciones",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = FintechTheme.colors.primary,
            )
            if (occurrences.isEmpty()) {
                Text(
                    text = "Aún no se han generado ejecuciones para esta regla.",
                    style = MaterialTheme.typography.bodySmall,
                    color = FintechTheme.colors.textSecondary,
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    occurrences.take(8).forEach { occ ->
                        Surface(
                            color = FintechTheme.colors.background,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, FintechTheme.colors.outline),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text(
                                        text = occ.scheduledAt.toRecurrenceDateText(),
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                        color = FintechTheme.colors.textPrimary,
                                    )
                                    Text(
                                        text = occ.status.toDisplayLabel(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = when (occ.status) {
                                            OccurrenceStatus.CONFIRMED -> FintechTheme.colors.incomeGreen
                                            OccurrenceStatus.PENDING -> FintechTheme.colors.primary
                                            OccurrenceStatus.SKIPPED -> FintechTheme.colors.textSecondary
                                        },
                                    )
                                }
                                MoneyText(
                                    amountMinor = occ.amountMinor,
                                    isPrivacyModeEnabled = privacyModeEnabled,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = FintechTheme.colors.textPrimary,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = FintechTheme.colors.textSecondary)
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = FintechTheme.colors.textPrimary,
        )
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun IndividualOccurrenceReviewSheet(
    occurrence: RecurrenceOccurrenceEntity,
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onConfirm: (id: String, editedAmount: Long?, editedDate: Long?) -> Unit,
) {
    var amountInput by remember(occurrence.id) {
        mutableStateOf(formatMinorAmountForInput(occurrence.amountMinor))
    }
    var dateInput by remember(occurrence.id) {
        mutableStateOf(occurrence.scheduledAt.toIsoDateString())
    }
    var amountError by remember(occurrence.id) { mutableStateOf<String?>(null) }
    var dateError by remember(occurrence.id) { mutableStateOf<String?>(null) }

    val catName = categories.firstOrNull { it.id == occurrence.categoryId }?.name ?: "Categoría"
    val accName = accounts.firstOrNull { it.id == occurrence.payingAccountId }?.name ?: "Cuenta"

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = FintechTheme.colors.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Revisar ejecución",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = FintechTheme.colors.primary,
            )
            Text(
                text = "${occurrence.note ?: catName} · $accName",
                style = MaterialTheme.typography.bodyMedium,
                color = FintechTheme.colors.textSecondary,
            )

            OutlinedTextField(
                value = amountInput,
                onValueChange = {
                    amountInput = it.filter { ch -> ch.isDigit() || ch == ',' || ch == '.' }
                    amountError = null
                },
                label = { Text("Importe (€)") },
                isError = amountError != null,
                supportingText = amountError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            DatePickerField(
                label = "Fecha de ejecución",
                value = dateInput,
                errorText = dateError,
                onDateSelected = {
                    dateInput = it
                    dateError = null
                },
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                    shape = CircleShape,
                ) {
                    Text("Cancelar", color = FintechTheme.colors.textSecondary)
                }
                Button(
                    onClick = {
                        val parsedAmount = parseInputToMinorAmountOrNull(amountInput)
                        val parsedDate = dateInput.toEpochMillisAtStartOfDayOrNull()
                        if (parsedAmount == null || parsedAmount <= 0L) {
                            amountError = "Importe inválido (máx. 2 decimales)."
                            return@Button
                        }
                        if (parsedDate == null) {
                            dateError = "Selecciona una fecha válida."
                            return@Button
                        }
                        onConfirm(occurrence.id, parsedAmount, parsedDate)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FintechTheme.colors.primary,
                        contentColor = FintechTheme.colors.surface,
                    ),
                ) {
                    Text("Confirmar")
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun PostponeOccurrenceSheet(
    occurrence: RecurrenceOccurrenceEntity,
    onDismiss: () -> Unit,
    onPostpone: (id: String, newReviewAt: Long) -> Unit,
) {
    val zoneId = ZoneId.systemDefault()
    val today = LocalDate.now(zoneId)
    var dateInput by remember(occurrence.id) {
        mutableStateOf(today.plusDays(7).format(DateTimeFormatter.ISO_LOCAL_DATE))
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = FintechTheme.colors.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Posponer recordatorio",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = FintechTheme.colors.primary,
            )
            Text(
                text = "La fecha económica programada (${occurrence.scheduledAt.toRecurrenceDateText()}) no cambiará.",
                style = MaterialTheme.typography.bodySmall,
                color = FintechTheme.colors.textSecondary,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1L to "Mañana", 3L to "+3 días", 7L to "+7 días").forEach { (days, label) ->
                    val targetIso = today.plusDays(days).format(DateTimeFormatter.ISO_LOCAL_DATE)
                    RecurrenceFilterChip(
                        label = label,
                        selected = dateInput == targetIso,
                        onClick = { dateInput = targetIso },
                    )
                }
            }

            DatePickerField(
                label = "Nueva fecha de revisión",
                value = dateInput,
                onDateSelected = { dateInput = it },
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                    shape = CircleShape,
                ) {
                    Text("Cancelar", color = FintechTheme.colors.textSecondary)
                }
                Button(
                    onClick = {
                        val newReviewAt = dateInput.toEpochMillisAtStartOfDayOrNull() ?: System.currentTimeMillis()
                        onPostpone(occurrence.id, newReviewAt)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FintechTheme.colors.primary,
                        contentColor = FintechTheme.colors.surface,
                    ),
                ) {
                    Text("Posponer")
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun ConfirmAllPendingSheet(
    occurrences: List<RecurrenceOccurrenceEntity>,
    categories: List<CategoryEntity>,
    privacyModeEnabled: Boolean,
    onDismiss: () -> Unit,
    onConfirmAll: () -> Unit,
) {
    val netTotalMinor = occurrences.sumOf { occ ->
        if (occ.type == TransactionType.EXPENSE) -occ.amountMinor else occ.amountMinor
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = FintechTheme.colors.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Confirmar ${occurrences.size} pendientes",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = FintechTheme.colors.primary,
            )
            Text(
                text = "Se registrarán todos en una sola operación manteniendo su fecha e importe programados.",
                style = MaterialTheme.typography.bodySmall,
                color = FintechTheme.colors.textSecondary,
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                occurrences.forEach { occ ->
                    val catName = categories.firstOrNull { it.id == occ.categoryId }?.name ?: "Categoría"
                    val isExpense = occ.type == TransactionType.EXPENSE
                    Surface(
                        color = FintechTheme.colors.background,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, FintechTheme.colors.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = occ.note ?: catName,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = FintechTheme.colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = occ.scheduledAt.toRecurrenceDateText(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = FintechTheme.colors.textSecondary,
                                )
                            }
                            MoneyText(
                                amountMinor = occ.amountMinor,
                                isPrivacyModeEnabled = privacyModeEnabled,
                                showPlusSign = !isExpense,
                                showMinusSign = isExpense,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (isExpense) FintechTheme.colors.expenseRed else FintechTheme.colors.incomeGreen,
                            )
                        }
                    }
                }
            }

            Surface(
                color = FintechTheme.colors.primaryContainer,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Impacto neto informativo",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = FintechTheme.colors.onPrimaryContainer,
                    )
                    MoneyText(
                        amountMinor = kotlin.math.abs(netTotalMinor),
                        isPrivacyModeEnabled = privacyModeEnabled,
                        showPlusSign = netTotalMinor > 0L,
                        showMinusSign = netTotalMinor < 0L,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = FintechTheme.colors.onPrimaryContainer,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                    shape = CircleShape,
                ) {
                    Text("Cancelar", color = FintechTheme.colors.textSecondary)
                }
                Button(
                    onClick = onConfirmAll,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FintechTheme.colors.primary,
                        contentColor = FintechTheme.colors.surface,
                    ),
                ) {
                    Text("Confirmar todas")
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun RestoreRuleSheet(
    rule: RecurrenceRuleEntity,
    onDismiss: () -> Unit,
    onRestore: (Long) -> Unit,
) {
    val todayIso = remember { LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE) }
    var startDateInput by remember(rule.id) { mutableStateOf(todayIso) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = FintechTheme.colors.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Restaurar regla",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = FintechTheme.colors.primary,
            )
            Text(
                text = "Elige la nueva fecha de inicio desde la que volverá a programarse. No se generarán periodos pasados.",
                style = MaterialTheme.typography.bodySmall,
                color = FintechTheme.colors.textSecondary,
            )

            DatePickerField(
                label = "Nueva fecha de inicio",
                value = startDateInput,
                onDateSelected = { startDateInput = it },
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                    shape = CircleShape,
                ) {
                    Text("Cancelar", color = FintechTheme.colors.textSecondary)
                }
                Button(
                    onClick = {
                        val startMillis = startDateInput.toEpochMillisAtStartOfDayOrNull()
                            ?: System.currentTimeMillis()
                        onRestore(startMillis)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FintechTheme.colors.primary,
                        contentColor = FintechTheme.colors.surface,
                    ),
                ) {
                    Text("Restaurar")
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
