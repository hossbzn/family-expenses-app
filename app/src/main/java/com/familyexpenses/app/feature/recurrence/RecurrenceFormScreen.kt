package com.familyexpenses.app.feature.recurrence

import android.app.DatePickerDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.familyexpenses.app.core.model.RecurrenceExecutionMode
import com.familyexpenses.app.core.model.RecurrenceFrequency
import com.familyexpenses.app.core.model.TransactionType
import com.familyexpenses.app.core.ui.FintechCard
import com.familyexpenses.app.core.ui.PRIVACY_MASK
import com.familyexpenses.app.core.ui.resolveAppIcon
import com.familyexpenses.app.ui.theme.FintechTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun RecurrenceFormRoute(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: RecurrenceFormViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.savedEvents.collect {
            onSaved()
        }
    }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.clearErrorMessage()
        }
    }

    RecurrenceFormScreen(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onTypeSelected = viewModel::onTypeSelected,
        onPayingAccountSelected = viewModel::onPayingAccountSelected,
        onResponsibleAccountSelected = viewModel::onResponsibleAccountSelected,
        onCategorySelected = viewModel::onCategorySelected,
        onAmountChanged = viewModel::onAmountChanged,
        onNoteChanged = viewModel::onNoteChanged,
        onFrequencySelected = viewModel::onFrequencySelected,
        onIntervalCountSelected = viewModel::onIntervalCountSelected,
        onDayOfWeekSelected = viewModel::onDayOfWeekSelected,
        onDayOfMonthInputChanged = viewModel::onDayOfMonthInputChanged,
        onMonthOfYearSelected = viewModel::onMonthOfYearSelected,
        onModeSelected = viewModel::onModeSelected,
        onStartDateChanged = viewModel::onStartDateChanged,
        onEndDateChanged = viewModel::onEndDateChanged,
        onSave = viewModel::saveRule,
    )
}

