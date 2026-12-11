package com.familyexpenses.app.feature.recurrence

import androidx.lifecycle.SavedStateHandle
import com.familyexpenses.app.core.model.AccountType
import com.familyexpenses.app.core.model.CategoryType
import com.familyexpenses.app.core.model.RecurrenceExecutionMode
import com.familyexpenses.app.core.model.RecurrenceFrequency
import com.familyexpenses.app.core.model.RecurrenceRuleStatus
import com.familyexpenses.app.core.model.TransactionType
import com.familyexpenses.app.data.local.dao.AccountDao
import com.familyexpenses.app.data.local.dao.CategoryDao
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RecurrenceFormViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var ruleDao: InMemoryRecurrenceRuleDao
    private lateinit var accountRepository: AccountRepository
    private lateinit var categoryRepository: CategoryRepository
    private lateinit var userPrefs: FakeUserPrefs
    private lateinit var manageUseCase: ManageRecurrenceRulesUseCase

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        ruleDao = InMemoryRecurrenceRuleDao()
        accountRepository = AccountRepository(FakeAccountDao())
        categoryRepository = CategoryRepository(FakeCategoryDao())
        userPrefs = FakeUserPrefs()
        manageUseCase = ManageRecurrenceRulesUseCase(ruleDao, RecurrenceCalculator())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(ruleId: String? = null): RecurrenceFormViewModel {
        val handle = if (ruleId != null) {
            SavedStateHandle(mapOf(RecurrenceFormViewModel.RULE_ID_ARG to ruleId))
        } else {
            SavedStateHandle()
        }
        return RecurrenceFormViewModel(
            savedStateHandle = handle,
            accountRepository = accountRepository,
            categoryRepository = categoryRepository,
            recurrenceRuleDao = ruleDao,
            userPreferencesRepository = userPrefs,
            manageRecurrenceRulesUseCase = manageUseCase,
            recurrenceCalculator = RecurrenceCalculator(),
        )
    }

    private fun TestScope.collectUiState(viewModel: RecurrenceFormViewModel) {
        backgroundScope.launch(testDispatcher) { viewModel.uiState.collect() }
    }

    @Test
    fun formatAndParseMinorAmountIsExactWithoutFloatRounding() {
        assertEquals("10,00", formatMinorAmountForInput(1000L))
        assertEquals("12,50", formatMinorAmountForInput(1250L))
        assertEquals("0,05", formatMinorAmountForInput(5L))

        assertEquals(1250L, parseInputToMinorAmountOrNull("12,50"))
        assertEquals(1250L, parseInputToMinorAmountOrNull("12.5"))
        assertEquals(1000L, parseInputToMinorAmountOrNull("10"))
        assertNull(parseInputToMinorAmountOrNull("0"))
        assertNull(parseInputToMinorAmountOrNull("-5"))
        assertNull(parseInputToMinorAmountOrNull("12,345"))
        assertNull(parseInputToMinorAmountOrNull(""))
    }

    @Test
    fun validationFailurePreservesFormValuesAndDoesNotEmitSavedEvent() = runTest {
        val vm = createViewModel()
        collectUiState(vm)

        var savedCount = 0
        backgroundScope.launch(testDispatcher) {
            vm.savedEvents.collect { savedCount++ }
        }

        vm.onNoteChanged("Internet")
        vm.onAmountChanged("12,345")
        vm.onDayOfMonthInputChanged("35")
        vm.onStartDateChanged("2026-12-10")
        vm.onEndDateChanged("2026-12-01")
        vm.saveRule()

        val state = vm.uiState.value
        assertEquals(0, savedCount)
        assertEquals("Internet", state.noteInput)
        assertEquals("12,345", state.amountInput)
        assertEquals("35", state.dayOfMonthInput)
        assertNotNull(state.amountError)
        assertNotNull(state.dayOfMonthError)
        assertNotNull(state.endDateError)
        assertTrue(ruleDao.rules.isEmpty())
    }

    @Test
    fun switchingToMultiMonthDefaultsIntervalToTwo() = runTest {
        val vm = createViewModel()
        collectUiState(vm)

        vm.onFrequencySelected(RecurrenceFrequency.MULTI_MONTH)
        assertEquals(2, vm.uiState.value.intervalCount)
    }

    @Test
    fun editingPausedAndArchivedRulePreservesStatusAndCreatedAt() = runTest {
        val originalCreatedAt = 1_700_000_000_000L
        val startAt = 1_796_083_200_000L // 2026-12-01 UTC
        val pausedRule = RecurrenceRuleEntity(
            id = "rule-paused",
            type = TransactionType.EXPENSE,
            payingAccountId = DatabaseSeeder.PERSONAL_ACCOUNT_ID,
            responsibleAccountId = DatabaseSeeder.FAMILY_ACCOUNT_ID,
            categoryId = "cat-exp",
            amountMinor = 2500L,
            note = "Luz",
            frequency = RecurrenceFrequency.MONTHLY,
            intervalCount = 1,
            dayOfMonth = 5,
            mode = RecurrenceExecutionMode.PENDING,
            status = RecurrenceRuleStatus.PAUSED,
            startAt = startAt,
            nextOccurrenceAt = startAt,
            createdAt = originalCreatedAt,
        )
        ruleDao.upsert(pausedRule)

        val vm = createViewModel("rule-paused")
        collectUiState(vm)

        var savedCount = 0
        backgroundScope.launch(testDispatcher) {
            vm.savedEvents.collect { savedCount++ }
        }

        assertEquals("25,00", vm.uiState.value.amountInput)
        assertEquals("5", vm.uiState.value.dayOfMonthInput)

        vm.onAmountChanged("30,50")
        vm.saveRule()

        assertEquals(1, savedCount)
        val updated = ruleDao.getRuleById("rule-paused")!!
        assertEquals(RecurrenceRuleStatus.PAUSED, updated.status)
        assertEquals(originalCreatedAt, updated.createdAt)
        assertEquals(3050L, updated.amountMinor)
    }

    @Test
    fun validCreateSavesRuleAndEmitsSavedEvent() = runTest {
        val vm = createViewModel()
        collectUiState(vm)

        var savedCount = 0
        backgroundScope.launch(testDispatcher) {
            vm.savedEvents.collect { savedCount++ }
        }

        vm.onNoteChanged("Alquiler")
        vm.onAmountChanged("850,00")
        vm.onDayOfMonthInputChanged("1")
        vm.onStartDateChanged("2026-12-01")
        vm.saveRule()

        assertEquals(1, savedCount)
        assertEquals(1, ruleDao.rules.size)
        val saved = ruleDao.rules.values.first()
        assertEquals("Alquiler", saved.note)
        assertEquals(85000L, saved.amountMinor)
        assertEquals(RecurrenceRuleStatus.ACTIVE, saved.status)
    }
}

