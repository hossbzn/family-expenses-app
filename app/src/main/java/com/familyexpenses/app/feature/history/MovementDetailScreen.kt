package com.familyexpenses.app.feature.history

import com.familyexpenses.app.ui.theme.FintechTheme
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.familyexpenses.app.core.model.TransferType
import com.familyexpenses.app.core.ui.MoneyText
import com.familyexpenses.app.core.ui.resolveAppIcon
import com.familyexpenses.app.data.local.entity.AccountEntity
import com.familyexpenses.app.domain.model.MovementKind
import kotlinx.coroutines.flow.collectLatest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MovementDetailRoute(
    onNavigateBack: () -> Unit,
    viewModel: MovementDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.uiEvents.collectLatest { event ->
            when (event) {
                MovementDetailEvent.Saved, MovementDetailEvent.Deleted -> onNavigateBack()
            }
        }
    }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let { snackbarHostState.showSnackbar(it) }
    }

    MovementDetailScreen(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onNavigateBack = onNavigateBack,
        onTogglePrivacyMode = viewModel::onTogglePrivacyMode,
        onAmountChanged = viewModel::onAmountChanged,
        onPayingAccountSelected = viewModel::onPayingAccountSelected,
        onResponsibleAccountSelected = viewModel::onResponsibleAccountSelected,
        onTransferTypeSelected = viewModel::onTransferTypeSelected,
        onCategorySelected = viewModel::onCategorySelected,
        onNoteChanged = viewModel::onNoteChanged,
        onDateSelected = viewModel::onDateSelected,
        onSave = viewModel::saveChanges,
        onDeleteClick = viewModel::onDeleteClicked,
        onDismissDeleteDialog = viewModel::onDismissDeleteDialog,
        onConfirmDelete = viewModel::onConfirmDelete,
    )
}

