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
    // 決めていない色は M3 の既定（紫）になってしまうので、テラコッタから作った色でそろえる
    secondary = Color(0xFF77574C),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF5DED3),
    onSecondaryContainer = Color(0xFF2C160D),
    tertiary = Color(0xFF6C5D2F),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF5E1A7),
    onTertiaryContainer = Color(0xFF231B00),
    surfaceVariant = Color(0xFFEBE2D6),
    outlineVariant = Color(0xFFD8C2B6),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceBright = Color(0xFFFBF6EE),
    surfaceDim = Color(0xFFE2D9CE),
    inverseSurface = Color(0xFF362F2B),
    inverseOnSurface = Color(0xFFFBEEE9),
    inversePrimary = Color(0xFFFFB59C),
    surfaceTint = Color(0xFFA8330F),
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
    outline = Color(0xFFA08D84),
    secondary = Color(0xFFE7BDB0),
    onSecondary = Color(0xFF442A21),
    secondaryContainer = Color(0xFF5D4036),
    onSecondaryContainer = Color(0xFFFFDBCF),
    tertiary = Color(0xFFD8C58D),
    onTertiary = Color(0xFF3B2F05),
    tertiaryContainer = Color(0xFF534619),
    onTertiaryContainer = Color(0xFFF5E1A7),
    surfaceVariant = Color(0xFF3D332D),
    outlineVariant = Color(0xFF54463D),
    surfaceContainerLowest = Color(0xFF140E0B),
    surfaceBright = Color(0xFF423732),
    surfaceDim = Color(0xFF1A1310),
    inverseSurface = Color(0xFFEFE0D7),
    inverseOnSurface = Color(0xFF362F2B),
    inversePrimary = Color(0xFFA8330F),
    surfaceTint = Color(0xFFFFB59C),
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
    /** 画面の動きを減らす（[LocalReduceMotion]）。 */
    reduceMotion: Boolean = false,
    content: @Composable () -> Unit,
) {
    val resources = LocalContext.current.resources
    val chinese = androidx.compose.ui.platform.LocalConfiguration.current.locales[0].language == "zh"
    val fonts = remember(resources, chinese) { WadachiFonts(resources, chinese) }
    val typography = remember(fonts) { wadachiTypography(fonts) }
    val textStyles = remember(fonts) { wadachiTextStyles(fonts) }

    CompositionLocalProvider(LocalTextStyles provides textStyles, LocalReduceMotion provides reduceMotion) {
        MaterialExpressiveTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            // 動きを減らすときは、弾まない標準の動きにする
            motionScheme = if (reduceMotion) MotionScheme.standard() else MotionScheme.expressive(),
            shapes = WadachiShapes,
            typography = typography,
            content = content,
        )
    }
}
