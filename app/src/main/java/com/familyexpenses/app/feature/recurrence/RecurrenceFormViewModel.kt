package com.familyexpenses.app.feature.recurrence

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.familyexpenses.app.core.model.CategoryType
import com.familyexpenses.app.core.model.RecurrenceExecutionMode
import com.familyexpenses.app.core.model.RecurrenceFrequency
import com.familyexpenses.app.core.model.RecurrenceRuleStatus
import com.familyexpenses.app.core.model.TransactionType
import com.familyexpenses.app.data.local.dao.RecurrenceRuleDao
import com.familyexpenses.app.data.local.entity.AccountEntity
import com.familyexpenses.app.data.local.entity.CategoryEntity
import com.familyexpenses.app.data.local.entity.RecurrenceRuleEntity
import com.familyexpenses.app.data.repository.AccountRepository
import com.familyexpenses.app.data.repository.CategoryRepository
import com.familyexpenses.app.data.repository.UserPreferencesRepository
import com.familyexpenses.app.data.seed.DatabaseSeeder
import com.familyexpenses.app.domain.rule.RecurrenceCalculator
import com.familyexpenses.app.domain.usecase.ManageRecurrenceRulesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class RecurrenceFormViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    accountRepository: AccountRepository,
    categoryRepository: CategoryRepository,
    private val recurrenceRuleDao: RecurrenceRuleDao,
    userPreferencesRepository: UserPreferencesRepository,
    private val manageRecurrenceRulesUseCase: ManageRecurrenceRulesUseCase,
    private val recurrenceCalculator: RecurrenceCalculator,
) : ViewModel() {

    private val editingRuleIdArg: String? = savedStateHandle.get<String>(RULE_ID_ARG)?.takeIf { it.isNotBlank() }

    private val formState = MutableStateFlow(
        buildInitialFormState(savedStateHandle, editingRuleIdArg),
    )

    private val _savedEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val savedEvents: SharedFlow<Unit> = _savedEvents.asSharedFlow()

    init {
        if (editingRuleIdArg != null) {
            viewModelScope.launch {
                val rule = recurrenceRuleDao.getRuleById(editingRuleIdArg)
                if (rule != null) {
                    formState.update {
                        RecurrenceFormInternalState(
                            editingRuleId = rule.id,
                            originalStatus = rule.status,
                            originalCreatedAt = rule.createdAt,
                            isLoadingRule = false,
                            selectedType = rule.type,
                            selectedPayingAccountId = rule.payingAccountId,
                            selectedResponsibleAccountId = rule.responsibleAccountId,
                            selectedCategoryId = rule.categoryId,
                            amountInput = formatMinorAmountForInput(rule.amountMinor),
                            noteInput = rule.note.orEmpty(),
                            frequency = rule.frequency,
                            intervalCount = (rule.intervalCount ?: 2).let { count ->
                                if (count in VALID_MULTI_MONTH_INTERVALS) count else 2
                            },
                            dayOfWeek = rule.dayOfWeek ?: 1,
                            dayOfMonthInput = (rule.dayOfMonth ?: 1).toString(),
                            monthOfYear = rule.monthOfYear ?: 1,
                            mode = rule.mode,
                            startDateInput = rule.startAt.toIsoDateString(),
                            endDateInput = rule.endAt?.toIsoDateString().orEmpty(),
                        )
                    }
                } else {
                    formState.update {
                        it.copy(
                            isLoadingRule = false,
                            errorMessage = "No se encontró la regla seleccionada para editar.",
                        )
                    }
                }
            }
        }
    }

    val uiState: StateFlow<RecurrenceFormUiState> = combine(
        accountRepository.observeAccounts(),
        categoryRepository.observeCategories(),
        userPreferencesRepository.observePrivacyModeEnabled(),
        formState,
    ) { accounts, categories, privacyEnabled, form ->
        val activeAccounts = accounts.filter { !it.isArchived }
        val filteredCategories = categories.filter { category ->
            !category.isArchived && when (form.selectedType) {
                TransactionType.EXPENSE -> category.type == CategoryType.EXPENSE
                TransactionType.INCOME -> category.type == CategoryType.INCOME
                TransactionType.ADJUSTMENT -> false
            }
        }

        val payingAccountId = form.selectedPayingAccountId
            ?: activeAccounts.firstOrNull { it.id == DatabaseSeeder.PERSONAL_ACCOUNT_ID }?.id
            ?: activeAccounts.firstOrNull()?.id
            ?: ""

        val responsibleAccountId = form.selectedResponsibleAccountId
            ?: activeAccounts.firstOrNull { it.id == DatabaseSeeder.FAMILY_ACCOUNT_ID }?.id
            ?: activeAccounts.firstOrNull()?.id
            ?: ""

        val categoryId = form.selectedCategoryId
            ?.takeIf { id -> filteredCategories.any { it.id == id } }
            ?: filteredCategories.firstOrNull()?.id
            ?: ""

        val previewRule = buildDraftRule(form, payingAccountId, responsibleAccountId, categoryId)
        val previewNextExecutionAt = recurrenceCalculator.calculateFirstOccurrence(previewRule)

        RecurrenceFormUiState(
            editingRuleId = form.editingRuleId,
            originalStatus = form.originalStatus,
            isLoadingRule = form.isLoadingRule,
            selectedType = form.selectedType,
            selectedPayingAccountId = payingAccountId,
            selectedResponsibleAccountId = responsibleAccountId,
            selectedCategoryId = categoryId,
            amountInput = form.amountInput,
            noteInput = form.noteInput,
            frequency = form.frequency,
            intervalCount = form.intervalCount,
            dayOfWeek = form.dayOfWeek,
            dayOfMonthInput = form.dayOfMonthInput,
            monthOfYear = form.monthOfYear,
            mode = form.mode,
            startDateInput = form.startDateInput,
            endDateInput = form.endDateInput,
            nextExecutionPreviewAt = previewNextExecutionAt,
            accountOptions = activeAccounts,
            categoryOptions = filteredCategories,
            isSaving = form.isSaving,
            errorMessage = form.errorMessage,
            amountError = form.amountError,
            categoryError = form.categoryError,
            dayOfMonthError = form.dayOfMonthError,
            startDateError = form.startDateError,
            endDateError = form.endDateError,
            privacyModeEnabled = privacyEnabled,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RecurrenceFormUiState(
            editingRuleId = editingRuleIdArg,
            isLoadingRule = editingRuleIdArg != null,
        ),
    )

    fun onTypeSelected(type: TransactionType) {
        formState.update {
            it.copy(
                selectedType = type,
                selectedCategoryId = null,
                categoryError = null,
                errorMessage = null,
            )
        }
    }

    fun onPayingAccountSelected(accountId: String) {
        formState.update { it.copy(selectedPayingAccountId = accountId, errorMessage = null) }
    }

    fun onResponsibleAccountSelected(accountId: String) {
        formState.update { it.copy(selectedResponsibleAccountId = accountId, errorMessage = null) }
    }

    fun onCategorySelected(categoryId: String) {
        formState.update { it.copy(selectedCategoryId = categoryId, categoryError = null, errorMessage = null) }
    }

    fun onAmountChanged(value: String) {
        formState.update {
            it.copy(
                amountInput = value.filter { ch -> ch.isDigit() || ch == ',' || ch == '.' },
                amountError = null,
                errorMessage = null,
            )
        }
    }

    fun onNoteChanged(value: String) {
        formState.update { it.copy(noteInput = value, errorMessage = null) }
    }

    fun onFrequencySelected(frequency: RecurrenceFrequency) {
        formState.update { current ->
            val adjustedInterval = if (frequency == RecurrenceFrequency.MULTI_MONTH &&
                current.intervalCount !in VALID_MULTI_MONTH_INTERVALS
            ) {
                2
            } else {
                current.intervalCount
            }
            current.copy(
                frequency = frequency,
                intervalCount = adjustedInterval,
                dayOfMonthError = null,
                errorMessage = null,
            )
        }
    }

    fun onIntervalCountSelected(count: Int) {
        formState.update { it.copy(intervalCount = count, errorMessage = null) }
    }

    fun onDayOfWeekSelected(day: Int) {
        formState.update { it.copy(dayOfWeek = day, errorMessage = null) }
    }

    fun onDayOfMonthInputChanged(value: String) {
        val digitsOnly = value.filter { it.isDigit() }.take(2)
        formState.update {
            it.copy(
                dayOfMonthInput = digitsOnly,
                dayOfMonthError = null,
                errorMessage = null,
            )
        }
    }

    fun onMonthOfYearSelected(month: Int) {
        formState.update { it.copy(monthOfYear = month, errorMessage = null) }
    }

    fun onModeSelected(mode: RecurrenceExecutionMode) {
        formState.update { it.copy(mode = mode, errorMessage = null) }
    }

    fun onStartDateChanged(value: String) {
        formState.update { it.copy(startDateInput = value.filterDateInput(), startDateError = null, errorMessage = null) }
    }

    fun onEndDateChanged(value: String) {
        formState.update { it.copy(endDateInput = value.filterDateInput(), endDateError = null, errorMessage = null) }
    }

    fun clearErrorMessage() {
        formState.update { it.copy(errorMessage = null) }
    }

    fun saveRule() {
        val snapshot = uiState.value
        if (snapshot.isSaving) return

        var amountError: String? = null
        var categoryError: String? = null
        var dayOfMonthError: String? = null
        var startDateError: String? = null
        var endDateError: String? = null

        val amountMinor = parseInputToMinorAmountOrNull(snapshot.amountInput)
        if (amountMinor == null || amountMinor <= 0L) {
            amountError = "Introduce un importe válido mayor que cero (máx. 2 decimales)."
        }

        if (snapshot.selectedCategoryId.isBlank()) {
            categoryError = "Selecciona una categoría."
        }

        val requiresDayOfMonth = snapshot.frequency == RecurrenceFrequency.MONTHLY ||
            snapshot.frequency == RecurrenceFrequency.MULTI_MONTH ||
            snapshot.frequency == RecurrenceFrequency.YEARLY
        val parsedDayOfMonth = snapshot.dayOfMonthInput.toIntOrNull()
        if (requiresDayOfMonth && (parsedDayOfMonth == null || parsedDayOfMonth !in 1..31)) {
            dayOfMonthError = "Introduce un día válido entre 1 y 31."
        }

        val startAt = snapshot.startDateInput.toEpochMillisAtStartOfDayOrNull()
        if (startAt == null) {
            startDateError = "Selecciona una fecha de inicio válida."
        }

        val endAt = if (snapshot.endDateInput.isBlank()) {
            null
        } else {
            val parsed = snapshot.endDateInput.toEpochMillisAtStartOfDayOrNull()
            if (parsed == null) {
                endDateError = "Selecciona una fecha fin válida."
                null
            } else if (startAt != null && parsed < startAt) {
                endDateError = "La fecha fin debe ser igual o posterior a la de inicio."
                null
            } else {
                parsed
            }
        }

        val hasValidationErrors = listOf(
            amountError,
            categoryError,
            dayOfMonthError,
            startDateError,
            endDateError,
        ).any { it != null }

        if (hasValidationErrors) {
            formState.update {
                it.copy(
                    amountError = amountError,
                    categoryError = categoryError,
                    dayOfMonthError = dayOfMonthError,
                    startDateError = startDateError,
                    endDateError = endDateError,
                )
            }
            return
        }

        val isEditing = snapshot.editingRuleId != null
        val ruleId = snapshot.editingRuleId ?: UUID.randomUUID().toString()
        val effectiveInterval = if (snapshot.frequency == RecurrenceFrequency.MULTI_MONTH) {
            snapshot.intervalCount.takeIf { it in VALID_MULTI_MONTH_INTERVALS } ?: 2
        } else {
            1
        }

        val rule = RecurrenceRuleEntity(
            id = ruleId,
            type = snapshot.selectedType,
            payingAccountId = snapshot.selectedPayingAccountId,
            responsibleAccountId = if (snapshot.selectedType == TransactionType.EXPENSE) {
                snapshot.selectedResponsibleAccountId
            } else {
                snapshot.selectedPayingAccountId
            },
            categoryId = snapshot.selectedCategoryId,
            amountMinor = amountMinor!!,
            note = snapshot.noteInput.trim().takeIf { it.isNotBlank() },
            frequency = snapshot.frequency,
            intervalCount = effectiveInterval,
            dayOfWeek = snapshot.dayOfWeek,
            dayOfMonth = parsedDayOfMonth ?: 1,
            monthOfYear = snapshot.monthOfYear,
            mode = snapshot.mode,
            status = snapshot.originalStatus ?: RecurrenceRuleStatus.ACTIVE,
            startAt = startAt!!,
            endAt = endAt,
            nextOccurrenceAt = startAt,
            createdAt = formState.value.originalCreatedAt ?: System.currentTimeMillis(),
        )

        viewModelScope.launch {
            formState.update { it.copy(isSaving = true, errorMessage = null) }
            runCatching {
                if (isEditing) {
                    manageRecurrenceRulesUseCase.updateRule(rule)
                } else {
                    manageRecurrenceRulesUseCase.createRule(rule)
                }
            }.onSuccess {
                formState.update { it.copy(isSaving = false) }
                _savedEvents.tryEmit(Unit)
            }.onFailure { error ->
                formState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = error.message ?: "No se pudo guardar la regla.",
                    )
                }
            }
        }
    }

    private fun buildDraftRule(
        form: RecurrenceFormInternalState,
        payingAccountId: String,
        responsibleAccountId: String,
        categoryId: String,
    ): RecurrenceRuleEntity {
        val startAt = form.startDateInput.toEpochMillisAtStartOfDayOrNull() ?: System.currentTimeMillis()
        val endAt = form.endDateInput.toEpochMillisAtStartOfDayOrNull()
        val amountMinor = parseInputToMinorAmountOrNull(form.amountInput) ?: 1000L
        val safeDayOfMonth = (form.dayOfMonthInput.toIntOrNull() ?: 1).coerceIn(1, 31)
        val safeInterval = if (form.frequency == RecurrenceFrequency.MULTI_MONTH) {
            form.intervalCount.takeIf { it in VALID_MULTI_MONTH_INTERVALS } ?: 2
        } else {
            1
        }

        return RecurrenceRuleEntity(
            id = form.editingRuleId ?: "draft",
            type = form.selectedType,
            payingAccountId = payingAccountId,
            responsibleAccountId = if (form.selectedType == TransactionType.EXPENSE) responsibleAccountId else payingAccountId,
            categoryId = categoryId,
            amountMinor = amountMinor,
            note = form.noteInput.takeIf { it.isNotBlank() },
            frequency = form.frequency,
            intervalCount = safeInterval,
            dayOfWeek = form.dayOfWeek,
            dayOfMonth = safeDayOfMonth,
            monthOfYear = form.monthOfYear,
            mode = form.mode,
            status = form.originalStatus ?: RecurrenceRuleStatus.ACTIVE,
            startAt = startAt,
            endAt = endAt,
            nextOccurrenceAt = startAt,
            createdAt = form.originalCreatedAt ?: System.currentTimeMillis(),
        )
    }

    companion object {
        const val RULE_ID_ARG = "ruleId"
        const val PREFILL_TYPE_ARG = "prefillType"
        const val PREFILL_AMOUNT_MINOR_ARG = "prefillAmountMinor"
        const val PREFILL_CATEGORY_ID_ARG = "prefillCategoryId"
        const val PREFILL_PAYING_ACCOUNT_ID_ARG = "prefillPayingAccountId"
        const val PREFILL_RESPONSIBLE_ACCOUNT_ID_ARG = "prefillResponsibleAccountId"
        const val PREFILL_NOTE_ARG = "prefillNote"
        private val VALID_MULTI_MONTH_INTERVALS = listOf(2, 3, 6)

        private fun buildInitialFormState(
            savedStateHandle: SavedStateHandle,
            editingRuleId: String?,
        ): RecurrenceFormInternalState {
            if (editingRuleId != null) {
                return RecurrenceFormInternalState(
                    editingRuleId = editingRuleId,
                    isLoadingRule = true,
                )
            }
            val prefillType = savedStateHandle.get<String>(PREFILL_TYPE_ARG)
                ?.let { raw -> runCatching { TransactionType.valueOf(raw) }.getOrNull() }
                ?.takeIf { it == TransactionType.EXPENSE || it == TransactionType.INCOME }
                ?: TransactionType.EXPENSE
            val prefillAmountMinor = savedStateHandle.get<Long>(PREFILL_AMOUNT_MINOR_ARG) ?: 0L
            val prefillAmountInput = if (prefillAmountMinor > 0L) formatMinorAmountForInput(prefillAmountMinor) else ""
            val prefillCategoryId = savedStateHandle.get<String>(PREFILL_CATEGORY_ID_ARG)?.takeIf { it.isNotBlank() }
            val prefillPayingId = savedStateHandle.get<String>(PREFILL_PAYING_ACCOUNT_ID_ARG)?.takeIf { it.isNotBlank() }
            val prefillRespId = savedStateHandle.get<String>(PREFILL_RESPONSIBLE_ACCOUNT_ID_ARG)?.takeIf { it.isNotBlank() }
            val prefillNote = savedStateHandle.get<String>(PREFILL_NOTE_ARG).orEmpty()

            return RecurrenceFormInternalState(
                selectedType = prefillType,
                selectedPayingAccountId = prefillPayingId,
                selectedResponsibleAccountId = prefillRespId,
                selectedCategoryId = prefillCategoryId,
                amountInput = prefillAmountInput,
                noteInput = prefillNote,
            )
        }
    }
}

