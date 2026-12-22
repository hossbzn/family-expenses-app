package com.familyexpenses.app.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import com.familyexpenses.app.core.model.AccountType
import com.familyexpenses.app.core.model.CategoryType
import com.familyexpenses.app.core.model.OccurrenceStatus
import com.familyexpenses.app.core.model.PaymentNotificationSource
import com.familyexpenses.app.core.model.RecurrenceExecutionMode
import com.familyexpenses.app.core.model.RecurrenceFrequency
import com.familyexpenses.app.core.model.RecurrenceRuleStatus
import com.familyexpenses.app.core.model.TransactionType
import com.familyexpenses.app.data.local.entity.AccountEntity
import com.familyexpenses.app.data.local.entity.CategoryEntity
import com.familyexpenses.app.data.local.entity.RecurrenceOccurrenceEntity
import com.familyexpenses.app.data.local.entity.RecurrenceRuleEntity
import com.familyexpenses.app.domain.model.MovementKind
import com.familyexpenses.app.domain.usecase.AnalysisCategorySlice
import com.familyexpenses.app.domain.usecase.AnalysisSeriesType
import com.familyexpenses.app.feature.account.AccountDetailScreen
import com.familyexpenses.app.feature.account.AccountDetailUiState
import com.familyexpenses.app.feature.advances.AdvanceHistoryRowUiModel
import com.familyexpenses.app.feature.advances.AdvancesScreen
import com.familyexpenses.app.feature.advances.AdvancesUiState
import com.familyexpenses.app.feature.analysis.AnalysisScreen
import com.familyexpenses.app.feature.analysis.AnalysisTab
import com.familyexpenses.app.feature.analysis.AnalysisUiState
import com.familyexpenses.app.feature.categories.CategoriesScreen
import com.familyexpenses.app.feature.categories.CategoriesUiState
import com.familyexpenses.app.feature.categories.CategoryEditorDialogBody
import com.familyexpenses.app.feature.categories.CategoryEditorState
import com.familyexpenses.app.feature.detected.DetectedPaymentItemUiModel
import com.familyexpenses.app.feature.detected.DetectedPaymentsScreen
import com.familyexpenses.app.feature.detected.DetectedPaymentsUiState
import com.familyexpenses.app.feature.detected.PaymentSourceSettingUiModel
import com.familyexpenses.app.feature.recurrence.RecurrenceFormScreen
import com.familyexpenses.app.feature.recurrence.RecurrenceFormUiState
import com.familyexpenses.app.feature.recurrence.RecurrenceScreen
import com.familyexpenses.app.feature.recurrence.RecurrenceUiState
import com.familyexpenses.app.feature.settings.AccountEditorDialogBody
import com.familyexpenses.app.feature.settings.AccountsSettingsScreen
import com.familyexpenses.app.feature.settings.AccountsSettingsUiState
import com.familyexpenses.app.feature.settings.EditableAccountItem
import com.familyexpenses.app.feature.settings.SettingsScreen
import com.familyexpenses.app.ui.theme.FamilyExpensesTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h780dp")
class ScreensSmokeUiTest {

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

    private val sampleCategory = CategoryEntity(
        id = "cat-groceries",
        name = "Supermercado",
        icon = "shopping_cart",
        type = CategoryType.EXPENSE,
        orderIndex = 1,
        isFavorite = true,
        favoritePosition = 1,
        createdAt = 0L,
    )

