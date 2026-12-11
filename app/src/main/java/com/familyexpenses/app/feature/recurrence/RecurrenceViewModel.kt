package com.familyexpenses.app.feature.recurrence

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.familyexpenses.app.core.model.RecurrenceRuleStatus
import com.familyexpenses.app.data.local.dao.RecurrenceOccurrenceDao
import com.familyexpenses.app.data.local.dao.RecurrenceRuleDao
import com.familyexpenses.app.data.local.entity.AccountEntity
import com.familyexpenses.app.data.local.entity.CategoryEntity
import com.familyexpenses.app.data.local.entity.RecurrenceOccurrenceEntity
import com.familyexpenses.app.data.local.entity.RecurrenceRuleEntity
import com.familyexpenses.app.data.repository.AccountRepository
import com.familyexpenses.app.data.repository.CategoryRepository
import com.familyexpenses.app.data.repository.UserPreferencesRepository
import com.familyexpenses.app.domain.usecase.ManagePendingOccurrencesUseCase
import com.familyexpenses.app.domain.usecase.ManageRecurrenceRulesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class RecurrenceViewModel @Inject constructor(
    accountRepository: AccountRepository,
    categoryRepository: CategoryRepository,
    recurrenceRuleDao: RecurrenceRuleDao,
    private val recurrenceOccurrenceDao: RecurrenceOccurrenceDao,
    userPreferencesRepository: UserPreferencesRepository,
    private val managePendingOccurrencesUseCase: ManagePendingOccurrencesUseCase,
    private val manageRecurrenceRulesUseCase: ManageRecurrenceRulesUseCase,
) : ViewModel() {

    private val localState = MutableStateFlow(RecurrenceLocalState())
    private val selectedRuleIdFlow = MutableStateFlow<String?>(null)
    private val pendingClockTick = MutableStateFlow(System.currentTimeMillis())

    private val selectedRuleOccurrencesFlow = selectedRuleIdFlow.flatMapLatest { ruleId ->
        if (ruleId == null) {
            flowOf(emptyList())
        } else {
            recurrenceOccurrenceDao.observeOccurrencesByRule(ruleId)
        }
    }

    val uiState: StateFlow<RecurrenceUiState> = combine(
        accountRepository.observeAccounts(),
        categoryRepository.observeCategories(),
        recurrenceRuleDao.observeRules(),
        pendingClockTick.flatMapLatest { now -> managePendingOccurrencesUseCase.observePendingOccurrences(now) },
        userPreferencesRepository.observePrivacyModeEnabled(),
        selectedRuleOccurrencesFlow,
        localState,
    ) { flowArray ->
        @Suppress("UNCHECKED_CAST")
        val accounts = flowArray[0] as List<AccountEntity>
        @Suppress("UNCHECKED_CAST")
        val categories = flowArray[1] as List<CategoryEntity>
        @Suppress("UNCHECKED_CAST")
        val rules = flowArray[2] as List<RecurrenceRuleEntity>
        @Suppress("UNCHECKED_CAST")
        val pendingOccurrences = flowArray[3] as List<RecurrenceOccurrenceEntity>
        val privacyEnabled = flowArray[4] as Boolean
        @Suppress("UNCHECKED_CAST")
        val detailOccurrences = flowArray[5] as List<RecurrenceOccurrenceEntity>
        val local = flowArray[6] as RecurrenceLocalState

        val selectedRuleForDetail = local.selectedRuleIdForDetail?.let { id ->
            rules.firstOrNull { it.id == id }
        }

        RecurrenceUiState(
            selectedTabIndex = local.selectedTabIndex,
            selectedStatusFilter = local.selectedStatusFilter,
            accountOptions = accounts,
            categoryOptions = categories,
            rules = rules,
            pendingOccurrences = pendingOccurrences,
            selectedRuleForDetail = selectedRuleForDetail,
            selectedRuleOccurrences = detailOccurrences,
            privacyModeEnabled = privacyEnabled,
            feedbackMessage = local.feedbackMessage,
            errorMessage = local.errorMessage,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RecurrenceUiState(),
    )

    fun onTabSelected(index: Int) {
        localState.update { it.copy(selectedTabIndex = index) }
    }

    fun onStatusFilterSelected(status: RecurrenceRuleStatus) {
        localState.update { it.copy(selectedStatusFilter = status) }
    }

    fun onSelectRuleDetail(ruleId: String?) {
        selectedRuleIdFlow.value = ruleId
        localState.update { it.copy(selectedRuleIdForDetail = ruleId) }
    }

    fun clearMessages() {
        localState.update { it.copy(feedbackMessage = null, errorMessage = null) }
    }

    fun refreshPendingTime(now: Long = System.currentTimeMillis()) {
        pendingClockTick.value = now
    }

    fun pauseRule(ruleId: String) {
        viewModelScope.launch {
            runCatching { manageRecurrenceRulesUseCase.pauseRule(ruleId) }
                .onSuccess { localState.update { it.copy(feedbackMessage = "Regla pausada.") } }
                .onFailure { err -> localState.update { it.copy(errorMessage = err.message ?: "No se pudo pausar la regla.") } }
        }
    }

    fun resumeRule(ruleId: String) {
        viewModelScope.launch {
            runCatching { manageRecurrenceRulesUseCase.resumeRule(ruleId) }
                .onSuccess { localState.update { it.copy(feedbackMessage = "Regla reactivada.") } }
                .onFailure { err -> localState.update { it.copy(errorMessage = err.message ?: "No se pudo reactivar la regla.") } }
        }
    }

    fun archiveRule(ruleId: String) {
        viewModelScope.launch {
            runCatching { manageRecurrenceRulesUseCase.archiveRule(ruleId) }
                .onSuccess { localState.update { it.copy(feedbackMessage = "Regla archivada.") } }
                .onFailure { err -> localState.update { it.copy(errorMessage = err.message ?: "No se pudo archivar la regla.") } }
        }
    }

    fun restoreRule(ruleId: String, newStartAt: Long? = null) {
        viewModelScope.launch {
            runCatching { manageRecurrenceRulesUseCase.restoreRule(ruleId, newStartAt) }
                .onSuccess { localState.update { it.copy(feedbackMessage = "Regla restaurada.") } }
                .onFailure { err -> localState.update { it.copy(errorMessage = err.message ?: "No se pudo restaurar la regla.") } }
        }
    }

    fun confirmOccurrence(occurrenceId: String, editedAmountMinor: Long? = null, editedScheduledAt: Long? = null) {
        viewModelScope.launch {
            runCatching { managePendingOccurrencesUseCase.confirmOccurrence(occurrenceId, editedAmountMinor, editedScheduledAt) }
                .onSuccess { localState.update { it.copy(feedbackMessage = "Movimiento confirmado y registrado.") } }
                .onFailure { err -> localState.update { it.copy(errorMessage = err.message ?: "No se pudo confirmar el movimiento.") } }
        }
    }

    fun confirmAllPendingOccurrences() {
        val ids = uiState.value.pendingOccurrences.map { it.id }
        if (ids.isEmpty()) return
        viewModelScope.launch {
            runCatching { managePendingOccurrencesUseCase.confirmMultipleOccurrences(ids) }
                .onSuccess { localState.update { it.copy(feedbackMessage = "${ids.size} movimientos confirmados.") } }
                .onFailure { err -> localState.update { it.copy(errorMessage = err.message ?: "No se pudieron confirmar los movimientos.") } }
        }
    }

    fun skipOccurrence(occurrenceId: String) {
        viewModelScope.launch {
            runCatching { managePendingOccurrencesUseCase.skipOccurrence(occurrenceId) }
                .onSuccess { localState.update { it.copy(feedbackMessage = "Ejecución omitida.") } }
                .onFailure { err -> localState.update { it.copy(errorMessage = err.message ?: "No se pudo omitir la ejecución.") } }
        }
    }

    fun postponeOccurrence(occurrenceId: String, newReviewAt: Long) {
        viewModelScope.launch {
            runCatching { managePendingOccurrencesUseCase.postponeOccurrence(occurrenceId, newReviewAt) }
                .onSuccess { localState.update { it.copy(feedbackMessage = "Recordatorio pospuesto.") } }
                .onFailure { err -> localState.update { it.copy(errorMessage = err.message ?: "No se pudo posponer el recordatorio.") } }
        }
    }
}

data class RecurrenceUiState(
    val selectedTabIndex: Int = 0,
    val selectedStatusFilter: RecurrenceRuleStatus = RecurrenceRuleStatus.ACTIVE,
    val accountOptions: List<AccountEntity> = emptyList(),
    val categoryOptions: List<CategoryEntity> = emptyList(),
    val rules: List<RecurrenceRuleEntity> = emptyList(),
    val pendingOccurrences: List<RecurrenceOccurrenceEntity> = emptyList(),
    val selectedRuleForDetail: RecurrenceRuleEntity? = null,
    val selectedRuleOccurrences: List<RecurrenceOccurrenceEntity> = emptyList(),
    val privacyModeEnabled: Boolean = false,
    val feedbackMessage: String? = null,
    val errorMessage: String? = null,
)

private data class RecurrenceLocalState(
    val selectedTabIndex: Int = 0,
    val selectedStatusFilter: RecurrenceRuleStatus = RecurrenceRuleStatus.ACTIVE,
    val selectedRuleIdForDetail: String? = null,
    val feedbackMessage: String? = null,
    val errorMessage: String? = null,
)
