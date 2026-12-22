package com.familyexpenses.app.domain.usecase

import com.familyexpenses.app.core.model.PaymentNotificationSource
import java.util.Locale

data class ParsedPaymentNotification(
    val source: PaymentNotificationSource,
    val amountMinor: Long,
    val merchant: String,
)

object PaymentNotificationParser {

    private val HARD_NON_PURCHASE_KEYWORDS = listOf(
        "declined",
        "rechazad",
        "failed",
        "fallid",
        "refund",
        "reembols",
        "devoluc",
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
    )

    private val SOFT_REWARD_KEYWORDS = listOf(
        "cashback",
        "reward",
    )

    private val SPEND_KEYWORDS = listOf(
        "gastad",
        "spent",
        "pagad",
        "paid",
        "compra",
        "purchase",
        "card transaction",
    )

    private val GENERIC_TITLES = setOf(
        "google wallet",
        "wallet",
        "samsung pay",
        "samsung wallet",
        "curve",
        "curve pay",
        "curve card",
        "crypto.com",
        "crypto.com card",
        "visa",
        "mastercard",
        "amex",
        "pago",
        "pago de",
        "pago realizado",
        "pago realizado de",
        "pago completado",
        "has pagado",
        "payment",
        "card transaction",
        "visa card transaction",
        "card payment",
        "pago con tarjeta",
        "compra",
        "compra de",
        "transaction",
        "you spent",
        "you paid",
        "spent",
        "paid",
        "purchase",
        "purchase of",
        "gastado",
        "gastados",
    )

    private val CARD_TITLE_REGEX = Regex(
        """^(?:visa|mastercard|amex|curve|crypto\.com|samsung|google)?\s*card(?:\s*[•*]{2,}\s*\d{4})?$""",
        RegexOption.IGNORE_CASE,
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

    private val AMOUNT_DASH_MERCHANT = Regex(
        """^(?:(?:€|\bEUR\b)\s*\d[\d.,]*|\d[\d.,]*\s*(?:€|\bEUR\b))\s*[-–—·•:]\s*(.+)$""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )

    private val MERCHANT_BEFORE_AMOUNT = Regex(
        """^(.+?)\s+(?:(?:€|\bEUR\b)\s*\d[\d.,]*|\d[\d.,]*\s*(?:€|\bEUR\b))(?:\s|$)""",
        RegexOption.IGNORE_CASE,
    )

    private val AGGREGATOR_PREFIX = Regex(
        """^(?:crv|sq|sumup|iz|izettle|pp|paypal)\s*\*\s*""",
        RegexOption.IGNORE_CASE,
    )

    private val MULTI_SPACE = Regex("""\s{2,}""")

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
        if (HARD_NON_PURCHASE_KEYWORDS.any { lower.contains(it) }) return null
        if (SOFT_REWARD_KEYWORDS.any { lower.contains(it) } && SPEND_KEYWORDS.none { lower.contains(it) }) {
            return null
        }

        val amountMinor = extractEurAmountMinor(safeTitle)
            ?: extractEurAmountMinor(safeText)
            ?: extractEurAmountMinor(combined)
            ?: return null
        if (amountMinor <= 0L) return null

        val merchant = extractMerchant(source, safeTitle, safeText)
        return ParsedPaymentNotification(
            source = source,
            amountMinor = amountMinor,
            merchant = merchant,
        )
    }

    private fun extractEurAmountMinor(input: String): Long? {
        if (input.isBlank()) return null
        val afterMatch = EUR_AFTER_AMOUNT.find(input)
        if (afterMatch != null) {
            return parseGroupsToMinor(
                wholeRaw = afterMatch.groupValues[1],
                decimalSep = afterMatch.groupValues[2],
                fracRaw = afterMatch.groupValues[3],
            )
        }
        val beforeMatch = EUR_BEFORE_AMOUNT.find(input)
        if (beforeMatch != null) {
            return parseGroupsToMinor(
                wholeRaw = beforeMatch.groupValues[2],
                decimalSep = beforeMatch.groupValues[3],
                fracRaw = beforeMatch.groupValues[4],
            )
        }
        // Reject when non-EUR currencies appear without EUR
        if (NON_EUR_CURRENCIES.containsMatchIn(input)) return null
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
            if (!isGenericMerchantCandidate(cleaned)) {
                return cleaned
            }
        }

        val amountDashMatch = AMOUNT_DASH_MERCHANT.find(text)
        if (amountDashMatch != null) {
            val cleaned = cleanMerchant(amountDashMatch.groupValues[1])
            if (!isGenericMerchantCandidate(cleaned)) {
                return cleaned
            }
        }

        val beforeAmountMatch = MERCHANT_BEFORE_AMOUNT.find(text)
        if (beforeAmountMatch != null) {
            val cleaned = cleanMerchant(beforeAmountMatch.groupValues[1])
            if (!isGenericMerchantCandidate(cleaned)) {
                return cleaned
            }
        }

        val cleanedTitle = cleanMerchant(title)
        if (!isGenericMerchantCandidate(cleanedTitle)) {
            return cleanedTitle
        }

        return source.displayName
    }

    private fun cleanMerchant(raw: String): String {
        val firstLine = raw.trim()
            .lineSequence()
            .firstOrNull { it.isNotBlank() }
            .orEmpty()
        val firstSegment = firstLine
            .split(MULTI_SPACE)
            .firstOrNull { it.isNotBlank() }
            .orEmpty()
        return firstSegment
            .replace(AGGREGATOR_PREFIX, "")
            .trim()
            .trimEnd('.', ',', ':', ';', '-', '–', '—', '…')
            .trim()
    }

    private fun isGenericMerchantCandidate(candidate: String): Boolean {
        if (candidate.isBlank()) return true
        val lower = candidate.lowercase(Locale.ROOT)
        return lower in GENERIC_TITLES ||
            CARD_TITLE_REGEX.matches(candidate) ||
            looksOnlyLikeAmount(candidate)
    }

    private fun looksOnlyLikeAmount(candidate: String): Boolean {
        val stripped = candidate.replace(EUR_AFTER_AMOUNT, "")
            .replace(EUR_BEFORE_AMOUNT, "")
            .trim()
        return stripped.isEmpty()
    }
}
