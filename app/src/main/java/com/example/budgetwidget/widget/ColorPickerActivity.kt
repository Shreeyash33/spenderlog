package com.example.budgetwidget.widget

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.budgetwidget.AppContainer
import com.example.budgetwidget.R
import com.example.budgetwidget.ui.theme.SpenderLogTheme
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

class ColorPickerActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = AppContainer.getInstance(this)
        val isDark = isNightMode(this)
        val defaultColor = getColor(R.color.widget_glass_top)

        setContent {
            SpenderLogTheme(darkTheme = isDark) {
                var loaded by remember { mutableStateOf(false) }
                var initialArgb by remember { mutableStateOf(defaultColor) }
                LaunchedEffect(Unit) {
                    val hex = if (isDark) {
                        container.settingsRepository.widgetColorDark.first()
                    } else {
                        container.settingsRepository.widgetColorLight.first()
                    }
                    parseArgbOrNull(hex)?.let { initialArgb = it }
                    loaded = true
                }
                if (loaded) {
                    ColorPickerContent(
                        isDark = isDark,
                        initialArgb = initialArgb,
                        onApply = { argb ->
                            lifecycleScope.launch {
                                container.settingsRepository.setWidgetColor(isDark, formatArgb(argb))
                                updateWidget(applicationContext)
                                finish()
                            }
                        },
                        onReset = {
                            lifecycleScope.launch {
                                container.settingsRepository.setWidgetColor(isDark, "")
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
private fun ColorPickerContent(
    isDark: Boolean,
    initialArgb: Int,
    onApply: (Int) -> Unit,
    onReset: () -> Unit,
    onCancel: () -> Unit
) {
    val initHsv = remember(initialArgb) {
        FloatArray(3).also { AndroidColor.colorToHSV(initialArgb, it) }
    }
    var hue by remember { mutableStateOf(initHsv[0]) }
    var saturation by remember { mutableStateOf(initHsv[1]) }
    var value by remember { mutableStateOf(initHsv[2]) }
    var alpha by remember { mutableStateOf(AndroidColor.alpha(initialArgb) / 255f) }

    val argb = remember(hue, saturation, value, alpha) {
        val rgb = AndroidColor.HSVToColor(floatArrayOf(hue, saturation, value))
        val a = (alpha * 255f).toInt().coerceIn(0, 255)
        (a shl 24) or (rgb and 0x00FFFFFF)
    }

    fun setFromArgb(next: Int) {
        val h = FloatArray(3)
        AndroidColor.colorToHSV(next, h)
        if (h[1] > 0f) {
            hue = h[0]
            saturation = h[1]
        }
        value = h[2]
        alpha = AndroidColor.alpha(next) / 255f
    }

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
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isDark) "Widget colour \u2014 DARK theme" else "Widget colour \u2014 LIGHT theme",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Only affects widgets in the current theme.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(Modifier.height(16.dp))
                    HueRing(
                        hue = hue,
                        onHue = { hue = it },
                        modifier = Modifier.size(190.dp)
                    )
                    Spacer(Modifier.height(16.dp))
                    SaturationValue(
                        hue = hue,
                        saturation = saturation,
                        value = value,
                        onSatVal = { s, v -> saturation = s; value = v },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Spacer(Modifier.height(14.dp))
                    AlphaSlider(
                        color = Color(AndroidColor.HSVToColor(floatArrayOf(hue, saturation, 1f))),
                        alpha = alpha,
                        onAlpha = { alpha = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(30.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )

                    Spacer(Modifier.height(16.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(argb))
                        )
                        Spacer(Modifier.width(12.dp))
                        HexField(argb = argb, onArgb = ::setFromArgb, modifier = Modifier.weight(1f))
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        IntField("R", AndroidColor.red(argb), Modifier.weight(1f)) { r ->
                            setFromArgb((argb and 0xFF00FFFF.toInt()) or (r shl 16))
                        }
                        IntField("G", AndroidColor.green(argb), Modifier.weight(1f)) { g ->
                            setFromArgb((argb and 0xFFFF00FF.toInt()) or (g shl 8))
                        }
                        IntField("B", AndroidColor.blue(argb), Modifier.weight(1f)) { b ->
                            setFromArgb((argb and 0xFFFFFF00.toInt()) or b)
                        }
                        IntField("A", AndroidColor.alpha(argb), Modifier.weight(1f)) { a ->
                            setFromArgb((argb and 0x00FFFFFF) or (a shl 24))
                        }
                    }

                    Spacer(Modifier.height(20.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = onCancel) { Text("Cancel") }
                        Spacer(Modifier.weight(1f))
                        OutlinedButton(onClick = onReset) { Text("Reset") }
                        Button(onClick = { onApply(argb) }) { Text("Apply") }
                    }
                }
            }
        }
    }
}

@Composable
private fun HueRing(
    hue: Float,
    onHue: (Float) -> Unit,
    modifier: Modifier
) {
    Canvas(
        modifier = modifier
            .pointerInput(Unit) { detectTapGestures { onHue(hueAt(it, size.width, size.height)) } }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    onHue(hueAt(change.position, size.width, size.height))
                    change.consume()
                }
            }
    ) {
        val strokeWidth = size.minDimension * 0.16f
        val radius = (size.minDimension - strokeWidth) / 2f
        val center = Offset(size.width / 2f, size.height / 2f)
        val ringColors = (0..6).map { Color.hsv((it * 60f) % 360f, 1f, 1f) }
        drawCircle(
            brush = Brush.sweepGradient(ringColors, center),
            radius = radius,
            center = center,
            style = Stroke(width = strokeWidth)
        )
        val angle = Math.toRadians(hue.toDouble())
        val thumb = Offset(
            center.x + radius * cos(angle).toFloat(),
            center.y + radius * sin(angle).toFloat()
        )
        drawCircle(Color.White, radius = strokeWidth * 0.52f, center = thumb, style = Stroke(strokeWidth * 0.16f))
        drawCircle(Color.hsv(hue, 1f, 1f), radius = strokeWidth * 0.42f, center = thumb)
    }
}

private fun hueAt(pos: Offset, width: Int, height: Int): Float {
    val dx = pos.x - width / 2f
    val dy = pos.y - height / 2f
    val deg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
    return ((deg % 360f) + 360f) % 360f
}

@Composable
private fun SaturationValue(
    hue: Float,
    saturation: Float,
    value: Float,
    onSatVal: (Float, Float) -> Unit,
    modifier: Modifier
) {
    Canvas(
        modifier = modifier
            .pointerInput(hue) {
                detectTapGestures { onSatVal(satAt(it, size.width), valAt(it, size.height)) }
            }
            .pointerInput(hue) {
                detectDragGestures { change, _ ->
                    onSatVal(satAt(change.position, size.width), valAt(change.position, size.height))
                    change.consume()
                }
            }
    ) {
        drawRect(brush = Brush.horizontalGradient(listOf(Color.White, Color.hsv(hue, 1f, 1f))))
        drawRect(brush = Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
        val thumb = Offset(saturation * size.width, (1f - value) * size.height)
        drawCircle(Color.White, radius = 9f, center = thumb, style = Stroke(width = 2.5f))
        drawCircle(Color.hsv(hue, saturation, value), radius = 7f, center = thumb)
    }
}

private fun satAt(pos: Offset, width: Int): Float = (pos.x / width.toFloat()).coerceIn(0f, 1f)

private fun valAt(pos: Offset, height: Int): Float = (1f - pos.y / height.toFloat()).coerceIn(0f, 1f)

@Composable
private fun AlphaSlider(
    color: Color,
    alpha: Float,
    onAlpha: (Float) -> Unit,
    modifier: Modifier
) {
    Canvas(
        modifier = modifier
            .pointerInput(Unit) { detectTapGestures { onAlpha((it.x / size.width.toFloat()).coerceIn(0f, 1f)) } }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    onAlpha((change.position.x / size.width.toFloat()).coerceIn(0f, 1f))
                    change.consume()
                }
            }
    ) {
        val cell = size.height / 2f
        var x = 0f
        var col = 0
        while (x < size.width) {
            drawRect(
                color = if (col % 2 == 0) Color(0xFFCFCFCF) else Color(0xFFEFEFEF),
                topLeft = Offset(x, 0f),
                size = Size(cell, cell)
            )
            drawRect(
                color = if (col % 2 == 0) Color(0xFFEFEFEF) else Color(0xFFCFCFCF),
                topLeft = Offset(x, cell),
                size = Size(cell, cell)
            )
            x += cell
            col++
        }
        drawRect(brush = Brush.horizontalGradient(listOf(Color.Transparent, color)))
        val thumbX = alpha * size.width
        drawRect(Color.White, topLeft = Offset(thumbX - 2f, 0f), size = Size(4f, size.height))
    }
}

