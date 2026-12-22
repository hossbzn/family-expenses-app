package com.familyexpenses.app.feature.home

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import com.familyexpenses.app.core.model.AccountType
import com.familyexpenses.app.core.ui.PRIVACY_MASK
import com.familyexpenses.app.domain.model.HistoryItem
import com.familyexpenses.app.domain.model.MovementKind
import com.familyexpenses.app.ui.theme.FamilyExpensesTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp")
class HomeScreenUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun greetingForHour_returnsExpectedSpanishGreeting() {
        assertEquals("Buenos días", greetingForHour(6))
        assertEquals("Buenos días", greetingForHour(12))
        assertEquals("Buenas tardes", greetingForHour(13))
        assertEquals("Buenas tardes", greetingForHour(20))
        assertEquals("Buenas noches", greetingForHour(21))
        assertEquals("Buenas noches", greetingForHour(22))
        assertEquals("Buenas noches", greetingForHour(2))
    }

    @Test
    fun recentMovementRow_displaysNoteCategoryAndAdvanceDirection() {
        val advanceExpense = HistoryItem(
            id = "tx-1",
            kind = MovementKind.EXPENSE,
            amountMinor = 45_00L,
            occurredAt = System.currentTimeMillis(),
            createdAt = System.currentTimeMillis(),
            payingAccountId = "acc-personal",
            payingAccountName = "Personal",
            payingAccountType = AccountType.PERSONAL,
            responsibleAccountId = "acc-family",
            responsibleAccountName = "Familia",
            responsibleAccountType = AccountType.FAMILY,
            categoryId = "cat-groceries",
            categoryName = "Supermercado",
            categoryIcon = "shopping_cart",
            note = "Mercadona",
            isAdvance = true,
        )

        val state = HomeUiState(
            familyMonthlyNetMinor = 1000_00L,
            personalMonthlyNetMinor = 500_00L,
            netDebtMinor = 45_00L,
            currentMonthName = "diciembre",
            recentMovements = listOf(advanceExpense),
            privacyModeEnabled = false,
        )

        composeRule.setContent {
            FamilyExpensesTheme(darkTheme = true) {
                HomeScreen(
                    uiState = state,
                    onAddExpenseClick = {},
                    onAddIncomeClick = {},
                    onPendingSettlementClick = {},
                    onHistoryClick = {},
                    onAnalysisClick = {},
                    onSettingsClick = {},
                )
            }
        }

        composeRule.onNodeWithText("Mercadona").assertIsDisplayed()
        val subtitleDisplayed = composeRule
            .onNodeWithText("Supermercado", substring = true)
            .fetchSemanticsNode()
        val subtitleText = subtitleDisplayed.config.toString()
        assertTrue(subtitleText.contains("Personal → Familia"))
    }

    @Test
    fun homeScreen_displaysCustomAccountNamesAndIcons() {
        val state = HomeUiState(
            familyAccountName = "Casa",
            personalAccountName = "Mío",
            familyAccountIcon = "savings",
            personalAccountIcon = "credit_card",
            familyMonthlyNetMinor = 250_00L,
            personalMonthlyNetMinor = 120_00L,
            currentMonthName = "diciembre",
        )

        composeRule.setContent {
            FamilyExpensesTheme(darkTheme = false) {
                HomeScreen(
                    uiState = state,
                    onAddExpenseClick = {},
                    onAddIncomeClick = {},
                    onPendingSettlementClick = {},
                    onHistoryClick = {},
                    onAnalysisClick = {},
                    onSettingsClick = {},
                )
            }
        }

        composeRule.onNodeWithText("Casa").assertIsDisplayed()
        composeRule.onNodeWithText("Mío").assertIsDisplayed()
    }

    @Test
    fun privacyMode_masksAccountBalancesAndAdvances_butKeepsRecentMovementsVisible() {
        val recentExpense = HistoryItem(
            id = "tx-recent",
            kind = MovementKind.EXPENSE,
            amountMinor = 12_50L,
            occurredAt = System.currentTimeMillis(),
            createdAt = System.currentTimeMillis(),
            payingAccountId = "acc-family",
            payingAccountName = "Familia",
            payingAccountType = AccountType.FAMILY,
            responsibleAccountId = "acc-family",
            responsibleAccountName = "Familia",
            responsibleAccountType = AccountType.FAMILY,
            categoryId = "cat-groceries",
            categoryName = "Supermercado",
            categoryIcon = "shopping_cart",
            note = "Mercadona",
            isAdvance = false,
        )

        val state = HomeUiState(
            familyMonthlyNetMinor = 1000_00L,
            personalMonthlyNetMinor = 500_00L,
            netDebtMinor = 45_00L,
            currentMonthName = "diciembre",
            recentMovements = listOf(recentExpense),
            privacyModeEnabled = true,
        )

        composeRule.setContent {
            FamilyExpensesTheme(darkTheme = false) {
                HomeScreen(
                    uiState = state,
                    onAddExpenseClick = {},
                    onAddIncomeClick = {},
                    onPendingSettlementClick = {},
                    onHistoryClick = {},
                    onAnalysisClick = {},
                    onSettingsClick = {},
                )
            }
        }

        composeRule.onAllNodesWithText(PRIVACY_MASK).assertCountEquals(3)
        composeRule.onNodeWithText("12,50", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("45,00", substring = true).assertDoesNotExist()
    }
}
