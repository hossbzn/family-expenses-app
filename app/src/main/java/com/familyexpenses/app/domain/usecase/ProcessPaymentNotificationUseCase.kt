package com.familyexpenses.app.domain.usecase

import com.familyexpenses.app.core.model.DetectedPaymentStatus
import com.familyexpenses.app.core.model.PaymentNotificationSource
import com.familyexpenses.app.core.model.TransactionType
import com.familyexpenses.app.data.local.dao.DetectedPaymentDao
import com.familyexpenses.app.data.local.entity.DetectedPaymentEntity
import com.familyexpenses.app.data.repository.ExpenseRepository
import com.familyexpenses.app.data.repository.UserPreferencesRepository
import java.util.UUID
import javax.inject.Inject
import kotlin.math.abs

class ProcessPaymentNotificationUseCase @Inject constructor(
    private val detectedPaymentDao: DetectedPaymentDao,
    private val expenseRepository: ExpenseRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
) {

    suspend operator fun invoke(
        packageName: String,
        title: String?,
        text: String?,
        detectedAt: Long = System.currentTimeMillis(),
        bypassEnabledCheck: Boolean = false,
    ): Boolean {
        val source = PaymentNotificationSource.fromPackageName(packageName) ?: return false

        if (!bypassEnabledCheck) {
            if (!userPreferencesRepository.isPaymentDetectionEnabled()) return false
            if (!userPreferencesRepository.isPaymentSourceEnabled(source.name)) return false
        }

        val parsed = PaymentNotificationParser.parse(packageName, title, text) ?: return false

        val minTs = detectedAt - DUPLICATE_WINDOW_MS
        val maxTs = detectedAt + DUPLICATE_WINDOW_MS

        val recentDuplicate = detectedPaymentDao.findRecentDuplicate(parsed.amountMinor, minTs, maxTs)
        if (recentDuplicate != null) {
            if (
                recentDuplicate.status == DetectedPaymentStatus.PENDING &&
                PaymentNotificationParser.isGenericMerchant(recentDuplicate.merchant) &&
                !PaymentNotificationParser.isGenericMerchant(parsed.merchant)
            ) {
                detectedPaymentDao.updateDetectedDetails(
                    id = recentDuplicate.id,
                    merchant = parsed.merchant,
                    rawTitle = title.orEmpty(),
                    rawText = text.orEmpty(),
                )
            }
            return false
        }

        val existingDuplicate = expenseRepository.getAllTransactions().any { tx ->
            tx.type == TransactionType.EXPENSE &&
                tx.amountMinor == parsed.amountMinor &&
                abs(tx.occurredAt - detectedAt) <= DUPLICATE_WINDOW_MS
        }
        if (existingDuplicate) return false

        detectedPaymentDao.insert(
            DetectedPaymentEntity(
                id = UUID.randomUUID().toString(),
                sourcePackage = packageName,
                sourceAppName = source.displayName,
                amountMinor = parsed.amountMinor,
                merchant = parsed.merchant,
                rawTitle = title.orEmpty(),
                rawText = text.orEmpty(),
                detectedAt = detectedAt,
                status = DetectedPaymentStatus.PENDING,
            ),
        )
        return true
    }

    companion object {
        const val DUPLICATE_WINDOW_MS: Long = 120_000L
    }
}
