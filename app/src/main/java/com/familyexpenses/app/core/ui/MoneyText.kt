package com.familyexpenses.app.core.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.isSpecified
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

const val PRIVACY_MASK = "•••• €"

@Composable
fun MoneyText(
    amountMinor: Long,
    isPrivacyModeEnabled: Boolean,
    modifier: Modifier = Modifier,
    showPlusSign: Boolean = false,
    showMinusSign: Boolean = false,
    scaleCents: Boolean = false,
    animatePrivacy: Boolean = true,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
) {
    val effectiveStyle = style.copy(fontFeatureSettings = "tnum")

    if (animatePrivacy) {
        AnimatedContent(
            targetState = isPrivacyModeEnabled,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "privacy_money",
            modifier = modifier,
        ) { hidden ->
            MoneyTextContent(
                amountMinor = amountMinor,
                isPrivacyModeEnabled = hidden,
                showPlusSign = showPlusSign,
                showMinusSign = showMinusSign,
                scaleCents = scaleCents,
                style = effectiveStyle,
                color = color,
            )
        }
    } else {
        MoneyTextContent(
            amountMinor = amountMinor,
            isPrivacyModeEnabled = isPrivacyModeEnabled,
            showPlusSign = showPlusSign,
            showMinusSign = showMinusSign,
            scaleCents = scaleCents,
            style = effectiveStyle,
            color = color,
            modifier = modifier,
        )
    }
}

@Composable
private fun MoneyTextContent(
    amountMinor: Long,
    isPrivacyModeEnabled: Boolean,
    showPlusSign: Boolean,
    showMinusSign: Boolean,
    scaleCents: Boolean,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
) {
    if (isPrivacyModeEnabled) {
        Text(
            text = PRIVACY_MASK,
            style = style,
            color = color,
            modifier = modifier,
        )
        return
    }

    val fullText = formatCurrencyText(
        minorAmount = amountMinor,
        showPlusSign = showPlusSign,
        showMinusSign = showMinusSign,
    )

    if (!scaleCents || !style.fontSize.isSpecified) {
        Text(
            text = fullText,
            style = style,
            color = color,
            modifier = modifier,
        )
        return
    }

    val commaIndex = fullText.lastIndexOf(',')
    if (commaIndex <= 0) {
        Text(
            text = fullText,
            style = style,
            color = color,
            modifier = modifier,
        )
        return
    }

    val integerPart = fullText.substring(0, commaIndex)
    val decimalPart = fullText.substring(commaIndex)
    val baseColor = if (color != Color.Unspecified) color else style.color
    val decimalColor = if (baseColor != Color.Unspecified) baseColor.copy(alpha = 0.72f) else Color.Unspecified

    val annotated = buildAnnotatedString {
        append(integerPart)
        withStyle(
            SpanStyle(
                fontSize = style.fontSize * 0.72f,
                color = decimalColor,
            ),
        ) {
            append(decimalPart)
        }
    }

    Text(
        text = annotated,
        style = style,
        color = color,
        modifier = modifier,
    )
}

fun formatCurrencyText(
    minorAmount: Long,
    showPlusSign: Boolean = false,
    showMinusSign: Boolean = false,
): String {
    val formatter = NumberFormat.getCurrencyInstance(Locale("es", "ES")).apply {
        currency = Currency.getInstance("EUR")
    }
    val formatted = formatter.format(minorAmount / 100.0)
    return when {
        showPlusSign && minorAmount > 0L -> "+$formatted"
        showMinusSign && minorAmount > 0L -> "−$formatted"
        else -> formatted
    }
}
