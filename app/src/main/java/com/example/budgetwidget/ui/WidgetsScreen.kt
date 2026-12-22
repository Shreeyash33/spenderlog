package com.example.budgetwidget.ui

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.budgetwidget.R
import com.example.budgetwidget.data.BudgetMode
import com.example.budgetwidget.data.Settings
import com.example.budgetwidget.data.TransactionEntity
import com.example.budgetwidget.ui.theme.GlassCard
import com.example.budgetwidget.ui.theme.GlassDivider
import com.example.budgetwidget.ui.theme.GlassHeader
import com.example.budgetwidget.ui.theme.HelperText
import com.example.budgetwidget.ui.theme.SectionHeader
import com.example.budgetwidget.util.WidgetButtonSize
import com.example.budgetwidget.util.dayBudget
import com.example.budgetwidget.util.dayEndMillis
import com.example.budgetwidget.util.dayStartMillis
import com.example.budgetwidget.util.formatMoney
import com.example.budgetwidget.util.parsePresetButtons
import com.example.budgetwidget.util.periodStartMillis
import com.example.budgetwidget.widget.ANALYTICS_FALLBACK_DP
import com.example.budgetwidget.widget.BUDGET_SETTER_FALLBACK_DP
import com.example.budgetwidget.widget.BUTTON_GAP_DP
import com.example.budgetwidget.widget.BUTTON_MAX_TEXT_SP
import com.example.budgetwidget.widget.BUTTON_MIN_TEXT_SP
import com.example.budgetwidget.widget.ButtonSizeActivity
import com.example.budgetwidget.widget.EXPENSE_BUTTONS_FALLBACK_DP
import com.example.budgetwidget.widget.contentBoxDp
import com.example.budgetwidget.widget.planButtons
import com.example.budgetwidget.widget.planButtonsWithManualSize
import com.example.budgetwidget.widget.widgetCustomColorArgb
import com.example.budgetwidget.widget.widgetPalette
import kotlin.math.roundToInt

/**
 * Widget gallery page.
 *
 * Shows preview cards for every launcher widget SpenderLog provides, grouped by category so users
 * can quickly find what they need. Each card includes a live preview that mirrors the real
 * RemoteViews layout, plus a short description of what the widget does.
 *
 * To add a widget to the home screen: long-press an empty spot → Widgets → SpenderLog → pick a widget.
 */
