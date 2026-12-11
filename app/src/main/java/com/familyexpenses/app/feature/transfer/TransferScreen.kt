package com.familyexpenses.app.feature.transfer

import com.familyexpenses.app.ui.theme.FintechTheme
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.familyexpenses.app.core.model.TransferType
import com.familyexpenses.app.core.ui.MoneyText
import com.familyexpenses.app.data.local.entity.AccountEntity
import com.familyexpenses.app.feature.expense.FoldedDetailsSection
import com.familyexpenses.app.feature.expense.NumericKeypad
import kotlinx.coroutines.flow.collectLatest

@Composable
fun TransferRoute(
    onNavigateBack: () -> Unit,
    onTransferSaved: (transferId: String) -> Unit,
    viewModel: TransferViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    BackHandler {
        viewModel.onBackClicked()
    }

    LaunchedEffect(viewModel) {
        viewModel.uiEvents.collectLatest { event ->
            when (event) {
                is TransferEvent.Saved -> onTransferSaved(event.transferId)
                is TransferEvent.NavigateBack -> onNavigateBack()
            }
        }
    }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    TransferScreen(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onTypeSelected = viewModel::onTypeSelected,
        onSourceAccountSelected = viewModel::onSourceAccountSelected,
        onSwapAccounts = viewModel::onSwapAccounts,
        onDigit = viewModel::onDigit,
        onComma = viewModel::onComma,
        onClear = viewModel::onClear,
        onBackspace = viewModel::onBackspace,
        onNoteChanged = viewModel::onNoteChanged,
        onDateSelected = viewModel::onDateSelected,
        onToggleDetails = viewModel::onToggleDetails,
        onBackClicked = viewModel::onBackClicked,
        onConfirmDiscard = viewModel::onConfirmDiscard,
        onDismissDiscardDialog = viewModel::onDismissDiscardDialog,
        onSave = viewModel::saveTransfer,
    )
}

@Composable
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
fun TransferScreen(
    uiState: TransferUiState,
    snackbarHostState: SnackbarHostState,
    onTypeSelected: (TransferType) -> Unit,
    onSourceAccountSelected: (String) -> Unit,
    onSwapAccounts: () -> Unit,
    onDigit: (Char) -> Unit,
    onComma: () -> Unit,
    onClear: () -> Unit,
    onBackspace: () -> Unit,
    onNoteChanged: (String) -> Unit,
    onDateSelected: (Long) -> Unit,
    onToggleDetails: () -> Unit,
    onBackClicked: () -> Unit,
    onConfirmDiscard: () -> Unit,
    onDismissDiscardDialog: () -> Unit,
    onSave: () -> Unit,
) {
    val scrollState = rememberScrollState()
    val haptics = LocalHapticFeedback.current
    var showDatePicker by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = FintechTheme.colors.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Transferir",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClicked) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                        )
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
                        val buttonLabel = when {
                            uiState.isSaving -> "Guardando..."
                            uiState.selectedType == TransferType.REIMBURSEMENT -> "Confirmar devolución"
                            uiState.selectedType == TransferType.NORMAL -> "Confirmar transferencia"
                            else -> "Selecciona un tipo para continuar"
                        }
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
                                text = buttonLabel,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            )
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // 1. Selección obligatoria y explícita de tipo
            Text(
                text = "Tipo de operación (obligatorio)",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                color = FintechTheme.colors.textSecondary,
            )

            TransferTypeOptionCard(
                title = "Transferencia normal",
                isSelected = uiState.selectedType == TransferType.NORMAL,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onTypeSelected(TransferType.NORMAL)
                },
                subtitleContent = { subtitleColor ->
                    Text(
                        text = "Mueve saldo entre cuentas sin modificar adelantos",
                        style = MaterialTheme.typography.bodySmall,
                        color = subtitleColor,
                    )
                },
            )

            TransferTypeOptionCard(
                title = "Devolución de adelanto",
                isSelected = uiState.selectedType == TransferType.REIMBURSEMENT,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onTypeSelected(TransferType.REIMBURSEMENT)
                },
                subtitleContent = { subtitleColor ->
                    if (uiState.pendingDebtMinor > 0L) {
                        FlowRow(
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = "Deuda pendiente: ",
                                style = MaterialTheme.typography.bodySmall,
                                color = subtitleColor,
                            )
                            MoneyText(
                                amountMinor = uiState.pendingDebtMinor,
                                isPrivacyModeEnabled = uiState.privacyModeEnabled,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = subtitleColor,
                            )
                            Text(
                                text = " (editable hasta el máximo)",
                                style = MaterialTheme.typography.bodySmall,
                                color = subtitleColor,
                            )
                        }
                    } else {
                        Text(
                            text = "Sin deuda pendiente en este momento",
                            style = MaterialTheme.typography.bodySmall,
                            color = subtitleColor,
                        )
                    }
                },
            )

            // 2. Display destacado de importe
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = uiState.displayAmount,
                    fontSize = 42.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (uiState.selectedType == null) FintechTheme.colors.textSecondary else FintechTheme.colors.textPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // 3. Dirección (origen -> destino)
            TransferDirectionSection(
                selectedType = uiState.selectedType,
                accounts = uiState.accounts,
                sourceAccountId = uiState.sourceAccountId,
                destinationAccountId = uiState.destinationAccountId,
                pendingDebtMinor = uiState.pendingDebtMinor,
                onSourceAccountSelected = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSourceAccountSelected(it)
                },
                onSwapAccounts = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSwapAccounts()
                },
            )

            // Mensaje de validación si supera el máximo o no hay deuda
            uiState.validationMessage?.let { message ->
                Surface(
                    color = FintechTheme.colors.expenseContainer,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, FintechTheme.colors.expenseBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = FintechTheme.colors.onExpenseContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    )
                }
            }

            // 4. Teclado Numérico Propio
            NumericKeypad(
                onDigit = onDigit,
                onComma = onComma,
                onClear = onClear,
                onBackspace = onBackspace,
            )

            // 5. Detalles Plegados
            FoldedDetailsSection(
                isExpanded = uiState.isDetailsExpanded,
                note = uiState.noteInput,
                occurredAt = uiState.occurredAt,
                onToggle = onToggleDetails,
                onNoteChanged = onNoteChanged,
                onOpenDatePicker = { showDatePicker = true },
            )

            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    if (uiState.showDiscardDialog) {
        AlertDialog(
            onDismissRequest = onDismissDiscardDialog,
            containerColor = FintechTheme.colors.surface,
            title = { Text("¿Descartar operación?") },
            text = { Text("Se perderán los datos introducidos.") },
            confirmButton = {
                TextButton(onClick = onConfirmDiscard) {
                    Text("Descartar", color = FintechTheme.colors.expenseRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDiscardDialog) {
                    Text("Continuar editando")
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
private fun TransferTypeOptionCard(
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    subtitleContent: @Composable (Color) -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) FintechTheme.colors.primary else FintechTheme.colors.surface,
        border = BorderStroke(1.dp, if (isSelected) FintechTheme.colors.primary else FintechTheme.colors.outline),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (isSelected) FintechTheme.colors.onPrimary else FintechTheme.colors.textSecondary,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (isSelected) FintechTheme.colors.onPrimary else FintechTheme.colors.textPrimary,
                )
                val subtitleColor = if (isSelected) {
                    FintechTheme.colors.onPrimary.copy(alpha = 0.82f)
                } else {
                    FintechTheme.colors.textSecondary
                }
                subtitleContent(subtitleColor)
            }
        }
    }
}