@Composable
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
fun RecurrenceFormScreen(
    uiState: RecurrenceFormUiState,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onTypeSelected: (TransactionType) -> Unit,
    onPayingAccountSelected: (String) -> Unit,
    onResponsibleAccountSelected: (String) -> Unit,
    onCategorySelected: (String) -> Unit,
    onAmountChanged: (String) -> Unit,
    onNoteChanged: (String) -> Unit,
    onFrequencySelected: (RecurrenceFrequency) -> Unit,
    onIntervalCountSelected: (Int) -> Unit,
    onDayOfWeekSelected: (Int) -> Unit,
    onDayOfMonthInputChanged: (String) -> Unit,
    onMonthOfYearSelected: (Int) -> Unit,
    onModeSelected: (RecurrenceExecutionMode) -> Unit,
    onStartDateChanged: (String) -> Unit,
    onEndDateChanged: (String) -> Unit,
    onSave: () -> Unit,
) {
    val isEditing = uiState.editingRuleId != null
    val colors = FintechTheme.colors
    val haptics = LocalHapticFeedback.current
    var validityExpanded by remember(uiState.editingRuleId) {
        mutableStateOf(
            uiState.endDateInput.isNotBlank() ||
                uiState.startDateError != null ||
                uiState.endDateError != null,
        )
    }

    LaunchedEffect(uiState.startDateError, uiState.endDateError) {
        if (uiState.startDateError != null || uiState.endDateError != null) {
            validityExpanded = true
        }
    }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isEditing) "Editar recurrencia" else "Nueva recurrencia",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                            tint = colors.primary,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.background),
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            Surface(
                color = colors.surface,
                tonalElevation = if (colors.isDark) 0.dp else 2.dp,
                shadowElevation = if (colors.isDark) 0.dp else 6.dp,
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
                        enabled = !uiState.isSaving && !uiState.isLoadingRule,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primary,
                            contentColor = colors.onPrimary,
                        ),
                    ) {
                        Text(
                            text = when {
                                uiState.isSaving -> "Guardando..."
                                isEditing -> "Guardar cambios"
                                else -> "Guardar regla"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        if (uiState.isLoadingRule) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = colors.primary)
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (isEditing) {
                Surface(
                    color = colors.primaryContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = colors.onPrimaryContainer,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "Los cambios solo aplican a futuras ocurrencias aún no generadas. Los movimientos ya registrados y pendientes anteriores no se modifican.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onPrimaryContainer,
                        )
                    }
                }
            }

            // Sección 1: Movimiento
            FormSectionCard(title = "Movimiento") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TypeSelectorChip(
                        label = "− Gasto",
                        selected = uiState.selectedType == TransactionType.EXPENSE,
                        selectedContainerColor = colors.expenseContainer,
                        selectedContentColor = colors.onExpenseContainer,
                        selectedBorderColor = colors.expenseBorder,
                        onClick = { onTypeSelected(TransactionType.EXPENSE) },
                        modifier = Modifier.weight(1f),
                    )
                    TypeSelectorChip(
                        label = "+ Ingreso",
                        selected = uiState.selectedType == TransactionType.INCOME,
                        selectedContainerColor = colors.incomeContainer,
                        selectedContentColor = colors.onIncomeContainer,
                        selectedBorderColor = colors.incomeBorder,
                        onClick = { onTypeSelected(TransactionType.INCOME) },
                        modifier = Modifier.weight(1f),
                    )
                }

                OutlinedTextField(
                    value = uiState.noteInput,
                    onValueChange = onNoteChanged,
                    label = { Text("Concepto / Nota (opcional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    colors = recurrenceTextFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = uiState.amountInput,
                    onValueChange = onAmountChanged,
                    label = {
                        Text(
                            if (uiState.privacyModeEnabled) {
                                "Importe ($PRIVACY_MASK)"
                            } else {
                                "Importe (€)"
                            },
                        )
                    },
                    placeholder = { Text("0,00") },
                    isError = uiState.amountError != null,
                    supportingText = uiState.amountError?.let { err ->
                        { Text(err, color = MaterialTheme.colorScheme.error) }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(10.dp),
                    colors = recurrenceTextFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Categoría",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        uiState.categoryOptions.forEach { category ->
                            RecurrenceFilterChip(
                                label = category.name,
                                selected = uiState.selectedCategoryId == category.id,
                                onClick = { onCategorySelected(category.id) },
                                leadingIcon = resolveAppIcon(category.icon),
                            )
                        }
                    }
                    uiState.categoryError?.let { err ->
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

            // Sección 2: Cuentas
            FormSectionCard(title = "Cuentas") {
                if (uiState.selectedType == TransactionType.EXPENSE) {
                    AccountChipGroup(
                        title = "Pagado desde (Caja real)",
                        accounts = uiState.accountOptions.map { it.id to it.name },
                        selectedId = uiState.selectedPayingAccountId,
                        onSelect = onPayingAccountSelected,
                    )
                    AccountChipGroup(
                        title = "Gasto de (Análisis)",
                        accounts = uiState.accountOptions.map { it.id to it.name },
                        selectedId = uiState.selectedResponsibleAccountId,
                        onSelect = onResponsibleAccountSelected,
                    )
                    if (uiState.selectedPayingAccountId.isNotBlank() &&
                        uiState.selectedResponsibleAccountId.isNotBlank() &&
                        uiState.selectedPayingAccountId != uiState.selectedResponsibleAccountId
                    ) {
                        val payingName = uiState.accountOptions
                            .firstOrNull { it.id == uiState.selectedPayingAccountId }?.name ?: "Pagadora"
                        val respName = uiState.accountOptions
                            .firstOrNull { it.id == uiState.selectedResponsibleAccountId }?.name ?: "Responsable"
                        Text(
                            text = "Generará un adelanto de $payingName a $respName al registrarse.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.primary,
                        )
                    }
                } else {
                    AccountChipGroup(
                        title = "Ingresar en (Cuenta destinataria)",
                        accounts = uiState.accountOptions.map { it.id to it.name },
                        selectedId = uiState.selectedPayingAccountId,
                        onSelect = onPayingAccountSelected,
                    )
                }
            }

            // Sección 3: Programación
            FormSectionCard(title = "Programación") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val frequencies = listOf(
                        RecurrenceFrequency.WEEKLY to "Semanal",
                        RecurrenceFrequency.MONTHLY to "Mensual",
                        RecurrenceFrequency.MULTI_MONTH to "Cada varios meses",
                        RecurrenceFrequency.YEARLY to "Anual",
                    )
                    frequencies.forEach { (freq, label) ->
                        RecurrenceFilterChip(
                            label = label,
                            selected = uiState.frequency == freq,
                            onClick = { onFrequencySelected(freq) },
                        )
                    }
                }

                if (uiState.frequency == RecurrenceFrequency.WEEKLY) {
                    val daysOfWeek = listOf(
                        1 to "Lun", 2 to "Mar", 3 to "Mié", 4 to "Jue", 5 to "Vie", 6 to "Sáb", 7 to "Dom",
                    )
                    Text(
                        text = "Día de la semana",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(daysOfWeek) { (dayVal, label) ->
                            RecurrenceFilterChip(
                                label = label,
                                selected = uiState.dayOfWeek == dayVal,
                                onClick = { onDayOfWeekSelected(dayVal) },
                            )
                        }
                    }
                }

                if (uiState.frequency == RecurrenceFrequency.MULTI_MONTH) {
                    Text(
                        text = "Intervalo",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(2, 3, 6).forEach { months ->
                            RecurrenceFilterChip(
                                label = "Cada $months meses",
                                selected = uiState.intervalCount == months,
                                onClick = { onIntervalCountSelected(months) },
                            )
                        }
                    }
                }

                if (uiState.frequency == RecurrenceFrequency.YEARLY) {
                    val months = listOf(
                        1 to "Ene", 2 to "Feb", 3 to "Mar", 4 to "Abr", 5 to "May", 6 to "Jun",
                        7 to "Jul", 8 to "Ago", 9 to "Sep", 10 to "Oct", 11 to "Nov", 12 to "Dic",
                    )
                    Text(
                        text = "Mes del año",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(months) { (mVal, mLabel) ->
                            RecurrenceFilterChip(
                                label = mLabel,
                                selected = uiState.monthOfYear == mVal,
                                onClick = { onMonthOfYearSelected(mVal) },
                            )
                        }
                    }
                }

                if (uiState.frequency == RecurrenceFrequency.MONTHLY ||
                    uiState.frequency == RecurrenceFrequency.MULTI_MONTH ||
                    uiState.frequency == RecurrenceFrequency.YEARLY
                ) {
                    OutlinedTextField(
                        value = uiState.dayOfMonthInput,
                        onValueChange = onDayOfMonthInputChanged,
                        label = { Text("Día del mes (1–31)") },
                        isError = uiState.dayOfMonthError != null,
                        supportingText = {
                            val support = uiState.dayOfMonthError
                                ?: if (uiState.frequency == RecurrenceFrequency.YEARLY) {
                                    "Para el 29 de febrero en años no bisiestos, se ejecutará el 28 de febrero."
                                } else {
                                    "En meses con menos días se ejecutará el último día real del mes."
                                }
                            Text(
                                text = support,
                                color = if (uiState.dayOfMonthError != null) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    colors.textSecondary
                                },
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(10.dp),
                        colors = recurrenceTextFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                uiState.nextExecutionPreviewAt?.let { nextAt ->
                    Surface(
                        color = colors.primaryContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = null,
                                tint = colors.onPrimaryContainer,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = "Próxima ejecución: ${nextAt.toRecurrenceDateText()}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.onPrimaryContainer,
                            )
                        }
                    }
                }
            }

            // Sección 4: Modo de ejecución
            FormSectionCard(title = "Modo de ejecución") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    RecurrenceFilterChip(
                        label = "Automático",
                        selected = uiState.mode == RecurrenceExecutionMode.AUTOMATIC,
                        onClick = { onModeSelected(RecurrenceExecutionMode.AUTOMATIC) },
                    )
                    RecurrenceFilterChip(
                        label = "Pendiente de confirmar",
                        selected = uiState.mode == RecurrenceExecutionMode.PENDING,
                        onClick = { onModeSelected(RecurrenceExecutionMode.PENDING) },
                    )
                }
                Text(
                    text = if (uiState.mode == RecurrenceExecutionMode.AUTOMATIC) {
                        "Se registra directamente al llegar la fecha sin requerir confirmación."
                    } else {
                        "Crea un aviso en Pendientes para que revises importe y fecha antes de afectar caja."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }

            // Sección 5: Vigencia (plegable para mantener el formulario compacto)
            FintechCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 20.dp,
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { validityExpanded = !validityExpanded },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Vigencia y fechas",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.primary,
                            )
                            val summary = if (uiState.endDateInput.isBlank()) {
                                "Inicio: ${uiState.startDateInput} · Sin fecha fin"
                            } else {
                                "Del ${uiState.startDateInput} al ${uiState.endDateInput}"
                            }
                            Text(
                                text = summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                            )
                        }
                        Icon(
                            imageVector = if (validityExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = if (validityExpanded) "Ocultar vigencia" else "Mostrar vigencia",
                            tint = colors.primary,
                        )
                    }

                    AnimatedVisibility(visible = validityExpanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            DatePickerField(
                                label = "Fecha de inicio (obligatoria)",
                                value = uiState.startDateInput,
                                errorText = uiState.startDateError,
                                onDateSelected = onStartDateChanged,
                            )
                            DatePickerField(
                                label = "Fecha de fin (opcional)",
                                value = uiState.endDateInput,
                                placeholder = "Sin fecha fin",
                                errorText = uiState.endDateError,
                                onDateSelected = onEndDateChanged,
                            )
                            if (uiState.endDateInput.isNotBlank()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                ) {
                                    TextButton(onClick = { onEndDateChanged("") }) {
                                        Text("Quitar fecha fin", color = colors.primary)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.size(8.dp))
        }
    }
}

