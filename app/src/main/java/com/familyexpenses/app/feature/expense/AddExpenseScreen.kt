package com.familyexpenses.app.feature.expense

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Repeat
import com.familyexpenses.app.core.ui.resolveAppIcon
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.familyexpenses.app.core.ui.FintechCard
import com.familyexpenses.app.data.local.entity.AccountEntity
import com.familyexpenses.app.data.local.entity.CategoryEntity
import com.familyexpenses.app.ui.theme.FintechTheme
import kotlinx.coroutines.flow.collectLatest
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

@Composable
fun AddExpenseRoute(
    onNavigateBack: () -> Unit,
    onExpenseSaved: (transactionId: String) -> Unit,
    onMakeRecurring: (
        amountMinor: Long,
        categoryId: String,
        payingAccountId: String,
        responsibleAccountId: String,
        note: String,
    ) -> Unit = { _, _, _, _, _ -> },
    viewModel: AddExpenseViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    BackHandler {
        viewModel.onBackClicked()
    }

    LaunchedEffect(viewModel) {
        viewModel.uiEvents.collectLatest { event ->
            when (event) {
                is AddExpenseEvent.Saved -> onExpenseSaved(event.transactionId)
                is AddExpenseEvent.NavigateBack -> onNavigateBack()
            }
        }
    }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    AddExpenseScreen(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onDigit = viewModel::onDigit,
        onComma = viewModel::onComma,
        onClear = viewModel::onClear,
        onBackspace = viewModel::onBackspace,
        onOperator = viewModel::onOperator,
        onCategorySelected = viewModel::onCategorySelected,
        onPayingAccountSelected = viewModel::onPayingAccountSelected,
        onResponsibleAccountSelected = viewModel::onResponsibleAccountSelected,
        onNoteChanged = viewModel::onNoteChanged,
        onDateSelected = viewModel::onDateSelected,
        onToggleDetails = viewModel::onToggleDetails,
        onOpenMoreCategories = viewModel::onOpenMoreCategories,
        onDismissMoreCategories = viewModel::onDismissMoreCategories,
        onCreateQuickCategory = viewModel::onCreateQuickExpenseCategory,
        onBackClicked = viewModel::onBackClicked,
        onConfirmDiscard = viewModel::onConfirmDiscard,
        onDismissDiscardDialog = viewModel::onDismissDiscardDialog,
        onSave = viewModel::saveExpense,
        onMakeRecurring = {
            onMakeRecurring(
                uiState.amountMinor,
                uiState.selectedCategoryId,
                uiState.payingAccountId,
                uiState.responsibleAccountId,
                uiState.noteInput,
            )
        },
    )
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun AddExpenseScreen(
    uiState: AddExpenseUiState,
    snackbarHostState: SnackbarHostState,
    onDigit: (Char) -> Unit,
    onComma: () -> Unit,
    onClear: () -> Unit,
    onBackspace: () -> Unit,
    onOperator: (Char) -> Unit = {},
    onCategorySelected: (String) -> Unit,
    onPayingAccountSelected: (String) -> Unit,
    onResponsibleAccountSelected: (String) -> Unit,
    onNoteChanged: (String) -> Unit,
    onDateSelected: (Long) -> Unit,
    onToggleDetails: () -> Unit,
    onOpenMoreCategories: () -> Unit,
    onDismissMoreCategories: () -> Unit,
    onCreateQuickCategory: (String) -> Unit = {},
    onBackClicked: () -> Unit,
    onConfirmDiscard: () -> Unit,
    onDismissDiscardDialog: () -> Unit,
    onSave: () -> Unit,
    onMakeRecurring: (() -> Unit)? = null,
) {
    val colors = FintechTheme.colors

    CompactTransactionForm(
        title = "Nuevo gasto",
        saveButtonLabel = "Guardar gasto",
        savingLabel = "Guardando...",
        discardTitle = "¿Descartar gasto?",
        displayAmount = uiState.displayAmount,
        expressionSubtitle = uiState.expressionSubtitle,
        amountAccentColor = colors.expenseRed,
        privacyModeEnabled = uiState.privacyModeEnabled,
        occurredAt = uiState.occurredAt,
        noteInput = uiState.noteInput,
        isSaveEnabled = uiState.isSaveEnabled,
        isSaving = uiState.isSaving,
        showDiscardDialog = uiState.showDiscardDialog,
        snackbarHostState = snackbarHostState,
        onDigit = onDigit,
        onComma = onComma,
        onClear = onClear,
        onBackspace = onBackspace,
        onOperator = onOperator,
        onNoteChanged = onNoteChanged,
        onDateSelected = onDateSelected,
        onBackClicked = onBackClicked,
        onConfirmDiscard = onConfirmDiscard,
        onDismissDiscardDialog = onDismissDiscardDialog,
        onSave = onSave,
        onMakeRecurring = onMakeRecurring,
        categoriesContent = {
            // Categorías en 1 sola fila horizontal (7 favoritas + «Más» fijo)
            CompactCategoriesStrip(
                favorites = uiState.favoriteCategories,
                selectedCategoryId = uiState.selectedCategoryId,
                onCategoryClick = onCategorySelected,
                onMoreClick = onOpenMoreCategories,
            )
        },
        accountSelectorContent = {
            // Dos selectores en 1 sola línea: «Pagado desde» → «Gasto de»
            CompactDualAccountRow(
                accounts = uiState.accounts,
                payingAccountId = uiState.payingAccountId,
                responsibleAccountId = uiState.responsibleAccountId,
                advanceNotice = uiState.advanceNotice,
                onPayingSelected = onPayingAccountSelected,
                onResponsibleSelected = onResponsibleAccountSelected,
            )
        },
        extraOverlays = {
            // Bottom Sheet: Más categorías
            if (uiState.isMoreCategoriesSheetOpen) {
                val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                ModalBottomSheet(
                    onDismissRequest = onDismissMoreCategories,
                    sheetState = sheetState,
                    containerColor = colors.surface,
                ) {
                    MoreCategoriesSheetContent(
                        categories = uiState.allExpenseCategories,
                        selectedCategoryId = uiState.selectedCategoryId,
                        onCategorySelected = onCategorySelected,
                        onCreateCategory = onCreateQuickCategory,
                    )
                }
            }
        },
    )
}

/**
 * Cuadrícula compacta 2x4 con las 7 categorías favoritas + botón «Más», sin recortes horizontales.
 */
@Composable
private fun CompactCategoriesStrip(
    favorites: List<CategoryEntity>,
    selectedCategoryId: String,
    onCategoryClick: (String) -> Unit,
    onMoreClick: () -> Unit,
) {
    val itemsToShow = favorites.take(7)
    val isNonFavoriteSelected = selectedCategoryId.isNotBlank() && itemsToShow.none { it.id == selectedCategoryId }
    val slots: List<CategoryEntity?> = itemsToShow + listOf<CategoryEntity?>(null)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        slots.chunked(4).forEach { rowSlots ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                rowSlots.forEach { category ->
                    if (category != null) {
                        CategoryCell(
                            category = category,
                            isSelected = category.id == selectedCategoryId,
                            modifier = Modifier.weight(1f),
                            onClick = { onCategoryClick(category.id) },
                        )
                    } else {
                        MoreCategoryCell(
                            isSelected = isNonFavoriteSelected,
                            modifier = Modifier.weight(1f),
                            onClick = onMoreClick,
                        )
                    }
                }
                repeat(4 - rowSlots.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun CategoryCell(
    category: CategoryEntity,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = FintechTheme.colors
    val bgColor = if (isSelected) colors.primary else colors.surface
    val contentColor = if (isSelected) colors.onPrimary else colors.textPrimary
    val border = if (isSelected) null else BorderStroke(1.dp, colors.outline)

    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 52.dp),
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = border,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = resolveCategoryIcon(category.icon),
                contentDescription = category.name,
                tint = contentColor,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = category.name,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = contentColor,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun MoreCategoryCell(
    isSelected: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = FintechTheme.colors
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 52.dp),
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) colors.primaryContainer else colors.surfaceElevated,
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) colors.primary else colors.outline),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = Icons.Default.MoreHoriz,
                contentDescription = "Más categorías",
                tint = colors.primary,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Más",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = colors.primary,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }
    }
}

