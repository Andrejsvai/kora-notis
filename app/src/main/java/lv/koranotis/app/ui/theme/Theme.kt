package lv.koranotis.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val Ink = Color(0xFF14212B)
private val ScoreCream = Color(0xFFF3EEE4)
private val Forest = Color(0xFF1B3A4B)
private val Copper = Color(0xFFC45C26)
private val SoftSlate = Color(0xFF5B6B76)

private val LightColors = lightColorScheme(
    primary = Forest,
    onPrimary = Color.White,
    secondary = Copper,
    onSecondary = Color.White,
    background = ScoreCream,
    onBackground = Ink,
    surface = Color(0xFFF8F4EC),
    onSurface = Ink,
    surfaceVariant = Color(0xFFE4DDD0),
    onSurfaceVariant = SoftSlate,
    outline = Color(0xFFB8B0A2),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8EB6C8),
    onPrimary = Ink,
    secondary = Color(0xFFE08A5B),
    onSecondary = Ink,
    background = Color(0xFF101820),
    onBackground = Color(0xFFF3EEE4),
    surface = Color(0xFF17212A),
    onSurface = Color(0xFFF3EEE4),
    surfaceVariant = Color(0xFF24313C),
    onSurfaceVariant = Color(0xFFB7C2CA),
)

private val AppTypography = androidx.compose.material3.Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 40.sp,
        lineHeight = 44.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
    ),
)

@Composable
fun KoraNotisTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AppTypography,
        content = content,
    )
}