data class RecurrenceFormUiState(
    val editingRuleId: String? = null,
    val originalStatus: RecurrenceRuleStatus? = null,
    val isLoadingRule: Boolean = false,
    val selectedType: TransactionType = TransactionType.EXPENSE,
    val selectedPayingAccountId: String = "",
    val selectedResponsibleAccountId: String = "",
    val selectedCategoryId: String = "",
    val amountInput: String = "",
    val noteInput: String = "",
    val frequency: RecurrenceFrequency = RecurrenceFrequency.MONTHLY,
    val intervalCount: Int = 2,
    val dayOfWeek: Int = 1,
    val dayOfMonthInput: String = "1",
    val monthOfYear: Int = 1,
    val mode: RecurrenceExecutionMode = RecurrenceExecutionMode.AUTOMATIC,
    val startDateInput: String = defaultStartDateInput(),
    val endDateInput: String = "",
    val nextExecutionPreviewAt: Long? = null,
    val accountOptions: List<AccountEntity> = emptyList(),
    val categoryOptions: List<CategoryEntity> = emptyList(),
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val amountError: String? = null,
    val categoryError: String? = null,
    val dayOfMonthError: String? = null,
    val startDateError: String? = null,
    val endDateError: String? = null,
    val privacyModeEnabled: Boolean = false,
)

