package com.familyexpenses.app.data.repository

import com.familyexpenses.app.core.model.AccountType
import com.familyexpenses.app.data.local.dao.AccountDao
import com.familyexpenses.app.data.local.dao.BalanceAdjustmentDao
import com.familyexpenses.app.data.local.dao.TransactionDao
import com.familyexpenses.app.data.local.dao.TransferDao
import com.familyexpenses.app.domain.model.DashboardSummary
import com.familyexpenses.app.domain.usecase.ComputeAccountBalanceUseCase
import com.familyexpenses.app.domain.usecase.ComputeMonthlyNetResultUseCase
import com.familyexpenses.app.domain.usecase.ComputeNetDebtUseCase
import java.time.YearMonth
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf

@Singleton
class DashboardRepository @Inject constructor(
    private val accountDao: AccountDao,
    private val transactionDao: TransactionDao,
    private val transferDao: TransferDao,
    private val balanceAdjustmentDao: BalanceAdjustmentDao,
    private val computeAccountBalanceUseCase: ComputeAccountBalanceUseCase,
    private val computeNetDebtUseCase: ComputeNetDebtUseCase,
    private val computeMonthlyNetResultUseCase: ComputeMonthlyNetResultUseCase,
) {

    fun observeSummary(
        currentMonthFlow: Flow<YearMonth> = flowOf(YearMonth.now(ZoneId.systemDefault())),
    ): Flow<DashboardSummary> = combine(
        accountDao.observeAccounts(),
        transactionDao.observeTransactions(),
        transferDao.observeTransfers(),
        balanceAdjustmentDao.observeAdjustments(),
        currentMonthFlow,
    ) { accounts, transactions, transfers, adjustments, currentMonth ->
        val personalAccount = accounts.firstOrNull { it.type == AccountType.PERSONAL }
        val familyAccount = accounts.firstOrNull { it.type == AccountType.FAMILY }

        val personalCash = personalAccount?.let {
            computeAccountBalanceUseCase.compute(
                account = it,
                transactions = transactions,
                transfers = transfers,
                adjustments = adjustments,
            )
        } ?: 0L

        val familyCash = familyAccount?.let {
            computeAccountBalanceUseCase.compute(
                account = it,
                transactions = transactions,
                transfers = transfers,
                adjustments = adjustments,
            )
        } ?: 0L

        val netDebt = computeNetDebtUseCase.compute(
            accounts = accounts,
            transactions = transactions,
            transfers = transfers,
        )

        val zoneId = ZoneId.systemDefault()
        val personalMonthlyNet = personalAccount?.let {
            computeMonthlyNetResultUseCase.compute(
                accountId = it.id,
                transactions = transactions,
                transfers = transfers,
                yearMonth = currentMonth,
                zoneId = zoneId,
            )
        } ?: 0L
        val familyMonthlyNet = familyAccount?.let {
            computeMonthlyNetResultUseCase.compute(
                accountId = it.id,
                transactions = transactions,
                transfers = transfers,
                yearMonth = currentMonth,
                zoneId = zoneId,
            )
        } ?: 0L

        DashboardSummary(
            personalCashBalanceMinor = personalCash,
            familyCashBalanceMinor = familyCash,
            netDebtMinor = netDebt,
            personalMonthlyNetMinor = personalMonthlyNet,
            familyMonthlyNetMinor = familyMonthlyNet,
            currentMonthName = computeMonthlyNetResultUseCase.formatMonthName(currentMonth),
            personalAccountId = personalAccount?.id ?: com.familyexpenses.app.data.seed.DatabaseSeeder.PERSONAL_ACCOUNT_ID,
            personalAccountName = personalAccount?.name ?: "Personal",
            familyAccountId = familyAccount?.id ?: com.familyexpenses.app.data.seed.DatabaseSeeder.FAMILY_ACCOUNT_ID,
            familyAccountName = familyAccount?.name ?: "Familia",
        )
    }
}
