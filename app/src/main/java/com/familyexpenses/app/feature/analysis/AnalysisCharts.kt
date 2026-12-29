package com.familyexpenses.app.feature.analysis

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.familyexpenses.app.core.ui.FintechCard
import com.familyexpenses.app.core.ui.MoneyText
import com.familyexpenses.app.domain.usecase.AnalysisCategorySlice
import com.familyexpenses.app.domain.usecase.AnalysisEvolutionBucket
import com.familyexpenses.app.domain.usecase.AnalysisSeriesType
import com.familyexpenses.app.ui.theme.FintechTheme
import java.time.LocalDate
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToLong

internal const val OTHER_SLICE_ID = "__other__"

private val DarkChartPalette = listOf(
    Color(0xFF56B4D3),
    Color(0xFF60A5FA),
    Color(0xFFA78BFA),
    Color(0xFFF472B6),
    Color(0xFFFBBF24),
    Color(0xFF34D399),
    Color(0xFFFB923C),
)

private val DarkOtherSliceColor = Color(0xFF475569)

private val LightChartPalette = listOf(
    Color(0xFF1A3644),
    Color(0xFF2B6CB0),
    Color(0xFF6B46C1),
    Color(0xFFB83280),
    Color(0xFFC05621),
    Color(0xFF2F855A),
    Color(0xFF2C7A7B),
)

private val LightOtherSliceColor = Color(0xFF94A3B8)

internal fun analysisSliceColor(
    index: Int,
    isDark: Boolean,
    isOther: Boolean = false,
): Color {
    if (isOther) return if (isDark) DarkOtherSliceColor else LightOtherSliceColor
    val palette = if (isDark) DarkChartPalette else LightChartPalette
    return palette[index % palette.size]
}

private data class DonutDisplaySlice(
    val id: String,
    val label: String,
    val amountMinor: Long,
    val percentage: Float,
    val transactionCount: Int,
    val color: Color,
    val isOther: Boolean,
)

