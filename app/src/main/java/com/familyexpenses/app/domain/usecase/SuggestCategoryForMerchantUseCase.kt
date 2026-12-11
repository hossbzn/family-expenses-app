package com.familyexpenses.app.domain.usecase

import com.familyexpenses.app.core.model.CategoryType
import com.familyexpenses.app.core.model.TransactionType
import com.familyexpenses.app.data.local.entity.CategoryEntity
import com.familyexpenses.app.data.local.entity.TransactionEntity
import java.util.Locale

object SuggestCategoryForMerchantUseCase {

    fun suggestCategoryId(
        merchant: String,
        transactions: List<TransactionEntity>,
        activeExpenseCategories: List<CategoryEntity>,
    ): String? {
        val normalizedMerchant = merchant.trim().lowercase(Locale.ROOT)
        if (normalizedMerchant.isBlank()) return null

        val activeCategoryIds = activeExpenseCategories
            .filter { it.type == CategoryType.EXPENSE && !it.isArchived }
            .map { it.id }
            .toSet()

        return transactions
            .asSequence()
            .filter { it.type == TransactionType.EXPENSE && it.categoryId in activeCategoryIds }
            .sortedByDescending { it.occurredAt }
            .firstOrNull { tx ->
                val note = tx.note?.trim()?.lowercase(Locale.ROOT).orEmpty()
                note.isNotBlank() && (note.contains(normalizedMerchant) || normalizedMerchant.contains(note))
            }
            ?.categoryId
    }
}