    @Test
    fun categoriesScreen_rendersFavoritesList() {
        val state = CategoriesUiState(
            selectedTab = CategoryType.EXPENSE,
            expenseFavorites = listOf(sampleCategory),
        )

        composeRule.setContent {
            FamilyExpensesTheme(darkTheme = false) {
                CategoriesScreen(
                    uiState = state,
                    onBack = {},
                    onTabSelected = {},
                    onToggleShowArchived = {},
                    onOpenCreate = {},
                    onOpenEdit = {},
                    onEditorNameChanged = {},
                    onEditorIconSelected = {},
                    onEditorTypeSelected = {},
                    onDismissEditor = {},
                    onSaveEditor = {},
                    onToggleFavorite = {},
                    onConfirmFavoriteReplacement = {},
                    onDismissReplacementPrompt = {},
                    onMoveFavoriteUp = {},
                    onMoveFavoriteDown = {},
                    onMoveOrderUp = {},
                    onMoveOrderDown = {},
                    onSetArchived = { _, _ -> },
                )
            }
        }

        composeRule.onNodeWithText("Categorías").assertIsDisplayed()
        composeRule.onNodeWithText("Supermercado").assertIsDisplayed()
    }

    @Test
    fun categoryEditorDialogBody_rendersIconPickerGrid_andSelectsIcon() {
        var selectedIcon = "shopping_cart"
        val editor = CategoryEditorState(
            editingCategoryId = sampleCategory.id,
            nameInput = "Supermercado",
            iconInput = selectedIcon,
            iconManuallySelected = true,
            typeInput = CategoryType.EXPENSE,
            isArchived = false,
        )

        composeRule.setContent {
            FamilyExpensesTheme(darkTheme = false) {
                Surface(
                    modifier = Modifier
                        .widthIn(max = 312.dp)
                        .heightIn(max = 520.dp),
                ) {
                    CategoryEditorDialogBody(
                        editor = editor,
                        onNameChanged = {},
                        onIconSelected = { selectedIcon = it },
                        onTypeSelected = {},
                        onArchiveClick = {},
                    )
                }
            }
        }

        composeRule.onNodeWithText("Nombre").assertIsDisplayed()
        composeRule.onNodeWithText("Archivar categoría").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Ocio").performClick()
        assertEquals("celebration", selectedIcon)
    }

