package com.example.budgetwidget.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.budgetwidget.data.Settings
import com.example.budgetwidget.data.TransactionEntity
import com.example.budgetwidget.ui.theme.GlassCard
import com.example.budgetwidget.ui.theme.GlassChip
import com.example.budgetwidget.ui.theme.GlassDivider
import com.example.budgetwidget.ui.theme.GlassHeader
import com.example.budgetwidget.ui.theme.LocalGlassPalette
import com.example.budgetwidget.util.dayBudget
import com.example.budgetwidget.util.dayStartMillis
import com.example.budgetwidget.util.effectiveInstalledAt
import com.example.budgetwidget.util.formatDateShort
import com.example.budgetwidget.util.formatMoney
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private data class DayPoint(val dateMillis: Long, val spent: Double, val budget: Double) {
    val savings: Double get() = budget - spent
}

private data class WeekBucket(val startMillis: Long, val spent: Double, val budget: Double) {
    val savings: Double get() = budget - spent
}

@Composable
fun HomeScreen(
    viewModel: AppViewModel,
    settings: Settings,
    transactions: List<TransactionEntity>
) {
    val dayOverride by viewModel.observeDayOverride().collectAsStateWithLifecycle(initialValue = null)
    val today = remember { LocalDate.now() }
    val installedAt = remember(settings.installedAt) { effectiveInstalledAt(settings.installedAt) }
    val dayStarts = remember(today) { (29 downTo 0).map { dayStartMillis(-it) } }
    val spentByStart = remember(transactions, dayStarts) {
        dayStarts.associate { start ->
            val zone = ZoneId.systemDefault()
            val date = Instant.ofEpochMilli(start).atZone(zone).toLocalDate()
            val end = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1
            start to transactions.filter { it.timestamp in start..end }.sumOf { it.amount }
        }
    }
    val dayPoints = remember(dayStarts, spentByStart, settings, dayOverride, installedAt) {
        dayStarts.map { start ->
            DayPoint(
                dateMillis = start,
                spent = spentByStart[start] ?: 0.0,
                budget = dayBudget(settings, start, dayOverride, installedAt)
            )
        }
    }
    val weekPoints = remember(dayPoints) { dayPoints.takeLast(7) }
    val monthBuckets = remember(dayPoints) { bucketWeeks(dayPoints) }
    var monthlyWeekly by rememberSaveable { mutableStateOf(false) }
    var showAddExpense by rememberSaveable { mutableStateOf(false) }
    var showAddSavings by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val todayPoint = dayPoints.lastOrNull()
    val spentToday = todayPoint?.spent ?: 0.0
    val budgetToday = todayPoint?.budget ?: 0.0
    val weekAverage = if (weekPoints.isEmpty()) 0.0 else weekPoints.sumOf { it.spent } / weekPoints.size
    val monthTotal = dayPoints.sumOf { it.spent }
    val activeDays = dayPoints.count { it.spent > 0.0 }
    val subtitle = remember(today) {
        today.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault()))
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassHeader(
                    title = "Overview",
                    subtitle = subtitle,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { showAddExpense = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "- Add",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color.White
                            )
                        }
                    }
                    Button(
                        onClick = { showAddSavings = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "+ Add",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
        if (transactions.isEmpty()) {
            item {
                GlassCard(contentPadding = PaddingValues(16.dp)) {
                    Text(
                        text = "New here? Open the menu (☰) for a step-by-step Guide.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        item {
            TodayCard(
                spent = spentToday,
                budget = budgetToday,
                currencySymbol = settings.currencySymbol,
                weekAverage = weekAverage,
                monthTotal = monthTotal,
                activeDays = activeDays,
                windowDays = dayPoints.size
            )
        }
        item {
            DailyBarGraph(points = weekPoints)
        }
        item {
            WeeklyLineGraph(points = weekPoints)
        }
        item {
            MonthlyLineGraph(
                points = dayPoints,
                buckets = monthBuckets,
                weeklyMode = monthlyWeekly,
                onToggle = { monthlyWeekly = !monthlyWeekly }
            )
        }
    }

    if (showAddExpense) {
        AddMissedTransactionDialog(
            onDismiss = { showAddExpense = false },
            onSave = { amount, timestamp ->
                scope.launch {
                    viewModel.addTransaction(amount, timestamp)
                    showAddExpense = false
                }
            },
            currencySymbol = settings.currencySymbol,
            title = "Add Expense"
        )
    }
    if (showAddSavings) {
        AddMissedTransactionDialog(
            onDismiss = { showAddSavings = false },
            onSave = { amount, timestamp ->
                scope.launch {
                    viewModel.addSavings(amount, timestamp)
                    showAddSavings = false
                }
            },
            currencySymbol = settings.currencySymbol,
            title = "Add Savings"
        )
    }
}

private fun dayLabel(dateMillis: Long): String {
    val date = Instant.ofEpochMilli(dateMillis).atZone(ZoneId.systemDefault()).toLocalDate()
    return date.dayOfWeek.name.take(1) + date.dayOfMonth
}

private fun bucketWeeks(points: List<DayPoint>): List<WeekBucket> {
    val zone = ZoneId.systemDefault()
    return points
        .groupBy { p ->
            Instant.ofEpochMilli(p.dateMillis).atZone(zone).toLocalDate()
                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        }
        .toSortedMap()
        .map { (_, days) ->
            WeekBucket(
                startMillis = days.first().dateMillis,
                spent = days.sumOf { it.spent },
                budget = days.sumOf { it.budget }
            )
        }
}

private fun valueRange(seriesValues: List<List<Double>>): Pair<Double, Double> {
    var minV = Double.MAX_VALUE
    var maxV = -Double.MAX_VALUE
    for (values in seriesValues) {
        for (v in values) {
            if (v < minV) minV = v
            if (v > maxV) maxV = v
        }
    }
    if (minV == Double.MAX_VALUE) {
        minV = 0.0
        maxV = 1.0
    }
    return min(0.0, minV) to max(1.0, maxV)
}

@Composable
private fun TodayCard(
    spent: Double,
    budget: Double,
    currencySymbol: String,
    weekAverage: Double,
    monthTotal: Double,
    activeDays: Int,
    windowDays: Int
) {
    val palette = LocalGlassPalette.current
    val colors = MaterialTheme.colorScheme
    val hasBudget = budget > 0.0
    val over = hasBudget && spent > budget
    val fraction = if (hasBudget) (spent / budget).toFloat().coerceIn(0f, 1f) else 0f
    val animatedFraction by animateFloatAsState(
        targetValue = fraction,
        animationSpec = tween(700),
        label = "todayProgress"
    )
    val percent = if (hasBudget) (spent / budget * 100.0).roundToInt() else 0

    GlassCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "TODAY",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp),
                fontWeight = FontWeight.Bold,
                color = colors.primary
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (over) colors.error.copy(alpha = 0.14f)
                        else colors.primary.copy(alpha = 0.12f)
                    )
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = when {
                        !hasBudget -> "No budget"
                        over -> "$percent% · over"
                        else -> "$percent% used"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (over) colors.error else colors.primary
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = "$currencySymbol ${formatMoney(spent)}",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = colors.onSurface
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "spent today",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 6.dp)
            )
        }
        Text(
            text = if (hasBudget) {
                "of $currencySymbol ${formatMoney(budget)} daily budget"
            } else {
                "No budget set for today"
            },
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(16.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(50))
                .background(palette.hairline)
        ) {
            if (animatedFraction > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedFraction)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(
                                if (over) {
                                    listOf(colors.error, colors.error.copy(alpha = 0.75f))
                                } else {
                                    listOf(colors.primary, colors.tertiary)
                                }
                            )
                        )
                )
            }
        }
        Spacer(modifier = Modifier.height(9.dp))
        Text(
            text = when {
                !hasBudget -> "Set a daily budget in Settings to track what is left"
                over -> "$currencySymbol ${formatMoney(spent - budget)} over today's budget"
                else -> "$currencySymbol ${formatMoney(budget - spent)} left today"
            },
            style = MaterialTheme.typography.bodySmall,
            color = if (over) colors.error else colors.onSurfaceVariant,
            fontWeight = if (over) FontWeight.SemiBold else FontWeight.Normal
        )

        Spacer(modifier = Modifier.height(16.dp))
        GlassDivider()
        Spacer(modifier = Modifier.height(14.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            StatColumn(
                value = "$currencySymbol ${formatMoney(weekAverage)}",
                label = "7-day average",
                modifier = Modifier.weight(1f)
            )
            StatColumn(
                value = "$currencySymbol ${formatMoney(monthTotal)}",
                label = "30-day total",
                modifier = Modifier.weight(1f)
            )
            StatColumn(
                value = "$activeDays / $windowDays",
                label = "active days",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun StatColumn(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalTextApi::class)
@Composable
private fun DailyBarGraph(points: List<DayPoint>) {
    val palette = LocalGlassPalette.current
    val primary = MaterialTheme.colorScheme.primary
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp)
    val labels = remember(points) { points.map { dayLabel(it.dateMillis) } }
    val yMaxValue = remember(points) {
        max(1.0, points.maxOfOrNull { max(it.spent, it.budget) } ?: 1.0)
    }

    GlassCard(contentPadding = PaddingValues(18.dp)) {
        Text(
            text = "Daily spend",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "Last 7 days · spent vs budget",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(14.dp))
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(156.dp)
                .drawWithCache {
                    val labelZone = 18.dp.toPx()
                    val plotTop = 4.dp.toPx()
                    val plotBottom = size.height - labelZone
                    val plotHeight = plotBottom - plotTop
                    val count = points.size
                    val groupWidth = size.width / count
                    val barGap = groupWidth * 0.1f
                    val barWidth = (groupWidth - barGap * 3f) / 2f
                    val corner = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    val labelLayouts = labels.map { textMeasurer.measure(it, labelStyle) }
                    onDrawBehind {
                        drawLine(
                            color = palette.grid,
                            start = Offset(0f, plotBottom),
                            end = Offset(size.width, plotBottom),
                            strokeWidth = 1.dp.toPx()
                        )
                        points.forEachIndexed { i, p ->
                            val groupLeft = i * groupWidth
                            val x = groupLeft + barGap
                            val spentHeight = (p.spent / yMaxValue * plotHeight).toFloat()
                                .coerceIn(0f, plotHeight)
                            val budgetHeight = (p.budget / yMaxValue * plotHeight).toFloat()
                                .coerceIn(0f, plotHeight)
                            drawRoundRect(
                                color = palette.spent,
                                topLeft = Offset(x, plotBottom - spentHeight),
                                size = Size(barWidth, spentHeight),
                                cornerRadius = corner
                            )
                            drawRoundRect(
                                color = primary.copy(alpha = 0.38f),
                                topLeft = Offset(x + barWidth + barGap, plotBottom - budgetHeight),
                                size = Size(barWidth, budgetHeight),
                                cornerRadius = corner
                            )
                        }
                        labelLayouts.forEachIndexed { i, layout ->
                            val cx = i * groupWidth + groupWidth / 2f
                            drawText(
                                textLayoutResult = layout,
                                color = labelColor,
                                topLeft = Offset(cx - layout.size.width / 2f, plotBottom + 4.dp.toPx())
                            )
                        }
                    }
                }
        )
    }
}

@Composable
private fun WeeklyLineGraph(points: List<DayPoint>) {
    val palette = LocalGlassPalette.current
    val budgetColor = MaterialTheme.colorScheme.primary
    val spentValues = remember(points) { points.map { it.spent } }
    val budgetValues = remember(points) { points.map { it.budget } }
    val savingsValues = remember(points) { points.map { it.savings } }
    val seriesValues = remember(spentValues, budgetValues, savingsValues) {
        listOf(spentValues, budgetValues, savingsValues)
    }
    val seriesColors = remember(budgetColor, palette) {
        listOf(palette.spent, budgetColor, palette.savings)
    }
    val (yMin, yMax) = remember(seriesValues) { valueRange(seriesValues) }
    val labels = remember(points) { points.map { dayLabel(it.dateMillis) } }

    GlassCard(contentPadding = PaddingValues(18.dp)) {
        Text(
            text = "Weekly trend",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "Last 7 days",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendDot(color = palette.spent, label = "Spent")
            LegendDot(color = budgetColor, label = "Budget")
            LegendDot(color = palette.savings, label = "Savings")
        }
        Spacer(modifier = Modifier.height(10.dp))
        LineChartCanvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(156.dp),
            labels = labels,
            seriesColors = seriesColors,
            seriesValues = seriesValues,
            yMin = yMin,
            yMax = yMax,
            strokeWidthDp = 3f,
            labelStride = 1,
            showZeroLine = true
        )
    }
}

