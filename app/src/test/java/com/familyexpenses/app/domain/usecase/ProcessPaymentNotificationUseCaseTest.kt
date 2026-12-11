package com.familyexpenses.app.domain.usecase

import com.familyexpenses.app.core.model.DetectedPaymentStatus
import com.familyexpenses.app.core.model.TransactionType
import com.familyexpenses.app.data.local.dao.DetectedPaymentDao
import com.familyexpenses.app.data.local.dao.TransactionDao
import com.familyexpenses.app.data.local.entity.DetectedPaymentEntity
import com.familyexpenses.app.data.local.entity.TransactionEntity
import com.familyexpenses.app.data.repository.ExpenseRepository
import com.familyexpenses.app.data.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProcessPaymentNotificationUseCaseTest {

    private val detectedPayments = MutableStateFlow<List<DetectedPaymentEntity>>(emptyList())
    private val transactions = MutableStateFlow<List<TransactionEntity>>(emptyList())
    private var detectionEnabled = true
    private val enabledSources = mutableMapOf<String, Boolean>()

    private val fakeDetectedDao = object : DetectedPaymentDao {
        override fun observePendingPayments(): Flow<List<DetectedPaymentEntity>> =
            detectedPayments.map { list -> list.filter { it.status == DetectedPaymentStatus.PENDING } }

        override fun observePendingCount(): Flow<Int> =
            observePendingPayments().map { it.size }

        override suspend fun insert(payment: DetectedPaymentEntity) {
            detectedPayments.value = detectedPayments.value + payment
        }

        override suspend fun findRecentDuplicate(
            amountMinor: Long,
            minTimestamp: Long,
            maxTimestamp: Long,
        ): DetectedPaymentEntity? = detectedPayments.value.firstOrNull {
            it.amountMinor == amountMinor &&
                it.detectedAt in minTimestamp..maxTimestamp &&
                it.status != DetectedPaymentStatus.DISMISSED
        }

        override suspend fun updateStatus(id: String, status: DetectedPaymentStatus, linkedTransactionId: String?) {
            detectedPayments.value = detectedPayments.value.map {
                if (it.id == id) it.copy(status = status, linkedTransactionId = linkedTransactionId) else it
            }
        }

        override suspend fun getById(id: String): DetectedPaymentEntity? =
            detectedPayments.value.firstOrNull { it.id == id }

        override suspend fun dismissAllPending() {
            detectedPayments.value = detectedPayments.value.map {
                if (it.status == DetectedPaymentStatus.PENDING) it.copy(status = DetectedPaymentStatus.DISMISSED) else it
            }
        }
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

    private val fakePrefs = object : UserPreferencesRepository {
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
        override fun isPaymentDetectionEnabled(): Boolean = detectionEnabled
        override fun isPaymentSourceEnabled(sourceKey: String): Boolean = enabledSources[sourceKey] ?: true
    }

    private val useCase = ProcessPaymentNotificationUseCase(
        detectedPaymentDao = fakeDetectedDao,
        expenseRepository = ExpenseRepository(fakeTransactionDao),
        userPreferencesRepository = fakePrefs,
    )

    @Test
    fun `ignores notification when detection is disabled`() = runTest {
        detectionEnabled = false
        val inserted = useCase(
            packageName = "com.imaginecurve.curve.prd",
            title = "Curve",
            text = "Has pagado 14,50 € en Mercadona",
            detectedAt = 1_000_000L,
        )
        assertFalse(inserted)
        assertTrue(detectedPayments.value.isEmpty())
    }

    @Test
    fun `prevents duplicate across Google Wallet and Curve within 2 minutes`() = runTest {
        val first = useCase(
            packageName = "com.google.android.apps.walletnfcrel",
            title = "Mercadona",
            text = "14,50 € con Mastercard •••• 1234",
            detectedAt = 1_000_000L,
        )
        val second = useCase(
            packageName = "com.imaginecurve.curve.prd",
            title = "Curve",
            text = "Has pagado 14,50 € en Mercadona",
            detectedAt = 1_005_000L,
        )
        val thirdLater = useCase(
            packageName = "com.imaginecurve.curve.prd",
            title = "Curve",
            text = "Has pagado 14,50 € en Mercadona",
            detectedAt = 1_200_000L,
        )

        assertTrue(first)
        assertFalse(second)
        assertTrue(thirdLater)
        assertEquals(2, detectedPayments.value.size)
    }

    @Test
    fun `prevents duplicate when matching expense already exists within 2 minutes`() = runTest {
        transactions.value = listOf(
            TransactionEntity(
                id = "tx-existing",
                type = TransactionType.EXPENSE,
                amountMinor = 890L,
                payingAccountId = "acc-personal",
                responsibleAccountId = "acc-personal",
                categoryId = "cat-coffee",
                note = "Cafetería",
                occurredAt = 2_000_000L,
                createdAt = 2_000_000L,
            ),
        )

        val inserted = useCase(
            packageName = "com.samsung.android.spay",
            title = "Samsung Pay",
            text = "Pago realizado de 8,90 € en Cafetería",
            detectedAt = 2_030_000L,
        )

        assertFalse(inserted)
        assertTrue(detectedPayments.value.isEmpty())
    }
}