/**
 * Selectores «Pagado desde» y «Gasto de» en una única línea compacta (1 toque para alternar).
 */
@Composable
private fun CompactDualAccountRow(
    accounts: List<AccountEntity>,
    payingAccountId: String,
    responsibleAccountId: String,
    advanceNotice: String?,
    onPayingSelected: (String) -> Unit,
    onResponsibleSelected: (String) -> Unit,
) {
    val colors = FintechTheme.colors
    val haptics = LocalHapticFeedback.current
    val payingAccount = accounts.firstOrNull { it.id == payingAccountId }
    val responsibleAccount = accounts.firstOrNull { it.id == responsibleAccountId }

    fun nextAccountId(currentId: String): String? {
        if (accounts.isEmpty()) return null
        val currentIndex = accounts.indexOfFirst { it.id == currentId }
        val nextIndex = if (currentIndex == -1) 0 else (currentIndex + 1) % accounts.size
        return accounts[nextIndex].id
    }

    FintechCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AccountTogglePill(
                    label = "Pagado desde",
                    accountName = payingAccount?.name ?: "—",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        nextAccountId(payingAccountId)?.let(onPayingSelected)
                    },
                )
                Surface(
                    onClick = {
                        if (payingAccountId != responsibleAccountId) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onPayingSelected(responsibleAccountId)
                            onResponsibleSelected(payingAccountId)
                        }
                    },
                    modifier = Modifier.size(34.dp),
                    shape = CircleShape,
                    color = if (advanceNotice != null) colors.primaryContainer else Color.Transparent,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Intercambiar cuentas",
                            tint = if (advanceNotice != null) colors.primary else colors.textSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                AccountTogglePill(
                    label = "Gasto de",
                    accountName = responsibleAccount?.name ?: "—",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        nextAccountId(responsibleAccountId)?.let(onResponsibleSelected)
                    },
                )
            }

            if (advanceNotice != null) {
                Text(
                    text = "Adelanto · $advanceNotice",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium),
                    color = colors.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun AccountTogglePill(
    label: String,
    accountName: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = FintechTheme.colors
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(14.dp),
        color = colors.surfaceElevated,
        border = BorderStroke(1.dp, colors.outline),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = colors.textSecondary,
                maxLines = 1,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = accountName,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

/**
 * Teclado Numérico Propio con coma decimal, 2 decimales, C y retroceso.
 */
@Composable
internal fun NumericKeypad(
    onDigit: (Char) -> Unit,
    onComma: () -> Unit,
    onClear: () -> Unit,
    onBackspace: () -> Unit,
    onOperator: ((Char) -> Unit)? = null,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (onOperator != null) {
            // 4x4 compacto con + y - sin añadir altura vertical
            KeypadRow {
                KeypadButton(text = "1", modifier = Modifier.weight(1f), onClick = { onDigit('1') })
                KeypadButton(text = "2", modifier = Modifier.weight(1f), onClick = { onDigit('2') })
                KeypadButton(text = "3", modifier = Modifier.weight(1f), onClick = { onDigit('3') })
                KeypadButton(text = "+", modifier = Modifier.weight(1f), isAction = true, onClick = { onOperator('+') })
            }
            KeypadRow {
                KeypadButton(text = "4", modifier = Modifier.weight(1f), onClick = { onDigit('4') })
                KeypadButton(text = "5", modifier = Modifier.weight(1f), onClick = { onDigit('5') })
                KeypadButton(text = "6", modifier = Modifier.weight(1f), onClick = { onDigit('6') })
                KeypadButton(text = "−", modifier = Modifier.weight(1f), isAction = true, onClick = { onOperator('-') })
            }
            KeypadRow {
                KeypadButton(text = "7", modifier = Modifier.weight(1f), onClick = { onDigit('7') })
                KeypadButton(text = "8", modifier = Modifier.weight(1f), onClick = { onDigit('8') })
                KeypadButton(text = "9", modifier = Modifier.weight(1f), onClick = { onDigit('9') })
                KeypadIconButton(
                    icon = Icons.AutoMirrored.Filled.Backspace,
                    modifier = Modifier.weight(1f),
                    onClick = onBackspace,
                )
            }
            KeypadRow {
                KeypadButton(text = "C", modifier = Modifier.weight(1f), onClick = onClear, isAction = true)
                KeypadButton(text = "0", modifier = Modifier.weight(2f), onClick = { onDigit('0') })
                KeypadButton(text = ",", modifier = Modifier.weight(1f), onClick = onComma, isAction = true)
            }
        } else {
            // Fila 1: 1, 2, 3
            KeypadRow {
                KeypadButton(text = "1", modifier = Modifier.weight(1f), onClick = { onDigit('1') })
                KeypadButton(text = "2", modifier = Modifier.weight(1f), onClick = { onDigit('2') })
                KeypadButton(text = "3", modifier = Modifier.weight(1f), onClick = { onDigit('3') })
            }
            // Fila 2: 4, 5, 6
            KeypadRow {
                KeypadButton(text = "4", modifier = Modifier.weight(1f), onClick = { onDigit('4') })
                KeypadButton(text = "5", modifier = Modifier.weight(1f), onClick = { onDigit('5') })
                KeypadButton(text = "6", modifier = Modifier.weight(1f), onClick = { onDigit('6') })
            }
            // Fila 3: 7, 8, 9
            KeypadRow {
                KeypadButton(text = "7", modifier = Modifier.weight(1f), onClick = { onDigit('7') })
                KeypadButton(text = "8", modifier = Modifier.weight(1f), onClick = { onDigit('8') })
                KeypadButton(text = "9", modifier = Modifier.weight(1f), onClick = { onDigit('9') })
            }
            // Fila 4: C, 0, ,, ⌫
            KeypadRow {
                KeypadButton(text = "C", modifier = Modifier.weight(1f), onClick = onClear, isAction = true)
                KeypadButton(text = "0", modifier = Modifier.weight(1f), onClick = { onDigit('0') })
                KeypadButton(text = ",", modifier = Modifier.weight(1f), onClick = onComma, isAction = true)
                KeypadIconButton(
                    icon = Icons.AutoMirrored.Filled.Backspace,
                    modifier = Modifier.weight(1f),
                    onClick = onBackspace,
                )
            }
        }
    }
}

@Composable
private fun KeypadRow(content: @Composable () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        content()
    }
}

