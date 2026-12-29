package com.familyexpenses.app.domain.usecase

import com.familyexpenses.app.core.model.TransactionType
import com.familyexpenses.app.core.model.TransferType
import com.familyexpenses.app.data.local.entity.CategoryEntity
import com.familyexpenses.app.data.local.entity.TransactionEntity
import com.familyexpenses.app.data.local.entity.TransferEntity
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import javax.inject.Inject
import kotlin.math.abs

enum class AnalysisSeriesType {
    BALANCE,
    INCOMES,
    EXPENSES,
}

data class AnalysisCategorySlice(
    val categoryId: String,
    val categoryName: String,
    val categoryIcon: String,
    val amountMinor: Long,
    val percentage: Float,
    val transactionCount: Int,
    val previousAmountMinor: Long? = null,
    val isIncome: Boolean = false,
)

data class AnalysisEvolutionBucket(
    val label: String,
    val fullLabel: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val amountMinor: Long?, // null => periodo futuro vacío (no cero ficticio)
    val transactionCount: Int,
) {
    val isFuture: Boolean get() = amountMinor == null
}

data class AnalysisResult(
    val totalMinor: Long,
    val averagePerBucketMinor: Long,
    val transactionCount: Int,
    val categorySlices: List<AnalysisCategorySlice>,
    val evolutionBuckets: List<AnalysisEvolutionBucket>,
    val totalIncomesMinor: Long = 0L,
    val totalExpensesMinor: Long = 0L,
    val previousTotalMinor: Long? = null,
    val deltaMinor: Long? = null,
    val deltaPercentage: Float? = null,
    val savingsRatePercent: Float? = null,
    val incomeCategorySlices: List<AnalysisCategorySlice> = emptyList(),
    val expenseCategorySlices: List<AnalysisCategorySlice> = emptyList(),
)