@OptIn(ExperimentalTextApi::class)
@Composable
private fun LineChartCanvas(
    modifier: Modifier,
    labels: List<String>,
    seriesColors: List<Color>,
    seriesValues: List<List<Double>>,
    yMin: Double,
    yMax: Double,
    strokeWidthDp: Float,
    labelStride: Int,
    showZeroLine: Boolean
) {
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelSmall
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val gridColor = LocalGlassPalette.current.grid
    Spacer(
        modifier = modifier
            .drawWithCache {
                val labelZone = 18.dp.toPx()
                val plotTop = 6.dp.toPx()
                val plotBottom = size.height - labelZone
                val plotHeight = plotBottom - plotTop
                val n = labels.size
                val xFor: (Int) -> Float = { i ->
                    if (n <= 1) size.width / 2f else i * size.width / (n - 1).toFloat()
                }
                val yFor: (Double) -> Float = { v ->
                    val frac = ((v - yMin) / (yMax - yMin)).coerceIn(0.0, 1.0)
                    (plotBottom - frac * plotHeight).toFloat()
                }
                val paths = seriesValues.map { values ->
                    Path().apply {
                        values.forEachIndexed { i, v ->
                            val x = xFor(i)
                            val y = yFor(v)
                            if (i == 0) moveTo(x, y) else lineTo(x, y)
                        }
                    }
                }
                val labelLayouts = labels.mapIndexedNotNull { i, text ->
                    if (i % labelStride == 0) textMeasurer.measure(text, labelStyle) to i else null
                }
                val strokeWidth = strokeWidthDp.dp.toPx()
                onDrawBehind {
                    if (showZeroLine) {
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, yFor(0.0)),
                            end = Offset(size.width, yFor(0.0)),
                            strokeWidth = 1.dp.toPx()
                        )
                    }
                    paths.forEachIndexed { idx, path ->
                        drawPath(
                            path = path,
                            color = seriesColors[idx],
                            style = Stroke(width = strokeWidth)
                        )
                    }
                    labelLayouts.forEach { (layout, i) ->
                        val half = layout.size.width / 2f
                        val cx = xFor(i).coerceIn(half, max(half, size.width - half))
                        drawText(
                            textLayoutResult = layout,
                            color = labelColor,
                            topLeft = Offset(cx - half, plotBottom + 4.dp.toPx())
                        )
                    }
                }
            }
    )
}

