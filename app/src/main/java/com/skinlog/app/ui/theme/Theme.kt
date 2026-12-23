package com.skinlog.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.skinlog.app.data.prefs.ThemeMode

private val OffWhite = Color(0xFFF7F5F1)
private val Paper = Color(0xFFFFFEFB)
private val Charcoal = Color(0xFF242528)
private val Night = Color(0xFF141517)
private val Slate = Color(0xFF1E2023)
private val Sage = Color(0xFF5C746A)
private val SageLight = Color(0xFFA9C4B8)
private val Clay = Color(0xFFA4533F)
private val ClayLight = Color(0xFFE6A08D)

private val Light = lightColorScheme(
    primary = Charcoal, onPrimary = OffWhite,
    primaryContainer = Color(0xFFE6E2DA), onPrimaryContainer = Charcoal,
    secondary = Sage, onSecondary = Color.White,
    secondaryContainer = Color(0xFFDCE7E1), onSecondaryContainer = Color(0xFF1D2B25),
    tertiary = Clay, error = Color(0xFF9C2F2F),
    background = OffWhite, onBackground = Charcoal,
    surface = OffWhite, onSurface = Charcoal,
    surfaceVariant = Color(0xFFEAE7E0), onSurfaceVariant = Color(0xFF5B5C60),
    surfaceContainerLowest = Paper, surfaceContainerLow = Paper, surfaceContainer = Color(0xFFF0EDE7),
    surfaceContainerHigh = Color(0xFFEAE7E0), surfaceContainerHighest = Color(0xFFE4E1DA),
    outline = Color(0xFF8B8A86), outlineVariant = Color(0xFFDAD6CD)
)

private val Dark = darkColorScheme(
    primary = Color(0xFFECE9E2), onPrimary = Charcoal,
    primaryContainer = Color(0xFF34373C), onPrimaryContainer = Color(0xFFECE9E2),
    secondary = SageLight, onSecondary = Color(0xFF12201A),
    secondaryContainer = Color(0xFF2D3E36), onSecondaryContainer = Color(0xFFDCE7E1),
    tertiary = ClayLight, error = Color(0xFFF2B8B5),
    background = Night, onBackground = Color(0xFFECE9E2),
    surface = Night, onSurface = Color(0xFFECE9E2),
    surfaceVariant = Color(0xFF2A2C30), onSurfaceVariant = Color(0xFFB9B7B2),
    surfaceContainerLowest = Night, surfaceContainerLow = Slate, surfaceContainer = Slate,
    surfaceContainerHigh = Color(0xFF282A2E), surfaceContainerHighest = Color(0xFF313338),
    outline = Color(0xFF8E8D89), outlineVariant = Color(0xFF383A3F)
)

private val base = Typography()
private val AppType = Typography(
    headlineMedium = base.headlineMedium.copy(fontFamily = FontFamily.Serif),
    headlineSmall = base.headlineSmall.copy(fontFamily = FontFamily.Serif),
    titleLarge = base.titleLarge.copy(fontFamily = FontFamily.Serif),
    titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold)
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp)
)

@Composable
fun SkinLogTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    MaterialTheme(colorScheme = if (dark) Dark else Light, typography = AppType, shapes = AppShapes, content = content)
}
