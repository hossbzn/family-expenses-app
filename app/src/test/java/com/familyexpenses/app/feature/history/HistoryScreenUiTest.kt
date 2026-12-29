package com.familyexpenses.app.feature.history

import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.familyexpenses.app.core.model.AccountType
import com.familyexpenses.app.core.model.CategoryType
import com.familyexpenses.app.core.model.TransferType
import com.familyexpenses.app.data.local.entity.AccountEntity
import com.familyexpenses.app.data.local.entity.CategoryEntity
import com.familyexpenses.app.domain.model.MovementKind
import com.familyexpenses.app.domain.usecase.MovementAccountFilter
import com.familyexpenses.app.domain.usecase.MovementFilterCriteria
import com.familyexpenses.app.domain.usecase.MovementPeriodFilter
import com.familyexpenses.app.domain.usecase.MovementTypeFilter
import com.familyexpenses.app.ui.theme.FamilyExpensesTheme
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h780dp")
class HistoryScreenUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val familyAccount = AccountEntity(
        id = "account-family",
        name = "Familia",
        type = AccountType.FAMILY,
        currencyCode = "EUR",
        initialBalanceMinor = 200_000L,
        createdAt = 0L,
    )

    private val personalAccount = AccountEntity(
        id = "account-personal",
        name = "Personal",
        type = AccountType.PERSONAL,
        currencyCode = "EUR",
        initialBalanceMinor = 100_000L,
        createdAt = 0L,
    )

    private val sampleRow = MovementRowUiModel(
        id = "tx-1",
        kind = MovementKind.EXPENSE,
        line1Title = "Compra supermercado",
        line2Subtitle = "Supermercado · Personal → Familia (Adelanto)",
        amountMinor = 8000L,
        amountText = "-80,00 €",
        categoryIcon = "shopping_cart",
        isAdvance = true,
    )

    private fun sampleState(
        privacyModeEnabled: Boolean = false,
        isCategorySheetOpen: Boolean = false,
        categories: List<CategoryEntity> = emptyList(),
        typeFilter: MovementTypeFilter = MovementTypeFilter.ALL,
    ) = HistoryUiState(
        accounts = listOf(familyAccount, personalAccount),
        categories = categories,
        criteria = MovementFilterCriteria(
            accountFilter = MovementAccountFilter.All,
            typeFilter = typeFilter,
            periodFilter = MovementPeriodFilter.Month(YearMonth.of(2026, 12)),
        ),
        periodLabel = "Diciembre 2026",
        canGoNextPeriod = false,
        dayGroups = listOf(
            MovementDayGroup(
                date = LocalDate.of(2026, 12, 29),
                headerLabel = "Hoy",
                rows = listOf(sampleRow),
            ),
        ),
        totalCount = 1,
        isCategorySheetOpen = isCategorySheetOpen,
        privacyModeEnabled = privacyModeEnabled,
    )

    @Test
    fun historyScreen_rendersCompactHeaderAndDayRows_inLightAndDark() {
        val darkMode = androidx.compose.runtime.mutableStateOf(false)
        composeRule.setContent {
            FamilyExpensesTheme(darkTheme = darkMode.value) {
                HistoryScreen(
                    uiState = sampleState(),
                    onBack = {},
                    onHomeClick = {},
                    onAnalysisClick = {},
                    onMovementClick = { _, _ -> },
                    onAccountFilterSelected = {},
                    onTypeFilterSelected = {},
                    onCategorySelected = {},
                    onSearchQueryChanged = {},
                    onToggleSearch = {},
                    onTogglePrivacyMode = {},
                    onOpenCategorySheet = {},
                    onDismissCategorySheet = {},
                    onSelectMonthPeriod = {},
                    onSelectLast12MonthsPeriod = {},
                    onSelectYearPeriod = {},
                    onOpenCustomPeriod = {},
                    onDismissCustomPeriod = {},
                    onCustomPeriodSelected = { _, _ -> },
                    onPreviousPeriod = {},
                    onNextPeriod = {},
                    onResetFilters = {},
                )
            }
        }

        composeRule.onAllNodesWithText("Movimientos")[0].assertIsDisplayed()
        composeRule.onNodeWithText("Todas").assertIsDisplayed()
        composeRule.onNodeWithText("Diciembre 2026").assertIsDisplayed()
        composeRule.onNodeWithText("Mes").assertIsDisplayed()
        composeRule.onNodeWithText("Categoría").assertIsDisplayed()
        composeRule.onNodeWithText("Compra supermercado").assertIsDisplayed()
        composeRule.onNodeWithText("Hoy").assertIsDisplayed()

        composeRule.runOnIdle { darkMode.value = true }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Compra supermercado").assertIsDisplayed()
    }

    @Test
    fun historyScreen_accountDropdownAndPrivacyToggle_workAndMaskAmounts() {
        var selectedAccount: MovementAccountFilter? = null
        var privacyToggled = false
        val privacyState = androidx.compose.runtime.mutableStateOf(false)

        composeRule.setContent {
            FamilyExpensesTheme(darkTheme = false) {
                HistoryScreen(
                    uiState = sampleState(privacyModeEnabled = privacyState.value),
                    onBack = {},
                    onHomeClick = {},
                    onAnalysisClick = {},
                    onMovementClick = { _, _ -> },
                    onAccountFilterSelected = { selectedAccount = it },
                    onTypeFilterSelected = {},
                    onCategorySelected = {},
                    onSearchQueryChanged = {},
                    onToggleSearch = {},
                    onTogglePrivacyMode = { privacyToggled = true },
                    onOpenCategorySheet = {},
                    onDismissCategorySheet = {},
                    onSelectMonthPeriod = {},
                    onSelectLast12MonthsPeriod = {},
                    onSelectYearPeriod = {},
                    onOpenCustomPeriod = {},
                    onDismissCustomPeriod = {},
                    onCustomPeriodSelected = { _, _ -> },
                    onPreviousPeriod = {},
                    onNextPeriod = {},
                    onResetFilters = {},
                )
            }
        }

        composeRule.onNodeWithText("Todas").performClick()
        composeRule.onNodeWithText("Familia").performClick()
        assertEquals(MovementAccountFilter.Account("account-family"), selectedAccount)

        composeRule.runOnIdle { privacyState.value = true }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("•••• €").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("80,00", substring = true).fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithText("Compra supermercado").assertIsDisplayed()
        composeRule.onNodeWithText("Supermercado · Personal → Familia (Adelanto)").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Mostrar importes").performClick()
        assertTrue(privacyToggled)
    }

    @Test
    fun historyScreen_categorySheet_groupsAndMarksArchivedCategories() {
        val categories = listOf(
            CategoryEntity(
                id = "cat-exp-active",
                name = "Supermercado",
                icon = "shopping_cart",
                type = CategoryType.EXPENSE,
                orderIndex = 1,
                isArchived = false,
                createdAt = 0L,
            ),
            CategoryEntity(
                id = "cat-exp-archived",
                name = "Antigua",
                icon = "category",
                type = CategoryType.EXPENSE,
                orderIndex = 0,
                isArchived = true,
                createdAt = 0L,
            ),
            CategoryEntity(
                id = "cat-inc-active",
                name = "Nómina",
                icon = "payments",
                type = CategoryType.INCOME,
                orderIndex = 1,
                isArchived = false,
                createdAt = 0L,
            ),
        )

        composeRule.setContent {
            FamilyExpensesTheme(darkTheme = false) {
                HistoryScreen(
                    uiState = sampleState(
                        isCategorySheetOpen = true,
                        categories = categories,
                        typeFilter = MovementTypeFilter.ALL,
                    ),
                    onBack = {},
                    onHomeClick = {},
                    onAnalysisClick = {},
                    onMovementClick = { _, _ -> },
                    onAccountFilterSelected = {},
                    onTypeFilterSelected = {},
                    onCategorySelected = {},
                    onSearchQueryChanged = {},
                    onToggleSearch = {},
                    onTogglePrivacyMode = {},
                    onOpenCategorySheet = {},
                    onDismissCategorySheet = {},
                    onSelectMonthPeriod = {},
                    onSelectLast12MonthsPeriod = {},
                    onSelectYearPeriod = {},
                    onOpenCustomPeriod = {},
                    onDismissCustomPeriod = {},
                    onCustomPeriodSelected = { _, _ -> },
                    onPreviousPeriod = {},
                    onNextPeriod = {},
                    onResetFilters = {},
                )
            }
        }

        assertEquals(2, composeRule.onAllNodesWithText("Gastos").fetchSemanticsNodes().size)
        assertEquals(2, composeRule.onAllNodesWithText("Ingresos").fetchSemanticsNodes().size)
        composeRule.onNodeWithText("Archivada").assertIsDisplayed()
        composeRule.onNodeWithText("Supermercado").assertIsDisplayed()
        composeRule.onNodeWithText("Nómina").assertIsDisplayed()
    }

    @Test
    fun movementDetailScreen_privacyMode_masksAmountAndAllowsSaving() {
        var privacyToggled = false
        val state = MovementDetailUiState(
            isLoading = false,
            notFound = false,
            kind = MovementKind.EXPENSE,
            transferType = TransferType.NORMAL,
            amountInput = "85,50",
            amountMinor = 8550L,
            accounts = listOf(familyAccount, personalAccount),
            payingAccountId = personalAccount.id,
            responsibleAccountId = familyAccount.id,
            isAdvance = true,
            isSaveEnabled = true,
            privacyModeEnabled = true,
        )

        composeRule.setContent {
            FamilyExpensesTheme(darkTheme = false) {
                MovementDetailScreen(
                    uiState = state,
                    snackbarHostState = SnackbarHostState(),
                    onNavigateBack = {},
                    onTogglePrivacyMode = { privacyToggled = true },
                    onAmountChanged = {},
                    onPayingAccountSelected = {},
                    onResponsibleAccountSelected = {},
                    onTransferTypeSelected = {},
                    onCategorySelected = {},
                    onNoteChanged = {},
                    onDateSelected = {},
                    onSave = {},
                    onDeleteClick = {},
                    onDismissDeleteDialog = {},
                    onConfirmDelete = {},
                )
            }
        }

        assertTrue(composeRule.onAllNodesWithText("85,50", substring = true).fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithText("•••• €").assertIsDisplayed()
        composeRule.onNodeWithText("Guardar cambios").assertIsEnabled()

        composeRule.onNodeWithContentDescription("Mostrar importes").performClick()
        assertTrue(privacyToggled)
    }
}
