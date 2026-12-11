package com.familyexpenses.app.domain.usecase

import com.familyexpenses.app.core.model.DetectedPaymentStatus
import com.familyexpenses.app.core.model.TransactionType
import com.familyexpenses.app.data.local.TransactionRunner
import com.familyexpenses.app.data.local.dao.DetectedPaymentDao
import com.familyexpenses.app.domain.model.AddExpenseRequest
import com.familyexpenses.app.domain.model.AddExpenseResult
import javax.inject.Inject

class ConfirmDetectedPaymentUseCase @Inject constructor(
    private val detectedPaymentDao: DetectedPaymentDao,
    private val addExpenseUseCase: AddExpenseUseCase,
    private val transactionRunner: TransactionRunner,
) {

    suspend operator fun invoke(
        paymentId: String,
        amountMinor: Long,
        payingAccountId: String,
        responsibleAccountId: String,
        categoryId: String,
        note: String?,
        occurredAt: Long,
    ): AddExpenseResult = transactionRunner {
        val payment = detectedPaymentDao.getById(paymentId)
            ?: throw IllegalArgumentException("El pago detectado ya no existe.")
        require(payment.status == DetectedPaymentStatus.PENDING) {
            "Este pago detectado ya ha sido procesado."
        }

        val result = addExpenseUseCase(
            AddExpenseRequest(
                type = TransactionType.EXPENSE,
                amountMinor = amountMinor,
                payingAccountId = payingAccountId,
                responsibleAccountId = responsibleAccountId,
                categoryId = categoryId,
                note = note?.takeIf { it.isNotBlank() } ?: payment.merchant,
                occurredAt = occurredAt,
            ),
        )

        detectedPaymentDao.updateStatus(
            id = paymentId,
            status = DetectedPaymentStatus.CONFIRMED,
            linkedTransactionId = result.transactionId,
        )

        result
    }
}
