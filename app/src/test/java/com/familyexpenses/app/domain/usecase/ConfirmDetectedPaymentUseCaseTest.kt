package com.familyexpenses.app.domain.usecase

import com.familyexpenses.app.core.model.AccountType
import com.familyexpenses.app.core.model.CategoryType
import com.familyexpenses.app.core.model.DetectedPaymentStatus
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ConfirmDetectedPaymentUseCaseTest {

    private val accounts = listOf(
        AccountEntity(
            id = "acc-personal",
            name = "Personal",
            type = AccountType.PERSONAL,
            currencyCode = "EUR",
            initialBalanceMinor = 0L,
            createdAt = 0L,
        ),
        AccountEntity(
            id = "acc-family",
            name = "Familia",
            type = AccountType.FAMILY,
            currencyCode = "EUR",
            initialBalanceMinor = 0L,
            createdAt = 0L,
        ),
    )
    private val categories = listOf(
        CategoryEntity(
            id = "cat-groceries",
            name = "Supermercado",
            icon = "cart",
            type = CategoryType.EXPENSE,
            orderIndex = 1,
            isFavorite = true,
            favoritePosition = 1,
            createdAt = 0L,
        ),
    )
    private val transactions = MutableStateFlow<List<TransactionEntity>>(emptyList())
    private val detectedPayments = MutableStateFlow(
        listOf(
            DetectedPaymentEntity(
                id = "det-1",
                sourcePackage = "com.imaginecurve.curve.prd",
                sourceAppName = "Curve",
                amountMinor = 2500L,
                merchant = "Mercadona",
                rawTitle = "Curve",
                rawText = "Has pagado 25,00 € en Mercadona",
                detectedAt = 5000L,
                status = DetectedPaymentStatus.PENDING,
            ),
        ),
    )

    private val fakeDetectedDao = object : DetectedPaymentDao {
        override fun observePendingPayments(): Flow<List<DetectedPaymentEntity>> =
            detectedPayments.map { list -> list.filter { it.status == DetectedPaymentStatus.PENDING } }
        override fun observePendingCount(): Flow<Int> = observePendingPayments().map { it.size }
        override suspend fun insert(payment: DetectedPaymentEntity) {
            detectedPayments.value = detectedPayments.value + payment
        }
        override suspend fun findRecentDuplicate(amountMinor: Long, minTimestamp: Long, maxTimestamp: Long): DetectedPaymentEntity? = null
        override suspend fun updateStatus(id: String, status: DetectedPaymentStatus, linkedTransactionId: String?) {
            detectedPayments.value = detectedPayments.value.map {
                if (it.id == id) it.copy(status = status, linkedTransactionId = linkedTransactionId) else it
            }
        }
        override suspend fun updateDetectedDetails(id: String, merchant: String, rawTitle: String, rawText: String) {
            detectedPayments.value = detectedPayments.value.map {
                if (it.id == id) it.copy(merchant = merchant, rawTitle = rawTitle, rawText = rawText) else it
            }
        }
        override suspend fun getById(id: String): DetectedPaymentEntity? =
            detectedPayments.value.firstOrNull { it.id == id }
        override suspend fun dismissAllPending() {}
    }

    private val fakeAccountDao = object : AccountDao {
        override suspend fun upsert(account: AccountEntity) {}
        override suspend fun upsertAll(accounts: List<AccountEntity>) {}
        override fun observeAccounts(): Flow<List<AccountEntity>> = flowOf(accounts)
        override suspend fun getAllAccounts(): List<AccountEntity> = accounts
        override suspend fun getAccountById(accountId: String): AccountEntity? = accounts.firstOrNull { it.id == accountId }
        override suspend fun countAccounts(): Int = accounts.size
        override suspend fun updateInitialBalance(accountId: String, initialBalanceMinor: Long) {}
    }

    private val fakeCategoryDao = object : CategoryDao {
        override suspend fun upsert(category: CategoryEntity) {}
        override suspend fun upsertAll(categories: List<CategoryEntity>) {}
        override fun observeCategories(): Flow<List<CategoryEntity>> = flowOf(categories)
        override fun observeActiveCategories(): Flow<List<CategoryEntity>> = flowOf(categories)
        override fun observeActiveCategoriesByType(type: CategoryType): Flow<List<CategoryEntity>> =
            flowOf(categories.filter { it.type == type })
        override fun observeFavoriteExpenseCategories(): Flow<List<CategoryEntity>> =
            flowOf(categories.filter { it.isFavorite })
        override suspend fun getCategoryById(categoryId: String): CategoryEntity? = categories.firstOrNull { it.id == categoryId }
        override suspend fun countCategories(): Int = categories.size
    }

    private val fakeTransactionDao = object : TransactionDao {
        override suspend fun insertTransaction(transaction: TransactionEntity) {
            transactions.value = transactions.value + transaction
        }
        override fun observeTransactions(): Flow<List<TransactionEntity>> = transactions
        override suspend fun getAllTransactions(): List<TransactionEntity> = transactions.value
        override suspend fun getTransactionById(transactionId: String): TransactionEntity? =
            transactions.value.firstOrNull { it.id == transactionId }
        override suspend fun deleteTransaction(transactionId: String) {
            transactions.value = transactions.value.filterNot { it.id == transactionId }
        }
    }

    private val directRunner = object : TransactionRunner {
        override suspend operator fun <R> invoke(block: suspend () -> R): R = block()
    }

    @Test
    fun `confirming detected payment creates expense with advance and marks confirmed`() = runTest {
        val addExpenseUseCase = AddExpenseUseCase(
            accountRepository = AccountRepository(fakeAccountDao),
            categoryRepository = CategoryRepository(fakeCategoryDao),
            expenseRepository = ExpenseRepository(fakeTransactionDao),
        )
        val confirmUseCase = ConfirmDetectedPaymentUseCase(
            detectedPaymentDao = fakeDetectedDao,
            addExpenseUseCase = addExpenseUseCase,
            transactionRunner = directRunner,
        )

        val result = confirmUseCase(
            paymentId = "det-1",
            amountMinor = 2500L,
            payingAccountId = "acc-personal",
            responsibleAccountId = "acc-family",
            categoryId = "cat-groceries",
            note = "Mercadona",
            occurredAt = 5000L,
        )

        assertTrue(result.isAdvance)
        assertEquals(1, transactions.value.size)
        val tx = transactions.value.first()
        assertEquals(2500L, tx.amountMinor)
        assertEquals("acc-personal", tx.payingAccountId)
        assertEquals("acc-family", tx.responsibleAccountId)

        val updatedPayment = fakeDetectedDao.getById("det-1")!!
        assertEquals(DetectedPaymentStatus.CONFIRMED, updatedPayment.status)
        assertEquals(result.transactionId, updatedPayment.linkedTransactionId)
    }
}
