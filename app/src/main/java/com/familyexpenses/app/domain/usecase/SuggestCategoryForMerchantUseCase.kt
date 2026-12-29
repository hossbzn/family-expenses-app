package com.familyexpenses.app.domain.usecase

import com.familyexpenses.app.core.model.CategoryType
import com.familyexpenses.app.core.model.TransactionType
import com.familyexpenses.app.data.local.entity.CategoryEntity
import com.familyexpenses.app.data.local.entity.TransactionEntity
import java.util.Locale

data class MerchantExpenseSuggestion(
    val categoryId: String,
    val responsibleAccountId: String?,
)

object SuggestCategoryForMerchantUseCase {

    fun suggestForMerchant(
        merchant: String,
        transactions: List<TransactionEntity>,
        activeExpenseCategories: List<CategoryEntity>,
        activeAccountIds: Set<String> = emptySet(),
    ): MerchantExpenseSuggestion? {
        val trimmedMerchant = merchant.trim()
        if (trimmedMerchant.isBlank() || PaymentNotificationParser.isGenericMerchant(trimmedMerchant)) {
            return null
        }
        val normalizedMerchant = trimmedMerchant.lowercase(Locale.ROOT)

        val activeCategoryIds = activeExpenseCategories
            .filter { it.type == CategoryType.EXPENSE && !it.isArchived }
            .map { it.id }
            .toSet()

        val matched = transactions
            .asSequence()
            .filter { it.type == TransactionType.EXPENSE && it.categoryId in activeCategoryIds }
            .sortedByDescending { it.occurredAt }
            .firstOrNull { tx ->
                val note = tx.note?.trim()?.lowercase(Locale.ROOT).orEmpty()
                note.isNotBlank() && (note.contains(normalizedMerchant) || normalizedMerchant.contains(note))
            } ?: return null

        val responsibleAccountId = matched.responsibleAccountId.takeIf {
            activeAccountIds.isEmpty() || it in activeAccountIds
        }
        return MerchantExpenseSuggestion(
            categoryId = matched.categoryId,
            responsibleAccountId = responsibleAccountId,
        )
    }

    fun suggestCategoryId(
        merchant: String,
        transactions: List<TransactionEntity>,
        activeExpenseCategories: List<CategoryEntity>,
    ): String? = suggestForMerchant(
        merchant = merchant,
        transactions = transactions,
        activeExpenseCategories = activeExpenseCategories,
    )?.categoryId
}
