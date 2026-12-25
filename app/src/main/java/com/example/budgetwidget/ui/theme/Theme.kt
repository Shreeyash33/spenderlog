package com.example.budgetwidget.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.example.budgetwidget.R
import androidx.compose.ui.unit.sp

private val LightColors = lightColorScheme(
    primary = Color(0xFF00695C),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFB8EFE3),
    onPrimaryContainer = Color(0xFF00382F),
    secondary = Color(0xFF4A635D),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCDE8E1),
    onSecondaryContainer = Color(0xFF07201B),
    tertiary = Color(0xFF3B6478),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFC4E4F5),
    onTertiaryContainer = Color(0xFF0A2733),
    background = Color(0xFFEDF5F2),
    onBackground = Color(0xFF10201C),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF10201C),
    surfaceVariant = Color(0xFFDCE8E4),
    onSurfaceVariant = Color(0xFF4A5A56),
    surfaceContainer = Color(0xFFE4EEEA),
    outline = Color(0xFF7C8D88),
    outlineVariant = Color(0xFFD2E2DD),
    error = Color(0xFFB3261E),
    onError = Color.White,
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF6FD8C4),
    onPrimary = Color(0xFF00382F),
    primaryContainer = Color(0xFF005045),
    onPrimaryContainer = Color(0xFFA6F2E3),
    secondary = Color(0xFFA8C8C0),
    onSecondary = Color(0xFF12302A),
    secondaryContainer = Color(0xFF344C47),
    onSecondaryContainer = Color(0xFFCDE8E1),
    tertiary = Color(0xFFA9C7DE),
    onTertiary = Color(0xFF0B3446),
    tertiaryContainer = Color(0xFF26485A),
    onTertiaryContainer = Color(0xFFC9E6F8),
    background = Color(0xFF07100E),
    onBackground = Color(0xFFDCE7E3),
    surface = Color(0xFF101C19),
    onSurface = Color(0xFFDCE7E3),
    surfaceVariant = Color(0xFF26332F),
    onSurfaceVariant = Color(0xFFB4C4BF),
    surfaceContainer = Color(0xFF16241F),
    outline = Color(0xFF7E8F8A),
    outlineVariant = Color(0xFF2A3834),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

private val SpaceGrotesk = FontFamily(
    Font(R.font.space_grotesk_regular, FontWeight.Normal),
    Font(R.font.space_grotesk_regular, FontWeight.Medium),
    Font(R.font.space_grotesk_regular, FontWeight.SemiBold),
    Font(R.font.space_grotesk_bold, FontWeight.Bold)
)

private val AppTypography = Typography().let { base ->
    Typography(
        headlineMedium = base.headlineMedium.copy(
            fontFamily = SpaceGrotesk,
            fontFeatureSettings = "tnum",
            fontWeight = FontWeight.Bold,
            fontSize = 30.sp,
            letterSpacing = (-0.5).sp
        ),
        headlineSmall = base.headlineSmall.copy(
            fontFamily = SpaceGrotesk,
            fontFeatureSettings = "tnum",
            fontWeight = FontWeight.SemiBold
        ),
        titleLarge = base.titleLarge.copy(
            fontFamily = SpaceGrotesk,
            fontFeatureSettings = "tnum",
            fontWeight = FontWeight.SemiBold
        ),
        titleMedium = base.titleMedium.copy(
            fontFamily = SpaceGrotesk,
            fontFeatureSettings = "tnum",
            fontWeight = FontWeight.SemiBold
        ),
        labelSmall = base.labelSmall.copy(
            fontFamily = SpaceGrotesk,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.6.sp
        ),
        bodyLarge = base.bodyLarge.copy(fontFamily = SpaceGrotesk),
        bodyMedium = base.bodyMedium.copy(fontFamily = SpaceGrotesk),
        bodySmall = base.bodySmall.copy(fontFamily = SpaceGrotesk)
    )
}

@Composable
fun SpenderLogTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    val glass = if (darkTheme) DarkGlass else LightGlass

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography
    ) {
        CompositionLocalProvider(
            LocalGlassPalette provides glass,
            LocalContentColor provides colorScheme.onBackground,
            content = content
        )
    }
}
