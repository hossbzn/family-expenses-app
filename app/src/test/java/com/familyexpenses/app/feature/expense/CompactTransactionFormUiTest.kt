package com.familyexpenses.app.feature.expense

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.familyexpenses.app.core.model.AccountType
import com.familyexpenses.app.core.model.CategoryType
import com.familyexpenses.app.data.local.entity.AccountEntity
import com.familyexpenses.app.data.local.entity.CategoryEntity
import com.familyexpenses.app.feature.income.AddIncomeScreen
import com.familyexpenses.app.feature.income.AddIncomeUiState
import com.familyexpenses.app.ui.theme.FamilyExpensesTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h780dp")
class CompactTransactionFormUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val accounts = listOf(
        AccountEntity(id = "acc-personal", name = "Personal", type = AccountType.PERSONAL, currencyCode = "EUR", initialBalanceMinor = 0L, createdAt = 0L),
        AccountEntity(id = "acc-family", name = "Familia", type = AccountType.FAMILY, currencyCode = "EUR", initialBalanceMinor = 0L, createdAt = 0L),
    )

    private val expenseCategories = listOf(
        CategoryEntity(id = "cat-1", name = "Supermercado", type = CategoryType.EXPENSE, orderIndex = 1, icon = "shopping_cart", isFavorite = true, favoritePosition = 1, createdAt = 0L),
        CategoryEntity(id = "cat-2", name = "Hogar", type = CategoryType.EXPENSE, orderIndex = 2, icon = "home", isFavorite = true, favoritePosition = 2, createdAt = 0L),
        CategoryEntity(id = "cat-3", name = "Transporte", type = CategoryType.EXPENSE, orderIndex = 3, icon = "directions_car", isFavorite = true, favoritePosition = 3, createdAt = 0L),
        CategoryEntity(id = "cat-4", name = "Niños", type = CategoryType.EXPENSE, orderIndex = 4, icon = "child_care", isFavorite = true, favoritePosition = 4, createdAt = 0L),
        CategoryEntity(id = "cat-5", name = "Salud", type = CategoryType.EXPENSE, orderIndex = 5, icon = "medical_services", isFavorite = true, favoritePosition = 5, createdAt = 0L),
        CategoryEntity(id = "cat-6", name = "Ocio", type = CategoryType.EXPENSE, orderIndex = 6, icon = "sports_esports", isFavorite = true, favoritePosition = 6, createdAt = 0L),
        CategoryEntity(id = "cat-7", name = "Facturas", type = CategoryType.EXPENSE, orderIndex = 7, icon = "receipt_long", isFavorite = true, favoritePosition = 7, createdAt = 0L),
    )

    private val incomeCategories = listOf(
        CategoryEntity(id = "cat-inc-1", name = "Salario", type = CategoryType.INCOME, orderIndex = 1, isFavorite = false, favoritePosition = null, createdAt = 0L),
    )

    @Test
    fun addExpenseScreen_360dp_displaysKeypadAndSaveButton_andRespectsPrivacyMode() {
        val clickedDigits = mutableListOf<Char>()
        val clickedOps = mutableListOf<Char>()

        val state = AddExpenseUiState(
            amountInput = "10+5",
            amountMinor = 15_00L,
            displayAmount = "15 €",
            expressionSubtitle = "10+5 =",
            accounts = accounts,
            payingAccountId = "acc-personal",
            responsibleAccountId = "acc-family",
            favoriteCategories = expenseCategories,
            allExpenseCategories = expenseCategories,
            selectedCategoryId = "cat-1",
            isSaveEnabled = true,
            privacyModeEnabled = true,
        )

        composeRule.setContent {
            FamilyExpensesTheme(darkTheme = false) {
                Box(modifier = Modifier.size(width = 360.dp, height = 780.dp)) {
                    AddExpenseScreen(
                        uiState = state,
                        snackbarHostState = remember { SnackbarHostState() },
                        onDigit = { clickedDigits.add(it) },
                        onComma = {},
                        onClear = {},
                        onBackspace = {},
                        onOperator = { clickedOps.add(it) },
                        onCategorySelected = {},
                        onPayingAccountSelected = {},
                        onResponsibleAccountSelected = {},
                        onNoteChanged = {},
                        onDateSelected = {},
                        onToggleDetails = {},
                        onOpenMoreCategories = {},
                        onDismissMoreCategories = {},
                        onBackClicked = {},
                        onConfirmDiscard = {},
                        onDismissDiscardDialog = {},
                        onSave = {},
                    )
                }
            }
        }

        // Amount and expression subtitle are masked in privacy mode
        composeRule.onNodeWithTag("transaction_amount_display").assertTextEquals("•••• €")
        composeRule.onNodeWithTag("transaction_expression_subtitle").assertTextEquals("••••")

        // All 7 favorite categories + Más are visible in the 2x4 grid without horizontal clipping
        composeRule.onNodeWithText("Supermercado").assertIsDisplayed()
        composeRule.onNodeWithText("Niños").assertIsDisplayed()
        composeRule.onNodeWithText("Facturas").assertIsDisplayed()
        composeRule.onNodeWithText("Más").assertIsDisplayed()

        // Account selectors remain visible
        composeRule.onNodeWithText("Pagado desde").assertIsDisplayed()
        composeRule.onNodeWithText("Gasto de").assertIsDisplayed()

        // Keypad controls and Save button remain accessible and interactive
        composeRule.onNodeWithText("7").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("+").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("−").assertIsDisplayed().performClick()
        composeRule.onNodeWithText(",").assertIsDisplayed()
        composeRule.onNodeWithText("C").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Retroceso").assertIsDisplayed()
        composeRule.onNodeWithTag("transaction_save_button").assertIsDisplayed().assertIsEnabled()

        assertEquals(listOf('7'), clickedDigits)
        assertEquals(listOf('+', '-'), clickedOps)
    }

    @Test
    @Config(qualifiers = "w412dp-h915dp")
    fun addIncomeScreen_412dp_largeFontScale_keepsSaveFixedAndDisabledAtZero() {
        val state = AddIncomeUiState(
            amountInput = "0",
            amountMinor = 0L,
            displayAmount = "0 €",
            expressionSubtitle = null,
            accounts = accounts,
            destinationAccountId = "acc-personal",
            incomeCategories = incomeCategories,
            selectedCategoryId = "cat-inc-1",
            isSaveEnabled = false,
            privacyModeEnabled = false,
        )

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = baseDensity.density, fontScale = 1.3f),
            ) {
                FamilyExpensesTheme(darkTheme = false) {
                    Box(modifier = Modifier.size(width = 412.dp, height = 840.dp)) {
                        AddIncomeScreen(
                            uiState = state,
                            snackbarHostState = remember { SnackbarHostState() },
                            onDigit = {},
                            onComma = {},
                            onClear = {},
                            onBackspace = {},
                            onOperator = {},
                            onCategorySelected = {},
                            onDestinationAccountSelected = {},
                            onNoteChanged = {},
                            onDateSelected = {},
                            onToggleDetails = {},
                            onBackClicked = {},
                            onConfirmDiscard = {},
                            onDismissDiscardDialog = {},
                            onSave = {},
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithTag("transaction_amount_display").assertTextEquals("0 €")
        composeRule.onNodeWithTag("transaction_save_button").assertIsDisplayed().assertIsNotEnabled()
    }
}