@Composable
fun WidgetsScreen(
    modifier: Modifier = Modifier,
    settings: Settings,
    transactions: List<TransactionEntity>
) {
    val context = LocalContext.current
    val grid = rememberLauncherGrid()
    val colors = rememberPreviewColors(settings)

    // Target cell footprints mirror each appwidget-provider.
    val iconFallback = 40 to 40
    val refreshSize = previewSize(grid, 1, 1, iconFallback)
    val expenseSize = previewSize(grid, 4, 4, EXPENSE_BUTTONS_FALLBACK_DP)
    val budgetSize = previewSize(grid, 4, 2, BUDGET_SETTER_FALLBACK_DP)
    val analyticsSize = previewSize(grid, 1, 2, ANALYTICS_FALLBACK_DP)
    val customAddSize = previewSize(grid, 1, 1, iconFallback)
    val paletteSize = previewSize(grid, 1, 1, iconFallback)
    val buttonSizeSize = previewSize(grid, 1, 1, iconFallback)

    val presetChips = parsePresetButtons(settings.presets).map { value ->
        PreviewChip(label = formatMoney(value), enabled = value > 0.0)
    }
    val overrideEnabled = settings.budgetControl == "OVERRIDE"
    val budgetChips = listOf(settings.budgetA, settings.budgetB, settings.budgetC).map { value ->
        PreviewChip(label = formatMoney(value), enabled = overrideEnabled)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        GlassHeader(
            title = "Widgets",
            subtitle = "Add launcher widgets for quick access to SpenderLog"
        )

        // Instructions card
        GlassCard {
            SectionHeader("How to add widgets")
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Long-press an empty spot on your home screen → Widgets → SpenderLog → pick a widget. " +
                    "Resize by dragging the widget edges (not all launchers support resizing).",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        // Category: Quick actions
        WidgetCategory(
            title = "Quick actions",
            subtitle = "One-tap spending and controls"
        ) {
            WidgetEntry(
                title = "Custom add",
                sizeLabel = "1×1",
                explanation = "Opens a small screen where you can type any amount and save it as a spend.",
                preview = {
                    CenteredPreview(customAddSize) { CustomAddPreview(settings, customAddSize, colors) }
                }
            )
            WidgetEntry(
                title = "Refresh",
                sizeLabel = "1×1",
                explanation = "Tap this if a widget looks out of date. It re-reads your latest spending and budget.",
                preview = {
                    CenteredPreview(refreshSize) { IconTilePreview(R.drawable.widget_refresh_icon, 24, colors) }
                }
            )
        }

        // Category: Budget management
        WidgetCategory(
            title = "Budget management",
            subtitle = "Track and control your spending"
        ) {
            WidgetEntry(
                title = "Expense buttons",
                sizeLabel = "4×4 · your presets",
                explanation = "One-tap amounts for spends you make often. The amounts come from " +
                    "Settings → Quick-add presets. The buttons stay inactive until you set those amounts.",
                preview = {
                    CenteredPreview(expenseSize) {
                        ButtonWidgetPreview(
                            title = "EXPENSE BUTTONS (${settings.currencySymbol})",
                            chips = presetChips,
                            size = expenseSize,
                            settings = settings,
                            colors = colors,
                            maxRows = 10,
                            emptyLabel = "No presets set"
                        )
                    }
                }
            )
            WidgetEntry(
                title = "Budget setter",
                sizeLabel = "4×2 · your A/B/C values",
                explanation = "Three buttons, A, B and C. They work only when Settings → Budget " +
                    "control is set to OVERRIDE and the three amounts are filled in there.",
                preview = {
                    CenteredPreview(budgetSize) {
                        ButtonWidgetPreview(
                            title = "BUDGET SETTER (${settings.currencySymbol})",
                            chips = budgetChips,
                            size = budgetSize,
                            settings = settings,
                            colors = colors,
                            maxRows = 3
                        )
                    }
                }
            )
            WidgetEntry(
                title = "Analytics",
                sizeLabel = "1×2 · live spending data",
                explanation = "Shows your budget, what you have spent and what is left for today, " +
                    "this week or this month, depending on the mode you picked.",
                preview = {
                    CenteredPreview(analyticsSize) {
                        AnalyticsPreview(settings, transactions, analyticsSize, colors)
                    }
                }
            )
        }

        // Category: Appearance & tools
        WidgetCategory(
            title = "Appearance & tools",
            subtitle = "Customize how widgets look"
        ) {
            WidgetEntry(
                title = "Widget colour",
                sizeLabel = "1×1 · colour wheel",
                explanation = "Opens the colour picker. You can choose one colour for light mode and " +
                    "another for dark mode.",
                preview = {
                    CenteredPreview(paletteSize) { IconTilePreview(R.drawable.widget_palette_icon, 26, colors) }
                }
            )
            WidgetEntry(
                title = "Button size",
                sizeLabel = "1×1 · not resizable",
                explanation = "Opens the button-size editor. Drag the corner or type width × height " +
                    "in dp to control the Expense buttons and Budget setter chips.",
                preview = {
                    CenteredPreview(buttonSizeSize) {
                        IconTilePreview(R.drawable.widget_resize_icon, 26, colors)
                    }
                }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Alternative widget designs section
        WidgetCategory(
            title = "Alternative designs",
            subtitle = "Alternative widget designs to choose from"
        ) {
            WidgetEntry(
                title = "Compact Analytics",
                sizeLabel = "1×1 · minimal",
                explanation = "A smaller Analytics widget that shows just your remaining budget " +
                    "for today. Ideal for tight home screen spaces.",
                preview = {
                    CenteredPreview(previewSize(grid, 1, 1, iconFallback)) {
                        CompactAnalyticsPreview(settings, transactions, colors)
                    }
                }
            )
            WidgetEntry(
                title = "Daily Spend",
                sizeLabel = "1×1 · today only",
                explanation = "Shows only today's spending with a progress bar against your daily budget.",
                preview = {
                    CenteredPreview(previewSize(grid, 1, 1, iconFallback)) {
                        DailySpendPreview(settings, transactions, colors)
                    }
                }
            )
            WidgetEntry(
                title = "Savings Tracker",
                sizeLabel = "1×2 · savings progress",
                explanation = "Shows your total savings with a progress indicator. Great for " +
                    "keeping savings goals visible on the home screen.",
                preview = {
                    CenteredPreview(previewSize(grid, 1, 2, iconFallback)) {
                        SavingsTrackerPreview(settings, transactions, colors)
                    }
                }
            )
        }
    }
}

/** Estimates the launcher grid the same way the widget providers' targetCell sizes imply. */
@Composable
@Suppress("DEPRECATION")
private fun rememberLauncherGrid(): LauncherGrid {
    val context = LocalContext.current
    return remember(context) {
        val config = context.resources.configuration
        val widthDp = config.screenWidthDp.coerceAtLeast(320)
        val heightDp = config.screenHeightDp.coerceAtLeast(480)
        val columns = if (widthDp >= 600) 5 else 4
        val rows = if (heightDp >= 720) 6 else 5
        val horizontalAllowance = 16f + 8f * (columns - 1)
        val verticalAllowance = 16f + 8f * (rows - 1)
        LauncherGrid(
            columns = columns,
            rows = rows,
            cellWidth = (widthDp - horizontalAllowance) / columns,
            cellHeight = (heightDp - verticalAllowance) / rows
        )
    }
}

private data class LauncherGrid(
    val columns: Int,
    val rows: Int,
    val cellWidth: Float,
    val cellHeight: Float
)

private data class PreviewSize(val width: Float, val height: Float)

/**
 * Midpoint of the launcher's `cell * cells - 30 .. cell * cells` range, i.e. `cell * cells - 15`.
 * A provider's declared fallback is used as a floor.
 */
private fun previewSize(
    grid: LauncherGrid,
    cellsWide: Int,
    cellsHigh: Int,
    fallback: Pair<Int, Int>
): PreviewSize {
    val rawWidth = grid.cellWidth * cellsWide - 15f
    val rawHeight = grid.cellHeight * cellsHigh - 15f
    return if (rawWidth < fallback.first) {
        PreviewSize(fallback.first.toFloat(), fallback.second.toFloat())
    } else {
        PreviewSize(rawWidth, rawHeight.coerceAtLeast(fallback.second.toFloat()))
    }
}

/** Resolves the exact colours the real RemoteViews use, including the custom tint overlay. */
@Composable
private fun rememberPreviewColors(settings: Settings): PreviewColors {
    val context = LocalContext.current
    return remember(context, settings.widgetColorLight, settings.widgetColorDark) {
        val palette = widgetPalette(context)
        PreviewColors(
            onSurface = Color(palette.onSurface),
            muted = Color(palette.muted),
            over = Color(palette.over),
            glassTop = Color(context.getColor(R.color.widget_glass_top)),
            glassMid = Color(context.getColor(R.color.widget_glass_mid)),
            glassBottom = Color(context.getColor(R.color.widget_glass_bottom)),
            edge = Color(context.getColor(R.color.widget_glass_edge)),
            chipTop = Color(context.getColor(R.color.widget_chip_top)),
            chipBottom = Color(context.getColor(R.color.widget_chip_bottom)),
            tint = widgetCustomColorArgb(context, settings)?.let(::Color)
        )
    }
}

private data class PreviewColors(
    val onSurface: Color,
    val muted: Color,
    val over: Color,
    val glassTop: Color,
    val glassMid: Color,
    val glassBottom: Color,
    val edge: Color,
    val chipTop: Color,
    val chipBottom: Color,
    val tint: Color?
)

/** Fixed-size wrapper which scales an oversized preview down to the available card width. */
@Composable
private fun CenteredPreview(
    size: PreviewSize,
    content: @Composable () -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        val scale = if (size.width > 0f && maxWidth.value > 0f && size.width > maxWidth.value) {
            maxWidth.value / size.width
        } else {
            1f
        }
        Box(
            modifier = Modifier
                .width((size.width * scale).dp)
                .height((size.height * scale).dp)
        ) {
            Box(
                modifier = Modifier
                    .width(size.width.dp)
                    .height(size.height.dp)
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        transformOrigin = TransformOrigin(0f, 0f)
                    )
            ) {
                content()
            }
        }
    }
}

/** The 26dp glass pane shared by every widget, with the same custom tint the launcher applies. */
@Composable
private fun WidgetGlassPane(
    colors: PreviewColors,
    content: @Composable BoxScope.() -> Unit
) {
    val corner = RoundedCornerShape(26.dp)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(corner)
            .background(
                Brush.verticalGradient(listOf(colors.glassTop, colors.glassMid, colors.glassBottom))
            )
            .border(1.dp, colors.edge, corner)
    ) {
        if (colors.tint != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(corner)
                    .background(colors.tint.copy(alpha = 0.28f))
            )
        }
        content()
    }
}

