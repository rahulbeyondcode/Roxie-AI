package dev.roxie.chat

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

internal val RoxieNight = Color(0xFF080B15)
internal val RoxieDeleteRed = Color(0xFFFF626F)

private val RoxieColors = darkColorScheme(
    primary = Color(0xFF72F2DE),
    onPrimary = Color(0xFF092923),
    primaryContainer = Color(0xFF17323C),
    onPrimaryContainer = Color(0xFFEAFFFC),
    secondary = Color(0xFFC2B5FF),
    onSecondary = Color(0xFF281E46),
    secondaryContainer = Color(0xFF272344),
    onSecondaryContainer = Color(0xFFECE6FF),
    tertiary = Color(0xFFFFCD91),
    onTertiary = Color(0xFF35210A),
    tertiaryContainer = Color(0xFF2C211D),
    onTertiaryContainer = Color(0xFFFFE6C8),
    background = RoxieNight,
    onBackground = Color(0xFFF0F5FF),
    surface = Color(0xFF101827),
    onSurface = Color(0xFFEAF1FF),
    surfaceVariant = Color(0xFF223049),
    onSurfaceVariant = Color(0xFFADBAD1),
    surfaceContainerLow = Color(0xFF0D1524),
    surfaceContainer = Color(0xFF151F32),
    surfaceContainerHigh = Color(0xFF1A263B),
    outline = Color(0xFF667D9B),
    outlineVariant = Color(0xFF2C3B55),
)

private val RoxieTypography = Typography().let { base ->
    base.copy(
        displaySmall = base.displaySmall.copy(
            fontWeight = FontWeight.SemiBold,
            fontSize = 42.sp,
            lineHeight = 46.sp,
            letterSpacing = (-1.6).sp,
        ),
        headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.SemiBold, letterSpacing = (-0.8).sp),
        titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold, letterSpacing = (-0.45).sp),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        bodyLarge = base.bodyLarge.copy(lineHeight = 25.sp),
        labelSmall = base.labelSmall.copy(
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Medium,
            letterSpacing = 1.1.sp,
        ),
    )
}

@Composable
internal fun RoxieTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = RoxieColors, typography = RoxieTypography, content = content)
}

@Composable
internal fun RoxieBackdrop() {
    val colors = MaterialTheme.colorScheme
    Canvas(Modifier.fillMaxSize()) {
        drawRect(RoxieNight)
        drawRect(
            Brush.radialGradient(
                listOf(colors.primary.copy(alpha = 0.11f), Color.Transparent),
                center = Offset(size.width * 0.10f, size.height * 0.10f),
                radius = size.maxDimension * 0.63f,
            ),
        )
        drawRect(
            Brush.radialGradient(
                listOf(colors.secondary.copy(alpha = 0.16f), Color.Transparent),
                center = Offset(size.width * 0.96f, size.height * 0.68f),
                radius = size.maxDimension * 0.55f,
            ),
        )
    }
}
