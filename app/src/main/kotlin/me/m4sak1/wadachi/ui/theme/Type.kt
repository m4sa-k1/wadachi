package me.m4sak1.wadachi.ui.theme

import android.content.res.Resources
import android.graphics.Typeface
import android.graphics.fonts.Font
import android.graphics.fonts.FontFamily as PlatformFontFamily
import android.graphics.fonts.FontStyle
import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.Font as ComposeFont
import androidx.compose.ui.unit.sp
import me.m4sak1.wadachi.R

/**
 * フォント（docs/spec.md §5.4）。
 * 数字と英字は Google Sans Flex、日本語は LINE Seed JP で描く。
 * Compose の FontFamily には字ごとの切り替えがないので、プラットフォームの Typeface の
 * 「代わりのフォント」の仕組み（Android 10 以上）で、Flex → LINE Seed JP の順にする。
 * 中国語（簡体字・繁体字）で表示するときは LINE Seed JP を使わず、Flex → 端末の中国語の書体
 * （Noto Sans CJK の SC / TC。表示言語に合わせて OS が選ぶ）にする。日本の字形で中国語を描かないため。
 */
@Immutable
class WadachiFonts(resources: Resources, private val chinese: Boolean = false) {

    private val japanese: PlatformFontFamily = PlatformFontFamily.Builder(
        Font.Builder(resources, R.font.line_seed_jp_regular).setWeight(400).build(),
    )
        .addFont(Font.Builder(resources, R.font.line_seed_jp_bold).setWeight(700).build())
        .addFont(Font.Builder(resources, R.font.line_seed_jp_extrabold).setWeight(800).build())
        .build()

    private val cache = HashMap<Int, FontFamily>()

    /** 太さ（100〜1000）ごとの、Flex → LINE Seed JP の書体。 */
    fun text(weight: Int): FontFamily = cache.getOrPut(weight) {
        val flex = Font.Builder(resources, R.font.google_sans_flex)
            .setFontVariationSettings("'wght' $weight")
            .setWeight(weight)
            .build()
        val builder = Typeface.CustomFallbackBuilder(PlatformFontFamily.Builder(flex).build())
        if (!chinese) builder.addCustomFallback(japanese)
        val typeface = builder
            .setSystemFallback("sans-serif")
            .setStyle(FontStyle(weight, FontStyle.FONT_SLANT_UPRIGHT))
            .build()
        FontFamily(typeface)
    }

    private val resources = resources

    /** 小さな英字ラベル用の等幅（Google Sans Code）。 */
    val mono: FontFamily = FontFamily(
        ComposeFont(
            R.font.google_sans_code,
            weight = FontWeight.Normal,
            variationSettings = FontVariation.Settings(FontVariation.weight(400)),
        ),
        ComposeFont(
            R.font.google_sans_code,
            weight = FontWeight.Medium,
            variationSettings = FontVariation.Settings(FontVariation.weight(500)),
        ),
    )
}

/** 時間の数字が1秒ごとに左右に揺れないよう、数字の幅をそろえる。 */
private const val TABULAR_NUMS = "tnum"

/** M3 の文字スタイルに入らない、wadachi 独自の文字スタイル。 */
@Immutable
class WadachiTextStyles(
    /** Home の「2h 30m」の数字（96sp、太さ 750）。 */
    val hero: TextStyle,
    /** 数字のあとの単位（`h`、`m`）。 */
    val heroUnit: TextStyle,
    /** 各タブの見出し（`TODAY`、`LOG`、`TRAIL`）。 */
    val screenTitle: TextStyle,
    /** カードの見出しの下の小さな英字ラベル（`THIS WEEK` など）。 */
    val eyebrow: TextStyle,
    /** 統計カードの数字（28sp）。 */
    val statNumber: TextStyle,
)

fun wadachiTypography(fonts: WadachiFonts): Typography {
    fun style(weight: Int, size: Int, line: Int, spacing: Double = 0.0) = TextStyle(
        fontFamily = fonts.text(weight),
        fontWeight = FontWeight(weight),
        fontSize = size.sp,
        lineHeight = line.sp,
        letterSpacing = spacing.sp,
        fontFeatureSettings = TABULAR_NUMS,
    )
    return Typography(
        displayLarge = style(750, 96, 96, -4.0),
        displayMedium = style(800, 48, 52, -1.0),
        displaySmall = style(800, 36, 44, -0.5),
        headlineLarge = style(800, 32, 40, -0.5),
        headlineMedium = style(800, 26, 34),
        headlineSmall = style(800, 22, 28),
        titleLarge = style(700, 20, 28),
        titleMedium = style(700, 16, 24),
        titleSmall = style(700, 14, 20),
        bodyLarge = style(400, 16, 24),
        bodyMedium = style(400, 14, 20),
        bodySmall = style(400, 12, 16),
        labelLarge = style(700, 14, 20),
        labelMedium = style(700, 12, 16),
        labelSmall = style(700, 11, 16),
    )
}

fun wadachiTextStyles(fonts: WadachiFonts): WadachiTextStyles = WadachiTextStyles(
    hero = TextStyle(
        fontFamily = fonts.text(750),
        fontWeight = FontWeight(750),
        fontSize = 96.sp,
        lineHeight = 96.sp,
        letterSpacing = (-4).sp,
        fontFeatureSettings = TABULAR_NUMS,
    ),
    heroUnit = TextStyle(
        fontFamily = fonts.text(600),
        fontWeight = FontWeight(600),
        fontSize = 32.sp,
        lineHeight = 32.sp,
    ),
    screenTitle = TextStyle(
        fontFamily = fonts.text(800),
        fontWeight = FontWeight.ExtraBold,
        fontSize = 32.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.5).sp,
    ),
    eyebrow = TextStyle(
        fontFamily = fonts.mono,
        fontSize = 10.sp,
        lineHeight = 14.sp,
        letterSpacing = 1.4.sp,
    ),
    statNumber = TextStyle(
        fontFamily = fonts.text(700),
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.5).sp,
        fontFeatureSettings = TABULAR_NUMS,
    ),
)
