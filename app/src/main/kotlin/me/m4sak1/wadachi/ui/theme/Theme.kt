package me.m4sak1.wadachi.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

// 色は docs/spec.md §5 のとおり（ブランド色のみ。Material You は使わない）。
private val LightColors: ColorScheme = lightColorScheme(
    primary = Color(0xFFA8330F),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDBCF),
    onPrimaryContainer = Color(0xFF3B0900),
    background = Color(0xFFFBF6EE),
    onBackground = Color(0xFF1F1A16),
    surface = Color(0xFFFBF6EE),
    onSurface = Color(0xFF1F1A16),
    onSurfaceVariant = Color(0xFF54463D),
    outline = Color(0xFF85736A),
    surfaceContainerLow = Color(0xFFF6EFE6),
    surfaceContainer = Color(0xFFF1E9DF),
    surfaceContainerHigh = Color(0xFFEBE2D6),
    surfaceContainerHighest = Color(0xFFE4DACD),
)

private val DarkColors: ColorScheme = darkColorScheme(
    primary = Color(0xFFFFB59C),
    onPrimary = Color(0xFF561F0B),
    primaryContainer = Color(0xFF73290F),
    onPrimaryContainer = Color(0xFFFFDBCF),
    background = Color(0xFF1A1310),
    onBackground = Color(0xFFEFE0D7),
    surface = Color(0xFF1A1310),
    onSurface = Color(0xFFEFE0D7),
    onSurfaceVariant = Color(0xFFD8C2B7),
    surfaceContainerLow = Color(0xFF221A16),
    surfaceContainer = Color(0xFF271F1A),
    surfaceContainerHigh = Color(0xFF322924),
    surfaceContainerHighest = Color(0xFF3D332D),
)

private val LocalTextStyles = staticCompositionLocalOf<WadachiTextStyles> {
    error("WadachiTheme の中で使ってください")
}

/** `WadachiTheme.text.hero` のように、独自の文字スタイルを取り出す。 */
object WadachiTheme {
    val text: WadachiTextStyles
        @Composable @ReadOnlyComposable get() = LocalTextStyles.current
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun WadachiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val resources = LocalContext.current.resources
    val fonts = remember(resources) { WadachiFonts(resources) }
    val typography = remember(fonts) { wadachiTypography(fonts) }
    val textStyles = remember(fonts) { wadachiTextStyles(fonts) }

    CompositionLocalProvider(LocalTextStyles provides textStyles) {
        MaterialExpressiveTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            motionScheme = MotionScheme.expressive(),
            shapes = WadachiShapes,
            typography = typography,
            content = content,
        )
    }
}