@Composable
private fun IconTilePreview(iconRes: Int, iconSizeDp: Int, colors: PreviewColors) {
    WidgetGlassPane(colors) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = Color.Unspecified,
            modifier = Modifier
                .align(Alignment.Center)
                .size(iconSizeDp.dp)
        )
    }
}

private data class PreviewChip(val label: String, val enabled: Boolean = true)

private data class ChipGrid(val rows: Int, val cols: Int, val cellWidth: Int, val cellHeight: Int)

/** Uses the real widget planner with density 1, so dp values are treated as pixels. */
private fun planChips(
    chips: List<PreviewChip>,
    size: PreviewSize,
    settings: Settings,
    maxRows: Int
): ChipGrid {
    val (contentWidth, contentHeight) =
        contentBoxDp(size.width.roundToInt() to size.height.roundToInt())
    val gap = BUTTON_GAP_DP.toInt()
    val hasManualSize = settings.widgetButtonWidthDp > 0 && settings.widgetButtonHeightDp > 0
    val plan = if (hasManualSize) {
        planButtonsWithManualSize(
            chips.size,
            contentWidth,
            contentHeight,
            gap,
            maxRows,
            settings.widgetButtonWidthDp,
            settings.widgetButtonHeightDp
        )
    } else {
        planButtons(chips.size, contentWidth, contentHeight, gap, maxRows)
    }
    return ChipGrid(plan.rows, plan.cols, plan.widthPx, plan.heightPx)
}

