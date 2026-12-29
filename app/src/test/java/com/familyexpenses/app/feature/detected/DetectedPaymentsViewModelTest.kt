package com.familyexpenses.app.feature.detected

import com.familyexpenses.app.core.model.AccountType
import com.familyexpenses.app.core.model.CategoryType
import com.familyexpenses.app.core.model.DetectedPaymentStatus
import com.familyexpenses.app.core.model.TransactionSource
import com.familyexpenses.app.core.model.TransactionType
import com.familyexpenses.app.data.local.TransactionRunner
import com.familyexpenses.app.data.local.dao.AccountDao
import com.familyexpenses.app.data.local.dao.CategoryDao
import com.familyexpenses.app.data.local.dao.DetectedPaymentDao
import com.familyexpenses.app.data.local.dao.TransactionDao
import com.familyexpenses.app.data.local.entity.AccountEntity
import com.familyexpenses.app.data.local.entity.CategoryEntity
import com.familyexpenses.app.data.local.entity.DetectedPaymentEntity
import com.familyexpenses.app.data.local.entity.TransactionEntity
import com.familyexpenses.app.data.repository.AccountRepository
import com.familyexpenses.app.data.repository.CategoryRepository
import com.familyexpenses.app.data.repository.ExpenseRepository
import com.familyexpenses.app.data.repository.UserPreferencesRepository
import com.familyexpenses.app.domain.usecase.AddExpenseUseCase
import com.familyexpenses.app.domain.usecase.ConfirmDetectedPaymentUseCase
import com.familyexpenses.app.domain.usecase.ProcessPaymentNotificationUseCase
import com.familyexpenses.app.domain.usecase.SuggestCategoryForMerchantUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DetectedPaymentsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val personalAccount = AccountEntity(
        id = "account-personal",
        name = "Personal",
        type = AccountType.PERSONAL,
        currencyCode = "EUR",
        initialBalanceMinor = 0L,
        createdAt = 0L,
    )
    private val familyAccount = AccountEntity(
        id = "account-family",
        name = "Familia",
        type = AccountType.FAMILY,
        currencyCode = "EUR",
        initialBalanceMinor = 0L,
        createdAt = 0L,
    )
    private val coffeeCategory = CategoryEntity(
        id = "cat-coffee",
        name = "Café",
        icon = "local_cafe",
        type = CategoryType.EXPENSE,
        orderIndex = 1,
        isFavorite = true,
        favoritePosition = 1,
        createdAt = 0L,
    )
    private val groceriesCategory = CategoryEntity(
        id = "cat-groceries",
        name = "Supermercado",
        icon = "shopping_cart",
        type = CategoryType.EXPENSE,
        orderIndex = 2,
        isFavorite = true,
        favoritePosition = 2,
        createdAt = 0L,
    )

    private lateinit var pendingFlow: MutableStateFlow<List<DetectedPaymentEntity>>
    private lateinit var transactionsFlow: MutableStateFlow<List<TransactionEntity>>
    private lateinit var fakePrefs: FakeDetectedPrefs
    private lateinit var viewModel: DetectedPaymentsViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        pendingFlow = MutableStateFlow(emptyList())
        transactionsFlow = MutableStateFlow(emptyList())
        fakePrefs = FakeDetectedPrefs()

        val accounts = listOf(personalAccount, familyAccount)
        val categories = listOf(coffeeCategory, groceriesCategory)

        val fakeDetectedDao = object : DetectedPaymentDao {
            override fun observePendingPayments(): Flow<List<DetectedPaymentEntity>> =
                pendingFlow.map { list -> list.filter { it.status == DetectedPaymentStatus.PENDING } }
            override fun observePendingCount(): Flow<Int> = observePendingPayments().map { it.size }
            override suspend fun insert(payment: DetectedPaymentEntity) {
                pendingFlow.value = pendingFlow.value + payment
            }
            override suspend fun findRecentDuplicate(amountMinor: Long, minTimestamp: Long, maxTimestamp: Long): DetectedPaymentEntity? = null
            override suspend fun updateStatus(id: String, status: DetectedPaymentStatus, linkedTransactionId: String?) {
                pendingFlow.value = pendingFlow.value.map {
                    if (it.id == id) it.copy(status = status, linkedTransactionId = linkedTransactionId) else it
                }
            }
            override suspend fun updateDetectedDetails(id: String, merchant: String, rawTitle: String, rawText: String) {
                pendingFlow.value = pendingFlow.value.map {
                    if (it.id == id) it.copy(merchant = merchant, rawTitle = rawTitle, rawText = rawText) else it
                }
            }
            override suspend fun getById(id: String): DetectedPaymentEntity? =
                pendingFlow.value.firstOrNull { it.id == id }
            override suspend fun dismissAllPending() {
                pendingFlow.value = pendingFlow.value.map { it.copy(status = DetectedPaymentStatus.DISMISSED) }
            }
        }

        val fakeAccountDao = object : AccountDao {
            override suspend fun upsert(account: AccountEntity) {}
            override suspend fun upsertAll(accounts: List<AccountEntity>) {}
            override fun observeAccounts(): Flow<List<AccountEntity>> = flowOf(accounts)
            override suspend fun getAllAccounts(): List<AccountEntity> = accounts
            override suspend fun getAccountById(accountId: String): AccountEntity? =
                accounts.firstOrNull { it.id == accountId }
            override suspend fun countAccounts(): Int = accounts.size
            override suspend fun updateInitialBalance(accountId: String, initialBalanceMinor: Long) {}
        }

        val fakeCategoryDao = object : CategoryDao {
            override suspend fun upsert(category: CategoryEntity) {}
            override suspend fun upsertAll(categories: List<CategoryEntity>) {}
            override fun observeCategories(): Flow<List<CategoryEntity>> = flowOf(categories)
            override fun observeActiveCategories(): Flow<List<CategoryEntity>> = flowOf(categories)
            override fun observeActiveCategoriesByType(type: CategoryType): Flow<List<CategoryEntity>> =
                flowOf(categories.filter { it.type == type })
            override fun observeFavoriteExpenseCategories(): Flow<List<CategoryEntity>> =
                flowOf(categories.filter { it.isFavorite })
            override suspend fun getCategoryById(categoryId: String): CategoryEntity? =
                categories.firstOrNull { it.id == categoryId }
            override suspend fun countCategories(): Int = categories.size
        }

        val fakeTransactionDao = object : TransactionDao {
            override suspend fun insertTransaction(transaction: TransactionEntity) {
                transactionsFlow.value = transactionsFlow.value + transaction
            }
            override fun observeTransactions(): Flow<List<TransactionEntity>> = transactionsFlow
            override suspend fun getAllTransactions(): List<TransactionEntity> = transactionsFlow.value
            override suspend fun getTransactionById(transactionId: String): TransactionEntity? =
                transactionsFlow.value.firstOrNull { it.id == transactionId }
            override suspend fun deleteTransaction(transactionId: String) {
                transactionsFlow.value = transactionsFlow.value.filterNot { it.id == transactionId }
            }
        }

        val accountRepo = AccountRepository(fakeAccountDao)
        val categoryRepo = CategoryRepository(fakeCategoryDao)
        val expenseRepo = ExpenseRepository(fakeTransactionDao)
        val addExpenseUseCase = AddExpenseUseCase(accountRepo, categoryRepo, expenseRepo)
        val directRunner = object : TransactionRunner {
            override suspend fun <T> invoke(block: suspend () -> T): T = block()
        }

        viewModel = DetectedPaymentsViewModel(
            detectedPaymentDao = fakeDetectedDao,
            accountRepository = accountRepo,
            categoryRepository = categoryRepo,
            expenseRepository = expenseRepo,
            userPreferencesRepository = fakePrefs,
            confirmDetectedPaymentUseCase = ConfirmDetectedPaymentUseCase(fakeDetectedDao, addExpenseUseCase, directRunner),
            processPaymentNotificationUseCase = ProcessPaymentNotificationUseCase(fakeDetectedDao, expenseRepo, fakePrefs),
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `confirmQuick persists last detected config and propagates to other pending items`() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }
        pendingFlow.value = listOf(
            DetectedPaymentEntity(
                id = "det-1",
                sourcePackage = "com.imaginecurve.curve.prd",
                sourceAppName = "Curve",
                amountMinor = 250L,
                merchant = "Benevola Pasteleri",
                rawTitle = "Curve",
                rawText = "2.50€ - Benevola Pasteleri",
                detectedAt = 2000L,
                status = DetectedPaymentStatus.PENDING,
            ),
            DetectedPaymentEntity(
                id = "det-2",
                sourcePackage = "com.imaginecurve.curve.prd",
                sourceAppName = "Curve",
                amountMinor = 990L,
                merchant = "Cafeteria Nueva",
                rawTitle = "Curve",
                rawText = "9.90€ - Cafeteria Nueva",
                detectedAt = 1000L,
                status = DetectedPaymentStatus.PENDING,
            ),
        )
        advanceUntilIdle()

        val initialFirst = viewModel.uiState.value.pendingItems.first { it.id == "det-1" }
        assertEquals(DetectedSuggestionOrigin.DEFAULT, initialFirst.suggestionOrigin)

        // Usuario ajusta inline en la primera tarjeta: Pagado desde Personal, Gasto de Familia, Categoría Supermercado
        viewModel.onCardPayingAccountChanged("det-1", personalAccount.id)
        viewModel.onCardResponsibleAccountChanged("det-1", familyAccount.id)
        viewModel.onCardCategoryChanged("det-1", groceriesCategory.id)
        advanceUntilIdle()

        val overriddenFirst = viewModel.uiState.value.pendingItems.first { it.id == "det-1" }
        assertTrue(overriddenFirst.isAdvance)
        assertEquals(familyAccount.id, overriddenFirst.defaultResponsibleAccountId)
        assertEquals(groceriesCategory.id, overriddenFirst.suggestedCategoryId)

        // openReview hereda los overrides inline de la tarjeta
        viewModel.openReview(overriddenFirst)
        advanceUntilIdle()
        assertEquals(familyAccount.id, viewModel.uiState.value.reviewSheet?.responsibleAccountId)
        assertEquals(groceriesCategory.id, viewModel.uiState.value.reviewSheet?.categoryId)
        viewModel.dismissReview()

        // Al confirmar det-1, se persiste la configuración y det-2 adopta LAST_DETECTED inmediatamente
        viewModel.confirmQuick(overriddenFirst)
        advanceUntilIdle()

        assertEquals(personalAccount.id, fakePrefs.lastDetectedPaying)
        assertEquals(familyAccount.id, fakePrefs.lastDetectedResponsible)
        assertEquals(groceriesCategory.id, fakePrefs.lastDetectedCategory)

        val remainingSecond = viewModel.uiState.value.pendingItems.single()
        assertEquals("det-2", remainingSecond.id)
        assertEquals(DetectedSuggestionOrigin.LAST_DETECTED, remainingSecond.suggestionOrigin)
        assertEquals(personalAccount.id, remainingSecond.defaultPayingAccountId)
        assertEquals(familyAccount.id, remainingSecond.defaultResponsibleAccountId)
        assertEquals(groceriesCategory.id, remainingSecond.suggestedCategoryId)
        assertTrue(remainingSecond.isAdvance)
    }

    @Test
    fun `merchant history overrides last detected for responsible and category while source default applies for paying`() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }

        // Config previa: Curve -> Personal, último pago -> Familia / Café
        fakePrefs.sourceAccounts["CURVE"] = personalAccount.id
        fakePrefs.lastDetectedPaying = familyAccount.id
        fakePrefs.lastDetectedResponsible = personalAccount.id
        fakePrefs.lastDetectedCategory = coffeeCategory.id

        // Historial previo de Mercadona imputado a Familia / Supermercado
        transactionsFlow.value = listOf(
            TransactionEntity(
                id = "tx-prev",
                type = TransactionType.EXPENSE,
                amountMinor = 4200L,
                payingAccountId = personalAccount.id,
                responsibleAccountId = familyAccount.id,
                categoryId = groceriesCategory.id,
                occurredAt = 500L,
                note = "Mercadona",
                source = TransactionSource.MANUAL,
                createdAt = 500L,
            ),
        )
        pendingFlow.value = listOf(
            DetectedPaymentEntity(
                id = "det-merc",
                sourcePackage = "com.imaginecurve.curve.prd",
                sourceAppName = "Curve",
                amountMinor = 1800L,
                merchant = "Mercadona Valencia",
                rawTitle = "Curve",
                rawText = "18.00€ - Mercadona Valencia",
                detectedAt = 3000L,
                status = DetectedPaymentStatus.PENDING,
            ),
        )
        advanceUntilIdle()

        val item = viewModel.uiState.value.pendingItems.single()
        assertEquals(DetectedSuggestionOrigin.MERCHANT_HISTORY, item.suggestionOrigin)
        assertEquals(personalAccount.id, item.defaultPayingAccountId) // config por app fuente
        assertEquals(familyAccount.id, item.defaultResponsibleAccountId) // historial de comercio
        assertEquals(groceriesCategory.id, item.suggestedCategoryId) // historial de comercio
        assertTrue(item.isAdvance)
    }

    @Test
    fun `confirmReview persists updated settings and dismissPayment clears draft override`() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }
        pendingFlow.value = listOf(
            DetectedPaymentEntity(
                id = "det-r1",
                sourcePackage = "com.imaginecurve.curve.prd",
                sourceAppName = "Curve",
                amountMinor = 1200L,
                merchant = "Tienda Alpha",
                rawTitle = "Curve",
                rawText = "12.00€ - Tienda Alpha",
                detectedAt = 2000L,
                status = DetectedPaymentStatus.PENDING,
            ),
        )
        advanceUntilIdle()

        val item = viewModel.uiState.value.pendingItems.single()
        viewModel.openReview(item)
        viewModel.onReviewPayingAccountSelected(familyAccount.id)
        viewModel.onReviewResponsibleAccountSelected(personalAccount.id)
        viewModel.onReviewCategorySelected(coffeeCategory.id)
        viewModel.confirmReview()
        advanceUntilIdle()

        assertEquals(familyAccount.id, fakePrefs.lastDetectedPaying)
        assertEquals(personalAccount.id, fakePrefs.lastDetectedResponsible)
        assertEquals(coffeeCategory.id, fakePrefs.lastDetectedCategory)

        // Nuevo pago descartado no deja overrides residuales
        pendingFlow.value = listOf(
            DetectedPaymentEntity(
                id = "det-d1",
                sourcePackage = "com.imaginecurve.curve.prd",
                sourceAppName = "Curve",
                amountMinor = 500L,
                merchant = "Tienda Beta",
                rawTitle = "Curve",
                rawText = "5.00€ - Tienda Beta",
                detectedAt = 4000L,
                status = DetectedPaymentStatus.PENDING,
            ),
        )
        advanceUntilIdle()
        viewModel.onCardCategoryChanged("det-d1", groceriesCategory.id)
        viewModel.dismissPayment("det-d1")
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.pendingItems.isEmpty())
    }

    @Test
    fun `suggestForMerchant ignores generic merchant names like Curve`() {
        val pastTx = listOf(
            TransactionEntity(
                id = "tx-1",
                type = TransactionType.EXPENSE,
                amountMinor = 1000L,
                payingAccountId = personalAccount.id,
                responsibleAccountId = familyAccount.id,
                categoryId = groceriesCategory.id,
                occurredAt = 1000L,
                note = "Curve",
                source = TransactionSource.MANUAL,
                createdAt = 1000L,
            ),
        )
        val result = SuggestCategoryForMerchantUseCase.suggestForMerchant(
            merchant = "Curve",
            transactions = pastTx,
            activeExpenseCategories = listOf(coffeeCategory, groceriesCategory),
            activeAccountIds = setOf(personalAccount.id, familyAccount.id),
        )
        assertNull(result)
    }

    private class FakeDetectedPrefs : UserPreferencesRepository {
        val sourceAccounts = mutableMapOf<String, String>()
        var lastDetectedPaying: String? = null
        var lastDetectedResponsible: String? = null
        var lastDetectedCategory: String? = null

        override fun observePrivacyModeEnabled(): Flow<Boolean> = MutableStateFlow(false)
        override fun setPrivacyModeEnabled(enabled: Boolean) {}
        override fun observeNotificationsEnabled(): Flow<Boolean> = MutableStateFlow(true)
        override fun setNotificationsEnabled(enabled: Boolean) {}
        override fun getLastNotifiedPendingFingerprint(): String = ""
        override fun setLastNotifiedPendingFingerprint(fingerprint: String) {}
        override fun getLastExpensePayingAccountId(): String? = null
        override fun setLastExpensePayingAccountId(accountId: String) {}
        override fun getLastExpenseResponsibleAccountId(): String? = null
        override fun setLastExpenseResponsibleAccountId(accountId: String) {}
        override fun getLastExpenseCategoryId(): String? = null
        override fun setLastExpenseCategoryId(categoryId: String) {}
        override fun getLastIncomeAccountId(): String? = null
        override fun setLastIncomeAccountId(accountId: String) {}
        override fun getLastIncomeCategoryId(): String? = null
        override fun setLastIncomeCategoryId(categoryId: String) {}
        override fun getAccountIcon(accountId: String): String? = null
        override fun setAccountIcon(accountId: String, icon: String) {}
        override fun observePaymentDetectionEnabled(): Flow<Boolean> = MutableStateFlow(true)
        override fun isPaymentDetectionEnabled(): Boolean = true
        override fun getPaymentSourceDefaultAccountId(sourceKey: String): String? = sourceAccounts[sourceKey]
        override fun setPaymentSourceDefaultAccountId(sourceKey: String, accountId: String) {
            sourceAccounts[sourceKey] = accountId
        }
        override fun getLastDetectedPayingAccountId(): String? = lastDetectedPaying
        override fun setLastDetectedPayingAccountId(accountId: String) {
            lastDetectedPaying = accountId
        }
        override fun getLastDetectedResponsibleAccountId(): String? = lastDetectedResponsible
        override fun setLastDetectedResponsibleAccountId(accountId: String) {
            lastDetectedResponsible = accountId
        }
        override fun getLastDetectedCategoryId(): String? = lastDetectedCategory
        override fun setLastDetectedCategoryId(categoryId: String) {
            lastDetectedCategory = categoryId
        }
    }
}