@Composable
private fun HexField(argb: Int, onArgb: (Int) -> Unit, modifier: Modifier) {
    var text by remember { mutableStateOf(formatArgb(argb)) }
    var focused by remember { mutableStateOf(false) }
    LaunchedEffect(argb) { if (!focused) text = formatArgb(argb) }
    OutlinedTextField(
        value = text,
        onValueChange = { input ->
            text = input.uppercase()
            parseArgbOrNull(text)?.let(onArgb)
        },
        label = { Text("HEX") },
        singleLine = true,
        modifier = modifier.onFocusChanged { focused = it.isFocused }
    )
}

@Composable
private fun IntField(label: String, value: Int, modifier: Modifier, onChange: (Int) -> Unit) {
    var text by remember { mutableStateOf(value.toString()) }
    var focused by remember { mutableStateOf(false) }
    LaunchedEffect(value) { if (!focused) text = value.toString() }
    OutlinedTextField(
        value = text,
        onValueChange = { input ->
            text = input.filter { it.isDigit() }.take(3)
            text.toIntOrNull()?.let { onChange(it.coerceIn(0, 255)) }
        },
        label = { Text(label, fontSize = 12.sp) },
        singleLine = true,
        modifier = modifier.onFocusChanged { focused = it.isFocused }
    )
}
