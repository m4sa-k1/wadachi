package me.m4sak1.wadachi.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/** 科目の色（プリセット18色。docs/spec.md §3 F4）。DB には key を保存する。 */
object SubjectColors {
    data class Preset(val key: String, val name: String, val light: Color)

    val presets: List<Preset> = listOf(
        Preset("terracotta", "テラコッタ", Color(0xFFA8330F)),
        Preset("orange", "オレンジ", Color(0xFFC4541C)),
        Preset("ochre", "黄土", Color(0xFF9A6A00)),
        Preset("mustard", "からし", Color(0xFF7D7418)),
        Preset("olive", "オリーブ", Color(0xFF5F6B2D)),
        Preset("bamboo", "若竹", Color(0xFF3F7A3A)),
        Preset("forest", "深緑", Color(0xFF2E5E45)),
        Preset("teal", "青緑", Color(0xFF2C6765)),
        Preset("sky", "水色", Color(0xFF2A7186)),
        Preset("indigo", "藍", Color(0xFF2F5D86)),
        Preset("ultramarine", "群青", Color(0xFF3D4F9A)),
        Preset("violet", "すみれ", Color(0xFF5B4A9A)),
        Preset("purple", "紫", Color(0xFF7A4E8F)),
        Preset("magenta", "赤紫", Color(0xFF8F3F7F)),
        Preset("rose", "ローズ", Color(0xFFA3365F)),
        Preset("crimson", "えんじ", Color(0xFF8C2F3A)),
        Preset("brown", "こげ茶", Color(0xFF7B5544)),
        Preset("gray", "灰", Color(0xFF85736A)),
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