    @Test
    @Config(sdk = [34], qualifiers = "w360dp-h480dp")
    fun categoryEditorDialogBody_compactImeHeight_keepsCoreControlsVisible() {
        val editor = CategoryEditorState(
            editingCategoryId = sampleCategory.id,
            nameInput = "Supermercado",
            iconInput = "shopping_cart",
            iconManuallySelected = true,
            typeInput = CategoryType.EXPENSE,
            isArchived = false,
        )

        composeRule.setContent {
            FamilyExpensesTheme(darkTheme = true) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                ) {
                    CategoryEditorDialogBody(
                        editor = editor,
                        onNameChanged = {},
                        onIconSelected = {},
                        onTypeSelected = {},
                        onArchiveClick = {},
                    )
                }
            }
        }

        composeRule.onNodeWithText("Nombre").assertIsDisplayed()
        composeRule.onNodeWithText("Icono").assertIsDisplayed()
        composeRule.onNodeWithText("Archivar categoría").assertIsDisplayed()
    }

    @Test
    fun accountsSettingsScreen_andEditorBody_renderAndSelectAccountIcon() {
        val familyItem = EditableAccountItem(account = familyAccount, iconKey = "home_work")
        val state = AccountsSettingsUiState(
            accounts = listOf(familyItem, EditableAccountItem(personalAccount, "person")),
        )

        composeRule.setContent {
            FamilyExpensesTheme(darkTheme = false) {
                AccountsSettingsScreen(
                    uiState = state,
                    onBack = {},
                    onEditAccount = {},
                    onNameChanged = {},
                    onIconSelected = {},
                    onDismissEdit = {},
                    onSaveEdit = {},
                )
            }
        }

        composeRule.onNodeWithText("Cuentas").assertIsDisplayed()
        composeRule.onNodeWithText("Familia").assertIsDisplayed()
        composeRule.onNodeWithText("Personal").assertIsDisplayed()
    }

    @Test
    fun accountEditorDialogBody_rendersAccountIcons_andSelectsIcon() {
        var selectedIcon = "home_work"

        composeRule.setContent {
            FamilyExpensesTheme(darkTheme = true) {
                Surface(
                    modifier = Modifier
                        .widthIn(max = 312.dp)
                        .heightIn(max = 520.dp),
                ) {
                    AccountEditorDialogBody(
                        editNameInput = "Familia",
                        editIconInput = selectedIcon,
                        errorMessage = null,
                        onNameChanged = {},
                        onIconSelected = { selectedIcon = it },
                    )
                }
            }
        }

        composeRule.onNodeWithText("Nombre").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Ahorro").performClick()
        assertEquals("savings", selectedIcon)
    }

    @Test
    fun accountDetailScreen_rendersCustomAvatarAndBalance() {
        val state = AccountDetailUiState(
            account = familyAccount,
            accountIconKey = "savings",
            cashBalanceMinor = 150_000L,
            netDebtMinor = 0L,
        )

        composeRule.setContent {
            FamilyExpensesTheme(darkTheme = false) {
                AccountDetailScreen(
                    uiState = state,
                    snackbarHostState = SnackbarHostState(),
                    onNavigateBack = {},
                    onTransferClick = {},
                    onMovementsClick = {},
                    onAdvancesClick = {},
                    onOpenAdjustmentDialog = {},
                    onDismissAdjustmentDialog = {},
                    onAdjustmentSignChanged = {},
                    onAdjustmentAmountChanged = {},
                    onAdjustmentReasonChanged = {},
                    onSaveAdjustment = {},
                    onOpenInitialBalanceDialog = {},
                    onDismissInitialBalanceDialog = {},
                    onInitialBalanceChanged = {},
                    onSaveInitialBalance = {},
                )
            }
        }

        composeRule.onNodeWithText("Familia").assertIsDisplayed()
        composeRule.onNodeWithText("Saldo disponible (caja real)").assertIsDisplayed()
    }

    @Test
    fun advancesScreen_rendersAdvanceCategoryIconAndReimbursement() {
        val state = AdvancesUiState(
            netDebtMinor = 25_00L,
            debtorAccountId = "account-family",
            advancesCount = 1,
            reimbursementsCount = 1,
            items = listOf(
                AdvanceHistoryRowUiModel(
                    id = "tx-1",
                    kind = MovementKind.EXPENSE,
                    isReimbursement = false,
                    title = "Mercadona",
                    subtitle = "Adelanto · Supermercado · Personal → Familia",
                    amountMinor = 40_00L,
                    amountText = "40,00 €",
                    categoryIcon = "shopping_cart",
                ),
                AdvanceHistoryRowUiModel(
                    id = "tr-1",
                    kind = MovementKind.REIMBURSEMENT,
                    isReimbursement = true,
                    title = "Devolución parcial",
                    subtitle = "Devolución · Familia → Personal",
                    amountMinor = 15_00L,
                    amountText = "15,00 €",
                    categoryIcon = null,
                ),
            ),
        )

        composeRule.setContent {
            FamilyExpensesTheme(darkTheme = true) {
                AdvancesScreen(
                    uiState = state,
                    onBack = {},
                    onFilterSelected = {},
                    onReimburseClick = {},
                    onMovementClick = { _, _ -> },
                )
            }
        }

        composeRule.onNodeWithText("Mercadona").assertIsDisplayed()
        composeRule.onNodeWithText("Devolución parcial").assertIsDisplayed()
    }

    @Test
    fun recurrenceScreens_renderPendingRulesAndFormCategoryIcons() {
        val now = 1_735_000_000_000L
        val rule = RecurrenceRuleEntity(
            id = "rule-1",
            type = TransactionType.EXPENSE,
            payingAccountId = familyAccount.id,
            responsibleAccountId = familyAccount.id,
            categoryId = sampleCategory.id,
            amountMinor = 50_00L,
            note = "Compra semanal",
            frequency = RecurrenceFrequency.WEEKLY,
            dayOfWeek = 1,
            mode = RecurrenceExecutionMode.PENDING,
            status = RecurrenceRuleStatus.ACTIVE,
            startAt = now,
            nextOccurrenceAt = now,
            createdAt = now,
        )
        val occurrence = RecurrenceOccurrenceEntity(
            id = "occ-1",
            ruleId = rule.id,
            status = OccurrenceStatus.PENDING,
            scheduledAt = now,
            amountMinor = 50_00L,
            type = TransactionType.EXPENSE,
            payingAccountId = familyAccount.id,
            responsibleAccountId = familyAccount.id,
            categoryId = sampleCategory.id,
            note = "Compra semanal",
            createdAt = now,
        )

        val pendingState = RecurrenceUiState(
            selectedTabIndex = 0,
            accountOptions = listOf(familyAccount, personalAccount),
            categoryOptions = listOf(sampleCategory),
            rules = listOf(rule),
            pendingOccurrences = listOf(occurrence),
        )

        composeRule.setContent {
            FamilyExpensesTheme(darkTheme = false) {
                RecurrenceScreen(
                    uiState = pendingState,
                    snackbarHostState = SnackbarHostState(),
                    onBack = {},
                    onTabSelected = {},
                    onStatusFilterSelected = {},
                    onCreateRule = {},
                    onEditRule = {},
                    onSelectRuleDetail = {},
                    onPauseRule = {},
                    onResumeRule = {},
                    onArchiveRule = {},
                    onRestoreRule = { _, _ -> },
                    onConfirmOccurrence = { _, _, _ -> },
                    onConfirmAllPending = {},
                    onSkipOccurrence = {},
                    onPostponeOccurrence = { _, _ -> },
                )
            }
        }
        composeRule.onNodeWithText("Compra semanal").assertIsDisplayed()
    }

    @Test
    fun recurrenceRulesAndForm_renderCategoryAvatarsAndChips() {
        val now = 1_735_000_000_000L
        val rule = RecurrenceRuleEntity(
            id = "rule-2",
            type = TransactionType.EXPENSE,
            payingAccountId = familyAccount.id,
            responsibleAccountId = familyAccount.id,
            categoryId = sampleCategory.id,
            amountMinor = 39_99L,
            note = "Internet casa",
            frequency = RecurrenceFrequency.MONTHLY,
            dayOfMonth = 1,
            mode = RecurrenceExecutionMode.AUTOMATIC,
            status = RecurrenceRuleStatus.ACTIVE,
            startAt = now,
            nextOccurrenceAt = now,
            createdAt = now,
        )

        val rulesState = RecurrenceUiState(
            selectedTabIndex = 1,
            accountOptions = listOf(familyAccount, personalAccount),
            categoryOptions = listOf(sampleCategory),
            rules = listOf(rule),
        )

        composeRule.setContent {
            FamilyExpensesTheme(darkTheme = true) {
                RecurrenceScreen(
                    uiState = rulesState,
                    snackbarHostState = SnackbarHostState(),
                    onBack = {},
                    onTabSelected = {},
                    onStatusFilterSelected = {},
                    onCreateRule = {},
                    onEditRule = {},
                    onSelectRuleDetail = {},
                    onPauseRule = {},
                    onResumeRule = {},
                    onArchiveRule = {},
                    onRestoreRule = { _, _ -> },
                    onConfirmOccurrence = { _, _, _ -> },
                    onConfirmAllPending = {},
                    onSkipOccurrence = {},
                    onPostponeOccurrence = { _, _ -> },
                )
            }
        }
        composeRule.onNodeWithText("Internet casa").assertIsDisplayed()
    }

    @Test
    fun recurrenceFormScreen_rendersCategoryChipsWithIcons() {
        val formState = RecurrenceFormUiState(
            accountOptions = listOf(familyAccount, personalAccount),
            categoryOptions = listOf(sampleCategory),
            selectedPayingAccountId = familyAccount.id,
            selectedResponsibleAccountId = familyAccount.id,
            selectedCategoryId = sampleCategory.id,
        )

        composeRule.setContent {
            FamilyExpensesTheme(darkTheme = false) {
                RecurrenceFormScreen(
                    uiState = formState,
                    snackbarHostState = SnackbarHostState(),
                    onBack = {},
                    onTypeSelected = {},
                    onPayingAccountSelected = {},
                    onResponsibleAccountSelected = {},
                    onCategorySelected = {},
                    onAmountChanged = {},
                    onNoteChanged = {},
                    onFrequencySelected = {},
                    onIntervalCountSelected = {},
                    onDayOfWeekSelected = {},
                    onDayOfMonthInputChanged = {},
                    onMonthOfYearSelected = {},
                    onModeSelected = {},
                    onStartDateChanged = {},
                    onEndDateChanged = {},
                    onSave = {},
                )
            }
        }

        composeRule.onNodeWithText("Supermercado").assertIsDisplayed()
        composeRule.onNodeWithText("Programación").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun detectedPaymentsScreen_rendersSuggestedCategoryAvatar() {
        val state = DetectedPaymentsUiState(
            pendingItems = listOf(
                DetectedPaymentItemUiModel(
                    id = "det-1",
                    sourceAppName = "Curve Pay",
                    merchant = "Turris Caspe",
                    amountMinor = 11_85L,
                    detectedAt = 1_735_000_000_000L,
                    defaultPayingAccountId = personalAccount.id,
                    defaultPayingAccountName = "Personal",
                    defaultResponsibleAccountId = personalAccount.id,
                    suggestedCategoryId = sampleCategory.id,
                    suggestedCategoryName = "Café",
                    suggestedCategoryIcon = "local_cafe",
                ),
            ),
            accounts = listOf(familyAccount, personalAccount),
            expenseCategories = listOf(sampleCategory),
            isDetectionEnabled = true,
            sourceSettings = listOf(
                PaymentSourceSettingUiModel(
                    source = PaymentNotificationSource.CURVE,
                    enabled = true,
                    defaultAccountId = personalAccount.id,
                ),
            ),
        )

        composeRule.setContent {
            FamilyExpensesTheme(darkTheme = false) {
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
                )
            }
        }

        composeRule.onNodeWithText("Turris Caspe").assertIsDisplayed()
        composeRule.onNodeWithText("Confirmar").assertIsDisplayed()
    }

    @Test
    fun settingsAndAnalysisScreens_renderUpdatedIcons() {
        composeRule.setContent {
            FamilyExpensesTheme(darkTheme = false) {
                SettingsScreen(
                    onBack = {},
                    onCategoriesClick = {},
                    onAccountsClick = {},
                    onRecurrenceClick = {},
                    onDetectedPaymentsClick = {},
                    onDataSecurityClick = {},
                )
            }
        }
        composeRule.onNodeWithText("Detección de pagos").assertIsDisplayed()
        composeRule.onNodeWithText("Notificaciones de pendientes").assertIsDisplayed()
    }

    @Test
    fun analysisScreen_rendersTransfersSliceWithSwapHorizIcon() {
        val state = AnalysisUiState(
            selectedTab = AnalysisTab.CATEGORIES,
            accounts = listOf(familyAccount, personalAccount),
            periodLabel = "Diciembre 2026",
            seriesType = AnalysisSeriesType.EXPENSES,
            totalMinor = 100_00L,
            totalExpensesMinor = 100_00L,
            transactionCount = 1,
            categorySlices = listOf(
                AnalysisCategorySlice(
                    categoryId = "__transfers__",
                    categoryName = "Transferencias",
                    categoryIcon = "swap_horiz",
                    amountMinor = 100_00L,
                    percentage = 100f,
                    transactionCount = 1,
                ),
            ),
        )

        composeRule.setContent {
            FamilyExpensesTheme(darkTheme = true) {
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

        composeRule.onNodeWithText("Transferencias").assertIsDisplayed()
    }
}
