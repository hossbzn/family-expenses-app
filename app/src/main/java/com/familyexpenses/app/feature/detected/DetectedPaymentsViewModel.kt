package com.familyexpenses.app.feature.detected

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.familyexpenses.app.core.model.CategoryType
import com.familyexpenses.app.core.model.DetectedPaymentStatus
import com.familyexpenses.app.core.model.PaymentNotificationSource
import com.familyexpenses.app.data.local.dao.DetectedPaymentDao
import com.familyexpenses.app.data.local.entity.AccountEntity
import com.familyexpenses.app.data.local.entity.CategoryEntity
import com.familyexpenses.app.data.local.entity.DetectedPaymentEntity
import com.familyexpenses.app.data.repository.AccountRepository
import com.familyexpenses.app.data.repository.CategoryRepository
import com.familyexpenses.app.data.repository.ExpenseRepository
import com.familyexpenses.app.data.repository.UserPreferencesRepository
import com.familyexpenses.app.data.seed.DatabaseSeeder
import com.familyexpenses.app.domain.usecase.ConfirmDetectedPaymentUseCase
import com.familyexpenses.app.domain.usecase.ProcessPaymentNotificationUseCase
import com.familyexpenses.app.domain.usecase.SuggestCategoryForMerchantUseCase
import com.familyexpenses.app.feature.expense.NumericKeypadHandler
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class DetectedPaymentsViewModel @Inject constructor(
    private val detectedPaymentDao: DetectedPaymentDao,
    accountRepository: AccountRepository,
    categoryRepository: CategoryRepository,
    expenseRepository: ExpenseRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val confirmDetectedPaymentUseCase: ConfirmDetectedPaymentUseCase,
    private val processPaymentNotificationUseCase: ProcessPaymentNotificationUseCase,
) : ViewModel() {

    private val localState = MutableStateFlow(
        DetectedLocalState(
            sourceSettings = buildSourceSettings(),
        ),
    )

    private val events = MutableSharedFlow<DetectedPaymentsEvent>()
    val uiEvents = events.asSharedFlow()

    private val baseDataFlow = combine(
        detectedPaymentDao.observePendingPayments(),
        accountRepository.observeAccounts(),
        categoryRepository.observeCategories(),
        expenseRepository.observeTransactions(),
    ) { pending, accounts, categories, transactions ->
        BaseData(
            pendingPayments = pending,
            accounts = accounts.filter { !it.isArchived },
            categories = categories.filter { !it.isArchived && it.type == CategoryType.EXPENSE },
            transactions = transactions,
        )
    }

    val uiState: StateFlow<DetectedPaymentsUiState> = combine(
        baseDataFlow,
        userPreferencesRepository.observePrivacyModeEnabled(),
        userPreferencesRepository.observePaymentDetectionEnabled(),
        localState,
    ) { base, privacyEnabled, detectionEnabled, local ->
        // Lectura reactiva ligada a local.preferencesVersion
        val prefsSnapshotVersion = local.preferencesVersion
        val accountsById = base.accounts.associateBy { it.id }
        val categoriesById = base.categories.associateBy { it.id }
        val fallbackAccountId = base.accounts
            .firstOrNull { it.id == DatabaseSeeder.PERSONAL_ACCOUNT_ID }?.id
            ?: base.accounts.firstOrNull()?.id.orEmpty()
        val lastDetectedPayingId = userPreferencesRepository.getLastDetectedPayingAccountId()
            ?.takeIf { it in accountsById }
        val lastDetectedResponsibleId = userPreferencesRepository.getLastDetectedResponsibleAccountId()
            ?.takeIf { it in accountsById }
        val lastDetectedCategoryId = userPreferencesRepository.getLastDetectedCategoryId()
            ?.takeIf { it in categoriesById }
        val lastExpensePayingId = userPreferencesRepository.getLastExpensePayingAccountId()
            ?.takeIf { it in accountsById }
        val lastExpenseResponsibleId = userPreferencesRepository.getLastExpenseResponsibleAccountId()
            ?.takeIf { it in accountsById }
        val lastExpenseCategoryId = userPreferencesRepository.getLastExpenseCategoryId()
            ?.takeIf { it in categoriesById }
        val fallbackCategoryId = lastExpenseCategoryId
            ?: base.categories.firstOrNull()?.id.orEmpty()
        val hasLastDetectedPrefs = lastDetectedPayingId != null ||
            lastDetectedResponsibleId != null ||
            lastDetectedCategoryId != null

        val items = base.pendingPayments.map { entity ->
            val source = PaymentNotificationSource.fromPackageName(entity.sourcePackage)
            val configuredSourcePayingId = source?.let {
                userPreferencesRepository.getPaymentSourceDefaultAccountId(it.name)
            }?.takeIf { it in accountsById }
            val merchantMatch = SuggestCategoryForMerchantUseCase.suggestForMerchant(
                merchant = entity.merchant,
                transactions = base.transactions,
                activeExpenseCategories = base.categories,
                activeAccountIds = accountsById.keys,
            )

            val basePayingId = configuredSourcePayingId
                ?: lastDetectedPayingId
                ?: lastExpensePayingId
                ?: fallbackAccountId
            val baseResponsibleId = merchantMatch?.responsibleAccountId
                ?: lastDetectedResponsibleId
                ?: lastExpenseResponsibleId
                ?: basePayingId
            val baseCategoryId = merchantMatch?.categoryId
                ?: lastDetectedCategoryId
                ?: lastExpenseCategoryId
                ?: fallbackCategoryId

            val override = local.cardOverrides[entity.id]
            val payingAccountId = override?.payingAccountId?.takeIf { it in accountsById } ?: basePayingId
            val responsibleAccountId = override?.responsibleAccountId?.takeIf { it in accountsById } ?: baseResponsibleId
            val suggestedCategoryId = override?.categoryId?.takeIf { it in categoriesById } ?: baseCategoryId

            val suggestionOrigin = when {
                merchantMatch != null -> DetectedSuggestionOrigin.MERCHANT_HISTORY
                hasLastDetectedPrefs -> DetectedSuggestionOrigin.LAST_DETECTED
                else -> DetectedSuggestionOrigin.DEFAULT
            }

            DetectedPaymentItemUiModel(
                id = entity.id,
                sourceAppName = entity.sourceAppName,
                merchant = entity.merchant,
                amountMinor = entity.amountMinor,
                detectedAt = entity.detectedAt,
                defaultPayingAccountId = payingAccountId,
                defaultPayingAccountName = accountsById[payingAccountId]?.name ?: "Personal",
                defaultResponsibleAccountId = responsibleAccountId,
                defaultResponsibleAccountName = accountsById[responsibleAccountId]?.name ?: "Personal",
                suggestedCategoryId = suggestedCategoryId,
                suggestedCategoryName = categoriesById[suggestedCategoryId]?.name ?: "Otros",
                suggestedCategoryIcon = categoriesById[suggestedCategoryId]?.icon ?: "category",
                rawPreview = buildRawPreview(
                    rawTitle = entity.rawTitle,
                    rawText = entity.rawText,
                    sourceAppName = entity.sourceAppName,
                ),
                suggestionOrigin = suggestionOrigin,
            )
        }

        // Mantener el valor leído explícitamente para claridad en revisiones
        if (prefsSnapshotVersion < 0) {
            return@combine DetectedPaymentsUiState()
        }

        DetectedPaymentsUiState(
            pendingItems = items,
            accounts = base.accounts,
            expenseCategories = base.categories,
            privacyModeEnabled = privacyEnabled,
            isDetectionEnabled = detectionEnabled,
            sourceSettings = local.sourceSettings,
            reviewSheet = local.reviewSheet,
            isBusy = local.isBusy,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DetectedPaymentsUiState(),
    )

    fun onCardPayingAccountChanged(paymentId: String, accountId: String) {
        localState.update { state ->
            val current = state.cardOverrides[paymentId] ?: DetectedPaymentDraftOverride()
            state.copy(
                cardOverrides = state.cardOverrides + (paymentId to current.copy(payingAccountId = accountId)),
            )
        }
    }

    fun onCardResponsibleAccountChanged(paymentId: String, accountId: String) {
        localState.update { state ->
            val current = state.cardOverrides[paymentId] ?: DetectedPaymentDraftOverride()
            state.copy(
                cardOverrides = state.cardOverrides + (paymentId to current.copy(responsibleAccountId = accountId)),
            )
        }
    }

    fun onCardCategoryChanged(paymentId: String, categoryId: String) {
        localState.update { state ->
            val current = state.cardOverrides[paymentId] ?: DetectedPaymentDraftOverride()
            state.copy(
                cardOverrides = state.cardOverrides + (paymentId to current.copy(categoryId = categoryId)),
            )
        }
    }

    fun confirmQuick(item: DetectedPaymentItemUiModel) {
        if (item.defaultPayingAccountId.isBlank() || item.suggestedCategoryId.isBlank()) {
            viewModelScope.launch {
                events.emit(DetectedPaymentsEvent.Message("Faltan cuentas o categorías activas para registrar el gasto."))
            }
            return
        }
        viewModelScope.launch {
            localState.update { it.copy(isBusy = true) }
            runCatching {
                confirmDetectedPaymentUseCase(
                    paymentId = item.id,
                    amountMinor = item.amountMinor,
                    payingAccountId = item.defaultPayingAccountId,
                    responsibleAccountId = item.defaultResponsibleAccountId,
                    categoryId = item.suggestedCategoryId,
                    note = item.merchant,
                    occurredAt = item.detectedAt,
                )
            }.onSuccess { result ->
                userPreferencesRepository.setLastDetectedPayingAccountId(item.defaultPayingAccountId)
                userPreferencesRepository.setLastDetectedResponsibleAccountId(item.defaultResponsibleAccountId)
                userPreferencesRepository.setLastDetectedCategoryId(item.suggestedCategoryId)
                localState.update {
                    it.copy(
                        isBusy = false,
                        cardOverrides = it.cardOverrides - item.id,
                        preferencesVersion = it.preferencesVersion + 1,
                    )
                }
                val message = if (result.isAdvance) {
                    "Gasto registrado (adelanto): ${item.merchant}"
                } else {
                    "Gasto registrado: ${item.merchant}"
                }
                events.emit(DetectedPaymentsEvent.Message(message))
            }.onFailure { err ->
                localState.update { it.copy(isBusy = false) }
                events.emit(DetectedPaymentsEvent.Message(err.message ?: "No se pudo registrar el gasto."))
            }
        }
    }

    fun openReview(item: DetectedPaymentItemUiModel) {
        localState.update {
            it.copy(
                reviewSheet = ReviewDetectedPaymentState(
                    paymentId = item.id,
                    sourceAppName = item.sourceAppName,
                    amountInput = NumericKeypadHandler.fromMinorAmount(item.amountMinor),
                    payingAccountId = item.defaultPayingAccountId,
                    responsibleAccountId = item.defaultResponsibleAccountId,
                    categoryId = item.suggestedCategoryId,
                    noteInput = item.merchant,
                    occurredAt = item.detectedAt,
                    rawPreview = item.rawPreview,
                ),
            )
        }
    }

    fun dismissReview() {
        localState.update { it.copy(reviewSheet = null) }
    }

    fun onReviewAmountChanged(input: String) {
        val sanitized = input.filter { it.isDigit() || it == ',' || it == '.' }
        localState.update { state ->
            state.copy(reviewSheet = state.reviewSheet?.copy(amountInput = sanitized))
        }
    }

    fun onReviewPayingAccountSelected(accountId: String) {
        localState.update { state ->
            state.copy(reviewSheet = state.reviewSheet?.copy(payingAccountId = accountId))
        }
    }

    fun onReviewResponsibleAccountSelected(accountId: String) {
        localState.update { state ->
            state.copy(reviewSheet = state.reviewSheet?.copy(responsibleAccountId = accountId))
        }
    }

    fun onReviewCategorySelected(categoryId: String) {
        localState.update { state ->
            state.copy(reviewSheet = state.reviewSheet?.copy(categoryId = categoryId))
        }
    }

    fun onReviewNoteChanged(note: String) {
        localState.update { state ->
            state.copy(reviewSheet = state.reviewSheet?.copy(noteInput = note))
        }
    }

    fun confirmReview() {
        val review = localState.value.reviewSheet ?: return
        val amountMinor = NumericKeypadHandler.toMinorAmount(review.amountInput.replace('.', ','))
        if (amountMinor <= 0L) {
            viewModelScope.launch {
                events.emit(DetectedPaymentsEvent.Message("Introduce un importe mayor que 0 €."))
            }
            return
        }

        viewModelScope.launch {
            localState.update { it.copy(isBusy = true) }
            runCatching {
                confirmDetectedPaymentUseCase(
                    paymentId = review.paymentId,
                    amountMinor = amountMinor,
                    payingAccountId = review.payingAccountId,
                    responsibleAccountId = review.responsibleAccountId,
                    categoryId = review.categoryId,
                    note = review.noteInput,
                    occurredAt = review.occurredAt,
                )
            }.onSuccess { result ->
                userPreferencesRepository.setLastDetectedPayingAccountId(review.payingAccountId)
                userPreferencesRepository.setLastDetectedResponsibleAccountId(review.responsibleAccountId)
                userPreferencesRepository.setLastDetectedCategoryId(review.categoryId)
                localState.update {
                    it.copy(
                        isBusy = false,
                        reviewSheet = null,
                        cardOverrides = it.cardOverrides - review.paymentId,
                        preferencesVersion = it.preferencesVersion + 1,
                    )
                }
                val message = if (result.isAdvance) {
                    "Gasto registrado (adelanto generado)"
                } else {
                    "Gasto registrado"
                }
                events.emit(DetectedPaymentsEvent.Message(message))
            }.onFailure { err ->
                localState.update { it.copy(isBusy = false) }
                events.emit(DetectedPaymentsEvent.Message(err.message ?: "Error al registrar el gasto."))
            }
        }
    }

    fun dismissPayment(paymentId: String) {
        viewModelScope.launch {
            detectedPaymentDao.updateStatus(
                id = paymentId,
                status = DetectedPaymentStatus.DISMISSED,
                linkedTransactionId = null,
            )
            localState.update { it.copy(cardOverrides = it.cardOverrides - paymentId) }
        }
    }

    fun dismissAll() {
        viewModelScope.launch {
            detectedPaymentDao.dismissAllPending()
            localState.update { it.copy(cardOverrides = emptyMap()) }
            events.emit(DetectedPaymentsEvent.Message("Bandeja de pagos detectados vaciada."))
        }
    }

    fun setDetectionEnabled(enabled: Boolean) {
        userPreferencesRepository.setPaymentDetectionEnabled(enabled)
    }

    fun setSourceEnabled(source: PaymentNotificationSource, enabled: Boolean) {
        userPreferencesRepository.setPaymentSourceEnabled(source.name, enabled)
        localState.update { it.copy(sourceSettings = buildSourceSettings()) }
    }

    fun setSourceDefaultAccount(source: PaymentNotificationSource, accountId: String) {
        userPreferencesRepository.setPaymentSourceDefaultAccountId(source.name, accountId)
        localState.update {
            it.copy(
                sourceSettings = buildSourceSettings(),
                preferencesVersion = it.preferencesVersion + 1,
            )
        }
    }

    fun runSampleDetection(source: PaymentNotificationSource) {
        val (title, text) = when (source) {
            PaymentNotificationSource.CURVE -> "Curve" to "Curve\n2.50€ - Benevola Pasteleri Barcelona Esp\n💳 CRO"
            PaymentNotificationSource.SAMSUNG_PAY -> "Samsung Pay" to "Pago realizado de 8,90 € en Cafetería Central"
            PaymentNotificationSource.GOOGLE_WALLET -> "Mercadona" to "19,20 € con Mastercard •••• 1234"
            PaymentNotificationSource.CRYPTO_COM -> "Crypto.com" to "Visa Card Transaction: €12.40 at Amazon"
        }
        viewModelScope.launch {
            val inserted = processPaymentNotificationUseCase(
                packageName = source.packageNames.first(),
                title = title,
                text = text,
                bypassEnabledCheck = true,
            )
            val msg = if (inserted) {
                "Simulación añadida desde ${source.displayName}"
            } else {
                "Duplicado reciente omitido (ventana de 2 min)"
            }
            events.emit(DetectedPaymentsEvent.Message(msg))
        }
    }

    private fun buildRawPreview(
        rawTitle: String,
        rawText: String,
        sourceAppName: String,
    ): String {
        val lines = buildList {
            rawTitle.lineSequence().forEach { line ->
                val trimmed = line.trim()
                if (trimmed.isNotEmpty()) add(trimmed)
            }
            rawText.lineSequence().forEach { line ->
                val trimmed = line.trim()
                if (trimmed.isNotEmpty()) add(trimmed)
            }
        }
        val distinctLines = mutableListOf<String>()
        val seen = mutableSetOf<String>()
        lines.forEach { line ->
            val key = line.lowercase(java.util.Locale.ROOT)
            if (seen.add(key)) {
                distinctLines += line
            }
        }
        val brandKey = sourceAppName.trim().lowercase(java.util.Locale.ROOT)
        val nonBrandLines = distinctLines.filterNot {
            val lower = it.lowercase(java.util.Locale.ROOT)
            lower == brandKey || (lower == "curve pay" && brandKey == "curve")
        }
        return nonBrandLines.ifEmpty { distinctLines }.joinToString(" · ")
    }

    private fun buildSourceSettings(): List<PaymentSourceSettingUiModel> =
        PaymentNotificationSource.entries.map { source ->
            PaymentSourceSettingUiModel(
                source = source,
                enabled = userPreferencesRepository.isPaymentSourceEnabled(source.name),
                defaultAccountId = userPreferencesRepository.getPaymentSourceDefaultAccountId(source.name)
                    ?: DatabaseSeeder.PERSONAL_ACCOUNT_ID,
            )
        }
}

private data class BaseData(
    val pendingPayments: List<DetectedPaymentEntity>,
    val accounts: List<AccountEntity>,
    val categories: List<CategoryEntity>,
    val transactions: List<com.familyexpenses.app.data.local.entity.TransactionEntity>,
)

enum class DetectedSuggestionOrigin {
    MERCHANT_HISTORY,
    LAST_DETECTED,
    DEFAULT,
}

private data class DetectedPaymentDraftOverride(
    val payingAccountId: String? = null,
    val responsibleAccountId: String? = null,
    val categoryId: String? = null,
)

private data class DetectedLocalState(
    val sourceSettings: List<PaymentSourceSettingUiModel> = emptyList(),
    val reviewSheet: ReviewDetectedPaymentState? = null,
    val cardOverrides: Map<String, DetectedPaymentDraftOverride> = emptyMap(),
    val preferencesVersion: Int = 0,
    val isBusy: Boolean = false,
)

data class DetectedPaymentItemUiModel(
    val id: String,
    val sourceAppName: String,
    val merchant: String,
    val amountMinor: Long,
    val detectedAt: Long,
    val defaultPayingAccountId: String,
    val defaultPayingAccountName: String,
    val defaultResponsibleAccountId: String,
    val defaultResponsibleAccountName: String = defaultPayingAccountName,
    val suggestedCategoryId: String,
    val suggestedCategoryName: String,
    val suggestedCategoryIcon: String,
    val rawPreview: String = "",
    val suggestionOrigin: DetectedSuggestionOrigin = DetectedSuggestionOrigin.DEFAULT,
) {
    val isAdvance: Boolean
        get() = defaultPayingAccountId.isNotBlank() &&
            defaultResponsibleAccountId.isNotBlank() &&
            defaultPayingAccountId != defaultResponsibleAccountId
}

data class PaymentSourceSettingUiModel(
    val source: PaymentNotificationSource,
    val enabled: Boolean,
    val defaultAccountId: String,
)

data class ReviewDetectedPaymentState(
    val paymentId: String,
    val sourceAppName: String,
    val amountInput: String,
    val payingAccountId: String,
    val responsibleAccountId: String,
    val categoryId: String,
    val noteInput: String,
    val occurredAt: Long,
    val rawPreview: String = "",
)

data class DetectedPaymentsUiState(
    val pendingItems: List<DetectedPaymentItemUiModel> = emptyList(),
    val accounts: List<AccountEntity> = emptyList(),
    val expenseCategories: List<CategoryEntity> = emptyList(),
    val privacyModeEnabled: Boolean = false,
    val isDetectionEnabled: Boolean = false,
    val sourceSettings: List<PaymentSourceSettingUiModel> = emptyList(),
    val reviewSheet: ReviewDetectedPaymentState? = null,
    val isBusy: Boolean = false,
)

sealed interface DetectedPaymentsEvent {
    data class Message(val text: String) : DetectedPaymentsEvent
}