@Composable
private fun KeypadButton(
    text: String,
    modifier: Modifier = Modifier,
    isAction: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = FintechTheme.colors
    val haptics = LocalHapticFeedback.current
    Surface(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        modifier = modifier.heightIn(min = 52.dp),
        shape = RoundedCornerShape(14.dp),
        color = if (isAction) colors.surfaceElevated else colors.surface,
        border = BorderStroke(if (colors.isDark) 1.dp else 0.5.dp, colors.outline),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = text,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = if (text == "+" || text == "−") 24.sp else 22.sp,
                    fontWeight = if (isAction) FontWeight.Bold else FontWeight.SemiBold,
                    fontFeatureSettings = "tnum",
                ),
                color = if (isAction) colors.primary else colors.textPrimary,
            )
        }
    }
}

@Composable
private fun KeypadIconButton(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = FintechTheme.colors
    val haptics = LocalHapticFeedback.current
    Surface(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        modifier = modifier.heightIn(min = 52.dp),
        shape = RoundedCornerShape(14.dp),
        color = colors.surfaceElevated,
        border = BorderStroke(if (colors.isDark) 1.dp else 0.5.dp, colors.outline),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = "Retroceso",
                tint = colors.primary,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

/**
 * Chip compacto bajo el importe para abrir nota y fecha en Bottom Sheet.
 */
@Composable
internal fun DetailsSummaryPill(
    occurredAt: Long,
    note: String,
    onClick: () -> Unit,
) {
    val colors = FintechTheme.colors
    val dateLabel = remember(occurredAt) {
        val zoneId = ZoneId.systemDefault()
        val today = LocalDate.now(zoneId)
        val selectedDate = Instant.ofEpochMilli(occurredAt).atZone(zoneId).toLocalDate()
        when (selectedDate) {
            today -> "Hoy"
            today.minusDays(1) -> "Ayer"
            else -> selectedDate.format(DateTimeFormatter.ofPattern("d MMM", Locale("es", "ES")))
        }
    }
    val noteLabel = note.trim().ifBlank { "Añadir nota" }

    Surface(
        onClick = onClick,
        modifier = Modifier.heightIn(min = 48.dp),
        shape = CircleShape,
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Default.CalendarToday,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = "$dateLabel · $noteLabel",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Bottom Sheet compartido para editar nota y fecha sin alargar el formulario principal.
 */
@Composable
@OptIn(ExperimentalMaterial3Api::class)
internal fun TransactionDetailsBottomSheet(
    note: String,
    occurredAt: Long,
    onNoteChanged: (String) -> Unit,
    onOpenDatePicker: () -> Unit,
    onMakeRecurring: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val colors = FintechTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val formattedDate = remember(occurredAt) {
        val sdf = SimpleDateFormat("EEEE, d 'de' MMMM", Locale("es", "ES"))
        sdf.format(Date(occurredAt)).replaceFirstChar { it.uppercase() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Detalles del movimiento",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary,
            )

            OutlinedTextField(
                value = note,
                onValueChange = onNoteChanged,
                label = { Text("Nota o descripción (opcional)") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.primary,
                    unfocusedBorderColor = colors.outline,
                    focusedLabelColor = colors.primary,
                    unfocusedLabelColor = colors.textSecondary,
                    cursorColor = colors.primary,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary,
                ),
            )

            OutlinedButton(
                onClick = onOpenDatePicker,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                shape = CircleShape,
                border = BorderStroke(1.dp, colors.outline),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.primary),
            ) {
                Icon(
                    imageVector = Icons.Default.CalendarToday,
                    contentDescription = "Cambiar fecha",
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = formattedDate)
            }

            if (onMakeRecurring != null) {
                OutlinedButton(
                    onClick = onMakeRecurring,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, colors.primary),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.primary),
                ) {
                    Icon(
                        imageVector = Icons.Default.Repeat,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Hacer recurrente")
                }
            }

            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary,
                ),
            ) {
                Text("Listo")
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
internal fun FoldedDetailsSection(
    isExpanded: Boolean,
    note: String,
    occurredAt: Long,
    onToggle: () -> Unit,
    onNoteChanged: (String) -> Unit,
    onOpenDatePicker: () -> Unit,
) {
    val colors = FintechTheme.colors
    FintechCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 16.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { onToggle() }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (isExpanded) "Ocultar detalles" else "Añadir detalles (nota, fecha)",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                )
                Icon(
                    imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = colors.primary,
                )
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = note,
                        onValueChange = onNoteChanged,
                        placeholder = { Text("Nota o descripción (opcional)", color = colors.textSecondary) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.primary,
                            unfocusedBorderColor = colors.outline,
                            cursorColor = colors.primary,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary,
                        ),
                    )

                    val formattedDate = remember(occurredAt) {
                        val sdf = SimpleDateFormat("EEEE, d 'de' MMMM", Locale("es", "ES"))
                        sdf.format(Date(occurredAt)).replaceFirstChar { it.uppercase() }
                    }

                    OutlinedButton(
                        onClick = onOpenDatePicker,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, colors.outline),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.primary),
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarToday,
                            contentDescription = "Cambiar fecha",
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = formattedDate)
                    }
                }
            }
        }
    }
}

