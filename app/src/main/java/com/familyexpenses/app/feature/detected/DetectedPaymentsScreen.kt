package com.familyexpenses.app.feature.detected

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.familyexpenses.app.core.model.PaymentNotificationSource
import com.familyexpenses.app.core.notification.NotificationAccessHelper
import com.familyexpenses.app.core.ui.CategoryAvatar
import com.familyexpenses.app.core.ui.MoneyText
import com.familyexpenses.app.core.ui.resolveAppIcon
import com.familyexpenses.app.data.local.entity.AccountEntity
import com.familyexpenses.app.data.local.entity.CategoryEntity
import com.familyexpenses.app.ui.theme.FintechTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.collectLatest

@Composable
fun DetectedPaymentsRoute(
    onBack: () -> Unit,
    viewModel: DetectedPaymentsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasNotificationAccess by remember {
        mutableStateOf(NotificationAccessHelper.isNotificationAccessGranted(context))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotificationAccess = NotificationAccessHelper.isNotificationAccessGranted(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.uiEvents.collectLatest { event ->
            when (event) {
                is DetectedPaymentsEvent.Message -> snackbarHostState.showSnackbar(event.text)
            }
        }
    }

    DetectedPaymentsScreen(
        uiState = uiState,
        hasNotificationAccess = hasNotificationAccess,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onOpenNotificationAccess = { NotificationAccessHelper.openNotificationAccessSettings(context) },
        onConfirmQuick = viewModel::confirmQuick,
        onOpenReview = viewModel::openReview,
        onDismissPayment = viewModel::dismissPayment,
        onDismissAll = viewModel::dismissAll,
        onDetectionEnabledChanged = viewModel::setDetectionEnabled,
        onSourceEnabledChanged = viewModel::setSourceEnabled,
        onSourceDefaultAccountSelected = viewModel::setSourceDefaultAccount,
        onRunSampleDetection = viewModel::runSampleDetection,
        onDismissReview = viewModel::dismissReview,
        onReviewAmountChanged = viewModel::onReviewAmountChanged,
        onReviewPayingSelected = viewModel::onReviewPayingAccountSelected,
        onReviewResponsibleSelected = viewModel::onReviewResponsibleAccountSelected,
        onReviewCategorySelected = viewModel::onReviewCategorySelected,
        onReviewNoteChanged = viewModel::onReviewNoteChanged,
        onConfirmReview = viewModel::confirmReview,
        onCardPayingAccountChanged = viewModel::onCardPayingAccountChanged,
        onCardResponsibleAccountChanged = viewModel::onCardResponsibleAccountChanged,
        onCardCategoryChanged = viewModel::onCardCategoryChanged,
    )
}

@Composable
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
fun DetectedPaymentsScreen(
    uiState: DetectedPaymentsUiState,
    hasNotificationAccess: Boolean,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onConfirmQuick: (DetectedPaymentItemUiModel) -> Unit,
    onOpenReview: (DetectedPaymentItemUiModel) -> Unit,
    onDismissPayment: (String) -> Unit,
    onDismissAll: () -> Unit,
    onDetectionEnabledChanged: (Boolean) -> Unit,
    onSourceEnabledChanged: (PaymentNotificationSource, Boolean) -> Unit,
    onSourceDefaultAccountSelected: (PaymentNotificationSource, String) -> Unit,
    onRunSampleDetection: (PaymentNotificationSource) -> Unit,
    onDismissReview: () -> Unit,
    onReviewAmountChanged: (String) -> Unit,
    onReviewPayingSelected: (String) -> Unit,
    onReviewResponsibleSelected: (String) -> Unit,
    onReviewCategorySelected: (String) -> Unit,
    onReviewNoteChanged: (String) -> Unit,
    onConfirmReview: () -> Unit,
    onCardPayingAccountChanged: (String, String) -> Unit = { _, _ -> },
    onCardResponsibleAccountChanged: (String, String) -> Unit = { _, _ -> },
    onCardCategoryChanged: (String, String) -> Unit = { _, _ -> },
) {
    val colors = FintechTheme.colors
    val haptics = LocalHapticFeedback.current
    var selectedTab by remember { mutableIntStateOf(0) }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Pagos detectados",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                        )
                    }
                },
                actions = {
                    if (selectedTab == 0 && uiState.pendingItems.isNotEmpty()) {
                        TextButton(onClick = onDismissAll) {
                            Text("Descartar todo", color = colors.textSecondary)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.background,
                    titleContentColor = colors.textPrimary,
                    navigationIconContentColor = colors.textPrimary,
                ),
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = colors.background,
                contentColor = colors.primary,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = colors.primary,
                    )
                },
                divider = { HorizontalDivider(color = colors.divider) },
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        Text(
                            text = "Pendientes (${uiState.pendingItems.size})",
                            fontWeight = FontWeight.SemiBold,
                        )
                    },
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = {
                        Text(
                            text = "Configuración",
                            fontWeight = FontWeight.SemiBold,
                        )
                    },
                )
            }

            if (selectedTab == 0) {
                if (uiState.pendingItems.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            color = colors.surface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, colors.outline),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.NotificationsActive,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(32.dp),
                                )
                                Text(
                                    text = "Sin pagos pendientes de revisar",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = colors.textPrimary,
                                )
                                Text(
                                    text = "Cuando pagues con Curve, Samsung Pay, Google Wallet o Crypto.com, " +
                                        "el pago aparecerá aquí para confirmarlo en un toque.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                )
                                Button(
                                    onClick = { selectedTab = 1 },
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.primary,
                                        contentColor = colors.onPrimary,
                                    ),
                                ) {
                                    Text("Configurar o probar detector")
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(uiState.pendingItems, key = { it.id }) { item ->
                            DetectedPaymentCard(
                                item = item,
                                accounts = uiState.accounts,
                                expenseCategories = uiState.expenseCategories,
                                privacyModeEnabled = uiState.privacyModeEnabled,
                                isBusy = uiState.isBusy,
                                onPayingAccountChanged = { accountId ->
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onCardPayingAccountChanged(item.id, accountId)
                                },
                                onResponsibleAccountChanged = { accountId ->
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onCardResponsibleAccountChanged(item.id, accountId)
                                },
                                onCategoryChanged = { categoryId ->
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onCardCategoryChanged(item.id, categoryId)
                                },
                                onConfirmClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onConfirmQuick(item)
                                },
                                onReviewClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onOpenReview(item)
                                },
                                onDismissClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onDismissPayment(item.id)
                                },
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Permiso Android NotificationListenerService
                    item {
                        Surface(
                            color = if (hasNotificationAccess) colors.incomeContainer else colors.expenseContainer,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(
                                1.dp,
                                if (hasNotificationAccess) colors.incomeBorder else colors.expenseBorder,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = if (hasNotificationAccess) {
                                            Icons.Default.NotificationsActive
                                        } else {
                                            Icons.Default.NotificationsOff
                                        },
                                        contentDescription = null,
                                        tint = if (hasNotificationAccess) colors.onIncomeContainer else colors.onExpenseContainer,
                                    )
                                    Text(
                                        text = if (hasNotificationAccess) {
                                            "Acceso a notificaciones concedido"
                                        } else {
                                            "Falta acceso a notificaciones de Android"
                                        },
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (hasNotificationAccess) colors.onIncomeContainer else colors.onExpenseContainer,
                                    )
                                }
                                Text(
                                    text = if (hasNotificationAccess) {
                                        "Todo se procesa 100 % en tu móvil, sin nube ni permisos de red."
                                    } else {
                                        "Si el interruptor aparece bloqueado en Android 14/15: ve a Info de la app → menú ⋮ → Permitir ajustes restringidos."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (hasNotificationAccess) colors.onIncomeContainer else colors.onExpenseContainer,
                                )
                                OutlinedButton(
                                    onClick = onOpenNotificationAccess,
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(
                                        1.dp,
                                        if (hasNotificationAccess) colors.incomeBorder else colors.expenseBorder,
                                    ),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = if (hasNotificationAccess) colors.onIncomeContainer else colors.onExpenseContainer,
                                    ),
                                ) {
                                    Text(
                                        text = if (hasNotificationAccess) "Gestionar permiso" else "Abrir acceso a notificaciones",
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                    }

                    // Interruptor maestro
                    item {
                        Surface(
                            color = colors.surface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, colors.outline),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Detección automática en bandeja",
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.textPrimary,
                                    )
                                    Text(
                                        text = "Captura pagos de las apps activadas abajo (antiduplicados de 2 min)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary,
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Switch(
                                    checked = uiState.isDetectionEnabled,
                                    onCheckedChange = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onDetectionEnabledChanged(it)
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = colors.onPrimary,
                                        checkedTrackColor = colors.primary,
                                    ),
                                )
                            }
                        }
                    }

                    item {
                        Text(
                            text = "Apps y cuenta pagadora por defecto",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }

                    items(uiState.sourceSettings, key = { it.source.name }) { setting ->
                        SourceSettingCard(
                            setting = setting,
                            accounts = uiState.accounts,
                            onToggleEnabled = { enabled ->
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSourceEnabledChanged(setting.source, enabled)
                            },
                            onSelectDefaultAccount = { accountId ->
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSourceDefaultAccountSelected(setting.source, accountId)
                            },
                        )
                    }

                    // Probar detector
                    item {
                        Surface(
                            color = colors.surface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, colors.outline),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Science,
                                        contentDescription = null,
                                        tint = colors.primary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Text(
                                        text = "Probar detector sin esperar a pagar",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = colors.textPrimary,
                                    )
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    PaymentNotificationSource.entries.forEach { source ->
                                        OutlinedButton(
                                            onClick = {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onRunSampleDetection(source)
                                            },
                                            shape = RoundedCornerShape(50),
                                            border = BorderStroke(1.dp, colors.outline),
                                        ) {
                                            Text(source.displayName)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val review = uiState.reviewSheet
    if (review != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onDismissReview,
            sheetState = sheetState,
            containerColor = colors.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Revisar pago (${review.sourceAppName})",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                )

                if (!uiState.privacyModeEnabled && review.rawPreview.isNotBlank()) {
                    Text(
                        text = review.rawPreview,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                OutlinedTextField(
                    value = review.amountInput,
                    onValueChange = onReviewAmountChanged,
                    label = { Text("Importe (€)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = review.noteInput,
                    onValueChange = onReviewNoteChanged,
                    label = { Text("Comercio / nota") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                ReviewAccountSelector(
                    label = "Pagado desde",
                    accounts = uiState.accounts,
                    selectedId = review.payingAccountId,
                    onSelected = onReviewPayingSelected,
                )

                ReviewAccountSelector(
                    label = "Gasto de",
                    accounts = uiState.accounts,
                    selectedId = review.responsibleAccountId,
                    onSelected = onReviewResponsibleSelected,
                )

                Text(
                    text = "Categoría",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textSecondary,
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    uiState.expenseCategories.forEach { category ->
                        val selected = category.id == review.categoryId
                        FilterChip(
                            selected = selected,
                            onClick = { onReviewCategorySelected(category.id) },
                            shape = RoundedCornerShape(50),
                            leadingIcon = {
                                Icon(
                                    imageVector = resolveAppIcon(category.icon),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            label = { Text(category.name) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = colors.background,
                                labelColor = colors.textPrimary,
                                iconColor = colors.textSecondary,
                                selectedContainerColor = colors.primary,
                                selectedLabelColor = colors.onPrimary,
                                selectedLeadingIconColor = colors.onPrimary,
                            ),
                        )
                    }
                }

                Button(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onConfirmReview()
                    },
                    enabled = !uiState.isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primary,
                        contentColor = colors.onPrimary,
                    ),
                ) {
                    Text(
                        text = if (uiState.isBusy) "Guardando..." else "Confirmar gasto",
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun DetectedPaymentCard(
    item: DetectedPaymentItemUiModel,
    accounts: List<AccountEntity>,
    expenseCategories: List<CategoryEntity>,
    privacyModeEnabled: Boolean,
    isBusy: Boolean,
    onPayingAccountChanged: (String) -> Unit,
    onResponsibleAccountChanged: (String) -> Unit,
    onCategoryChanged: (String) -> Unit,
    onConfirmClick: () -> Unit,
    onReviewClick: () -> Unit,
    onDismissClick: () -> Unit,
) {
    val colors = FintechTheme.colors
    var categoryExpanded by remember(item.id) { mutableStateOf(false) }
    val formattedDate = remember(item.detectedAt) {
        SimpleDateFormat("d MMM · HH:mm", Locale("es", "ES")).format(Date(item.detectedAt))
    }
    val orderedCategories = remember(expenseCategories) {
        expenseCategories.sortedWith(
            compareByDescending<CategoryEntity> { it.isFavorite }
                .thenBy { it.favoritePosition ?: Int.MAX_VALUE }
                .thenBy { it.orderIndex }
                .thenBy { it.name },
        )
    }

    val originLabel = when (item.suggestionOrigin) {
        DetectedSuggestionOrigin.MERCHANT_HISTORY -> "Habitual"
        DetectedSuggestionOrigin.LAST_DETECTED -> "Último pago"
        DetectedSuggestionOrigin.DEFAULT -> "Por defecto"
    }
    val originContainerColor = when (item.suggestionOrigin) {
        DetectedSuggestionOrigin.MERCHANT_HISTORY -> colors.incomeContainer
        DetectedSuggestionOrigin.LAST_DETECTED -> colors.primaryContainer
        DetectedSuggestionOrigin.DEFAULT -> colors.surfaceElevated
    }
    val originContentColor = when (item.suggestionOrigin) {
        DetectedSuggestionOrigin.MERCHANT_HISTORY -> colors.onIncomeContainer
        DetectedSuggestionOrigin.LAST_DETECTED -> colors.onPrimaryContainer
        DetectedSuggestionOrigin.DEFAULT -> colors.textSecondary
    }

    fun nextAccountId(currentId: String): String? {
        if (accounts.size <= 1) return null
        val currentIdx = accounts.indexOfFirst { it.id == currentId }
        val nextIdx = if (currentIdx < 0) 0 else (currentIdx + 1) % accounts.size
        return accounts[nextIdx].id
    }

    Surface(
        color = colors.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, colors.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Cabecera: app fuente + origen de sugerencia + fecha/hora
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colors.primaryContainer,
                    ) {
                        Text(
                            text = item.sourceAppName,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = originContainerColor,
                    ) {
                        Text(
                            text = originLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = originContentColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
                Text(
                    text = formattedDate,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                )
            }

            // Fila principal: icono categoría + comercio + importe
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CategoryAvatar(
                    icon = resolveAppIcon(item.suggestedCategoryIcon),
                    containerColor = colors.expenseContainer,
                    contentColor = colors.onExpenseContainer,
                    size = 40.dp,
                    iconSize = 20.dp,
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = item.merchant,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                MoneyText(
                    amountMinor = item.amountMinor,
                    isPrivacyModeEnabled = privacyModeEnabled,
                    showMinusSign = true,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.expenseRed,
                )
            }

            // Vista previa de la notificación original (oculta en Modo de Privacidad)
            if (!privacyModeEnabled && item.rawPreview.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.surfaceElevated,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = item.rawPreview,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    )
                }
            }

            // Bloque contable interactivo (1 toque para alternar cuenta)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                InlineAccountTogglePill(
                    label = "Pagado desde",
                    accountName = item.defaultPayingAccountName,
                    canToggle = !isBusy && accounts.size > 1,
                    onClick = {
                        nextAccountId(item.defaultPayingAccountId)?.let(onPayingAccountChanged)
                    },
                    modifier = Modifier.weight(1f),
                )
                InlineAccountTogglePill(
                    label = "Gasto de",
                    accountName = item.defaultResponsibleAccountName,
                    canToggle = !isBusy && accounts.size > 1,
                    onClick = {
                        nextAccountId(item.defaultResponsibleAccountId)?.let(onResponsibleAccountChanged)
                    },
                    modifier = Modifier.weight(1f),
                )
            }

            if (item.isAdvance) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.primaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Adelanto: ${item.defaultPayingAccountName} → ${item.defaultResponsibleAccountName}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }

            // Selector rápido de categoría inline
            Surface(
                onClick = { categoryExpanded = !categoryExpanded },
                enabled = !isBusy && orderedCategories.isNotEmpty(),
                shape = RoundedCornerShape(12.dp),
                color = colors.surfaceElevated,
                border = BorderStroke(1.dp, if (categoryExpanded) colors.primary else colors.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = "Categoría",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary,
                        )
                        Icon(
                            imageVector = resolveAppIcon(item.suggestedCategoryIcon),
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = item.suggestedCategoryName,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(
                        imageVector = if (categoryExpanded) {
                            Icons.Default.KeyboardArrowUp
                        } else {
                            Icons.Default.KeyboardArrowDown
                        },
                        contentDescription = if (categoryExpanded) "Ocultar categorías" else "Cambiar categoría",
                        tint = colors.textSecondary,
                    )
                }
            }

            AnimatedVisibility(visible = categoryExpanded) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    orderedCategories.forEach { category ->
                        val selected = category.id == item.suggestedCategoryId
                        FilterChip(
                            selected = selected,
                            onClick = {
                                onCategoryChanged(category.id)
                                categoryExpanded = false
                            },
                            shape = CircleShape,
                            leadingIcon = {
                                Icon(
                                    imageVector = resolveAppIcon(category.icon),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            label = { Text(category.name) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = colors.background,
                                labelColor = colors.textPrimary,
                                iconColor = colors.textSecondary,
                                selectedContainerColor = colors.primary,
                                selectedLabelColor = colors.onPrimary,
                                selectedLeadingIconColor = colors.onPrimary,
                            ),
                        )
                    }
                }
            }

            // Acciones rápidas
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onConfirmClick,
                    enabled = !isBusy,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primary,
                        contentColor = colors.onPrimary,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Confirmar", maxLines = 1)
                }

                OutlinedButton(
                    onClick = onReviewClick,
                    enabled = !isBusy,
                    modifier = Modifier.heightIn(min = 48.dp),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, colors.outline),
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Revisar", maxLines = 1)
                }

                IconButton(
                    onClick = onDismissClick,
                    enabled = !isBusy,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Descartar",
                        tint = colors.textSecondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun InlineAccountTogglePill(
    label: String,
    accountName: String,
    canToggle: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FintechTheme.colors
    Surface(
        onClick = onClick,
        enabled = canToggle,
        shape = RoundedCornerShape(12.dp),
        color = colors.surfaceElevated,
        border = BorderStroke(1.dp, colors.outline),
        modifier = modifier.heightIn(min = 48.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                )
                Text(
                    text = accountName,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (canToggle) {
                Icon(
                    imageVector = Icons.Default.SwapHoriz,
                    contentDescription = "Cambiar $label",
                    tint = colors.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun SourceSettingCard(
    setting: PaymentSourceSettingUiModel,
    accounts: List<AccountEntity>,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectDefaultAccount: (String) -> Unit,
) {
    val colors = FintechTheme.colors
    Surface(
        color = colors.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, colors.outline),
        modifier = Modifier.fillMaxWidth(),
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
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = setting.source.displayName,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                )
                Switch(
                    checked = setting.enabled,
                    onCheckedChange = onToggleEnabled,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colors.onPrimary,
                        checkedTrackColor = colors.primary,
                    ),
                )
            }

            if (setting.enabled && accounts.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    accounts.forEach { account ->
                        val selected = account.id == setting.defaultAccountId
                        Surface(
                            onClick = { onSelectDefaultAccount(account.id) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 40.dp),
                            shape = RoundedCornerShape(50),
                            color = if (selected) colors.primary else colors.background,
                            border = BorderStroke(1.dp, if (selected) colors.primary else colors.outline),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = account.name,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    ),
                                    color = if (selected) colors.onPrimary else colors.textPrimary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReviewAccountSelector(
    label: String,
    accounts: List<AccountEntity>,
    selectedId: String,
    onSelected: (String) -> Unit,
) {
    val colors = FintechTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = colors.textSecondary,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            accounts.forEach { account ->
                val selected = account.id == selectedId
                Surface(
                    onClick = { onSelected(account.id) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 42.dp),
                    shape = RoundedCornerShape(50),
                    color = if (selected) colors.primary else colors.background,
                    border = BorderStroke(1.dp, if (selected) colors.primary else colors.outline),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = account.name,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            ),
                            color = if (selected) colors.onPrimary else colors.textPrimary,
                        )
                    }
                }
            }
        }
    }
}