private class InMemoryRecurrenceRuleDao : RecurrenceRuleDao {
    val rules = linkedMapOf<String, RecurrenceRuleEntity>()
    private val rulesFlow = MutableStateFlow<List<RecurrenceRuleEntity>>(emptyList())

    override suspend fun upsert(rule: RecurrenceRuleEntity) {
        rules[rule.id] = rule
        rulesFlow.value = rules.values.toList()
    }

    override suspend fun getActiveRules(): List<RecurrenceRuleEntity> =
        rules.values.filter { it.status == RecurrenceRuleStatus.ACTIVE }

    override fun observeRules(): Flow<List<RecurrenceRuleEntity>> = rulesFlow

    override fun observeRulesByStatus(status: RecurrenceRuleStatus): Flow<List<RecurrenceRuleEntity>> =
        flowOf(rules.values.filter { it.status == status })

    override suspend fun getRuleById(ruleId: String): RecurrenceRuleEntity? = rules[ruleId]

    override suspend fun updateNextOccurrence(ruleId: String, nextOccurrenceAt: Long) {
        rules[ruleId]?.let { upsert(it.copy(nextOccurrenceAt = nextOccurrenceAt)) }
    }

    override suspend fun updateStatus(ruleId: String, status: RecurrenceRuleStatus) {
        rules[ruleId]?.let { upsert(it.copy(status = status)) }
    }
}