@Composable
private fun MonthlyLineGraph(
    points: List<DayPoint>,
    buckets: List<WeekBucket>,
    weeklyMode: Boolean,
    onToggle: () -> Unit
) {
    val palette = LocalGlassPalette.current
    val budgetColor = MaterialTheme.colorScheme.primary
    val dayLabels = remember(points) { points.map { dayLabel(it.dateMillis) } }
    val daySpent = remember(points) { points.map { it.spent } }
    val dayBudgetValues = remember(points) { points.map { it.budget } }
    val daySavings = remember(points) { points.map { it.savings } }
    val bucketLabels = remember(buckets) { buckets.map { formatDateShort(it.startMillis) } }
    val bucketSpent = remember(buckets) { buckets.map { it.spent } }
    val bucketBudget = remember(buckets) { buckets.map { it.budget } }
    val bucketSavings = remember(buckets) { buckets.map { it.savings } }
    val labels = if (weeklyMode) bucketLabels else dayLabels
    val seriesValues = remember(
        weeklyMode, daySpent, dayBudgetValues, daySavings,
        bucketSpent, bucketBudget, bucketSavings
    ) {
        if (weeklyMode) {
            listOf(bucketSpent, bucketBudget, bucketSavings)
        } else {
            listOf(daySpent, dayBudgetValues, daySavings)
        }
    }
    val seriesColors = remember(budgetColor, palette) {
        listOf(palette.spent, budgetColor, palette.savings)
    }
    val (yMin, yMax) = remember(seriesValues) { valueRange(seriesValues) }

    GlassCard(contentPadding = PaddingValues(18.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Monthly view",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (weeklyMode) "Last 30 days · weekly totals" else "Last 30 days · daily totals",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            GlassChip(
                text = if (weeklyMode) "Daily" else "Weekly",
                selected = false,
                onClick = onToggle
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        LineChartCanvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(156.dp),
            labels = labels,
            seriesColors = seriesColors,
            seriesValues = seriesValues,
            yMin = yMin,
            yMax = yMax,
            strokeWidthDp = if (weeklyMode) 3f else 2.5f,
            labelStride = if (weeklyMode) 1 else 5,
            showZeroLine = true
        )
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color = color, shape = CircleShape)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