@Composable
internal fun InteractiveDonutChart(
    slices: List<AnalysisCategorySlice>,
    totalMinor: Long,
    transactionCount: Int,
    seriesLabel: String,
    selectedSliceId: String?,
    privacyModeEnabled: Boolean,
    onSliceSelected: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FintechTheme.colors
    val displaySlices = remember(slices, colors.isDark) {
        buildDisplaySlices(slices, colors.isDark)
    }
    val grossMagnitude = remember(displaySlices) {
        displaySlices.sumOf { abs(it.amountMinor) }
    }
    val selectedDisplay = remember(displaySlices, selectedSliceId) {
        if (selectedSliceId == null) null else displaySlices.firstOrNull { it.id == selectedSliceId }
    }

    val ringSize = 168.dp
    val baseStroke = 22.dp
    val selectedStroke = 28.dp

    Box(
        modifier = modifier.size(ringSize),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(displaySlices, grossMagnitude, privacyModeEnabled) {
                    detectTapGestures { offset ->
                        if (privacyModeEnabled || grossMagnitude <= 0L || displaySlices.isEmpty()) {
                            onSliceSelected(null)
                            return@detectTapGestures
                        }
                        val centerX = size.width / 2f
                        val centerY = size.height / 2f
                        val dx = offset.x - centerX
                        val dy = offset.y - centerY
                        val dist = hypot(dx, dy)
                        val minDim = size.width.coerceAtMost(size.height).toFloat()
                        val outerRadius = minDim / 2f
                        val innerRadius = outerRadius - selectedStroke.toPx()
                        if (dist < innerRadius - 8.dp.toPx() || dist > outerRadius + 8.dp.toPx()) {
                            onSliceSelected(null)
                            return@detectTapGestures
                        }
                        // Ángulo en grados desde las 12 en punto (-90°) en sentido horario [0, 360)
                        val rawAngle = (atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI).toFloat()
                        val clockwiseAngle = (rawAngle + 90f + 360f) % 360f
                        var cursor = 0f
                        var hitId: String? = null
                        for (slice in displaySlices) {
                            val sweep = (abs(slice.amountMinor).toFloat() / grossMagnitude.toFloat()) * 360f
                            if (clockwiseAngle >= cursor && clockwiseAngle < cursor + sweep) {
                                hitId = slice.id
                                break
                            }
                            cursor += sweep
                        }
                        onSliceSelected(hitId)
                    }
                },
        ) {
            val baseStrokePx = baseStroke.toPx()
            val selectedStrokePx = selectedStroke.toPx()
            val maxStrokePx = selectedStrokePx
            val diameter = size.minDimension - maxStrokePx
            val topLeft = Offset(
                (size.width - diameter) / 2f,
                (size.height - diameter) / 2f,
            )
            val arcSize = Size(diameter, diameter)

            if (privacyModeEnabled || grossMagnitude <= 0L) {
                drawArc(
                    color = if (privacyModeEnabled) colors.outline else colors.surfaceElevated,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = baseStrokePx),
                )
            } else {
                var startAngle = -90f
                val gapDegrees = if (displaySlices.size > 1) 2f else 0f
                val hasSelection = selectedDisplay != null
                displaySlices.forEach { slice ->
                    val rawSweep = (abs(slice.amountMinor).toFloat() / grossMagnitude.toFloat()) * 360f
                    val sweep = (rawSweep - gapDegrees).coerceAtLeast(1f)
                    val isSelected = selectedDisplay?.id == slice.id
                    val alpha = if (hasSelection && !isSelected) 0.32f else 1f
                    drawArc(
                        color = slice.color.copy(alpha = alpha),
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(
                            width = if (isSelected) selectedStrokePx else baseStrokePx,
                            cap = StrokeCap.Butt,
                        ),
                    )
                    startAngle += rawSweep
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .padding(horizontal = 28.dp)
                .clickable(enabled = selectedDisplay != null) { onSliceSelected(null) },
        ) {
            if (selectedDisplay != null) {
                Text(
                    text = selectedDisplay.label,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
                MoneyText(
                    amountMinor = selectedDisplay.amountMinor,
                    isPrivacyModeEnabled = privacyModeEnabled,
                    showPlusSign = false,
                    scaleCents = true,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                )
                Text(
                    text = if (privacyModeEnabled) {
                        "•• %"
                    } else {
                        String.format(Locale("es", "ES"), "%.1f %%", selectedDisplay.percentage)
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = if (privacyModeEnabled) colors.textSecondary else selectedDisplay.color,
                )
            } else {
                Text(
                    text = seriesLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                )
                MoneyText(
                    amountMinor = totalMinor,
                    isPrivacyModeEnabled = privacyModeEnabled,
                    showPlusSign = false,
                    scaleCents = true,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                )
                Text(
                    text = "$transactionCount mov.",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                )
            }
        }
    }
}

private fun buildDisplaySlices(
    slices: List<AnalysisCategorySlice>,
    isDark: Boolean,
): List<DonutDisplaySlice> {
    if (slices.size <= 7) {
        return slices.mapIndexed { index, slice ->
            DonutDisplaySlice(
                id = slice.categoryId,
                label = slice.categoryName,
                amountMinor = slice.amountMinor,
                percentage = slice.percentage,
                transactionCount = slice.transactionCount,
                color = analysisSliceColor(index, isDark),
                isOther = false,
            )
        }
    }
    val topSix = slices.take(6).mapIndexed { index, slice ->
        DonutDisplaySlice(
            id = slice.categoryId,
            label = slice.categoryName,
            amountMinor = slice.amountMinor,
            percentage = slice.percentage,
            transactionCount = slice.transactionCount,
            color = analysisSliceColor(index, isDark),
            isOther = false,
        )
    }
    val rest = slices.drop(6)
    val otherSlice = DonutDisplaySlice(
        id = OTHER_SLICE_ID,
        label = "Otros",
        amountMinor = rest.sumOf { abs(it.amountMinor) },
        percentage = rest.sumOf { it.percentage.toDouble() }.toFloat(),
        transactionCount = rest.sumOf { it.transactionCount },
        color = analysisSliceColor(6, isDark, isOther = true),
        isOther = true,
    )
    return topSix + otherSlice
}

@Composable
internal fun BalanceFlowCard(
    totalIncomesMinor: Long,
    totalExpensesMinor: Long,
    netMinor: Long,
    savingsRatePercent: Float?,
    privacyModeEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = FintechTheme.colors
    val maxVal = maxOf(totalIncomesMinor, totalExpensesMinor, 1L)
    val incomeFraction = when {
        privacyModeEnabled -> 0.5f
        totalIncomesMinor > 0L -> (totalIncomesMinor.toFloat() / maxVal.toFloat()).coerceIn(0.04f, 1f)
        else -> 0f
    }
    val expenseFraction = when {
        privacyModeEnabled -> 0.5f
        totalExpensesMinor > 0L -> (totalExpensesMinor.toFloat() / maxVal.toFloat()).coerceIn(0.04f, 1f)
        else -> 0f
    }

    val netColor = when {
        privacyModeEnabled -> colors.textPrimary
        netMinor > 0L -> colors.incomeGreen
        netMinor < 0L -> colors.expenseRed
        else -> colors.textPrimary
    }

    FintechCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Flujo del periodo",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary,
            )

            BalanceFlowBarRow(
                label = "Ingresos",
                amountMinor = totalIncomesMinor,
                fraction = incomeFraction,
                barColor = if (privacyModeEnabled) colors.outline else colors.incomeGreen,
                amountColor = if (privacyModeEnabled) colors.textPrimary else colors.incomeGreen,
                showPlusSign = totalIncomesMinor > 0L,
                showMinusSign = false,
                privacyModeEnabled = privacyModeEnabled,
            )

            BalanceFlowBarRow(
                label = "Gastos",
                amountMinor = totalExpensesMinor,
                fraction = expenseFraction,
                barColor = if (privacyModeEnabled) colors.outline else colors.expenseRed,
                amountColor = if (privacyModeEnabled) colors.textPrimary else colors.expenseRed,
                showPlusSign = false,
                showMinusSign = totalExpensesMinor > 0L,
                privacyModeEnabled = privacyModeEnabled,
            )

            HorizontalDivider(color = colors.divider, thickness = 0.5.dp)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Resultado neto",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary,
                    )
                    MoneyText(
                        amountMinor = netMinor,
                        isPrivacyModeEnabled = privacyModeEnabled,
                        showPlusSign = netMinor > 0L,
                        scaleCents = true,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = netColor,
                    )
                }

                when {
                    privacyModeEnabled -> {
                        Surface(
                            shape = CircleShape,
                            color = colors.surfaceElevated,
                            border = BorderStroke(1.dp, colors.outline),
                        ) {
                            Text(
                                text = "•• %",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textSecondary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                    savingsRatePercent != null -> {
                        val isSaving = savingsRatePercent >= 0f
                        val badgeText = if (isSaving) {
                            String.format(Locale("es", "ES"), "%.1f %% ahorrado", savingsRatePercent)
                        } else {
                            "Gasto > Ingreso"
                        }
                        Surface(
                            shape = CircleShape,
                            color = if (isSaving) colors.incomeContainer else colors.expenseContainer,
                            border = BorderStroke(
                                1.dp,
                                if (isSaving) colors.incomeBorder else colors.expenseBorder,
                            ),
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isSaving) colors.onIncomeContainer else colors.onExpenseContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BalanceFlowBarRow(
    label: String,
    amountMinor: Long,
    fraction: Float,
    barColor: Color,
    amountColor: Color,
    showPlusSign: Boolean,
    showMinusSign: Boolean,
    privacyModeEnabled: Boolean,
) {
    val colors = FintechTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(barColor),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = colors.textPrimary,
                )
            }
            MoneyText(
                amountMinor = amountMinor,
                isPrivacyModeEnabled = privacyModeEnabled,
                showPlusSign = showPlusSign,
                showMinusSign = showMinusSign,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = amountColor,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
                .background(colors.surfaceElevated),
        ) {
            if (fraction > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(barColor),
                )
            }
        }
    }
}

@Composable
internal fun EvolutionBarChart(
    buckets: List<AnalysisEvolutionBucket>,
    seriesType: AnalysisSeriesType,
    averagePerBucketMinor: Long,
    selectedBucketStartDate: LocalDate?,
    privacyModeEnabled: Boolean,
    onSelectBucket: (AnalysisEvolutionBucket?) -> Unit,
    onInspectDrillDown: (AnalysisEvolutionBucket) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FintechTheme.colors
    val chartHeight = 132.dp
    val labelAreaHeight = 20.dp

    val nonFutureAmounts = remember(buckets) {
        buckets.mapNotNull { it.amountMinor }
    }
    val maxPos = remember(nonFutureAmounts) {
        nonFutureAmounts.filter { it > 0L }.maxOrNull() ?: 0L
    }
    val maxNeg = remember(nonFutureAmounts) {
        nonFutureAmounts.filter { it < 0L }.maxOfOrNull { abs(it) } ?: 0L
    }
    val hasNegative = seriesType == AnalysisSeriesType.BALANCE && maxNeg > 0L
    val zeroFraction = remember(hasNegative, maxPos, maxNeg) {
        when {
            !hasNegative -> 1f
            maxPos == 0L -> 0.08f
            else -> (maxPos.toFloat() / (maxPos + maxNeg).toFloat()).coerceIn(0.18f, 0.82f)
        }
    }

    val selectedBucket = remember(buckets, selectedBucketStartDate) {
        if (selectedBucketStartDate == null) null
        else buckets.firstOrNull { !it.isFuture && it.startDate == selectedBucketStartDate }
    }

    val hasElapsedData = nonFutureAmounts.any { it != 0L }
    val showAverageLine = !privacyModeEnabled && hasElapsedData && averagePerBucketMinor != 0L
    val avgFractionFromTop: Float? = if (showAverageLine) {
        if (!hasNegative) {
            if (maxPos > 0L && averagePerBucketMinor > 0L) {
                (1f - (averagePerBucketMinor.toFloat() / maxPos.toFloat())).coerceIn(0f, 1f)
            } else {
                null
            }
        } else {
            if (averagePerBucketMinor >= 0L && maxPos > 0L) {
                val upFrac = (averagePerBucketMinor.toFloat() / maxPos.toFloat()).coerceIn(0f, 1f)
                zeroFraction * (1f - upFrac)
            } else if (averagePerBucketMinor < 0L && maxNeg > 0L) {
                val downFrac = (abs(averagePerBucketMinor).toFloat() / maxNeg.toFloat()).coerceIn(0f, 1f)
                zeroFraction + (1f - zeroFraction) * downFrac
            } else {
                null
            }
        }
    } else {
        null
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Franja inspectora (toque en 2 pasos: inspeccionar -> profundizar)
        if (selectedBucket != null) {
            val selectedAmount = selectedBucket.amountMinor ?: 0L
            val selectedAmountColor = when {
                privacyModeEnabled -> colors.textPrimary
                seriesType == AnalysisSeriesType.INCOMES && selectedAmount > 0L -> colors.incomeGreen
                seriesType == AnalysisSeriesType.EXPENSES && selectedAmount > 0L -> colors.expenseRed
                seriesType == AnalysisSeriesType.BALANCE && selectedAmount > 0L -> colors.incomeGreen
                seriesType == AnalysisSeriesType.BALANCE && selectedAmount < 0L -> colors.expenseRed
                else -> colors.textPrimary
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.surfaceElevated,
                border = BorderStroke(1.dp, colors.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selectedBucket.fullLabel,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            MoneyText(
                                amountMinor = selectedAmount,
                                isPrivacyModeEnabled = privacyModeEnabled,
                                showPlusSign = seriesType == AnalysisSeriesType.BALANCE && selectedAmount > 0L,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = selectedAmountColor,
                            )
                            Text(
                                text = "· ${selectedBucket.transactionCount} mov.",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary,
                            )
                        }
                    }
                    Surface(
                        onClick = { onInspectDrillDown(selectedBucket) },
                        shape = CircleShape,
                        color = colors.primary,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp),
                        ) {
                            Text(
                                text = "Ver movs",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.onPrimary,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Pulsa una barra para inspeccionar",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
                if (!privacyModeEnabled && showAverageLine) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(12.dp)
                                .height(2.dp)
                                .background(colors.primary),
                        )
                        Text(
                            text = "Media",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.primary,
                        )
                    }
                }
            }
        }

        // Zona de gráfico con eje Y opcional (oculto en modo privacidad) + líneas guía + barras
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight + labelAreaHeight),
            verticalAlignment = Alignment.Top,
        ) {
            if (!privacyModeEnabled) {
                YAxisLabelsColumn(
                    chartHeight = chartHeight,
                    maxPos = maxPos,
                    maxNeg = maxNeg,
                    hasNegative = hasNegative,
                    zeroFraction = zeroFraction,
                )
                Spacer(modifier = Modifier.width(6.dp))
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(chartHeight + labelAreaHeight),
            ) {
                // Líneas guía horizontales, línea cero real y línea discontinua de media
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(chartHeight)
                        .align(Alignment.TopStart),
                ) {
                    val zeroY = size.height * zeroFraction
                    if (!hasNegative) {
                        val topY = 0f
                        val midY = size.height * 0.5f
                        drawLine(colors.divider, Offset(0f, topY), Offset(size.width, topY), strokeWidth = 1.dp.toPx())
                        drawLine(colors.divider, Offset(0f, midY), Offset(size.width, midY), strokeWidth = 1.dp.toPx())
                        drawLine(colors.outline, Offset(0f, zeroY), Offset(size.width, zeroY), strokeWidth = 1.2.dp.toPx())
                    } else {
                        if (maxPos > 0L) {
                            drawLine(colors.divider, Offset(0f, 0f), Offset(size.width, 0f), strokeWidth = 1.dp.toPx())
                        }
                        if (maxNeg > 0L) {
                            drawLine(colors.divider, Offset(0f, size.height), Offset(size.width, size.height), strokeWidth = 1.dp.toPx())
                        }
                        drawLine(colors.outline, Offset(0f, zeroY), Offset(size.width, zeroY), strokeWidth = 1.4.dp.toPx())
                    }

                    if (avgFractionFromTop != null) {
                        val avgY = size.height * avgFractionFromTop
                        drawLine(
                            color = colors.primary.copy(alpha = 0.85f),
                            start = Offset(0f, avgY),
                            end = Offset(size.width, avgY),
                            strokeWidth = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
                        )
                    }
                }

                if (buckets.size <= 12) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        buckets.forEach { bucket ->
                            val isSelected = selectedBucket?.startDate == bucket.startDate
                            EvolutionBarColumn(
                                bucket = bucket,
                                maxPos = maxPos,
                                maxNeg = maxNeg,
                                hasNegative = hasNegative,
                                zeroFraction = zeroFraction,
                                seriesType = seriesType,
                                chartHeight = chartHeight,
                                labelAreaHeight = labelAreaHeight,
                                isSelected = isSelected,
                                hasAnySelection = selectedBucket != null,
                                privacyModeEnabled = privacyModeEnabled,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    onSelectBucket(if (isSelected) null else bucket)
                                },
                            )
                        }
                    }
                } else {
                    val listState = rememberLazyListState()
                    val lastElapsedIndex = remember(buckets) {
                        buckets.indexOfLast { !it.isFuture }.coerceAtLeast(0)
                    }
                    LaunchedEffect(buckets.size, buckets.firstOrNull()?.startDate, lastElapsedIndex) {
                        if (lastElapsedIndex > 6) {
                            listState.scrollToItem((lastElapsedIndex - 6).coerceAtLeast(0))
                        }
                    }
                    LazyRow(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        items(
                            items = buckets,
                            key = { "${it.startDate}_${it.endDate}" },
                        ) { bucket ->
                            val isSelected = selectedBucket?.startDate == bucket.startDate
                            EvolutionBarColumn(
                                bucket = bucket,
                                maxPos = maxPos,
                                maxNeg = maxNeg,
                                hasNegative = hasNegative,
                                zeroFraction = zeroFraction,
                                seriesType = seriesType,
                                chartHeight = chartHeight,
                                labelAreaHeight = labelAreaHeight,
                                isSelected = isSelected,
                                hasAnySelection = selectedBucket != null,
                                privacyModeEnabled = privacyModeEnabled,
                                modifier = Modifier.width(30.dp),
                                onClick = {
                                    onSelectBucket(if (isSelected) null else bucket)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun YAxisLabelsColumn(
    chartHeight: Dp,
    maxPos: Long,
    maxNeg: Long,
    hasNegative: Boolean,
    zeroFraction: Float,
) {
    val colors = FintechTheme.colors
    Box(
        modifier = Modifier
            .width(46.dp)
            .height(chartHeight),
    ) {
        if (!hasNegative) {
            Text(
                text = formatCompactEuro(maxPos),
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
                maxLines = 1,
                textAlign = TextAlign.End,
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopEnd),
            )
            if (maxPos > 0L) {
                Text(
                    text = formatCompactEuro(maxPos / 2L),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    textAlign = TextAlign.End,
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.CenterEnd),
                )
            }
            Text(
                text = "0 €",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
                maxLines = 1,
                textAlign = TextAlign.End,
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomEnd),
            )
        } else {
            if (maxPos > 0L) {
                Text(
                    text = "+${formatCompactEuro(maxPos)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.incomeGreen,
                    maxLines = 1,
                    textAlign = TextAlign.End,
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopEnd),
                )
            }
            val zeroOffsetY = (chartHeight * zeroFraction - 8.dp).coerceIn(14.dp, chartHeight - 28.dp)
            Text(
                text = "0 €",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
                maxLines = 1,
                textAlign = TextAlign.End,
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = zeroOffsetY),
            )
            if (maxNeg > 0L) {
                Text(
                    text = "−${formatCompactEuro(maxNeg)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.expenseRed,
                    maxLines = 1,
                    textAlign = TextAlign.End,
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomEnd),
                )
            }
        }
    }
}

