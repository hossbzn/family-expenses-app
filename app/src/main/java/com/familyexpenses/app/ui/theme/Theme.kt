package com.familyexpenses.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class FintechColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val outline: Color,
    val divider: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val incomeGreen: Color,
    val incomeContainer: Color,
    val onIncomeContainer: Color,
    val incomeBorder: Color,
    val expenseRed: Color,
    val expenseContainer: Color,
    val onExpenseContainer: Color,
    val expenseBorder: Color,
)

private val LightFintechColors = FintechColors(
    isDark = false,
    background = OffWhiteBackground,
    surface = PureWhiteSurface,
    surfaceElevated = Color(0xFFF7F9FB),
    outline = OutlineBorder,
    divider = Color(0xFFECEFF3),
    textPrimary = TextPrimaryColor,
    textSecondary = TextSecondaryColor,
    primary = PetroleumBluePrimary,
    onPrimary = PureWhiteSurface,
    primaryContainer = PetroleumBlueContainer,
    onPrimaryContainer = PetroleumBlueOnContainer,
    incomeGreen = MutedSemanticGreen,
    incomeContainer = IncomeContainer,
    onIncomeContainer = OnIncomeContainer,
    incomeBorder = IncomeBorder,
    expenseRed = MutedSemanticRed,
    expenseContainer = ExpenseContainer,
    onExpenseContainer = OnExpenseContainer,
    expenseBorder = ExpenseBorder,
)

private val DarkFintechColors = FintechColors(
    isDark = true,
    background = OledBackground,
    surface = OledSurface,
    surfaceElevated = OledSurfaceElevated,
    outline = OledOutline,
    divider = OledOutline,
    textPrimary = OledTextPrimary,
    textSecondary = OledTextSecondary,
    primary = OledAccentPrimary,
    onPrimary = OledAccentOnPrimary,
    primaryContainer = OledAccentContainer,
    onPrimaryContainer = OledAccentOnContainer,
    incomeGreen = OledIncomeGreen,
    incomeContainer = OledIncomeContainer,
    onIncomeContainer = OledOnIncomeContainer,
    incomeBorder = OledIncomeBorder,
    expenseRed = OledExpenseRed,
    expenseContainer = OledExpenseContainer,
    onExpenseContainer = OledOnExpenseContainer,
    expenseBorder = OledExpenseBorder,
)

private val LocalFintechColors = staticCompositionLocalOf { LightFintechColors }

object FintechTheme {
    val colors: FintechColors
        @Composable
        get() = LocalFintechColors.current
}

private val LightColors = lightColorScheme(
    primary = PetroleumBluePrimary,
    onPrimary = PureWhiteSurface,
    primaryContainer = PetroleumBlueContainer,
    onPrimaryContainer = PetroleumBlueOnContainer,
    secondary = PetroleumBluePrimary,
    onSecondary = PureWhiteSurface,
    background = OffWhiteBackground,
    onBackground = TextPrimaryColor,
    surface = PureWhiteSurface,
    onSurface = TextPrimaryColor,
    surfaceVariant = Color(0xFFEDEFF3),
    onSurfaceVariant = TextSecondaryColor,
    outline = OutlineBorder,
)

private val DarkColors = darkColorScheme(
    primary = OledAccentPrimary,
    onPrimary = OledAccentOnPrimary,
    primaryContainer = OledAccentContainer,
    onPrimaryContainer = OledAccentOnContainer,
    secondary = OledAccentPrimary,
    onSecondary = OledAccentOnPrimary,
    background = OledBackground,
    onBackground = OledTextPrimary,
    surface = OledSurface,
    onSurface = OledTextPrimary,
    surfaceVariant = OledSurfaceElevated,
    onSurfaceVariant = OledTextSecondary,
    outline = OledOutline,
)

@Composable
fun FamilyExpensesTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    val fintechColors = if (darkTheme) DarkFintechColors else LightFintechColors

    CompositionLocalProvider(LocalFintechColors provides fintechColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            content = content,
        )
    }
}
