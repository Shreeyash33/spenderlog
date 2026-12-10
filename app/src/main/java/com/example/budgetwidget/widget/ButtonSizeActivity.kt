package com.example.budgetwidget.widget

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import com.example.budgetwidget.AppContainer
import com.example.budgetwidget.R
import com.example.budgetwidget.ui.theme.SpenderLogTheme
import com.example.budgetwidget.util.WidgetButtonSize
import com.example.budgetwidget.util.formatMoney
import com.example.budgetwidget.util.parsePresetButtons
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class ButtonSizeActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = AppContainer.getInstance(this)
        val isDark = isNightMode(this)

        setContent {
            SpenderLogTheme(darkTheme = isDark) {
                var loaded by remember { mutableStateOf(false) }
                var savedWidth by remember { mutableStateOf(0) }
                var savedHeight by remember { mutableStateOf(0) }
                var previewLabel by remember { mutableStateOf("100") }

                LaunchedEffect(Unit) {
                    savedWidth = container.settingsRepository.widgetButtonWidthDp.first()
                    savedHeight = container.settingsRepository.widgetButtonHeightDp.first()
                    val presets = parsePresetButtons(container.settingsRepository.presets.first())
                    presets.firstOrNull()?.let { previewLabel = formatMoney(it) }
                    loaded = true
                }

                if (loaded) {
                    ButtonSizeContent(
                        initialWidth = savedWidth,
                        initialHeight = savedHeight,
                        initialAutomatic = WidgetButtonSize.isAutomatic(savedWidth, savedHeight),
                        previewLabel = previewLabel,
                        onSave = { width, height ->
                            lifecycleScope.launch {
                                container.settingsRepository.setWidgetButtonSize(width, height)
                                updateWidget(applicationContext)
                                finish()
                            }
                        },
                        onAutomatic = {
                            lifecycleScope.launch {
                                container.settingsRepository.setWidgetButtonSize(0, 0)
                                updateWidget(applicationContext)
                                finish()
                            }
                        },
                        onCancel = { finish() }
                    )
                }
            }
        }
    }
}