class ComputeAnalysisUseCase @Inject constructor(
    private val filterMovementsUseCase: FilterMovementsUseCase,
) {

    fun compute(
        transactions: List<TransactionEntity>,
        categories: List<CategoryEntity>,
        accountFilter: MovementAccountFilter,
        periodFilter: MovementPeriodFilter,
        seriesType: AnalysisSeriesType,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault(),
        transfers: List<TransferEntity> = emptyList(),
    ): AnalysisResult {
        val (periodStart, periodEnd) = filterMovementsUseCase.resolveDateRange(periodFilter)
        val (prevStart, prevEnd) = resolvePreviousDateRange(periodFilter, periodStart, periodEnd)

        val currentSnapshot = computePeriodSnapshot(
            transactions = transactions,
            transfers = transfers,
            accountFilter = accountFilter,
            seriesType = seriesType,
            periodStart = periodStart,
            periodEnd = periodEnd,
            zoneId = zoneId,
        )
        val previousSnapshot = computePeriodSnapshot(
            transactions = transactions,
            transfers = transfers,
            accountFilter = accountFilter,
            seriesType = seriesType,
            periodStart = prevStart,
            periodEnd = prevEnd,
            zoneId = zoneId,
        )

        val totalIncomesMinor = currentSnapshot.totalIncomesMinor
        val totalExpensesMinor = currentSnapshot.totalExpensesMinor
        val totalMinor = currentSnapshot.totalMinor
        val categoryMap = categories.associateBy { it.id }

        val incomeCategorySlices = if (seriesType == AnalysisSeriesType.INCOMES || seriesType == AnalysisSeriesType.BALANCE) {
            buildDirectionalSlices(
                transactions = currentSnapshot.matchingTransactions.filter { it.type == TransactionType.INCOME },
                transfers = currentSnapshot.matchingTransfers.filter { it.isIncoming },
                previousTransactions = previousSnapshot.matchingTransactions.filter { it.type == TransactionType.INCOME },
                previousTransfers = previousSnapshot.matchingTransfers.filter { it.isIncoming },
                categoryMap = categoryMap,
                totalMinor = totalIncomesMinor,
                isIncome = true,
            )
        } else {
            emptyList()
        }

        val expenseCategorySlices = if (seriesType == AnalysisSeriesType.EXPENSES || seriesType == AnalysisSeriesType.BALANCE) {
            buildDirectionalSlices(
                transactions = currentSnapshot.matchingTransactions.filter { it.type == TransactionType.EXPENSE },
                transfers = currentSnapshot.matchingTransfers.filter { !it.isIncoming },
                previousTransactions = previousSnapshot.matchingTransactions.filter { it.type == TransactionType.EXPENSE },
                previousTransfers = previousSnapshot.matchingTransfers.filter { !it.isIncoming },
                categoryMap = categoryMap,
                totalMinor = totalExpensesMinor,
                isIncome = false,
            )
        } else {
            emptyList()
        }

        val categorySlices = when (seriesType) {
            AnalysisSeriesType.INCOMES -> incomeCategorySlices
            AnalysisSeriesType.EXPENSES -> expenseCategorySlices
            AnalysisSeriesType.BALANCE -> buildBalanceCombinedSlices(
                current = currentSnapshot,
                previous = previousSnapshot,
                categoryMap = categoryMap,
            )
        }

        val previousTotalMinor = if (previousSnapshot.hasEntries) previousSnapshot.totalMinor else null
        val deltaMinor = previousTotalMinor?.let { totalMinor - it }
        val deltaPercentage = if (previousTotalMinor != null && previousTotalMinor != 0L) {
            ((totalMinor - previousTotalMinor).toDouble() * 100.0 / abs(previousTotalMinor).toDouble()).toFloat()
        } else {
            null
        }
        val savingsRatePercent = if (seriesType == AnalysisSeriesType.BALANCE && totalIncomesMinor > 0L) {
            ((totalIncomesMinor - totalExpensesMinor).toDouble() * 100.0 / totalIncomesMinor.toDouble()).toFloat()
        } else {
            null
        }

        val bucketsSpec = buildBuckets(periodFilter, periodStart, periodEnd)
        val txsWithDate = currentSnapshot.matchingTransactions.map { tx ->
            tx to Instant.ofEpochMilli(tx.occurredAt).atZone(zoneId).toLocalDate()
        }

        val evolutionBuckets = bucketsSpec.map { spec ->
            if (spec.startDate.isAfter(today)) {
                AnalysisEvolutionBucket(
                    label = spec.label,
                    fullLabel = spec.fullLabel,
                    startDate = spec.startDate,
                    endDate = spec.endDate,
                    amountMinor = null,
                    transactionCount = 0,
                )
            } else {
                val bucketTxs = txsWithDate.filter { (_, date) ->
                    !date.isBefore(spec.startDate) && !date.isAfter(spec.endDate)
                }
                val bucketTransfers = currentSnapshot.matchingTransfers.filter { transfer ->
                    !transfer.date.isBefore(spec.startDate) && !transfer.date.isAfter(spec.endDate)
                }
                val txAmount = if (seriesType == AnalysisSeriesType.BALANCE) {
                    bucketTxs.sumOf { (tx, _) ->
                        if (tx.type == TransactionType.INCOME) tx.amountMinor else -tx.amountMinor
                    }
                } else {
                    bucketTxs.sumOf { (tx, _) -> tx.amountMinor }
                }
                val transferAmount = if (seriesType == AnalysisSeriesType.BALANCE) {
                    bucketTransfers.sumOf { if (it.isIncoming) it.amountMinor else -it.amountMinor }
                } else {
                    bucketTransfers.sumOf { it.amountMinor }
                }
                AnalysisEvolutionBucket(
                    label = spec.label,
                    fullLabel = spec.fullLabel,
                    startDate = spec.startDate,
                    endDate = spec.endDate,
                    amountMinor = txAmount + transferAmount,
                    transactionCount = bucketTxs.size + bucketTransfers.size,
                )
            }
        }

        val elapsedBuckets = evolutionBuckets.filter { !it.isFuture }
        val averageMinor = if (elapsedBuckets.isNotEmpty()) {
            totalMinor / elapsedBuckets.size
        } else {
            0L
        }

        return AnalysisResult(
            totalMinor = totalMinor,
            averagePerBucketMinor = averageMinor,
            transactionCount = currentSnapshot.matchingTransactions.size + currentSnapshot.matchingTransfers.size,
            categorySlices = categorySlices,
            evolutionBuckets = evolutionBuckets,
            totalIncomesMinor = totalIncomesMinor,
            totalExpensesMinor = totalExpensesMinor,
            previousTotalMinor = previousTotalMinor,
            deltaMinor = deltaMinor,
            deltaPercentage = deltaPercentage,
            savingsRatePercent = savingsRatePercent,
            incomeCategorySlices = incomeCategorySlices,
            expenseCategorySlices = expenseCategorySlices,
        )
    }

    private fun computePeriodSnapshot(
        transactions: List<TransactionEntity>,
        transfers: List<TransferEntity>,
        accountFilter: MovementAccountFilter,
        seriesType: AnalysisSeriesType,
        periodStart: LocalDate,
        periodEnd: LocalDate,
        zoneId: ZoneId,
    ): PeriodSnapshot {
        // Excluir TransactionType.ADJUSTMENT y TransferType.REIMBURSEMENT.
        // TransferType.NORMAL solo cuenta al filtrar por una cuenta concreta (Opción A):
        // entrante = ingreso en destino, saliente = gasto en origen; en "Todas" se netea a 0.
        val matchingTransactions = transactions.filter { tx ->
            val matchesType = when (seriesType) {
                AnalysisSeriesType.EXPENSES -> tx.type == TransactionType.EXPENSE
                AnalysisSeriesType.INCOMES -> tx.type == TransactionType.INCOME
                AnalysisSeriesType.BALANCE -> tx.type == TransactionType.INCOME || tx.type == TransactionType.EXPENSE
            }
            if (!matchesType) return@filter false
            val matchesAccount = when (accountFilter) {
                MovementAccountFilter.All -> true
                is MovementAccountFilter.Account -> tx.responsibleAccountId == accountFilter.accountId
            }
            if (!matchesAccount) return@filter false
            val txDate = Instant.ofEpochMilli(tx.occurredAt).atZone(zoneId).toLocalDate()
            !txDate.isBefore(periodStart) && !txDate.isAfter(periodEnd)
        }

        val matchingTransfers: List<TransferAnalysisEntry> = when (accountFilter) {
            MovementAccountFilter.All -> emptyList()
            is MovementAccountFilter.Account -> {
                val accountId = accountFilter.accountId
                transfers.mapNotNull { transfer ->
                    if (transfer.type != TransferType.NORMAL) return@mapNotNull null
                    if (transfer.sourceAccountId == transfer.destinationAccountId) return@mapNotNull null
                    val transferDate = Instant.ofEpochMilli(transfer.occurredAt).atZone(zoneId).toLocalDate()
                    if (transferDate.isBefore(periodStart) || transferDate.isAfter(periodEnd)) return@mapNotNull null

                    val isIncoming = transfer.destinationAccountId == accountId
                    val isOutgoing = transfer.sourceAccountId == accountId
                    val applies = when (seriesType) {
                        AnalysisSeriesType.INCOMES -> isIncoming
                        AnalysisSeriesType.EXPENSES -> isOutgoing
                        AnalysisSeriesType.BALANCE -> isIncoming || isOutgoing
                    }
                    if (!applies) return@mapNotNull null

                    TransferAnalysisEntry(
                        amountMinor = transfer.amountMinor,
                        isIncoming = isIncoming,
                        date = transferDate,
                    )
                }
            }
        }

        val totalIncomesMinor = matchingTransactions
            .filter { it.type == TransactionType.INCOME }
            .sumOf { it.amountMinor } +
            matchingTransfers.filter { it.isIncoming }.sumOf { it.amountMinor }

        val totalExpensesMinor = matchingTransactions
            .filter { it.type == TransactionType.EXPENSE }
            .sumOf { it.amountMinor } +
            matchingTransfers.filter { !it.isIncoming }.sumOf { it.amountMinor }

        val totalMinor = when (seriesType) {
            AnalysisSeriesType.EXPENSES -> totalExpensesMinor
            AnalysisSeriesType.INCOMES -> totalIncomesMinor
            AnalysisSeriesType.BALANCE -> totalIncomesMinor - totalExpensesMinor
        }

        return PeriodSnapshot(
            matchingTransactions = matchingTransactions,
            matchingTransfers = matchingTransfers,
            totalIncomesMinor = totalIncomesMinor,
            totalExpensesMinor = totalExpensesMinor,
            totalMinor = totalMinor,
        )
    }

    private fun buildDirectionalSlices(
        transactions: List<TransactionEntity>,
        transfers: List<TransferAnalysisEntry>,
        previousTransactions: List<TransactionEntity>,
        previousTransfers: List<TransferAnalysisEntry>,
        categoryMap: Map<String, CategoryEntity>,
        totalMinor: Long,
        isIncome: Boolean,
    ): List<AnalysisCategorySlice> {
        val prevByCategory = previousTransactions
            .groupBy { it.categoryId }
            .mapValues { (_, txs) -> txs.sumOf { it.amountMinor } }

        val txSlices = transactions
            .groupBy { it.categoryId }
            .map { (categoryId, txs) ->
                val cat = categoryMap[categoryId]
                val sum = txs.sumOf { it.amountMinor }
                val pct = if (totalMinor > 0L) {
                    (abs(sum).toDouble() * 100.0 / totalMinor.toDouble()).toFloat()
                } else {
                    0f
                }
                val prevSum = prevByCategory[categoryId]?.takeIf { it != 0L }
                AnalysisCategorySlice(
                    categoryId = categoryId,
                    categoryName = cat?.name ?: "Sin categoría",
                    categoryIcon = cat?.icon ?: "category",
                    amountMinor = sum,
                    percentage = pct,
                    transactionCount = txs.size,
                    previousAmountMinor = prevSum,
                    isIncome = isIncome,
                )
            }

        val transferSlice = if (transfers.isNotEmpty()) {
            val transferSum = transfers.sumOf { it.amountMinor }
            val prevTransferSum = previousTransfers.sumOf { it.amountMinor }.takeIf { it != 0L }
            val pct = if (totalMinor > 0L) {
                (abs(transferSum).toDouble() * 100.0 / totalMinor.toDouble()).toFloat()
            } else {
                0f
            }
            listOf(
                AnalysisCategorySlice(
                    categoryId = TRANSFERS_SLICE_CATEGORY_ID,
                    categoryName = "Transferencias",
                    categoryIcon = "swap_horiz",
                    amountMinor = transferSum,
                    percentage = pct,
                    transactionCount = transfers.size,
                    previousAmountMinor = prevTransferSum,
                    isIncome = isIncome,
                ),
            )
        } else {
            emptyList()
        }

        return (txSlices + transferSlice)
            .sortedWith(
                compareByDescending<AnalysisCategorySlice> { abs(it.amountMinor) }
                    .thenBy { it.categoryName },
            )
    }

    private fun buildBalanceCombinedSlices(
        current: PeriodSnapshot,
        previous: PeriodSnapshot,
        categoryMap: Map<String, CategoryEntity>,
    ): List<AnalysisCategorySlice> {
        val grossTotalMinor = current.totalIncomesMinor + current.totalExpensesMinor
        val prevByCategory = previous.matchingTransactions
            .groupBy { it.categoryId }
            .mapValues { (_, txs) ->
                txs.sumOf { if (it.type == TransactionType.INCOME) it.amountMinor else -it.amountMinor }
            }

        val txSlices = current.matchingTransactions
            .groupBy { it.categoryId }
            .map { (categoryId, txs) ->
                val cat = categoryMap[categoryId]
                val sum = txs.sumOf { if (it.type == TransactionType.INCOME) it.amountMinor else -it.amountMinor }
                val pct = if (grossTotalMinor > 0L) {
                    (abs(sum).toDouble() * 100.0 / grossTotalMinor.toDouble()).toFloat()
                } else {
                    0f
                }
                AnalysisCategorySlice(
                    categoryId = categoryId,
                    categoryName = cat?.name ?: "Sin categoría",
                    categoryIcon = cat?.icon ?: "category",
                    amountMinor = sum,
                    percentage = pct,
                    transactionCount = txs.size,
                    previousAmountMinor = prevByCategory[categoryId]?.takeIf { it != 0L },
                    isIncome = sum > 0L,
                )
            }

        val transferSlice = if (current.matchingTransfers.isNotEmpty()) {
            val transferSum = current.matchingTransfers.sumOf { if (it.isIncoming) it.amountMinor else -it.amountMinor }
            val prevTransferSum = previous.matchingTransfers
                .sumOf { if (it.isIncoming) it.amountMinor else -it.amountMinor }
                .takeIf { it != 0L }
            val pct = if (grossTotalMinor > 0L) {
                (abs(transferSum).toDouble() * 100.0 / grossTotalMinor.toDouble()).toFloat()
            } else {
                0f
            }
            listOf(
                AnalysisCategorySlice(
                    categoryId = TRANSFERS_SLICE_CATEGORY_ID,
                    categoryName = "Transferencias",
                    categoryIcon = "swap_horiz",
                    amountMinor = transferSum,
                    percentage = pct,
                    transactionCount = current.matchingTransfers.size,
                    previousAmountMinor = prevTransferSum,
                    isIncome = transferSum > 0L,
                ),
            )
        } else {
            emptyList()
        }

        return (txSlices + transferSlice)
            .sortedWith(
                compareByDescending<AnalysisCategorySlice> { abs(it.amountMinor) }
                    .thenBy { it.categoryName },
            )
    }

    private fun resolvePreviousDateRange(
        periodFilter: MovementPeriodFilter,
        periodStart: LocalDate,
        periodEnd: LocalDate,
    ): Pair<LocalDate, LocalDate> = when (periodFilter) {
        is MovementPeriodFilter.Month -> {
            val prevMonth = periodFilter.yearMonth.minusMonths(1)
            prevMonth.atDay(1) to prevMonth.atEndOfMonth()
        }
        is MovementPeriodFilter.Year -> {
            val prevYear = periodFilter.year - 1
            LocalDate.of(prevYear, 1, 1) to LocalDate.of(prevYear, 12, 31)
        }
        is MovementPeriodFilter.Last12Months -> {
            val refMonth = YearMonth.from(periodFilter.referenceDate)
            val prevStartMonth = refMonth.minusMonths(23)
            val prevEndMonth = refMonth.minusMonths(12)
            prevStartMonth.atDay(1) to prevEndMonth.atEndOfMonth()
        }
        is MovementPeriodFilter.Custom -> {
            val spanDays = ChronoUnit.DAYS.between(periodStart, periodEnd) + 1
            periodStart.minusDays(spanDays) to periodStart.minusDays(1)
        }
    }

    private data class PeriodSnapshot(
        val matchingTransactions: List<TransactionEntity>,
        val matchingTransfers: List<TransferAnalysisEntry>,
        val totalIncomesMinor: Long,
        val totalExpensesMinor: Long,
        val totalMinor: Long,
    ) {
        val hasEntries: Boolean get() = matchingTransactions.isNotEmpty() || matchingTransfers.isNotEmpty()
    }

    private data class TransferAnalysisEntry(
        val amountMinor: Long,
        val isIncoming: Boolean,
        val date: LocalDate,
    )

    companion object {
        const val TRANSFERS_SLICE_CATEGORY_ID = "__transfers__"
    }

    private data class BucketSpec(
        val label: String,
        val fullLabel: String,
        val startDate: LocalDate,
        val endDate: LocalDate,
    )

    private fun buildBuckets(
        periodFilter: MovementPeriodFilter,
        periodStart: LocalDate,
        periodEnd: LocalDate,
    ): List<BucketSpec> {
        val esLocale = Locale("es", "ES")
        val shortMonthFormatter = DateTimeFormatter.ofPattern("MMM", esLocale)
        val fullMonthFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", esLocale)
        val shortDateFormatter = DateTimeFormatter.ofPattern("d/M", esLocale)
        val fullDateFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", esLocale)

        return when (periodFilter) {
            is MovementPeriodFilter.Month -> {
                val days = periodFilter.yearMonth.lengthOfMonth()
                (1..days).map { day ->
                    val date = periodFilter.yearMonth.atDay(day)
                    BucketSpec(
                        label = day.toString(),
                        fullLabel = date.format(fullDateFormatter),
                        startDate = date,
                        endDate = date,
                    )
                }
            }
            is MovementPeriodFilter.Last12Months -> {
                val endMonth = YearMonth.from(periodFilter.referenceDate)
                val startMonth = endMonth.minusMonths(11)
                (0..11).map { offset ->
                    val ym = startMonth.plusMonths(offset.toLong())
                    val start = ym.atDay(1)
                    val end = minOf(ym.atEndOfMonth(), periodFilter.referenceDate)
                    BucketSpec(
                        label = ym.format(shortMonthFormatter).replace(".", "").replaceFirstChar { it.uppercase() },
                        fullLabel = ym.format(fullMonthFormatter).replaceFirstChar { it.uppercase() },
                        startDate = start,
                        endDate = end,
                    )
                }
            }
            is MovementPeriodFilter.Year -> {
                (1..12).map { month ->
                    val ym = YearMonth.of(periodFilter.year, month)
                    BucketSpec(
                        label = ym.format(shortMonthFormatter).replace(".", "").replaceFirstChar { it.uppercase() },
                        fullLabel = ym.format(fullMonthFormatter).replaceFirstChar { it.uppercase() },
                        startDate = ym.atDay(1),
                        endDate = ym.atEndOfMonth(),
                    )
                }
            }
            is MovementPeriodFilter.Custom -> {
                val spanDays = ChronoUnit.DAYS.between(periodStart, periodEnd) + 1
                when {
                    spanDays <= 31L -> {
                        (0 until spanDays.toInt()).map { offset ->
                            val date = periodStart.plusDays(offset.toLong())
                            BucketSpec(
                                label = date.format(shortDateFormatter),
                                fullLabel = date.format(fullDateFormatter),
                                startDate = date,
                                endDate = date,
                            )
                        }
                    }
                    spanDays <= 120L -> {
                        val buckets = mutableListOf<BucketSpec>()
                        var cursor = periodStart
                        while (!cursor.isAfter(periodEnd)) {
                            val chunkEnd = minOf(cursor.plusDays(6), periodEnd)
                            buckets += BucketSpec(
                                label = cursor.format(shortDateFormatter),
                                fullLabel = "${cursor.format(fullDateFormatter)} – ${chunkEnd.format(fullDateFormatter)}",
                                startDate = cursor,
                                endDate = chunkEnd,
                            )
                            cursor = chunkEnd.plusDays(1)
                        }
                        buckets
                    }
                    spanDays <= 730L -> {
                        val startMonth = YearMonth.from(periodStart)
                        val endMonth = YearMonth.from(periodEnd)
                        val buckets = mutableListOf<BucketSpec>()
                        var ym = startMonth
                        val monthYearShort = DateTimeFormatter.ofPattern("MMM yy", esLocale)
                        while (!ym.isAfter(endMonth)) {
                            val bStart = maxOf(ym.atDay(1), periodStart)
                            val bEnd = minOf(ym.atEndOfMonth(), periodEnd)
                            buckets += BucketSpec(
                                label = ym.format(monthYearShort).replace(".", "").replaceFirstChar { it.uppercase() },
                                fullLabel = ym.format(fullMonthFormatter).replaceFirstChar { it.uppercase() },
                                startDate = bStart,
                                endDate = bEnd,
                            )
                            ym = ym.plusMonths(1)
                        }
                        buckets
                    }
                    else -> {
                        (periodStart.year..periodEnd.year).map { yr ->
                            val bStart = maxOf(LocalDate.of(yr, 1, 1), periodStart)
                            val bEnd = minOf(LocalDate.of(yr, 12, 31), periodEnd)
                            BucketSpec(
                                label = yr.toString(),
                                fullLabel = "Año $yr",
                                startDate = bStart,
                                endDate = bEnd,
                            )
                        }
                    }
                }
            }
        }
    }
}