private data class RecurrenceFormInternalState(
    val editingRuleId: String? = null,
    val originalStatus: RecurrenceRuleStatus? = null,
    val originalCreatedAt: Long? = null,
    val isLoadingRule: Boolean = false,
    val selectedType: TransactionType = TransactionType.EXPENSE,
    val selectedPayingAccountId: String? = null,
    val selectedResponsibleAccountId: String? = null,
    val selectedCategoryId: String? = null,
    val amountInput: String = "",
    val noteInput: String = "",
    val frequency: RecurrenceFrequency = RecurrenceFrequency.MONTHLY,
    val intervalCount: Int = 2,
    val dayOfWeek: Int = 1,
    val dayOfMonthInput: String = "1",
    val monthOfYear: Int = 1,
    val mode: RecurrenceExecutionMode = RecurrenceExecutionMode.AUTOMATIC,
    val startDateInput: String = defaultStartDateInput(),
    val endDateInput: String = "",
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val amountError: String? = null,
    val categoryError: String? = null,
    val dayOfMonthError: String? = null,
    val startDateError: String? = null,
    val endDateError: String? = null,
)

private fun String.filterDateInput(): String = filter { it.isDigit() || it == '-' }.take(10)

private fun defaultStartDateInput(zoneId: ZoneId = ZoneId.systemDefault()): String {
    val today = LocalDate.now(zoneId)
    return today.format(DateTimeFormatter.ISO_LOCAL_DATE)
}
