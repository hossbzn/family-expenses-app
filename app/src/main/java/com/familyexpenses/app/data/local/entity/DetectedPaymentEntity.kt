package com.familyexpenses.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.familyexpenses.app.core.model.DetectedPaymentStatus

@Entity(
    tableName = "detected_payments",
    indices = [
        Index(value = ["status", "detectedAt"]),
        Index(value = ["amountMinor", "detectedAt"]),
    ],
)
data class DetectedPaymentEntity(
    @PrimaryKey val id: String,
    val sourcePackage: String,
    val sourceAppName: String,
    val amountMinor: Long,
    val merchant: String,
    val rawTitle: String,
    val rawText: String,
    val detectedAt: Long,
    val status: DetectedPaymentStatus,
    val linkedTransactionId: String? = null,
)
