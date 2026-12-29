package com.familyexpenses.app.feature.detected

import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.familyexpenses.app.core.model.AccountType
import com.familyexpenses.app.core.model.CategoryType
import com.familyexpenses.app.data.local.entity.AccountEntity
import com.familyexpenses.app.data.local.entity.CategoryEntity
import com.familyexpenses.app.ui.theme.FamilyExpensesTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h780dp")
class DetectedPaymentsScreenUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val personalAccount = AccountEntity(
        id = "account-personal",
        name = "Personal",
        type = AccountType.PERSONAL,
        currencyCode = "EUR",
        initialBalanceMinor = 0L,
        createdAt = 0L,
    )
    private val familyAccount = AccountEntity(
        id = "account-family",
        name = "Familia",
        type = AccountType.FAMILY,
        currencyCode = "EUR",
        initialBalanceMinor = 0L,
        createdAt = 0L,
    )
    private val coffeeCategory = CategoryEntity(
        id = "cat-coffee",
        name = "Café",
        icon = "local_cafe",
        type = CategoryType.EXPENSE,
        orderIndex = 1,
        isFavorite = true,
        favoritePosition = 1,
        createdAt = 0L,
    )
    private val groceriesCategory = CategoryEntity(
        id = "cat-groceries",
        name = "Supermercado",
        icon = "shopping_cart",
        type = CategoryType.EXPENSE,
        orderIndex = 2,
        isFavorite = true,
        favoritePosition = 2,
        createdAt = 0L,
    )

    private fun renderScreen(
        state: DetectedPaymentsUiState,
        darkTheme: Boolean = false,
        onCardPayingAccountChanged: (String, String) -> Unit = { _, _ -> },
        onCardResponsibleAccountChanged: (String, String) -> Unit = { _, _ -> },
        onCardCategoryChanged: (String, String) -> Unit = { _, _ -> },
    ) {
        composeRule.setContent {
            FamilyExpensesTheme(darkTheme = darkTheme) {
                DetectedPaymentsScreen(
                    uiState = state,
                    hasNotificationAccess = true,
                    snackbarHostState = SnackbarHostState(),
                    onBack = {},
                    onOpenNotificationAccess = {},
                    onConfirmQuick = {},
                    onOpenReview = {},
                    onDismissPayment = {},
                    onDismissAll = {},
                    onDetectionEnabledChanged = {},
                    onSourceEnabledChanged = { _, _ -> },
                    onSourceDefaultAccountSelected = { _, _ -> },
                    onRunSampleDetection = {},
                    onDismissReview = {},
                    onReviewAmountChanged = {},
                    onReviewPayingSelected = {},
                    onReviewResponsibleSelected = {},
                    onReviewCategorySelected = {},
                    onReviewNoteChanged = {},
                    onConfirmReview = {},
                    onCardPayingAccountChanged = onCardPayingAccountChanged,
                    onCardResponsibleAccountChanged = onCardResponsibleAccountChanged,
                    onCardCategoryChanged = onCardCategoryChanged,
                )
            }
        }
    }

    @Test
    fun cardShowsEnrichedFieldsAdvanceBadgeAndInlineSelectors() {
        var changedResponsible: Pair<String, String>? = null
        var changedCategory: Pair<String, String>? = null

        val state = DetectedPaymentsUiState(
            pendingItems = listOf(
                DetectedPaymentItemUiModel(
                    id = "det-1",
                    sourceAppName = "Curve",
                    merchant = "Mercadona",
                    amountMinor = 25_40L,
                    detectedAt = 1_735_000_000_000L,
                    defaultPayingAccountId = personalAccount.id,
                    defaultPayingAccountName = "Personal",
                    defaultResponsibleAccountId = familyAccount.id,
                    defaultResponsibleAccountName = "Familia",
                    suggestedCategoryId = coffeeCategory.id,
                    suggestedCategoryName = "Café",
                    suggestedCategoryIcon = "local_cafe",
                    rawPreview = "25.40€ - Mercadona Barcelona Esp · CRO",
                    suggestionOrigin = DetectedSuggestionOrigin.MERCHANT_HISTORY,
                ),
            ),
            accounts = listOf(personalAccount, familyAccount),
            expenseCategories = listOf(coffeeCategory, groceriesCategory),
            privacyModeEnabled = false,
            isDetectionEnabled = true,
        )

        renderScreen(
            state = state,
            darkTheme = false,
            onCardResponsibleAccountChanged = { id, accId -> changedResponsible = id to accId },
            onCardCategoryChanged = { id, catId -> changedCategory = id to catId },
        )

        composeRule.onNodeWithText("Curve").assertIsDisplayed()
        composeRule.onNodeWithText("Habitual").assertIsDisplayed()
        composeRule.onNodeWithText("25.40€ - Mercadona Barcelona Esp · CRO").assertIsDisplayed()
        composeRule.onNodeWithText("Pagado desde").assertIsDisplayed()
        composeRule.onNodeWithText("Gasto de").assertIsDisplayed()
        composeRule.onNodeWithText("Adelanto: Personal → Familia").assertIsDisplayed()

        // Alternar cuenta responsable en un toque
        composeRule.onNodeWithContentDescription("Cambiar Gasto de").performClick()
        assertEquals("det-1" to personalAccount.id, changedResponsible)

        // Desplegar selector inline de categoría y elegir Supermercado
        composeRule.onNodeWithContentDescription("Cambiar categoría").performClick()
        composeRule.onNodeWithText("Supermercado").assertIsDisplayed()
        composeRule.onNodeWithText("Supermercado").performClick()
        assertEquals("det-1" to groceriesCategory.id, changedCategory)
    }

    @Test
    fun privacyModeMasksAmountAndHidesRawPreviewInDarkTheme() {
        val state = DetectedPaymentsUiState(
            pendingItems = listOf(
                DetectedPaymentItemUiModel(
                    id = "det-2",
                    sourceAppName = "Curve",
                    merchant = "Benevola Pasteleri",
                    amountMinor = 2_50L,
                    detectedAt = 1_735_000_000_000L,
                    defaultPayingAccountId = personalAccount.id,
                    defaultPayingAccountName = "Personal",
                    defaultResponsibleAccountId = personalAccount.id,
                    defaultResponsibleAccountName = "Personal",
                    suggestedCategoryId = coffeeCategory.id,
                    suggestedCategoryName = "Café",
                    suggestedCategoryIcon = "local_cafe",
                    rawPreview = "2.50€ - Benevola Pasteleri Barcelona Esp",
                    suggestionOrigin = DetectedSuggestionOrigin.LAST_DETECTED,
                ),
            ),
            accounts = listOf(personalAccount, familyAccount),
            expenseCategories = listOf(coffeeCategory, groceriesCategory),
            privacyModeEnabled = true,
            isDetectionEnabled = true,
        )

        renderScreen(state = state, darkTheme = true)

        composeRule.onNodeWithText("Último pago").assertIsDisplayed()
        composeRule.onNodeWithText("•••• €").assertIsDisplayed()
        composeRule.onAllNodesWithText("2.50€ - Benevola Pasteleri Barcelona Esp").assertCountEquals(0)
        composeRule.onAllNodesWithText("Adelanto:", substring = true).assertCountEquals(0)
    }
}