@Composable
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
fun MovementDetailScreen(
    uiState: MovementDetailUiState,
    snackbarHostState: SnackbarHostState,
    onNavigateBack: () -> Unit,
    onTogglePrivacyMode: () -> Unit = {},
    onAmountChanged: (String) -> Unit,
    onPayingAccountSelected: (String) -> Unit,
    onResponsibleAccountSelected: (String) -> Unit,
    onTransferTypeSelected: (TransferType) -> Unit,
    onCategorySelected: (String) -> Unit,
    onNoteChanged: (String) -> Unit,
    onDateSelected: (Long) -> Unit,
    onSave: () -> Unit,
    onDeleteClick: () -> Unit,
    onDismissDeleteDialog: () -> Unit,
    onConfirmDelete: () -> Unit,
) {
    val scrollState = rememberScrollState()
    val haptics = LocalHapticFeedback.current
    var showDatePicker by remember { mutableStateOf(false) }

    val title = when (uiState.kind) {
        MovementKind.EXPENSE -> "Detalle de gasto"
        MovementKind.INCOME -> "Detalle de ingreso"
        MovementKind.NORMAL_TRANSFER -> "Detalle de transferencia"
        MovementKind.REIMBURSEMENT -> "Detalle de devolución"
    }

    Scaffold(
        containerColor = FintechTheme.colors.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                        )
                    }
                },
                actions = {
                    if (!uiState.isLoading && !uiState.notFound) {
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
                                tint = FintechTheme.colors.primary,
                            )
                        }
                        IconButton(onClick = onDeleteClick) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Eliminar movimiento",
                                tint = FintechTheme.colors.expenseRed,
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = FintechTheme.colors.background,
                    titleContentColor = FintechTheme.colors.textPrimary,
                    navigationIconContentColor = FintechTheme.colors.textPrimary,
                ),
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (!uiState.isLoading && !uiState.notFound) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = FintechTheme.colors.surface,
                    shadowElevation = 0.dp,
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        HorizontalDivider(color = FintechTheme.colors.divider)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .imePadding()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                        ) {
                            Button(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSave()
                                },
                                enabled = uiState.isSaveEnabled,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp),
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = FintechTheme.colors.primary,
                                    contentColor = FintechTheme.colors.onPrimary,
                                    disabledContainerColor = FintechTheme.colors.surfaceElevated,
                                    disabledContentColor = FintechTheme.colors.textSecondary,
                                ),
                            ) {
                                Text(
                                    text = if (uiState.isSaving) "Guardando..." else "Guardar cambios",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                )
                            }
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        when {
            uiState.isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = FintechTheme.colors.primary)
                }
            }
            uiState.notFound -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "No se encontró el movimiento.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = FintechTheme.colors.textSecondary,
                    )
                }
            }
            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(scrollState)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // 1. Importe y cuentas
                    Surface(
                        color = FintechTheme.colors.surface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, FintechTheme.colors.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            if (uiState.privacyModeEnabled) {
                                Surface(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onTogglePrivacyMode()
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = FintechTheme.colors.surfaceElevated,
                                    border = BorderStroke(1.dp, FintechTheme.colors.outline),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 56.dp),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = "Importe",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = FintechTheme.colors.textSecondary,
                                            )
                                            MoneyText(
                                                amountMinor = uiState.amountMinor,
                                                isPrivacyModeEnabled = true,
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontWeight = FontWeight.SemiBold,
                                                ),
                                                color = FintechTheme.colors.textPrimary,
                                            )
                                        }
                                        Text(
                                            text = "Mostrar",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = FontWeight.SemiBold,
                                            ),
                                            color = FintechTheme.colors.primary,
                                        )
                                    }
                                }
                            } else {
                                OutlinedTextField(
                                    value = uiState.amountInput,
                                    onValueChange = onAmountChanged,
                                    label = { Text("Importe (€)") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }

                            when (uiState.kind) {
                                MovementKind.EXPENSE -> {
                                    AccountSelectionRow(
                                        label = "Pagado desde",
                                        accounts = uiState.accounts,
                                        selectedId = uiState.payingAccountId,
                                        onSelected = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onPayingAccountSelected(it)
                                        },
                                    )
                                    AccountSelectionRow(
                                        label = "Gasto de",
                                        accounts = uiState.accounts,
                                        selectedId = uiState.responsibleAccountId,
                                        onSelected = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onResponsibleAccountSelected(it)
                                        },
                                    )
                                    if (uiState.isAdvance) {
                                        Surface(
                                            color = FintechTheme.colors.primaryContainer,
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, FintechTheme.colors.outline),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Text(
                                                text = "Este gasto genera un adelanto automático entre cuentas.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = FintechTheme.colors.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            )
                                        }
                                    }
                                }
                                MovementKind.INCOME -> {
                                    AccountSelectionRow(
                                        label = "Ingresar en",
                                        accounts = uiState.accounts,
                                        selectedId = uiState.payingAccountId,
                                        onSelected = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onPayingAccountSelected(it)
                                        },
                                    )
                                }
                                MovementKind.NORMAL_TRANSFER, MovementKind.REIMBURSEMENT -> {
                                    Text(
                                        text = "Tipo de operación",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = FintechTheme.colors.textSecondary,
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        TypeOptionChip(
                                            label = "Transferencia normal",
                                            isSelected = uiState.transferType == TransferType.NORMAL,
                                            modifier = Modifier.weight(1f),
                                            onClick = {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onTransferTypeSelected(TransferType.NORMAL)
                                            },
                                        )
                                        TypeOptionChip(
                                            label = "Devolución",
                                            isSelected = uiState.transferType == TransferType.REIMBURSEMENT,
                                            modifier = Modifier.weight(1f),
                                            onClick = {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onTransferTypeSelected(TransferType.REIMBURSEMENT)
                                            },
                                        )
                                    }
                                    AccountSelectionRow(
                                        label = "Desde",
                                        accounts = uiState.accounts,
                                        selectedId = uiState.payingAccountId,
                                        onSelected = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onPayingAccountSelected(it)
                                        },
                                    )
                                    AccountSelectionRow(
                                        label = "Hacia",
                                        accounts = uiState.accounts,
                                        selectedId = uiState.responsibleAccountId,
                                        onSelected = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onResponsibleAccountSelected(it)
                                        },
                                    )
                                }
                            }
                        }
                    }

                    // 2. Categoría
                    if (uiState.categories.isNotEmpty()) {
                        Surface(
                            color = FintechTheme.colors.surface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, FintechTheme.colors.outline),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = "Categoría",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = FintechTheme.colors.textSecondary,
                                )
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    uiState.categories.forEach { category ->
                                        val isSelected = category.id == uiState.categoryId
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onCategorySelected(category.id)
                                            },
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
                                                containerColor = FintechTheme.colors.background,
                                                labelColor = FintechTheme.colors.textPrimary,
                                                iconColor = FintechTheme.colors.textSecondary,
                                                selectedContainerColor = FintechTheme.colors.primary,
                                                selectedLabelColor = FintechTheme.colors.onPrimary,
                                                selectedLeadingIconColor = FintechTheme.colors.onPrimary,
                                            ),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3. Nota y fecha
                    Surface(
                        color = FintechTheme.colors.surface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, FintechTheme.colors.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            OutlinedTextField(
                                value = uiState.noteInput,
                                onValueChange = onNoteChanged,
                                label = { Text("Nota o descripción (opcional)") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )

                            val formattedDate = remember(uiState.occurredAt) {
                                val sdf = SimpleDateFormat("EEEE, d 'de' MMMM yyyy", Locale("es", "ES"))
                                sdf.format(Date(uiState.occurredAt)).replaceFirstChar { it.uppercase() }
                            }

                            OutlinedButton(
                                onClick = { showDatePicker = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, FintechTheme.colors.outline),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = FintechTheme.colors.textPrimary,
                                ),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CalendarMonth,
                                    contentDescription = "Cambiar fecha",
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(text = formattedDate)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }

    if (uiState.showDeleteDialog) {
        AlertDialog(
            onDismissRequest = onDismissDeleteDialog,
            containerColor = FintechTheme.colors.surface,
            title = { Text("¿Eliminar movimiento?") },
            text = { Text("Se eliminará de forma permanente y se recalcularán los saldos y adelantos.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onConfirmDelete()
                    },
                ) {
                    Text("Eliminar", color = FintechTheme.colors.expenseRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDeleteDialog) {
                    Text("Cancelar")
                }
            },
        )
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = uiState.occurredAt)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { onDateSelected(it) }
                        showDatePicker = false
                    },
                ) {
                    Text("Aceptar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancelar")
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun AccountSelectionRow(
    label: String,
    accounts: List<AccountEntity>,
    selectedId: String,
    onSelected: (String) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = FintechTheme.colors.textSecondary,
            modifier = Modifier.width(105.dp),
        )
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            accounts.forEach { account ->
                val isSelected = account.id == selectedId
                Surface(
                    onClick = { onSelected(account.id) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(50),
                    color = if (isSelected) FintechTheme.colors.primary else FintechTheme.colors.background,
                    border = BorderStroke(1.dp, if (isSelected) FintechTheme.colors.primary else FintechTheme.colors.outline),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = account.name,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            ),
                            color = if (isSelected) FintechTheme.colors.onPrimary else FintechTheme.colors.textPrimary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TypeOptionChip(
    label: String,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(50),
        color = if (isSelected) FintechTheme.colors.primary else FintechTheme.colors.background,
        border = BorderStroke(1.dp, if (isSelected) FintechTheme.colors.primary else FintechTheme.colors.outline),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                ),
                color = if (isSelected) FintechTheme.colors.onPrimary else FintechTheme.colors.textPrimary,
            )
        }
    }
}
