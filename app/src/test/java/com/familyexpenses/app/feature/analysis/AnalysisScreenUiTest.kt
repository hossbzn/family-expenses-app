package com.familyexpenses.app.feature.analysis

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import com.familyexpenses.app.core.model.AccountType
import com.familyexpenses.app.data.local.entity.AccountEntity
import com.familyexpenses.app.domain.usecase.AnalysisCategorySlice
import com.familyexpenses.app.domain.usecase.AnalysisEvolutionBucket
import com.familyexpenses.app.domain.usecase.AnalysisSeriesType
import com.familyexpenses.app.ui.theme.FamilyExpensesTheme
import java.time.LocalDate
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

    private val sampleSlices = listOf(
        AnalysisCategorySlice(
            categoryId = "cat-groceries",
            categoryName = "Supermercado",
            categoryIcon = "shopping_cart",
            amountMinor = 120_00L,
            percentage = 60.0f,
            transactionCount = 3,
        ),
        AnalysisCategorySlice(
            categoryId = "cat-home",
            categoryName = "Hogar",
            categoryIcon = "home",
            amountMinor = 80_00L,
            percentage = 40.0f,
            transactionCount = 2,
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
            amountMinor = 80_00L,
            transactionCount = 2,
        ),
    )

    @Test
    fun categoriesTab_hidesAmountsAndPercentages_whenPrivacyEnabled() {
        val state = AnalysisUiState(
            selectedTab = AnalysisTab.CATEGORIES,
            seriesType = AnalysisSeriesType.EXPENSES,
            accounts = sampleAccounts,
            periodLabel = "Diciembre 2026",
            totalMinor = 200_00L,
            transactionCount = 5,
            categorySlices = sampleSlices,
            privacyModeEnabled = true,
        )

        composeRule.setContent {
            FamilyExpensesTheme(darkTheme = false) {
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

        // Category names remain visible
        composeRule.onNodeWithText("Supermercado").assertIsDisplayed()
        composeRule.onNodeWithText("Hogar").assertIsDisplayed()

        // Privacy masks appear for donut total and category amounts, and percentages are masked
        composeRule.onAllNodesWithText("•••• €").assertCountEquals(3)
        composeRule.onAllNodesWithText("•• %").assertCountEquals(2)

        // Numeric percentages and real figures do not leak
        composeRule.onAllNodesWithText("60,0 %").assertCountEquals(0)
        composeRule.onAllNodesWithText("40,0 %").assertCountEquals(0)
    }

    @Test
    fun categoriesTab_displaysPercentages_whenPrivacyDisabled() {
        val state = AnalysisUiState(
            selectedTab = AnalysisTab.CATEGORIES,
            seriesType = AnalysisSeriesType.EXPENSES,
            accounts = sampleAccounts,
            periodLabel = "Diciembre 2026",
            totalMinor = 200_00L,
            transactionCount = 5,
            categorySlices = sampleSlices,
            privacyModeEnabled = false,
        )

        composeRule.setContent {
            FamilyExpensesTheme(darkTheme = false) {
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

        composeRule.onNodeWithText("Supermercado").assertIsDisplayed()
        composeRule.onNodeWithText("60,0 %").assertIsDisplayed()
        composeRule.onNodeWithText("40,0 %").assertIsDisplayed()
        composeRule.onAllNodesWithText("•••• €").assertCountEquals(0)
    }

    @Test
    fun evolutionTab_masksAmountsAndPreservesPeriodLabels_whenPrivacyEnabled() {
        val state = AnalysisUiState(
            selectedTab = AnalysisTab.EVOLUTION,
            seriesType = AnalysisSeriesType.EXPENSES,
            accounts = sampleAccounts,
            periodLabel = "2026",
            totalMinor = 200_00L,
            averagePerBucketMinor = 100_00L,
            transactionCount = 5,
            evolutionBuckets = sampleBuckets,
            privacyModeEnabled = true,
        )

        composeRule.setContent {
            FamilyExpensesTheme(darkTheme = false) {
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

        composeRule.onNodeWithText("Ene").assertIsDisplayed()
        composeRule.onNodeWithText("Feb").assertIsDisplayed()
        // Total card + average card + first visible breakdown row are masked, and no real amounts leak
        composeRule.onAllNodesWithText("•••• €").assertCountEquals(3)
        composeRule.onAllNodesWithText("200,00 €").assertCountEquals(0)
        composeRule.onAllNodesWithText("100,00 €").assertCountEquals(0)
        composeRule.onAllNodesWithText("120,00 €").assertCountEquals(0)
    }
}