@Composable
private fun FormSectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    val colors = FintechTheme.colors
    FintechCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = colors.primary,
            )
            content()
        }
    }
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun AccountChipGroup(
    title: String,
    accounts: List<Pair<String, String>>,
    selectedId: String,
    onSelect: (String) -> Unit,
) {
    val colors = FintechTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = colors.textPrimary,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            accounts.forEach { (id, name) ->
                RecurrenceFilterChip(
                    label = name,
                    selected = selectedId == id,
                    onClick = { onSelect(id) },
                )
            }
        }
    }
}

@Composable
private fun TypeSelectorChip(
    label: String,
    selected: Boolean,
    selectedContainerColor: androidx.compose.ui.graphics.Color,
    selectedContentColor: androidx.compose.ui.graphics.Color,
    selectedBorderColor: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FintechTheme.colors
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        shape = CircleShape,
        color = if (selected) selectedContainerColor else colors.surfaceElevated,
        border = BorderStroke(1.dp, if (selected) selectedBorderColor else colors.outline),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = if (selected) selectedContentColor else colors.textSecondary,
            )
        }
    }
}

@Composable
internal fun RecurrenceFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    leadingIcon: ImageVector? = null,
) {
    val colors = FintechTheme.colors
    FilterChip(
        selected = selected,
        onClick = onClick,
        shape = CircleShape,
        modifier = Modifier.heightIn(min = 48.dp),
        leadingIcon = leadingIcon?.let { icon ->
            {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
            }
        },
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                ),
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = colors.primary,
            selectedLabelColor = colors.onPrimary,
            selectedLeadingIconColor = colors.onPrimary,
            containerColor = colors.surfaceElevated,
            labelColor = colors.textPrimary,
            iconColor = colors.textSecondary,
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
internal fun DatePickerField(
    label: String,
    value: String,
    placeholder: String? = null,
    errorText: String? = null,
    onDateSelected: (String) -> Unit,
) {
    val context = LocalContext.current
    val colors = FintechTheme.colors
    val initialDate = value.toLocalDateOrNull() ?: LocalDate.now()

    val openPicker = {
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                onDateSelected(LocalDate.of(year, month + 1, dayOfMonth).format(DateTimeFormatter.ISO_LOCAL_DATE))
            },
            initialDate.year,
            initialDate.monthValue - 1,
            initialDate.dayOfMonth,
        ).show()
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.Button, onClick = openPicker),
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            enabled = false,
            readOnly = true,
            singleLine = true,
            label = { Text(label) },
            placeholder = placeholder?.let { { Text(it, color = colors.textSecondary) } },
            trailingIcon = {
                Icon(
                    imageVector = Icons.Default.CalendarMonth,
                    contentDescription = "Seleccionar fecha",
                    tint = colors.primary,
                )
            },
            isError = errorText != null,
            supportingText = errorText?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                disabledTextColor = colors.textPrimary,
                disabledBorderColor = if (errorText != null) MaterialTheme.colorScheme.error else colors.outline,
                disabledLabelColor = colors.textSecondary,
                disabledPlaceholderColor = colors.textSecondary,
                disabledTrailingIconColor = colors.primary,
                disabledContainerColor = colors.surface,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun recurrenceTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = FintechTheme.colors.primary,
    unfocusedBorderColor = FintechTheme.colors.outline,
    focusedLabelColor = FintechTheme.colors.primary,
    unfocusedLabelColor = FintechTheme.colors.textSecondary,
    cursorColor = FintechTheme.colors.primary,
    focusedTextColor = FintechTheme.colors.textPrimary,
    unfocusedTextColor = FintechTheme.colors.textPrimary,
)
