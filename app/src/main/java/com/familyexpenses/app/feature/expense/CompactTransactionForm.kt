package com.familyexpenses.app.feature.expense

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.familyexpenses.app.core.ui.PRIVACY_MASK
import com.familyexpenses.app.ui.theme.FintechTheme

private const val PRIVACY_EXPRESSION_MASK = "••••"

/**
 * Estructura visual compacta y unificada compartida por Nuevo gasto y Nuevo ingreso (V6-18).
 * Mantiene visibles el importe, selectores esenciales, teclado numérico completo y el botón Guardar
 * fijo en la barra inferior, respetando el Modo de Privacidad y preservando el estado al rotar.
 */
@Composable
@OptIn(ExperimentalMaterial3Api::class)
internal fun CompactTransactionForm(
    title: String,
    saveButtonLabel: String,
    savingLabel: String,
    discardTitle: String,
    displayAmount: String,
    expressionSubtitle: String?,
    amountAccentColor: Color,
    privacyModeEnabled: Boolean,
    occurredAt: Long,
    noteInput: String,
    isSaveEnabled: Boolean,
    isSaving: Boolean,
    showDiscardDialog: Boolean,
    snackbarHostState: SnackbarHostState,
    onDigit: (Char) -> Unit,
    onComma: () -> Unit,
    onClear: () -> Unit,
    onBackspace: () -> Unit,
    onOperator: (Char) -> Unit,
    onNoteChanged: (String) -> Unit,
    onDateSelected: (Long) -> Unit,
    onBackClicked: () -> Unit,
    onConfirmDiscard: () -> Unit,
    onDismissDiscardDialog: () -> Unit,
    onSave: () -> Unit,
    onMakeRecurring: (() -> Unit)?,
    categoriesContent: @Composable () -> Unit,
    accountSelectorContent: @Composable () -> Unit,
    extraOverlays: @Composable () -> Unit = {},
) {
    val scrollState = rememberScrollState()
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var showDetailsSheet by rememberSaveable { mutableStateOf(false) }
    val colors = FintechTheme.colors
    val haptics = LocalHapticFeedback.current

    Scaffold(
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClicked) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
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
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = colors.surface,
                tonalElevation = if (colors.isDark) 0.dp else 2.dp,
                shadowElevation = if (colors.isDark) 0.dp else 4.dp,
                border = BorderStroke(0.5.dp, colors.outline),
            ) {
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
                        enabled = isSaveEnabled,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .semantics { testTag = "transaction_save_button" },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primary,
                            contentColor = colors.onPrimary,
                            disabledContainerColor = colors.surfaceElevated,
                            disabledContentColor = colors.textSecondary,
                        ),
                    ) {
                        Text(
                            text = if (isSaving) savingLabel else saveButtonLabel,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            val minContentHeight = maxHeight
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState, enabled = scrollState.maxValue > 0)
                    .heightIn(min = minContentHeight)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // 1. Display destacado de importe + chip compacto de detalles (fecha y nota)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    MoneyInputDisplay(
                        displayAmount = displayAmount,
                        expressionSubtitle = expressionSubtitle,
                        accentColor = amountAccentColor,
                        isSaveEnabled = isSaveEnabled,
                        privacyModeEnabled = privacyModeEnabled,
                        occurredAt = occurredAt,
                        noteInput = noteInput,
                        onOpenDetails = { showDetailsSheet = true },
                    )
                }

                // 2-4. Bloque inferior anclado justo encima del botón Guardar
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    categoriesContent()
                    accountSelectorContent()
                    NumericKeypad(
                        onDigit = onDigit,
                        onComma = onComma,
                        onClear = onClear,
                        onBackspace = onBackspace,
                        onOperator = onOperator,
                    )
                }
            }
        }
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = onDismissDiscardDialog,
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = { Text(discardTitle) },
            text = { Text("Se perderán los datos introducidos.") },
            confirmButton = {
                TextButton(onClick = onConfirmDiscard) {
                    Text("Descartar", color = colors.expenseRed)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDiscardDialog) {
                    Text("Continuar editando", color = colors.primary)
                }
            },
        )
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = occurredAt)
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

    if (showDetailsSheet) {
        TransactionDetailsBottomSheet(
            note = noteInput,
            occurredAt = occurredAt,
            onNoteChanged = onNoteChanged,
            onOpenDatePicker = { showDatePicker = true },
            onMakeRecurring = onMakeRecurring?.let { callback ->
                {
                    showDetailsSheet = false
                    callback()
                }
            },
            onDismiss = { showDetailsSheet = false },
        )
    }

    extraOverlays()
}

@Composable
private fun MoneyInputDisplay(
    displayAmount: String,
    expressionSubtitle: String?,
    accentColor: Color,
    isSaveEnabled: Boolean,
    privacyModeEnabled: Boolean,
    occurredAt: Long,
    noteInput: String,
    onOpenDetails: () -> Unit,
) {
    val colors = FintechTheme.colors
    val visibleAmount = if (privacyModeEnabled) PRIVACY_MASK else displayAmount
    val visibleExpression = expressionSubtitle?.let { expr ->
        if (privacyModeEnabled) PRIVACY_EXPRESSION_MASK else expr
    }
    val amountColor = when {
        privacyModeEnabled -> colors.textPrimary
        isSaveEnabled -> accentColor
        else -> colors.textPrimary
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        visibleExpression?.let { expr ->
            Text(
                text = expr,
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { testTag = "transaction_expression_subtitle" },
            )
        }
        Text(
            text = visibleAmount,
            style = MaterialTheme.typography.displaySmall.copy(
                fontSize = 40.sp,
                lineHeight = 46.sp,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum",
            ),
            color = amountColor,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.semantics { testTag = "transaction_amount_display" },
        )
        DetailsSummaryPill(
            occurredAt = occurredAt,
            note = noteInput,
            onClick = onOpenDetails,
        )
    }
}
