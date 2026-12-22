package com.familyexpenses.app.domain.model

import com.familyexpenses.app.data.seed.DatabaseSeeder

data class DashboardSummary(
    val personalCashBalanceMinor: Long = 0L,
    val familyCashBalanceMinor: Long = 0L,
    val netDebtMinor: Long = 0L, // Positivo: Familia debe a Personal. Negativo: Personal debe a Familia.
    val personalMonthlyNetMinor: Long = 0L,
    val familyMonthlyNetMinor: Long = 0L,
    val currentMonthName: String = "",
    val personalAccountId: String = DatabaseSeeder.PERSONAL_ACCOUNT_ID,
    val personalAccountName: String = "Personal",
    val familyAccountId: String = DatabaseSeeder.FAMILY_ACCOUNT_ID,
    val familyAccountName: String = "Familia",
)