/** Same base/extra row distribution as [populateButtonWidget]. */
private fun distributeChips(chips: List<PreviewChip>, grid: ChipGrid): List<List<PreviewChip?>> {
    val base = chips.size / grid.rows
    val extra = chips.size % grid.rows
    var index = 0
    return List(grid.rows) { row ->
        val slots = base + if (row < extra) 1 else 0
        List(grid.cols) { col ->
            if (col < slots && index < chips.size) chips[index++] else null
        }
    }
}

private fun chipTextSizeSp(label: String, cellWidthPx: Int, cellHeightPx: Int): Float {
    val width = cellWidthPx.coerceAtLeast(1).toFloat()
    val height = cellHeightPx.coerceAtLeast(1).toFloat()
    val byWidth = width / (0.62f * label.length.coerceAtLeast(1))
    val byHeight = height * 0.5f
    return minOf(byWidth, byHeight).coerceIn(BUTTON_MIN_TEXT_SP, BUTTON_MAX_TEXT_SP)
}

@Composable
private fun ChipGridPreview(chips: List<PreviewChip>, grid: ChipGrid, colors: PreviewColors) {
    val rows = distributeChips(chips, grid)
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(BUTTON_GAP_DP.dp)
    ) {
        rows.forEach { row ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(BUTTON_GAP_DP.dp)
            ) {
                row.forEach { chip ->
                    if (chip == null) {
                        Spacer(modifier = Modifier.weight(1f))
                    } else {
                        val textSize = chipTextSizeSp(chip.label, grid.cellWidth, grid.cellHeight)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .alpha(if (chip.enabled) 1f else 0.45f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.verticalGradient(listOf(colors.chipTop, colors.chipBottom))
                                )
                                .border(1.dp, colors.edge, RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = chip.label,
                                fontSize = textSize.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ButtonWidgetPreview(
    title: String,
    chips: List<PreviewChip>,
    size: PreviewSize,
    settings: Settings,
    colors: PreviewColors,
    maxRows: Int,
    emptyLabel: String? = null
) {
    WidgetGlassPane(colors) {
        Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
            Text(
                text = title,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = colors.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (chips.isEmpty()) {
                if (emptyLabel != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = emptyLabel, fontSize = 12.sp, color = colors.muted)
                }
            } else {
                Spacer(modifier = Modifier.height(4.dp))
                val grid = planChips(chips, size, settings, maxRows)
                ChipGridPreview(chips, grid, colors)
            }
        }
    }
}

/** Budget/Spent/Left with the receiver's width thresholds and real data from the caller. */
@Composable
private fun AnalyticsPreview(
    settings: Settings,
    transactions: List<TransactionEntity>,
    size: PreviewSize,
    colors: PreviewColors
) {
    val mode = BudgetMode.fromString(settings.budgetMode)
    val start: Long
    val budget: Double
    when (mode) {
        BudgetMode.DAILY -> {
            val dayStart = dayStartMillis(0)
            start = dayStart
            budget = dayBudget(settings, dayStart, null, settings.installedAt)
        }
        BudgetMode.WEEKLY -> {
            start = periodStartMillis("WEEKLY")
            budget = settings.budgetLimit
        }
        BudgetMode.MONTHLY -> {
            start = periodStartMillis("MONTHLY")
            budget = settings.budgetLimit
        }
    }
    val end = dayEndMillis(0, settings.useDST)
    val spent = transactions.filter { it.timestamp in start..end }.sumOf { it.amount }
    val left = budget - spent

    val widthDp = size.width.roundToInt()
    val wide = widthDp >= 200
    val veryNarrow = widthDp < 120
    val period = when (mode) {
        BudgetMode.DAILY -> "today"
        BudgetMode.WEEKLY -> "this week"
        BudgetMode.MONTHLY -> "this month"
    }
    val lineA = when {
        wide -> "$period's budget : ${settings.currencySymbol} ${formatMoney(budget)}"
        veryNarrow -> "B ${settings.currencySymbol} ${formatMoney(budget)}"
        else -> "Budget ${settings.currencySymbol} ${formatMoney(budget)}"
    }
    val lineB = when {
        wide -> "total spent $period : ${settings.currencySymbol} ${formatMoney(spent)}"
        veryNarrow -> "S ${settings.currencySymbol} ${formatMoney(spent)}"
        else -> "Spent ${settings.currencySymbol} ${formatMoney(spent)}"
    }
    val lineC = when {
        wide -> "remaining budget : ${settings.currencySymbol} ${formatMoney(left)}"
        veryNarrow -> "L ${settings.currencySymbol} ${formatMoney(left)}"
        else -> "Left ${settings.currencySymbol} ${formatMoney(left)}"
    }
    val labelSize = if (wide) 13.sp else if (veryNarrow) 10.sp else 11.sp
    val bodySize = if (wide) 11.sp else if (veryNarrow) 9.sp else 10.sp

    WidgetGlassPane(colors) {
        Column(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = lineA,
                fontSize = labelSize,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = lineB,
                fontSize = bodySize,
                color = colors.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = lineC,
                fontSize = bodySize,
                color = if (left < 0) colors.over else colors.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Same layout thresholds as CustomAddWidgetReceiver. */
@Composable
private fun CustomAddPreview(settings: Settings, size: PreviewSize, colors: PreviewColors) {
    val widthDp = size.width.roundToInt()
    val heightDp = size.height.roundToInt()
    val title = "CUSTOM ADD (${settings.currencySymbol})"
    WidgetGlassPane(colors) {
        when {
            widthDp >= 200 && heightDp >= 60 -> {
                Text(
                    text = title,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.muted,
                    maxLines = 1
                )
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(R.drawable.widget_add_icon),
                        contentDescription = null,
                        tint = Color.Unspecified,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "CUSTOM EXPENSE ADD",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                        maxLines = 1
                    )
                }
            }
            widthDp >= 120 && heightDp < 60 -> {
                Text(
                    text = title,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.muted,
                    maxLines = 1
                )
                Row(
                    modifier = Modifier.align(Alignment.CenterStart).padding(start = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(R.drawable.widget_add_icon),
                        contentDescription = null,
                        tint = Color.Unspecified,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "ADD",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface
                    )
                }
            }
            else -> {
                Icon(
                    painter = painterResource(R.drawable.widget_add_icon),
                    contentDescription = null,
                    tint = Color.Unspecified,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(24.dp)
                )
            }
        }
    }
}

/** Same layout thresholds as CustomAddWidgetReceiver. */
@Composable
private fun CompactAnalyticsPreview(settings: Settings, transactions: List<TransactionEntity>, colors: PreviewColors) {
    val mode = BudgetMode.fromString(settings.budgetMode)
    val dayStart = dayStartMillis(0)
    val zone = androidx.compose.ui.platform.LocalContext.current.resources.configuration
    val now = java.time.Instant.now().atZone(java.time.ZoneId.systemDefault()).toLocalDate()
    val dayEnd = now.plusDays(1).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli() - 1
    val budget = dayBudget(settings, dayStart, null, settings.installedAt)
    val spent = transactions.filter { it.timestamp in dayStart..dayEnd }.sumOf { it.amount }
    val left = budget - spent

    WidgetGlassPane(colors) {
        Column(
            modifier = Modifier.fillMaxSize().padding(10.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Left today",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = colors.muted,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${settings.currencySymbol} ${formatMoney(left)}",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = if (left < 0) colors.over else colors.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Same layout thresholds as CustomAddWidgetReceiver. */
@Composable
private fun DailySpendPreview(settings: Settings, transactions: List<TransactionEntity>, colors: PreviewColors) {
    val dayStart = dayStartMillis(0)
    val zone = java.time.ZoneId.systemDefault()
    val now = java.time.Instant.now().atZone(zone).toLocalDate()
    val dayEnd = now.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1
    val spent = transactions.filter { it.timestamp in dayStart..dayEnd }.sumOf { it.amount }

    WidgetGlassPane(colors) {
        Column(
            modifier = Modifier.fillMaxSize().padding(10.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Spent today",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = colors.muted,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${settings.currencySymbol} ${formatMoney(spent)}",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Same layout thresholds as CustomAddWidgetReceiver. */
@Composable
private fun SavingsTrackerPreview(settings: Settings, transactions: List<TransactionEntity>, colors: PreviewColors) {
    val zone = java.time.ZoneId.systemDefault()
    val now = java.time.Instant.now().atZone(zone).toLocalDate()
    val startOfDay = now.atStartOfDay(zone).toInstant().toEpochMilli()
    val todaySavings = transactions.filter { it.timestamp in startOfDay..dayEndMillis(0, settings.useDST) }.sumOf { it.amount }

    WidgetGlassPane(colors) {
        Column(
            modifier = Modifier.fillMaxSize().padding(10.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Saved today",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = colors.muted,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${settings.currencySymbol} ${formatMoney(todaySavings)}",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun WidgetEntry(
    title: String,
    sizeLabel: String,
    explanation: String,
    preview: @Composable () -> Unit
) {
    GlassCard {
        SectionHeader(title = title)
        Spacer(modifier = Modifier.height(2.dp))
        HelperText(text = sizeLabel)
        Spacer(modifier = Modifier.height(8.dp))
        preview()
        GlassDivider(modifier = Modifier.padding(vertical = 10.dp))
        Text(
            text = explanation,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun WidgetCategory(
    title: String,
    subtitle: String,
    content: @Composable () -> Unit
) {
    GlassCard {
        SectionHeader(title = title)
        Spacer(modifier = Modifier.height(6.dp))
        HelperText(text = subtitle)
        Spacer(modifier = Modifier.height(12.dp))
        content()
    }
}