@Composable
private fun ButtonSizeContent(
    initialWidth: Int,
    initialHeight: Int,
    initialAutomatic: Boolean,
    previewLabel: String,
    onSave: (Int, Int) -> Unit,
    onAutomatic: () -> Unit,
    onCancel: () -> Unit
) {
    val density = LocalDensity.current.density
    // The boundary is already the usable maximum (capped by WidgetButtonSize), so the outline,
    // the label and the drag/field clamps all agree on one number.
    val (maxWidth, maxHeight) = rememberEditorBoundary()
    val boundaryWidth = maxWidth
    val boundaryHeight = maxHeight

    var width by remember {
        mutableStateOf(
            if (initialWidth > 0) {
                initialWidth.coerceIn(WidgetButtonSize.MIN_WIDTH_DP, maxWidth)
            } else {
                WidgetButtonSize.SUGGESTED_WIDTH_DP.coerceIn(WidgetButtonSize.MIN_WIDTH_DP, maxWidth)
            }
        )
    }
    var height by remember {
        mutableStateOf(
            if (initialHeight > 0) {
                initialHeight.coerceIn(WidgetButtonSize.MIN_HEIGHT_DP, maxHeight)
            } else {
                WidgetButtonSize.SUGGESTED_HEIGHT_DP.coerceIn(
                    WidgetButtonSize.MIN_HEIGHT_DP,
                    maxHeight
                )
            }
        )
    }
    var automatic by remember { mutableStateOf(initialAutomatic) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.5f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Button size",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (automatic) {
                            "Automatic — the suggested chip is shown inside the 1×2 boundary."
                        } else {
                            "Drag the corner or type values; the chip stays inside the 1×2 boundary."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(Modifier.height(16.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height((boundaryHeight + 44).dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(boundaryWidth.dp)
                                .height(boundaryHeight.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.12f)
                                        )
                                    )
                                )
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                                    RoundedCornerShape(16.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Box {
                                Box(
                                    modifier = Modifier
                                        .width(width.dp)
                                        .height(height.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                                )
                                            )
                                        )
                                        .border(
                                            1.dp,
                                            MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                            RoundedCornerShape(14.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = previewLabel,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(24.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.primary)
                                        .pointerInput(Unit) {
                                            detectDragGestures { change, dragAmount ->
                                                automatic = false
                                                width = (width + dragAmount.x / density)
                                                    .roundToInt()
                                                    .coerceIn(WidgetButtonSize.MIN_WIDTH_DP, maxWidth)
                                                height = (height + dragAmount.y / density)
                                                    .roundToInt()
                                                    .coerceIn(WidgetButtonSize.MIN_HEIGHT_DP, maxHeight)
                                                change.consume()
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.widget_resize_icon),
                                        contentDescription = "Drag to resize",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "1×2 cell estimate · max button size $maxWidth × $maxHeight dp",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        DimensionField(
                            label = "Width (dp)",
                            value = width,
                            min = WidgetButtonSize.MIN_WIDTH_DP,
                            max = maxWidth,
                            onChange = { automatic = false; width = it },
                            modifier = Modifier.weight(1f)
                        )
                        DimensionField(
                            label = "Height (dp)",
                            value = height,
                            min = WidgetButtonSize.MIN_HEIGHT_DP,
                            max = maxHeight,
                            onChange = { automatic = false; height = it },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Applies to the Expense buttons and Budget setter widgets. Nothing changes until you tap Save.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(Modifier.height(20.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = onCancel) { Text("Cancel") }
                        Spacer(Modifier.weight(1f))
                        OutlinedButton(onClick = onAutomatic) { Text("Automatic") }
                        Button(onClick = { if (automatic) onAutomatic() else onSave(width, height) }) {
                            Text("Save")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DimensionField(
    label: String,
    value: Int,
    min: Int,
    max: Int,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var text by remember { mutableStateOf(value.toString()) }
    var focused by remember { mutableStateOf(false) }
    LaunchedEffect(value, focused) { if (!focused) text = value.toString() }
    OutlinedTextField(
        value = text,
        onValueChange = { input ->
            val digits = input.filter { it.isDigit() }.take(3)
            val coerced = digits.toIntOrNull()?.coerceIn(min, max)
            text = coerced?.toString() ?: digits
            coerced?.let(onChange)
        },
        label = { Text(label, fontSize = 12.sp) },
        singleLine = true,
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
            keyboardType = KeyboardType.Number
        ),
        modifier = modifier.onFocusChanged { focused = it.isFocused }
    )
}

/** Usable maximum chip size for the 1×2 launcher cell, shared by the outline and all clamps. */
@Composable
@Suppress("DEPRECATION")
private fun rememberEditorBoundary(): Pair<Int, Int> {
    val context = LocalContext.current
    return remember(context) {
        val config = context.resources.configuration
        val widthDp = config.screenWidthDp.coerceAtLeast(320)
        val heightDp = config.screenHeightDp.coerceAtLeast(480)
        val columns = if (widthDp >= 600) 5 else 4
        val rows = if (heightDp >= 720) 6 else 5
        val cellWidth = (widthDp - (16f + 8f * (columns - 1))) / columns
        val cellHeight = (heightDp - (16f + 8f * (rows - 1))) / rows
        val width = (cellWidth - 15f).roundToInt()
            .coerceAtLeast(WidgetButtonSize.MIN_WIDTH_DP)
            .coerceAtMost(WidgetButtonSize.MAX_WIDTH_DP)
        val height = (cellHeight * 2 - 15f).roundToInt()
            .coerceAtLeast(WidgetButtonSize.MIN_HEIGHT_DP)
            .coerceAtMost(WidgetButtonSize.MAX_HEIGHT_DP)
        width to height
    }
}
