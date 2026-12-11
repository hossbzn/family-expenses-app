package com.familyexpenses.app.domain.usecase

import com.familyexpenses.app.core.model.PaymentNotificationSource
import java.util.Locale

data class ParsedPaymentNotification(
    val source: PaymentNotificationSource,
    val amountMinor: Long,
    val merchant: String,
)

object PaymentNotificationParser {

    private val NON_PURCHASE_KEYWORDS = listOf(
        "declined",
        "rechazad",
        "failed",
        "fallid",
        "refund",
        "reembols",
        "devoluc",
        "cashback",
        "top up",
        "top-up",
        "recarga",
        "received",
        "recibid",
        "ingresad",
        "verification",
        "verificac",
        "otp",
        "code",
        "código",
        "promo",
        "offer",
        "oferta",
        "reward",
    )

    private val GENERIC_TITLES = setOf(
        "google wallet",
        "wallet",
        "samsung pay",
        "samsung wallet",
        "curve",
        "crypto.com",
        "pago realizado",
        "pago completado",
        "payment",
        "card transaction",
        "visa card transaction",
        "compra",
        "transaction",
    )

    private val NON_EUR_CURRENCIES = Regex(
        """([$£¥₿]|\b(USD|GBP|BTC|ETH|CRO|USDT|USDC|CHF|PLN|SEK|NOK|DKK)\b)""",
        RegexOption.IGNORE_CASE,
    )

    // Matches EUR amounts in ES or EN formats:
    // e.g. "14,50 €", "1.234,50 €", "€14.50", "€1,234.50", "14.50 EUR", "EUR 14,50", "14 €"
    private val EUR_AFTER_AMOUNT = Regex(
        """(\d{1,3}(?:[.,]\d{3})+|\d+)(?:([.,])(\d{1,2}))?\s*(€|\bEUR\b)""",
        RegexOption.IGNORE_CASE,
    )
    private val EUR_BEFORE_AMOUNT = Regex(
        """(€|\bEUR\b)\s*(\d{1,3}(?:[.,]\d{3})+|\d+)(?:([.,])(\d{1,2}))?""",
        RegexOption.IGNORE_CASE,
    )

    private val MERCHANT_PREPOSITION = Regex(
        """\b(?:en|at|in)\s+([^.\n]+?)(?=\s+(?:con|with|using)\b|\s*[•*]{2,}|$)""",
        RegexOption.IGNORE_CASE,
    )

    fun parse(
        packageName: String,
        title: String?,
        text: String?,
    ): ParsedPaymentNotification? {
        val source = PaymentNotificationSource.fromPackageName(packageName) ?: return null
        val safeTitle = title?.trim().orEmpty()
        val safeText = text?.trim().orEmpty()
        val combined = listOf(safeTitle, safeText).filter { it.isNotBlank() }.joinToString(" ")
        if (combined.isBlank()) return null

        val lower = combined.lowercase(Locale.ROOT)
        if (NON_PURCHASE_KEYWORDS.any { lower.contains(it) }) return null

        val amountMinor = extractEurAmountMinor(combined) ?: return null
        if (amountMinor <= 0L) return null

        val merchant = extractMerchant(source, safeTitle, safeText)
        return ParsedPaymentNotification(
            source = source,
            amountMinor = amountMinor,
            merchant = merchant,
        )
    }

    private fun extractEurAmountMinor(combined: String): Long? {
        val afterMatch = EUR_AFTER_AMOUNT.find(combined)
        if (afterMatch != null) {
            return parseGroupsToMinor(
                wholeRaw = afterMatch.groupValues[1],
                decimalSep = afterMatch.groupValues[2],
                fracRaw = afterMatch.groupValues[3],
            )
        }
        val beforeMatch = EUR_BEFORE_AMOUNT.find(combined)
        if (beforeMatch != null) {
            return parseGroupsToMinor(
                wholeRaw = beforeMatch.groupValues[2],
                decimalSep = beforeMatch.groupValues[3],
                fracRaw = beforeMatch.groupValues[4],
            )
        }
        // Reject when non-EUR currencies appear without EUR
        if (NON_EUR_CURRENCIES.containsMatchIn(combined)) return null
        return null
    }

    private fun parseGroupsToMinor(
        wholeRaw: String,
        decimalSep: String,
        fracRaw: String,
    ): Long? {
        val digitsOnlyWhole = wholeRaw.replace(".", "").replace(",", "")
        val whole = digitsOnlyWhole.toLongOrNull() ?: return null
        val cents = when {
            decimalSep.isEmpty() || fracRaw.isEmpty() -> 0L
            fracRaw.length == 1 -> (fracRaw.toLongOrNull() ?: return null) * 10L
            else -> fracRaw.toLongOrNull() ?: return null
        }
        return runCatching {
            Math.addExact(Math.multiplyExact(whole, 100L), cents)
        }.getOrNull()
    }

    private fun extractMerchant(
        source: PaymentNotificationSource,
        title: String,
        text: String,
    ): String {
        val prepositionMatch = MERCHANT_PREPOSITION.find(text)
            ?: MERCHANT_PREPOSITION.find(title)
        if (prepositionMatch != null) {
            val cleaned = cleanMerchant(prepositionMatch.groupValues[1])
            if (cleaned.isNotBlank() && !isGenericTitle(cleaned)) {
                return cleaned
            }
        }

        val cleanedTitle = cleanMerchant(title)
        if (cleanedTitle.isNotBlank() && !isGenericTitle(cleanedTitle) && !looksOnlyLikeAmount(cleanedTitle)) {
            return cleanedTitle
        }

        return source.displayName
    }

    private fun cleanMerchant(raw: String): String =
        raw.trim()
            .trimEnd('.', ',', ':', ';', '-')
            .trim()

    private fun isGenericTitle(candidate: String): Boolean =
        candidate.lowercase(Locale.ROOT) in GENERIC_TITLES

    private fun looksOnlyLikeAmount(candidate: String): Boolean {
        val stripped = candidate.replace(EUR_AFTER_AMOUNT, "")
            .replace(EUR_BEFORE_AMOUNT, "")
            .trim()
        return stripped.isEmpty()
    }
}