@Composable
private fun TransferDirectionSection(
    selectedType: TransferType?,
    accounts: List<AccountEntity>,
    sourceAccountId: String,
    destinationAccountId: String,
    pendingDebtMinor: Long,
    onSourceAccountSelected: (String) -> Unit,
    onSwapAccounts: () -> Unit,
) {
    val sourceAccount = accounts.firstOrNull { it.id == sourceAccountId }
    val destinationAccount = accounts.firstOrNull { it.id == destinationAccountId }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = FintechTheme.colors.surface,
        border = BorderStroke(1.dp, FintechTheme.colors.outline),
    ) {
        if (selectedType == TransferType.REIMBURSEMENT) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                if (pendingDebtMinor > 0L && sourceAccount != null && destinationAccount != null) {
                    Text(
                        text = sourceAccount.name,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = FintechTheme.colors.textPrimary,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "hacia",
                        tint = FintechTheme.colors.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = destinationAccount.name,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = FintechTheme.colors.textPrimary,
                    )
                } else {
                    Text(
                        text = "Dirección automática según deuda pendiente",
                        style = MaterialTheme.typography.bodySmall,
                        color = FintechTheme.colors.textSecondary,
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Desde",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = FintechTheme.colors.textSecondary,
                        modifier = Modifier.width(64.dp),
                    )
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        accounts.forEach { account ->
                            val isSelected = account.id == sourceAccountId
                            Surface(
                                onClick = { onSourceAccountSelected(account.id) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 42.dp),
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Hacia",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = FintechTheme.colors.textSecondary,
                        modifier = Modifier.width(64.dp),
                    )
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 42.dp),
                        shape = RoundedCornerShape(50),
                        color = FintechTheme.colors.background,
                        border = BorderStroke(1.dp, FintechTheme.colors.outline),
                    ) {
                        Box(
                            contentAlignment = Alignment.CenterStart,
                            modifier = Modifier.padding(horizontal = 14.dp),
                        ) {
                            Text(
                                text = destinationAccount?.name ?: "Selecciona destino",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = FintechTheme.colors.textPrimary,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        onClick = onSwapAccounts,
                        shape = CircleShape,
                        color = FintechTheme.colors.primaryContainer,
                        border = BorderStroke(1.dp, FintechTheme.colors.outline),
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.SwapHoriz,
                                contentDescription = "Invertir cuentas",
                                tint = FintechTheme.colors.onPrimaryContainer,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
