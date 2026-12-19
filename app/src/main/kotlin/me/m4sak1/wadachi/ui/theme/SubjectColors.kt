package me.m4sak1.wadachi.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/** 科目の色（プリセット18色。docs/spec.md §3 F4）。DB には key を保存する。 */
object SubjectColors {
    data class Preset(val key: String, @androidx.annotation.StringRes val name: Int, val light: Color)

    val presets: List<Preset> = listOf(
        Preset("terracotta", me.m4sak1.wadachi.R.string.color_terracotta, Color(0xFFA8330F)),
        Preset("orange", me.m4sak1.wadachi.R.string.color_orange, Color(0xFFC4541C)),
        Preset("ochre", me.m4sak1.wadachi.R.string.color_ochre, Color(0xFF9A6A00)),
        Preset("mustard", me.m4sak1.wadachi.R.string.color_mustard, Color(0xFF7D7418)),
        Preset("olive", me.m4sak1.wadachi.R.string.color_olive, Color(0xFF5F6B2D)),
        Preset("bamboo", me.m4sak1.wadachi.R.string.color_bamboo, Color(0xFF3F7A3A)),
        Preset("forest", me.m4sak1.wadachi.R.string.color_forest, Color(0xFF2E5E45)),
        Preset("teal", me.m4sak1.wadachi.R.string.color_teal, Color(0xFF2C6765)),
        Preset("sky", me.m4sak1.wadachi.R.string.color_sky, Color(0xFF2A7186)),
        Preset("indigo", me.m4sak1.wadachi.R.string.color_indigo, Color(0xFF2F5D86)),
        Preset("ultramarine", me.m4sak1.wadachi.R.string.color_ultramarine, Color(0xFF3D4F9A)),
        Preset("violet", me.m4sak1.wadachi.R.string.color_violet, Color(0xFF5B4A9A)),
        Preset("purple", me.m4sak1.wadachi.R.string.color_purple, Color(0xFF7A4E8F)),
        Preset("magenta", me.m4sak1.wadachi.R.string.color_magenta, Color(0xFF8F3F7F)),
        Preset("rose", me.m4sak1.wadachi.R.string.color_rose, Color(0xFFA3365F)),
        Preset("crimson", me.m4sak1.wadachi.R.string.color_crimson, Color(0xFF8C2F3A)),
        Preset("brown", me.m4sak1.wadachi.R.string.color_brown, Color(0xFF7B5544)),
        Preset("gray", me.m4sak1.wadachi.R.string.color_gray, Color(0xFF85736A)),
    )

    private val byKey = presets.associateBy { it.key }
    const val DEFAULT_KEY = "terracotta"

    /** 科目の色の上に載せる文字・印の色。ダークでは明るい色になるので、濃い色にする。 */
    fun onColor(dark: Boolean): Color = if (dark) Color(0xFF1A1310) else Color.White

    /** ダークでは白に4割寄せて明るくする。暗い背景（#1A1310）との対比は、18色すべてで 5.8 以上。 */
    fun color(key: String?, dark: Boolean): Color {
        val base = byKey[key]?.light ?: byKey.getValue("gray").light
        return if (dark) lerp(base, Color.White, 0.4f) else base
    }
}
