package com.familyexpenses.app.core.model

enum class PaymentNotificationSource(
    val packageNames: Set<String>,
    val displayName: String,
) {
    CURVE(
        packageNames = setOf("com.imaginecurve.curve.prd"),
        displayName = "Curve",
    ),
    SAMSUNG_PAY(
        packageNames = setOf("com.samsung.android.spay", "com.samsung.android.samsungpay.gear"),
        displayName = "Samsung Pay",
    ),
    GOOGLE_WALLET(
        packageNames = setOf("com.google.android.apps.walletnfcrel"),
        displayName = "Google Wallet",
    ),
    CRYPTO_COM(
        packageNames = setOf("co.mona.android"),
        displayName = "Crypto.com",
    ),
    ;

    companion object {
        fun fromPackageName(packageName: String): PaymentNotificationSource? =
            entries.firstOrNull { packageName in it.packageNames }
    }
}

enum class DetectedPaymentStatus {
    PENDING,
    CONFIRMED,
    DISMISSED,
}
