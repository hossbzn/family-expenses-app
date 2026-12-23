package com.familyexpenses.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.familyexpenses.app.core.model.DetectedPaymentStatus
import com.familyexpenses.app.data.local.entity.DetectedPaymentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DetectedPaymentDao {

    @Query("SELECT * FROM detected_payments WHERE status = 'PENDING' ORDER BY detectedAt DESC")
    fun observePendingPayments(): Flow<List<DetectedPaymentEntity>>

    @Query("SELECT COUNT(*) FROM detected_payments WHERE status = 'PENDING'")
    fun observePendingCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(payment: DetectedPaymentEntity)

    @Query(
        "SELECT * FROM detected_payments " +
            "WHERE amountMinor = :amountMinor " +
            "AND detectedAt BETWEEN :minTimestamp AND :maxTimestamp " +
            "AND status != 'DISMISSED' " +
            "LIMIT 1",
    )
    suspend fun findRecentDuplicate(
        amountMinor: Long,
        minTimestamp: Long,
        maxTimestamp: Long,
    ): DetectedPaymentEntity?

    @Query("UPDATE detected_payments SET status = :status, linkedTransactionId = :linkedTransactionId WHERE id = :id")
    suspend fun updateStatus(
        id: String,
        status: DetectedPaymentStatus,
        linkedTransactionId: String? = null,
    )

    @Query("UPDATE detected_payments SET merchant = :merchant, rawTitle = :rawTitle, rawText = :rawText WHERE id = :id")
    suspend fun updateDetectedDetails(
        id: String,
        merchant: String,
        rawTitle: String,
        rawText: String,
    )

    @Query("SELECT * FROM detected_payments WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): DetectedPaymentEntity?

    @Query("UPDATE detected_payments SET status = 'DISMISSED' WHERE status = 'PENDING'")
    suspend fun dismissAllPending()
}
