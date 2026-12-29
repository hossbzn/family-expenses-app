package com.familyexpenses.app.feature.analysis

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import com.familyexpenses.app.core.model.AccountType
import com.familyexpenses.app.data.local.entity.AccountEntity
import com.familyexpenses.app.domain.usecase.AnalysisCategorySlice
import com.familyexpenses.app.domain.usecase.AnalysisEvolutionBucket
import com.familyexpenses.app.domain.usecase.AnalysisSeriesType
import com.familyexpenses.app.domain.usecase.MovementPeriodFilter
import com.familyexpenses.app.ui.theme.FamilyExpensesTheme
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp")
class AnalysisScreenUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sampleAccounts = listOf(
        AccountEntity(id = "acc-family", name = "Familia", type = AccountType.FAMILY, currencyCode = "EUR", initialBalanceMinor = 0L, createdAt = 0L),
        AccountEntity(id = "acc-personal", name = "Personal", type = AccountType.PERSONAL, currencyCode = "EUR", initialBalanceMinor = 0L, createdAt = 0L),
    )

    private val sampleExpenseSlices = listOf(
        AnalysisCategorySlice(
            categoryId = "cat-groceries",
            categoryName = "Supermercado",
            categoryIcon = "shopping_cart",
            amountMinor = 120_00L,
            percentage = 60.0f,
            transactionCount = 3,
            previousAmountMinor = 100_00L,
            isIncome = false,
        ),
        AnalysisCategorySlice(
            categoryId = "cat-home",
            categoryName = "Hogar",
            categoryIcon = "home",
            amountMinor = 80_00L,
            percentage = 40.0f,
            transactionCount = 2,
            isIncome = false,
        ),
    )

    private val sampleIncomeSlices = listOf(
        AnalysisCategorySlice(
            categoryId = "cat-salary",
            categoryName = "Nómina",
            categoryIcon = "payments",
            amountMinor = 500_00L,
            percentage = 100.0f,
            transactionCount = 1,
            isIncome = true,
        ),
    )

    private val sampleBuckets = listOf(
        AnalysisEvolutionBucket(
            label = "Ene",
            fullLabel = "Enero 2026",
            startDate = LocalDate.of(2026, 1, 1),
            endDate = LocalDate.of(2026, 1, 31),
            amountMinor = 120_00L,
            transactionCount = 3,
        ),
        AnalysisEvolutionBucket(
            label = "Feb",
            fullLabel = "Febrero 2026",
            startDate = LocalDate.of(2026, 2, 1),
            endDate = LocalDate.of(2026, 2, 28),
            amountMinor = -80_00L,
            transactionCount = 2,
        ),
    )

    private fun renderAnalysis(state: AnalysisUiState, darkTheme: Boolean = false) {
        composeRule.setContent {
            FamilyExpensesTheme(darkTheme = darkTheme) {
                AnalysisScreen(
                    uiState = state,
                    onHomeClick = {},
                    onHistoryClick = {},
                    onTabSelected = {},
                    onAccountFilterSelected = {},
                    onSeriesTypeSelected = {},
                    onSelectMonthPeriod = {},
                    onSelectLast12MonthsPeriod = {},
                    onSelectYearPeriod = {},
                    onOpenCustomPeriod = {},
                    onDismissCustomPeriod = {},
                    onCustomPeriodSelected = { _, _ -> },
                    onPreviousPeriod = {},
                    onNextPeriod = {},
                    onCategoryClick = {},
                    onBucketClick = {},
                )
            }
        }
    }

    @Test
    fun categoriesTab_hidesAmountsPercentagesAndDeltas_whenPrivacyEnabled() {
        val state = AnalysisUiState(
            selectedTab = AnalysisTab.CATEGORIES,
            seriesType = AnalysisSeriesType.EXPENSES,
            accounts = sampleAccounts,
            periodLabel = "Diciembre 2026",
            comparisonPeriodLabel = "vs nov",
            totalMinor = 200_00L,
            previousTotalMinor = 250_00L,
            deltaMinor = -50_00L,
            deltaPercentage = -20.0f,
            transactionCount = 5,
            categorySlices = sampleExpenseSlices,
            expenseCategorySlices = sampleExpenseSlices,
            privacyModeEnabled = true,
        )

        renderAnalysis(state)

        composeRule.onNodeWithContentDescription("Mostrar importes").assertIsDisplayed()
        composeRule.onNodeWithText("Supermercado").assertIsDisplayed()
        composeRule.onNodeWithText("Hogar").assertIsDisplayed()
        composeRule.onNodeWithText("•• % vs nov").assertIsDisplayed()

        // Hero KPI + Donut center + 2 category rows = 4 masked amounts
        composeRule.onAllNodesWithText("•••• €").assertCountEquals(4)
        composeRule.onAllNodesWithText("•• %").assertCountEquals(2)

        // No real numbers leak
        composeRule.onAllNodesWithText("60,0 %").assertCountEquals(0)
        composeRule.onAllNodesWithText("40,0 %").assertCountEquals(0)
        composeRule.onAllNodesWithText("−20,0 % vs nov").assertCountEquals(0)
    }

    @Test
    fun categoriesTab_displaysPercentagesAndComparisonBadge_whenPrivacyDisabled() {
        val state = AnalysisUiState(
            selectedTab = AnalysisTab.CATEGORIES,
            seriesType = AnalysisSeriesType.EXPENSES,
            accounts = sampleAccounts,
            periodLabel = "Diciembre 2026",
            comparisonPeriodLabel = "vs nov",
            totalMinor = 200_00L,
            previousTotalMinor = 250_00L,
            deltaMinor = -50_00L,
            deltaPercentage = -20.0f,
            transactionCount = 5,
            categorySlices = sampleExpenseSlices,
            expenseCategorySlices = sampleExpenseSlices,
            privacyModeEnabled = false,
        )

        renderAnalysis(state)

        composeRule.onNodeWithContentDescription("Ocultar importes").assertIsDisplayed()
        composeRule.onNodeWithText("−20,0 % vs nov").assertIsDisplayed()
        composeRule.onNodeWithText("Supermercado").assertIsDisplayed()
        composeRule.onNodeWithText("60,0 %").assertIsDisplayed()
        composeRule.onNodeWithText("40,0 %").assertIsDisplayed()
        composeRule.onAllNodesWithText("•••• €").assertCountEquals(0)
    }

    @Test
    fun balanceTab_showsFlowCardSavingsRateAndSplitBreakdowns() {
        val state = AnalysisUiState(
            selectedTab = AnalysisTab.CATEGORIES,
            seriesType = AnalysisSeriesType.BALANCE,
            accounts = sampleAccounts,
            periodLabel = "Diciembre 2026",
            comparisonPeriodLabel = "vs nov",
            totalMinor = 300_00L,
            totalIncomesMinor = 500_00L,
            totalExpensesMinor = 200_00L,
            savingsRatePercent = 60.0f,
            transactionCount = 6,
            incomeCategorySlices = sampleIncomeSlices,
            expenseCategorySlices = sampleExpenseSlices,
            privacyModeEnabled = false,
        )

        renderAnalysis(state, darkTheme = true)

        composeRule.onNodeWithText("Flujo del periodo").assertIsDisplayed()
        composeRule.onNodeWithText("Resultado neto").assertIsDisplayed()
        composeRule.onNodeWithText("60,0 % ahorrado").assertIsDisplayed()
        composeRule.onNodeWithText("Desglose de gastos").assertIsDisplayed()
        composeRule.onNodeWithTag("analysis_list").performScrollToNode(hasText("Desglose de ingresos"))
        composeRule.onNodeWithText("Desglose de ingresos").assertIsDisplayed()
    }

    @Test
    fun balanceTab_masksSavingsRateAndAmounts_whenPrivacyEnabled() {
        val state = AnalysisUiState(
            selectedTab = AnalysisTab.CATEGORIES,
            seriesType = AnalysisSeriesType.BALANCE,
            accounts = sampleAccounts,
            periodLabel = "Diciembre 2026",
            comparisonPeriodLabel = "vs nov",
            totalMinor = 300_00L,
            totalIncomesMinor = 500_00L,
            totalExpensesMinor = 200_00L,
            savingsRatePercent = 60.0f,
            transactionCount = 6,
            incomeCategorySlices = sampleIncomeSlices,
            expenseCategorySlices = sampleExpenseSlices,
            privacyModeEnabled = true,
        )

        renderAnalysis(state, darkTheme = true)

        composeRule.onNodeWithText("Flujo del periodo").assertIsDisplayed()
        composeRule.onAllNodesWithText("60,0 % ahorrado").assertCountEquals(0)
        composeRule.onAllNodesWithText("•• %").assertCountEquals(3) // savings pill + 2 expense rows visible (income row may be offscreen)
    }

    @Test
    fun evolutionTab_masksAmountsAndScales_whenPrivacyEnabled_andShowsInspectorWhenBucketSelected() {
        val state = AnalysisUiState(
            selectedTab = AnalysisTab.EVOLUTION,
            seriesType = AnalysisSeriesType.BALANCE,
            accounts = sampleAccounts,
            periodFilter = MovementPeriodFilter.Year(2026),
            periodLabel = "Año 2026",
            averageLabel = "Media mensual",
            totalMinor = 40_00L,
            averagePerBucketMinor = 20_00L,
            transactionCount = 5,
            evolutionBuckets = sampleBuckets,
            selectedBucketStartDate = LocalDate.of(2026, 2, 1),
            privacyModeEnabled = true,
        )

        renderAnalysis(state)

        composeRule.onNodeWithText("Ene").assertIsDisplayed()
        composeRule.onNodeWithText("Feb").assertIsDisplayed()
        // "Febrero 2026" appears in both the inspector bar and the breakdown list
        composeRule.onAllNodesWithText("Febrero 2026").assertCountEquals(2)
        composeRule.onNodeWithText("Ver movs").assertIsDisplayed()
        composeRule.onNodeWithText("Media mensual").assertIsDisplayed()

        // No numeric scales or real figures leak in privacy mode
        composeRule.onAllNodesWithText("120 €").assertCountEquals(0)
        composeRule.onAllNodesWithText("120,00 €").assertCountEquals(0)
        composeRule.onAllNodesWithText("20,00 €").assertCountEquals(0)
        composeRule.onAllNodesWithText("0 €").assertCountEquals(0)
        composeRule.onAllNodesWithText("−80 €").assertCountEquals(0)
    }

    @Test
    @Config(sdk = [34], qualifiers = "w360dp-h800dp")
    fun evolutionMonthView_filtersOutEmptyZeroDaysInBreakdown_inDarkCompactScreen() {
        val dailyBuckets = (1..15).map { day ->
            AnalysisEvolutionBucket(
                label = day.toString(),
                fullLabel = "$day dic 2026",
                startDate = LocalDate.of(2026, 12, day),
                endDate = LocalDate.of(2026, 12, day),
                amountMinor = if (day == 5) 45_00L else 0L,
                transactionCount = if (day == 5) 2 else 0,
            )
        }
        val state = AnalysisUiState(
            selectedTab = AnalysisTab.EVOLUTION,
            seriesType = AnalysisSeriesType.EXPENSES,
            accounts = sampleAccounts,
            periodFilter = MovementPeriodFilter.Month(YearMonth.of(2026, 12)),
            periodLabel = "Diciembre 2026",
            averageLabel = "Media diaria",
            totalMinor = 45_00L,
            averagePerBucketMinor = 3_00L,
            transactionCount = 2,
            evolutionBuckets = dailyBuckets,
            privacyModeEnabled = false,
        )

        renderAnalysis(state, darkTheme = true)

        composeRule.onNodeWithText("Media diaria").assertIsDisplayed()
        composeRule.onNodeWithTag("analysis_list").performScrollToNode(hasText("Desglose por periodo"))
        composeRule.onNodeWithText("Desglose por periodo").assertIsDisplayed()
        composeRule.onNodeWithTag("analysis_list").performScrollToNode(hasText("5 dic 2026"))
        composeRule.onNodeWithText("5 dic 2026").assertIsDisplayed()
        // Empty days are excluded from the breakdown list
        composeRule.onAllNodesWithText("4 dic 2026").assertCountEquals(0)
        composeRule.onAllNodesWithText("0 mov.").assertCountEquals(0)
    }
}
