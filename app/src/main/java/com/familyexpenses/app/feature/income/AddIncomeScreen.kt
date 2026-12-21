package com.familyexpenses.app.feature.income

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.familyexpenses.app.feature.expense.CompactTransactionForm
import com.familyexpenses.app.feature.expense.resolveCategoryIcon
import com.familyexpenses.app.ui.theme.FintechTheme
import kotlinx.coroutines.flow.collectLatest

@Composable
fun AddIncomeRoute(
    onNavigateBack: () -> Unit,
    onIncomeSaved: (transactionId: String) -> Unit,
    onMakeRecurring: (
        amountMinor: Long,
        categoryId: String,
        destinationAccountId: String,
        note: String,
    ) -> Unit = { _, _, _, _ -> },
    viewModel: AddIncomeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    BackHandler {
        viewModel.onBackClicked()
    }

    LaunchedEffect(viewModel) {
        viewModel.uiEvents.collectLatest { event ->
            when (event) {
                is AddIncomeEvent.Saved -> onIncomeSaved(event.transactionId)
                is AddIncomeEvent.NavigateBack -> onNavigateBack()
            }
        }
    }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    AddIncomeScreen(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onDigit = viewModel::onDigit,
        onComma = viewModel::onComma,
        onClear = viewModel::onClear,
        onBackspace = viewModel::onBackspace,
        onOperator = viewModel::onOperator,
        onCategorySelected = viewModel::onCategorySelected,
        onDestinationAccountSelected = viewModel::onDestinationAccountSelected,
        onNoteChanged = viewModel::onNoteChanged,
        onDateSelected = viewModel::onDateSelected,
        onToggleDetails = viewModel::onToggleDetails,
        onBackClicked = viewModel::onBackClicked,
        onConfirmDiscard = viewModel::onConfirmDiscard,
        onDismissDiscardDialog = viewModel::onDismissDiscardDialog,
        onSave = viewModel::saveIncome,
        onMakeRecurring = {
            onMakeRecurring(
                uiState.amountMinor,
                uiState.selectedCategoryId,
                uiState.destinationAccountId,
                uiState.noteInput,
            )
        },
    )
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun AddIncomeScreen(
    uiState: AddIncomeUiState,
    snackbarHostState: SnackbarHostState,
    onDigit: (Char) -> Unit,
    onComma: () -> Unit,
    onClear: () -> Unit,
    onBackspace: () -> Unit,
    onOperator: (Char) -> Unit = {},
    onCategorySelected: (String) -> Unit,
    onDestinationAccountSelected: (String) -> Unit,
    onNoteChanged: (String) -> Unit,
    onDateSelected: (Long) -> Unit,
    onToggleDetails: () -> Unit,
    onBackClicked: () -> Unit,
    onConfirmDiscard: () -> Unit,
    onDismissDiscardDialog: () -> Unit,
    onSave: () -> Unit,
    onMakeRecurring: (() -> Unit)? = null,
) {
    val colors = FintechTheme.colors

    CompactTransactionForm(
        title = "Nuevo ingreso",
        saveButtonLabel = "Guardar ingreso",
        savingLabel = "Guardando...",
        discardTitle = "¿Descartar ingreso?",
        displayAmount = uiState.displayAmount,
        expressionSubtitle = uiState.expressionSubtitle,
        amountAccentColor = colors.incomeGreen,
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
            // Categorías de Ingreso en 1 fila compacta
            IncomeCategoriesList(
                categories = uiState.incomeCategories,
                selectedCategoryId = uiState.selectedCategoryId,
                onCategorySelected = onCategorySelected,
            )
        },
        accountSelectorContent = {
            // Selector de Cuenta Destinataria («Ingresar en») en 1 línea compacta
            DestinationAccountSelector(
                accounts = uiState.accounts,
                selectedAccountId = uiState.destinationAccountId,
                onAccountSelected = onDestinationAccountSelected,
            )
        },
    )
}

/**
 * Selector de cuenta destinataria para ingresos.
 */
@Composable
private fun DestinationAccountSelector(
    accounts: List<AccountEntity>,
    selectedAccountId: String,
    onAccountSelected: (String) -> Unit,
) {
    val colors = FintechTheme.colors
    FintechCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Ingresar en",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
                modifier = Modifier.width(105.dp),
            )
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                accounts.forEach { (accountId, name) ->
                    val isSelected = accountId == selectedAccountId
                    Surface(
                        onClick = { onAccountSelected(accountId) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        shape = CircleShape,
                        color = if (isSelected) colors.primary else colors.surfaceElevated,
                        border = if (isSelected) null else BorderStroke(1.dp, colors.outline),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = name,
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
            }
        }
    }
}

/**
 * Lista manual de categorías de ingreso (sin favoritas, con iconos monocromáticos y orden manual).
 */
@Composable
private fun IncomeCategoriesList(
    categories: List<CategoryEntity>,
    selectedCategoryId: String,
    onCategorySelected: (String) -> Unit,
) {
    val colors = FintechTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        categories.forEach { category ->
            val isSelected = category.id == selectedCategoryId
            val bgColor = if (isSelected) colors.primary else colors.surface
            val contentColor = if (isSelected) colors.onPrimary else colors.textPrimary
            val border = if (isSelected) null else BorderStroke(1.dp, colors.outline)

            Surface(
                onClick = { onCategorySelected(category.id) },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 54.dp),
                shape = RoundedCornerShape(14.dp),
                color = bgColor,
                border = border,
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = resolveCategoryIcon(category.icon),
                        contentDescription = category.name,
                        tint = contentColor,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = category.name,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                        color = contentColor,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