private class FakeAccountDao : AccountDao {
    private val accounts = listOf(
        AccountEntity(
            id = DatabaseSeeder.FAMILY_ACCOUNT_ID,
            name = "Familia",
            type = AccountType.FAMILY,
            currencyCode = "EUR",
            initialBalanceMinor = 0L,
            createdAt = 1L,
        ),
        AccountEntity(
            id = DatabaseSeeder.PERSONAL_ACCOUNT_ID,
            name = "Personal",
            type = AccountType.PERSONAL,
            currencyCode = "EUR",
            initialBalanceMinor = 0L,
            createdAt = 2L,
        ),
    )

    override suspend fun upsert(account: AccountEntity) = Unit
    override suspend fun upsertAll(accounts: List<AccountEntity>) = Unit
    override fun observeAccounts(): Flow<List<AccountEntity>> = flowOf(accounts)
    override suspend fun getAllAccounts(): List<AccountEntity> = accounts
    override suspend fun getAccountById(accountId: String): AccountEntity? = accounts.firstOrNull { it.id == accountId }
    override suspend fun countAccounts(): Int = accounts.size
    override suspend fun updateInitialBalance(accountId: String, initialBalanceMinor: Long) = Unit
}

private class FakeCategoryDao : CategoryDao {
    private val categories = listOf(
        CategoryEntity(
            id = "cat-exp",
            name = "Hogar",
            type = CategoryType.EXPENSE,
            icon = "home",
            isFavorite = true,
            favoritePosition = 0,
            orderIndex = 0,
            createdAt = 1L,
        ),
        CategoryEntity(
            id = "cat-inc",
            name = "Nómina",
            type = CategoryType.INCOME,
            icon = "work",
            isFavorite = false,
            favoritePosition = null,
            orderIndex = 1,
            createdAt = 2L,
        ),
    )

    override suspend fun upsert(category: CategoryEntity) = Unit
    override suspend fun upsertAll(categories: List<CategoryEntity>) = Unit
    override fun observeCategories(): Flow<List<CategoryEntity>> = flowOf(categories)
    override fun observeActiveCategories(): Flow<List<CategoryEntity>> = flowOf(categories)
    override fun observeActiveCategoriesByType(type: CategoryType): Flow<List<CategoryEntity>> =
        flowOf(categories.filter { it.type == type })
    override fun observeFavoriteExpenseCategories(): Flow<List<CategoryEntity>> =
        flowOf(categories.filter { it.isFavorite })
    override suspend fun getCategoryById(categoryId: String): CategoryEntity? = categories.firstOrNull { it.id == categoryId }
    override suspend fun countCategories(): Int = categories.size
}

private class FakeUserPrefs : UserPreferencesRepository {
    private val privacy = MutableStateFlow(false)
    private val notifications = MutableStateFlow(true)
    override fun observePrivacyModeEnabled(): Flow<Boolean> = privacy
    override fun setPrivacyModeEnabled(enabled: Boolean) { privacy.value = enabled }
    override fun observeNotificationsEnabled(): Flow<Boolean> = notifications
    override fun setNotificationsEnabled(enabled: Boolean) { notifications.value = enabled }
    override fun getLastNotifiedPendingFingerprint(): String = ""
    override fun setLastNotifiedPendingFingerprint(fingerprint: String) = Unit
    override fun getLastExpensePayingAccountId(): String? = null
    override fun setLastExpensePayingAccountId(accountId: String) = Unit
    override fun getLastExpenseResponsibleAccountId(): String? = null
    override fun setLastExpenseResponsibleAccountId(accountId: String) = Unit
    override fun getLastExpenseCategoryId(): String? = null
    override fun setLastExpenseCategoryId(categoryId: String) = Unit
    override fun getLastIncomeAccountId(): String? = null
    override fun setLastIncomeAccountId(accountId: String) = Unit
    override fun getLastIncomeCategoryId(): String? = null
    override fun setLastIncomeCategoryId(categoryId: String) = Unit
    override fun getAccountIcon(accountId: String): String? = null
    override fun setAccountIcon(accountId: String, icon: String) = Unit
}
