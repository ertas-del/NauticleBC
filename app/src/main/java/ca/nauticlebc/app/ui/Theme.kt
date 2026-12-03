package ca.nauticlebc.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Navy = Color(0xFF0B3C5D)
private val BarNavy = Color(0xFF07283F)
private val Ink = Color(0xFF13232E)
private val Sea = Color(0xFF1B7F8C)
private val Foam = Color(0xFFF7FBFC)
private val Mist = Color(0xFFE5F0F4)
private val Brass = Color(0xFF8C6A32)
private val BrassSoft = Color(0xFFF4E7C8)

private val LightColors = lightColorScheme(
    primary = Navy,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6E8F4),
    onPrimaryContainer = BarNavy,
    secondary = Sea,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD3F1F4),
    onSecondaryContainer = Color(0xFF073238),
    tertiary = Brass,
    onTertiary = Color.White,
    tertiaryContainer = BrassSoft,
    onTertiaryContainer = Color(0xFF3D2B0B),
    background = Mist,
    onBackground = Ink,
    surface = Foam,
    onSurface = Ink,
    surfaceVariant = Color(0xFFD7E5EB),
    onSurfaceVariant = Color(0xFF3C5160),
    // Cards use the surface containers. Without these Material falls back to its lavender greys.
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF2F8FA),
    surfaceContainer = Color(0xFFEDF5F8),
    surfaceContainerHigh = Color(0xFFF4F9FB),
    surfaceContainerHighest = Foam,
    outline = Color(0xFF7C929E),
    error = Color(0xFF9C2F2F),
    onError = Color.White,
    errorContainer = Color(0xFFF8D6D2),
    onErrorContainer = Color(0xFF3F0A0A),
)

private val Night = Color(0xFF071820)
private val NightCard = Color(0xFF102833)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF9FD0EA),
    onPrimary = BarNavy,
    primaryContainer = Color(0xFF13425F),
    onPrimaryContainer = Color(0xFFD6E8F4),
    secondary = Color(0xFF8FDBE2),
    onSecondary = Color(0xFF00363B),
    secondaryContainer = Color(0xFF0E4A52),
    onSecondaryContainer = Color(0xFFD3F1F4),
    tertiary = Color(0xFFE4C98A),
    onTertiary = Color(0xFF3D2B0B),
    tertiaryContainer = Color(0xFF5A4520),
    onTertiaryContainer = BrassSoft,
    background = Night,
    onBackground = Color(0xFFE6F1F5),
    surface = NightCard,
    onSurface = Color(0xFFE6F1F5),
    surfaceVariant = Color(0xFF1C3A48),
    onSurfaceVariant = Color(0xFFC5D6DE),
    surfaceContainerLowest = Night,
    surfaceContainerLow = Color(0xFF0C212B),
    surfaceContainer = NightCard,
    surfaceContainerHigh = Color(0xFF132E3A),
    surfaceContainerHighest = Color(0xFF173341),
    outline = Color(0xFF8AA0AB),
    error = Color(0xFFFFB4AB),
    errorContainer = Color(0xFF6B2420),
    onErrorContainer = Color(0xFFFFDAD6),
)

/** Cream page and soft dark brown-grey text, which many dyslexic readers find calmer than black on white. */
private val PaperBg = Color(0xFFF6EFDF)
private val PaperCard = Color(0xFFFBF6EA)
private val PaperInk = Color(0xFF2F2A24)

private val PaperColors = LightColors.copy(
    background = PaperBg,
    onBackground = PaperInk,
    surface = PaperCard,
    onSurface = PaperInk,
    surfaceVariant = Color(0xFFEBE1CA),
    onSurfaceVariant = Color(0xFF574E40),
    surfaceContainerLowest = Color(0xFFFDFAF2),
    surfaceContainerLow = Color(0xFFF9F3E5),
    surfaceContainer = Color(0xFFF7F0E0),
    surfaceContainerHigh = Color(0xFFFAF5E8),
    surfaceContainerHighest = PaperCard,
    outline = Color(0xFF9A8E78),
)

/** Night vision: black, deep red and soft red text, after the night mode of chart plotters. */
private val RedInk = Color(0xFFFF8F80)
private val RedColors = darkColorScheme(
    primary = Color(0xFFE53935),
    onPrimary = Color.Black,
    primaryContainer = Color(0xFF4A0A06),
    onPrimaryContainer = RedInk,
    secondary = Color(0xFFC62828),
    onSecondary = Color.Black,
    secondaryContainer = Color(0xFF3A0604),
    onSecondaryContainer = RedInk,
    tertiary = Color(0xFFFF6F5E),
    onTertiary = Color.Black,
    tertiaryContainer = Color(0xFF4A0A06),
    onTertiaryContainer = RedInk,
    background = Color.Black,
    onBackground = RedInk,
    surface = Color(0xFF1C0000),
    onSurface = RedInk,
    surfaceVariant = Color(0xFF2E0402),
    onSurfaceVariant = Color(0xFFE07468),
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF140000),
    surfaceContainer = Color(0xFF1C0000),
    surfaceContainerHigh = Color(0xFF240100),
    surfaceContainerHighest = Color(0xFF2E0402),
    outline = Color(0xFF8C2A22),
    error = Color(0xFFFF5449),
    onError = Color.Black,
    errorContainer = Color(0xFF5C0A06),
    onErrorContainer = RedInk,
)

private val NauticalShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

private val NauticalType = Typography().let { type ->
    type.copy(
        displayLarge = type.displayLarge.copy(fontWeight = FontWeight.SemiBold),
        headlineMedium = type.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
        titleLarge = type.titleLarge.copy(fontWeight = FontWeight.Medium),
        bodyLarge = type.bodyLarge.copy(lineHeight = 28.sp),
        bodyMedium = type.bodyMedium.copy(lineHeight = 24.sp),
    )
}

/** Navy bar used on every screen, in both light and dark. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun nauticalTopAppBarColors(): TopAppBarColors = TopAppBarDefaults.topAppBarColors(
    containerColor = BarNavy,
    scrolledContainerColor = BarNavy,
    titleContentColor = Color.White,
    navigationIconContentColor = Color.White,
    actionIconContentColor = Color.White,
)

@Composable
fun NauticleTheme(look: Look = LookState.current, content: @Composable () -> Unit) {
    val scheme = when (look) {
        Look.FOLLOW_PHONE -> if (isSystemInDarkTheme()) DarkColors else LightColors
        Look.DAY -> LightColors
        Look.NIGHT -> DarkColors
        Look.PAPER -> PaperColors
        Look.RED -> RedColors
    }
    MaterialTheme(
        colorScheme = scheme,
        shapes = NauticalShapes,
        typography = NauticalType,
        content = content,
    )
}