@Composable
private fun EvolutionBarColumn(
    bucket: AnalysisEvolutionBucket,
    maxPos: Long,
    maxNeg: Long,
    hasNegative: Boolean,
    zeroFraction: Float,
    seriesType: AnalysisSeriesType,
    chartHeight: Dp,
    labelAreaHeight: Dp,
    isSelected: Boolean,
    hasAnySelection: Boolean,
    privacyModeEnabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = FintechTheme.colors
    val amountMinor = bucket.amountMinor

    Column(
        modifier = modifier
            .then(
                if (!bucket.isFuture) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                },
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight),
        ) {
            val zeroY = maxHeight * zeroFraction
            if (amountMinor != null) {
                val baseColor = when {
                    amountMinor == 0L -> colors.outline
                    privacyModeEnabled -> colors.outline.copy(alpha = 0.85f)
                    seriesType == AnalysisSeriesType.INCOMES -> colors.incomeGreen
                    seriesType == AnalysisSeriesType.EXPENSES -> colors.expenseRed
                    seriesType == AnalysisSeriesType.BALANCE && amountMinor > 0L -> colors.incomeGreen
                    else -> colors.expenseRed
                }
                val barColor = if (hasAnySelection && !isSelected) baseColor.copy(alpha = 0.35f) else baseColor

                if (!hasNegative) {
                    val barHeight = when {
                        amountMinor == 0L -> 2.dp
                        maxPos > 0L -> (maxHeight * (abs(amountMinor).toFloat() / maxPos.toFloat()).coerceIn(0.04f, 1f))
                        else -> 2.dp
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth(0.68f)
                            .height(barHeight)
                            .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                            .background(barColor),
                    )
                } else {
                    val availableAbove = zeroY
                    val availableBelow = maxHeight - zeroY
                    when {
                        amountMinor > 0L && maxPos > 0L -> {
                            val h = (availableAbove * (amountMinor.toFloat() / maxPos.toFloat()).coerceIn(0.06f, 1f))
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .offset(y = zeroY - h)
                                    .fillMaxWidth(0.68f)
                                    .height(h)
                                    .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                    .background(barColor),
                            )
                        }
                        amountMinor < 0L && maxNeg > 0L -> {
                            val h = (availableBelow * (abs(amountMinor).toFloat() / maxNeg.toFloat()).coerceIn(0.06f, 1f))
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .offset(y = zeroY)
                                    .fillMaxWidth(0.68f)
                                    .height(h)
                                    .clip(RoundedCornerShape(bottomStart = 5.dp, bottomEnd = 5.dp))
                                    .background(barColor),
                            )
                        }
                        else -> {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .offset(y = (zeroY - 1.dp).coerceAtLeast(0.dp))
                                    .fillMaxWidth(0.5f)
                                    .height(2.dp)
                                    .background(colors.outline),
                            )
                        }
                    }
                }
            } else {
                // Periodo futuro: marca sutil en la línea base, sin ceros ficticios
                HorizontalDivider(
                    color = colors.divider,
                    thickness = 1.dp,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = (zeroY - 1.dp).coerceAtLeast(0.dp))
                        .fillMaxWidth(0.45f),
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(labelAreaHeight),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = bucket.label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                ),
                color = when {
                    isSelected -> colors.primary
                    bucket.isFuture -> colors.outline
                    else -> colors.textSecondary
                },
                maxLines = 1,
                overflow = TextOverflow.Clip,
                textAlign = TextAlign.Center,
            )
        }
    }
}

internal fun formatCompactEuro(amountMinor: Long): String {
    val euros = abs(amountMinor) / 100.0
    val locale = Locale("es", "ES")
    return when {
        euros >= 1_000_000.0 -> String.format(locale, "%.1fM €", euros / 1_000_000.0)
        euros >= 1_000.0 -> {
            val k = euros / 1_000.0
            if (k >= 10.0) {
                String.format(locale, "%dk €", k.roundToLong())
            } else {
                String.format(locale, "%.1fk €", k)
            }
        }
        else -> String.format(locale, "%d €", euros.roundToLong())
    }
}
