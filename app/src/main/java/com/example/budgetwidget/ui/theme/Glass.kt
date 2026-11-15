package com.example.budgetwidget.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max

/**
 * Colours for the frosted-glass surface language. RemoteViews cannot blur, so the app builds the
 * same illusion in Compose with a soft tinted backdrop, translucent panes and a lit top edge.
 */
data class GlassPalette(
    val backgroundTop: Color,
    val backgroundBottom: Color,
    val glowPrimary: Color,
    val glowSecondary: Color,
    val glowAccent: Color,
    val cardTop: Color,
    val cardBottom: Color,
    val cardBorderTop: Color,
    val cardBorderBottom: Color,
    val panelTop: Color,
    val panelBottom: Color,
    val pillFill: Color,
    val pillSelected: Color,
    val hairline: Color,
    val shadow: Color,
    val grid: Color,
    val spent: Color,
    val savings: Color
)

val LightGlass = GlassPalette(
    backgroundTop = Color(0xFFF7FCFA),
    backgroundBottom = Color(0xFFE7F2EE),
    glowPrimary = Color(0x1500695C),
    glowSecondary = Color(0x124A8CA8),
    glowAccent = Color(0x11FFA36B),
    cardTop = Color(0xC2FFFFFF),
    cardBottom = Color(0x70FFFFFF),
    cardBorderTop = Color(0xF2FFFFFF),
    cardBorderBottom = Color(0x1F00695C),
    panelTop = Color(0xFAFFFFFF),
    panelBottom = Color(0xF2F4FAF8),
    pillFill = Color(0x74FFFFFF),
    pillSelected = Color(0x2400695C),
    hairline = Color(0x140B3B33),
    shadow = Color(0x26003B32),
    grid = Color(0x1F0B3B33),
    spent = Color(0xFFE2622B),
    savings = Color(0xFF2F8F63)
)

val DarkGlass = GlassPalette(
    backgroundTop = Color(0xFF0A1110),
    backgroundBottom = Color(0xFF111B19),
    glowPrimary = Color(0x22009E80),
    glowSecondary = Color(0x1C3E6E9E),
    glowAccent = Color(0x16FF9A62),
    cardTop = Color(0x26FFFFFF),
    cardBottom = Color(0x0FFFFFFF),
    cardBorderTop = Color(0x38FFFFFF),
    cardBorderBottom = Color(0x0AFFFFFF),
    panelTop = Color(0xF714201D),
    panelBottom = Color(0xF20C1714),
    pillFill = Color(0x18FFFFFF),
    pillSelected = Color(0x4DFFFFFF),
    hairline = Color(0x1FFFFFFF),
    shadow = Color(0x66000000),
    grid = Color(0x26FFFFFF),
    spent = Color(0xFFFFA576),
    savings = Color(0xFF6FD3A2)
)

val LocalGlassPalette = staticCompositionLocalOf { LightGlass }

/** Full-screen tinted backdrop with three soft light blooms that show through every pane. */
@Composable
fun AppBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalGlassPalette.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(
                    Brush.verticalGradient(
                        listOf(palette.backgroundTop, palette.backgroundBottom)
                    )
                )
                val span = max(size.width, size.height)
                fun bloom(color: Color, cx: Float, cy: Float, spread: Float) {
                    val center = Offset(size.width * cx, size.height * cy)
                    val radius = span * spread
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(color, Color.Transparent),
                            center = center,
                            radius = radius
                        ),
                        radius = radius,
                        center = center
                    )
                }
                bloom(palette.glowPrimary, 0.08f, 0.00f, 1.05f)
                bloom(palette.glowSecondary, 0.98f, 0.18f, 0.90f)
                bloom(palette.glowAccent, -0.06f, 0.98f, 0.95f)
            },
        content = content
    )
}

/** Frosted pane used for every block of content. */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
    contentPadding: PaddingValues = PaddingValues(20.dp),
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalGlassPalette.current
    Column(
        modifier = modifier
            .shadow(
                elevation = 22.dp,
                shape = shape,
                clip = false,
                ambientColor = palette.shadow,
                spotColor = palette.shadow
            )
            .clip(shape)
            .background(Brush.verticalGradient(listOf(palette.cardTop, palette.cardBottom)))
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(palette.cardBorderTop, palette.cardBorderBottom)
                ),
                shape = shape
            )
            .padding(contentPadding),
        horizontalAlignment = horizontalAlignment,
        verticalArrangement = verticalArrangement,
        content = content
    )
}

/** Near-opaque pane for dialogs where text must stay readable over any wallpaper. */
@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
    contentPadding: PaddingValues = PaddingValues(22.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalGlassPalette.current
    Column(
        modifier = modifier
            .shadow(
                elevation = 28.dp,
                shape = shape,
                clip = false,
                ambientColor = palette.shadow,
                spotColor = palette.shadow
            )
            .clip(shape)
            .background(Brush.verticalGradient(listOf(palette.panelTop, palette.panelBottom)))
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(palette.cardBorderTop, palette.cardBorderBottom)
                ),
                shape = shape
            )
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun GlassHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        if (subtitle != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Section title with a small brand dot; used inside a [GlassCard]. */
@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
        )
        Spacer(modifier = Modifier.width(9.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun HelperText(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
    )
}

@Composable
fun GlassDivider(modifier: Modifier = Modifier) {
    val palette = LocalGlassPalette.current
    HorizontalDivider(
        modifier = modifier,
        thickness = 0.7.dp,
        color = palette.hairline
    )
}

/** Small translucent chip. */
@Composable
fun GlassChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val shape = RoundedCornerShape(50)
    val accent = MaterialTheme.colorScheme.primary
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                if (selected) accent.copy(alpha = 0.16f) else palette.pillFill
            )
            .border(
                width = 1.dp,
                color = if (selected) accent.copy(alpha = 0.45f) else palette.cardBorderBottom,
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 7.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Primary call to action with the same lit-glass treatment as the cards. */
@Composable
fun GlassPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 54.dp
) {
    val palette = LocalGlassPalette.current
    val shape = RoundedCornerShape(18.dp)
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .alpha(if (enabled) 1f else 0.45f)
            .shadow(
                elevation = if (enabled) 14.dp else 0.dp,
                shape = shape,
                clip = false,
                ambientColor = colors.primary.copy(alpha = 0.35f),
                spotColor = colors.primary.copy(alpha = 0.45f)
            )
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    listOf(colors.primary, colors.tertiary)
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.45f), palette.cardBorderBottom)
                ),
                shape = shape
            )
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = colors.onPrimary,
            letterSpacing = 0.2.sp
        )
    }
}
