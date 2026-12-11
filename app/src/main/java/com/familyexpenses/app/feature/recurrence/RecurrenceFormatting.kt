package com.familyexpenses.app.feature.recurrence

import com.familyexpenses.app.core.model.OccurrenceStatus
import com.familyexpenses.app.core.model.RecurrenceExecutionMode
import com.familyexpenses.app.core.model.RecurrenceFrequency
import com.familyexpenses.app.core.model.RecurrenceRuleStatus
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

private val spanishLocale = Locale("es", "ES")
private val displayDateFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", spanishLocale)

fun formatMinorAmountForInput(amountMinor: Long): String {
    val absMinor = kotlin.math.abs(amountMinor)
    val euros = absMinor / 100L
    val cents = absMinor % 100L
    val sign = if (amountMinor < 0L) "-" else ""
    return "$sign$euros,${cents.toString().padStart(2, '0')}"
}

fun parseInputToMinorAmountOrNull(input: String): Long? {
    val normalized = input.replace(',', '.').trim()
    if (normalized.isBlank()) return null
    return runCatching {
        val decimal = normalized.toBigDecimalOrNull() ?: return@runCatching null
        if (decimal <= BigDecimal.ZERO) return@runCatching null
        val stripped = decimal.stripTrailingZeros()
        if (stripped.scale() > 2) return@runCatching null
        decimal.movePointRight(2).longValueExact()
    }.getOrNull()
}

fun RecurrenceFrequency.toDisplayLabel(
    intervalCount: Int? = null,
    dayOfWeek: Int? = null,
    dayOfMonth: Int? = null,
    monthOfYear: Int? = null,
): String {
    return when (this) {
        RecurrenceFrequency.WEEKLY -> "Semanal (${dayOfWeek.toDayOfWeekShortLabel()})"
        RecurrenceFrequency.MONTHLY -> "Mensual (día ${dayOfMonth ?: 1})"
        RecurrenceFrequency.MULTI_MONTH -> "Cada ${intervalCount ?: 2} meses (día ${dayOfMonth ?: 1})"
        RecurrenceFrequency.YEARLY -> "Anual (${dayOfMonth ?: 1} ${monthOfYear.toMonthShortLabel()})"
    }
}

fun RecurrenceRuleStatus.toDisplayLabel(): String = when (this) {
    RecurrenceRuleStatus.ACTIVE -> "Activa"
    RecurrenceRuleStatus.PAUSED -> "Pausada"
    RecurrenceRuleStatus.ARCHIVED -> "Archivada"
    RecurrenceRuleStatus.COMPLETED -> "Finalizada"
}

fun RecurrenceExecutionMode.toDisplayLabel(): String = when (this) {
    RecurrenceExecutionMode.AUTOMATIC -> "Automático"
    RecurrenceExecutionMode.PENDING -> "Pendiente de confirmar"
}

fun OccurrenceStatus.toDisplayLabel(): String = when (this) {
    OccurrenceStatus.PENDING -> "Pendiente"
    OccurrenceStatus.CONFIRMED -> "Confirmada"
    OccurrenceStatus.SKIPPED -> "Omitida"
}

fun Long.toRecurrenceDateText(zoneId: ZoneId = ZoneId.systemDefault()): String =
    Instant.ofEpochMilli(this)
        .atZone(zoneId)
        .toLocalDate()
        .format(displayDateFormatter)

fun Long.toIsoDateString(zoneId: ZoneId = ZoneId.systemDefault()): String =
    Instant.ofEpochMilli(this)
        .atZone(zoneId)
        .toLocalDate()
        .format(DateTimeFormatter.ISO_LOCAL_DATE)

fun String.toLocalDateOrNull(): LocalDate? = runCatching {
    LocalDate.parse(trim(), DateTimeFormatter.ISO_LOCAL_DATE)
}.getOrNull()

fun String.toEpochMillisAtStartOfDayOrNull(zoneId: ZoneId = ZoneId.systemDefault()): Long? =
    try {
        LocalDate.parse(trim(), DateTimeFormatter.ISO_LOCAL_DATE)
            .atStartOfDay(zoneId)
            .toInstant()
            .toEpochMilli()
    } catch (_: DateTimeParseException) {
        null
    }

private fun Int?.toDayOfWeekShortLabel(): String = when (this) {
    1 -> "Lun"
    2 -> "Mar"
    3 -> "Mié"
    4 -> "Jue"
    5 -> "Vie"
    6 -> "Sáb"
    7 -> "Dom"
    else -> "Lun"
}

private fun Int?.toMonthShortLabel(): String = when (this) {
    1 -> "ene"
    2 -> "feb"
    3 -> "mar"
    4 -> "abr"
    5 -> "may"
    6 -> "jun"
    7 -> "jul"
    8 -> "ago"
    9 -> "sep"
    10 -> "oct"
    11 -> "nov"
    12 -> "dic"
    else -> "ene"
}
