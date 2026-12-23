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
        "curve pay pro",
        "curve card",
        "curve app",
        "curve black",
        "curve metal",
        "curve x",
        "curve pro",
        "curve pro+",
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
        "pago confirmado",
        "has pagado",
        "payment",
        "payment confirmed",
        "card transaction",
        "visa card transaction",
        "card payment",
        "pago con tarjeta",
        "gasto",
        "gasto con tarjeta",
        "compra",
        "compra de",
        "transaction",
        "transacción",
        "new transaction",
        "nueva transacción",
        "nuevo pago",
        "you spent",
        "you paid",
        "spent",
        "paid",
        "spend",
        "card spend",
        "purchase",
        "purchase of",
        "gastado",
        "gastados",
    )

    private val CARD_TITLE_REGEX = Regex(
        """^(?:visa|mastercard|amex|curve|crypto\.com|samsung|google)?\s*card(?:\s*[•*]{2,}\s*\d{4})?$""",
        RegexOption.IGNORE_CASE,
    )

    private val CARD_METADATA_LINE_REGEX = Regex(
        """^(?:(?:card|tarjeta)\s*[:\-]\s*.+|(?:paid\s+with|pagado\s+con|con\s+tarjeta)\b.*)$""",
        RegexOption.IGNORE_CASE,
    )

    private val CARD_MASKED_REGEX = Regex(
        """^(?:(?:visa|mastercard|amex|curve|crypto\.com|samsung|google|cro)\s+)?[•*]{2,}\s*\d{2,4}$""",
        RegexOption.IGNORE_CASE,
    )

    private val PAYMENT_BOILERPLATE_LINE_REGEX = Regex(
        """\b(?:card\s+ending|ending\s+in|terminada\s+en|last\s+4|con\s+tarjeta|paid\s+with|pagado\s+con)\b""",
        RegexOption.IGNORE_CASE,
    )

    private val NON_EUR_CURRENCIES = Regex(
        """([$£¥₿]|\b(USD|GBP|BTC|ETH|CRO|USDT|USDC|CHF|PLN|SEK|NOK|DKK)\b)""",
        RegexOption.IGNORE_CASE,
    )

    private val INVISIBLE_FORMAT_CHARS = Regex("""[\u200B-\u200F\u202A-\u202E\u2060\u2066-\u2069\uFEFF]""")
    private val UNICODE_SPACES = Regex("""[\u00A0\u1680\u2000-\u200A\u202F\u205F\u3000]""")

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
        """\b(?:en|at|in)\s+([^.\n]+?)(?=\s+(?:con|with|using)\b|\s*[•*]{2,}|\s*💳|$)""",
        RegexOption.IGNORE_CASE,
    )

    private val AMOUNT_DASH_MERCHANT = Regex(
        """(?:^|[\s:(\[|])[-+−]?\s*(?:(?:€|\bEUR\b)\s*\d[\d.,]*(?:\s*\bEUR\b)?|\d[\d.,]*\s*(?:€|\bEUR\b))\s*(?:[-–—−‐‑·:|]|•(?!•))\s*(.+)$""",
        RegexOption.IGNORE_CASE,
    )

    private val MERCHANT_BEFORE_AMOUNT = Regex(
        """^(.+?)\s+[-+−]?\s*(?:(?:€|\bEUR\b)\s*\d[\d.,]*(?:\s*\bEUR\b)?|\d[\d.,]*\s*(?:€|\bEUR\b))(?:\s|$)""",
        RegexOption.IGNORE_CASE,
    )

    private val AMOUNT_SPACE_MERCHANT = Regex(
        """^(?:[-+−]?\s*(?:(?:€|\bEUR\b)\s*\d[\d.,]*(?:\s*\bEUR\b)?|\d[\d.,]*\s*(?:€|\bEUR\b)))\s+(.+)$""",
        RegexOption.IGNORE_CASE,
    )

    private val AMOUNT_SPACE_STOPWORDS = Regex(
        """^(?:con|with|using|via|of|de|for|on|por|paid|spent|gastad\w*|pagad\w*|cargad\w*|cobrad\w*|card|tarjeta|visa|mastercard|amex|rewards?|cashback|eur)\b""",
        RegexOption.IGNORE_CASE,
    )

    private val AGGREGATOR_PREFIX = Regex(
        """^(?:crv|curve|sq|sumup|iz|izettle|pp|paypal)\s*\*\s*""",
        RegexOption.IGNORE_CASE,
    )

    private val INLINE_CARD_EMOJI_SUFFIX = Regex("""\s*💳.*$""")

    private val TRAILING_COUNTRY_SUFFIX = Regex(
        """^(\S+(?:\s+\S+)+)\s+(?:ESP|FRA|GBR|PRT|ITA|DEU|NLD|IRL|LUX|BEL|AUT|CHE|USA)\.?$""",
        RegexOption.IGNORE_CASE,
    )

    private val MULTI_SPACE = Regex("""\s{2,}""")

    fun parse(
        packageName: String,
        title: String?,
        text: String?,
    ): ParsedPaymentNotification? {
        val source = PaymentNotificationSource.fromPackageName(packageName) ?: return null
        val safeTitle = normalizeInput(title)
        val safeText = normalizeInput(text)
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

    fun isGenericMerchant(candidate: String): Boolean {
        val trimmed = candidate.trim()
        if (trimmed.isBlank()) return true
        if (trimmed.none { it.isLetterOrDigit() }) return true
        if (trimmed.startsWith("💳")) return true
        val lower = trimmed.lowercase(Locale.ROOT)
        return lower in GENERIC_TITLES ||
            CARD_TITLE_REGEX.matches(trimmed) ||
            CARD_METADATA_LINE_REGEX.matches(trimmed) ||
            CARD_MASKED_REGEX.matches(trimmed) ||
            looksOnlyLikeAmount(trimmed)
    }

    private fun normalizeInput(raw: String?): String {
        if (raw.isNullOrEmpty()) return ""
        return raw
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .replace(INVISIBLE_FORMAT_CHARS, "")
            .replace(UNICODE_SPACES, " ")
            .lineSequence()
            .map { it.trim(' ', '\t') }
            .joinToString("\n")
            .trim('\n')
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
        val titleLines = title.lineSequence().filter { it.isNotBlank() }.toList()
        val textLines = text.lineSequence().filter { it.isNotBlank() }.toList()

        // 1. "<amount> - <merchant>" (Curve Pay format), checked line-by-line before prepositions
        // so merchant names containing "en"/"at"/"in" are not truncated.
        firstMatchCandidate(textLines, AMOUNT_DASH_MERCHANT)?.let { return it }
        firstMatchCandidate(titleLines, AMOUNT_DASH_MERCHANT)?.let { return it }

        // 2. "... en/at/in <merchant>" (skipping reward-only boilerplate lines in body text)
        firstMatchCandidate(
            lines = textLines.filterNot { isRewardOnlyLine(it) },
            regex = MERCHANT_PREPOSITION,
        )?.let { return it }
        firstMatchCandidate(titleLines, MERCHANT_PREPOSITION)?.let { return it }

        // 3. "<merchant> <amount>" (Samsung Wallet format)
        firstMatchCandidate(textLines, MERCHANT_BEFORE_AMOUNT)?.let { return it }
        firstMatchCandidate(titleLines, MERCHANT_BEFORE_AMOUNT)?.let { return it }

        // 4. "<amount> <merchant>" fallback when remainder does not start with payment stopwords
        firstAmountSpaceCandidate(textLines)?.let { return it }
        firstAmountSpaceCandidate(titleLines)?.let { return it }

        // 5. Fallback to non-generic title line without a EUR amount or reward boilerplate
        titleLines
            .firstOrNull { !containsEurAmount(it) && !isRewardOnlyLine(it) && !isGenericMerchant(cleanMerchant(it)) }
            ?.let { return cleanMerchant(it) }

        // 6. Fallback to non-generic body line without amount, reward, or card/payment boilerplate
        textLines
            .firstOrNull { line ->
                !containsEurAmount(line) &&
                    !isRewardOnlyLine(line) &&
                    !PAYMENT_BOILERPLATE_LINE_REGEX.containsMatchIn(line) &&
                    !isGenericMerchant(cleanMerchant(line))
            }
            ?.let { return cleanMerchant(it) }

        return source.displayName
    }

    private fun firstMatchCandidate(
        lines: List<String>,
        regex: Regex,
    ): String? {
        for (line in lines) {
            val match = regex.find(line) ?: continue
            val cleaned = cleanMerchant(match.groupValues[1])
            if (!isGenericMerchant(cleaned)) {
                return cleaned
            }
        }
        return null
    }

    private fun firstAmountSpaceCandidate(lines: List<String>): String? {
        for (line in lines) {
            if (isRewardOnlyLine(line)) continue
            val match = AMOUNT_SPACE_MERCHANT.find(line) ?: continue
            val remainder = match.groupValues[1].trim()
            if (AMOUNT_SPACE_STOPWORDS.containsMatchIn(remainder)) continue
            val cleaned = cleanMerchant(remainder)
            if (!isGenericMerchant(cleaned)) {
                return cleaned
            }
        }
        return null
    }

    private fun isRewardOnlyLine(line: String): Boolean {
        val lower = line.lowercase(Locale.ROOT)
        return SOFT_REWARD_KEYWORDS.any { lower.contains(it) } &&
            SPEND_KEYWORDS.none { lower.contains(it) }
    }

    private fun containsEurAmount(line: String): Boolean =
        EUR_AFTER_AMOUNT.containsMatchIn(line) || EUR_BEFORE_AMOUNT.containsMatchIn(line)

    private fun cleanMerchant(raw: String): String {
        val firstLine = raw.trim()
            .lineSequence()
            .firstOrNull { it.isNotBlank() }
            .orEmpty()
        val withoutCardEmoji = firstLine.replace(INLINE_CARD_EMOJI_SUFFIX, "")
        val firstSegment = withoutCardEmoji
            .split(MULTI_SPACE)
            .firstOrNull { it.isNotBlank() }
            .orEmpty()
        val withoutPrefix = firstSegment
            .replace(AGGREGATOR_PREFIX, "")
            .trim()
            .trimEnd('.', ',', ':', ';', '-', '–', '—', '…', '|')
            .trim()
        return withoutPrefix
            .replace(TRAILING_COUNTRY_SUFFIX, "$1")
            .trim()
            .trimEnd('.', ',', ':', ';', '-', '–', '—', '…', '|')
            .trim()
    }

    private fun looksOnlyLikeAmount(candidate: String): Boolean {
        val stripped = candidate
            .replace(EUR_AFTER_AMOUNT, "")
            .replace(EUR_BEFORE_AMOUNT, "")
            .trim { it.isWhitespace() || it in charArrayOf('-', '+', '−', '–', '—', '·', '•', ':') }
        return stripped.isEmpty()
    }
}