/**
 * Contenido del BottomSheet para seleccionar entre todas las categorías de gasto.
 */
@Composable
private fun MoreCategoriesSheetContent(
    categories: List<CategoryEntity>,
    selectedCategoryId: String,
    onCategorySelected: (String) -> Unit,
    onCreateCategory: (String) -> Unit,
) {
    val colors = FintechTheme.colors
    var searchQuery by remember { mutableStateOf("") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var newCategoryName by remember { mutableStateOf("") }

    val filteredCategories = remember(categories, searchQuery) {
        if (searchQuery.isBlank()) categories
        else categories.filter { it.name.contains(searchQuery, ignoreCase = true) }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Todas las categorías de gasto",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary,
            )
            TextButton(
                onClick = {
                    newCategoryName = searchQuery.trim()
                    showCreateDialog = true
                },
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp), tint = colors.primary)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Crear", color = colors.primary)
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Buscar categoría...", color = colors.textSecondary) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colors.primary,
                unfocusedBorderColor = colors.outline,
                cursorColor = colors.primary,
                focusedTextColor = colors.textPrimary,
                unfocusedTextColor = colors.textPrimary,
            ),
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 340.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(filteredCategories) { category ->
                val isSelected = category.id == selectedCategoryId
                Card(
                    onClick = { onCategorySelected(category.id) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) colors.primary else colors.surfaceElevated,
                    ),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = resolveCategoryIcon(category.icon),
                            contentDescription = category.name,
                            tint = if (isSelected) colors.onPrimary else colors.textPrimary,
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = category.name,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            ),
                            color = if (isSelected) colors.onPrimary else colors.textPrimary,
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            title = { Text("Nueva categoría de gasto") },
            text = {
                OutlinedTextField(
                    value = newCategoryName,
                    onValueChange = { newCategoryName = it },
                    label = { Text("Nombre") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onCreateCategory(newCategoryName)
                        showCreateDialog = false
                    },
                    enabled = newCategoryName.isNotBlank(),
                ) {
                    Text("Crear")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("Cancelar")
                }
            },
        )
    }
}

/**
 * Mapeo de nombres de iconos semánticos a vectores Material.
 */
internal fun resolveCategoryIcon(iconName: String): ImageVector = resolveAppIcon(iconName)
