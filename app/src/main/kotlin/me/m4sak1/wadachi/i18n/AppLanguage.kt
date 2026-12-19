package me.m4sak1.wadachi.i18n

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import java.util.Locale

/**
 * アプリの表示言語（docs/i18n.md）。日本語・英語・簡体字中国語・繁体字中国語の4つ。
 * Android 13 以上は OS のアプリごとの言語（LocaleManager）に任せる。OS の設定画面からも変えられ、OS が覚える。
 * Android 12 以下は自分で覚え、画面を作り直すときに当てる。
 */
object AppLanguage {
    /** 選べる言語。"" は端末の言語に合わせる。 */
    val tags = listOf("", "ja", "en", "zh-Hans", "zh-Hant")

    /** 選択肢の名前（その言語自身の書き方。どの言語で表示していても同じ）。 */
    fun nativeName(tag: String): String? = when (tag) {
        "ja" -> "日本語"
        "en" -> "English"
        "zh-Hans" -> "简体中文"
        "zh-Hant" -> "繁體中文"
        else -> null
    }

    private const val PREFS = "app_language"
    private const val KEY = "tag"

    /** いま選ばれている言語（"" なら端末に合わせる）。 */
    fun current(context: Context): String =
        if (Build.VERSION.SDK_INT >= 33) {
            val list = context.getSystemService(LocaleManager::class.java).applicationLocales
            if (list.isEmpty) "" else normalize(list[0])
        } else {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "") ?: ""
        }

    /** 言語を変える。Android 12 以下は [activity] を作り直す。 */
    fun set(context: Context, tag: String, activity: Activity?) {
        if (Build.VERSION.SDK_INT >= 33) {
            context.getSystemService(LocaleManager::class.java).applicationLocales =
                if (tag.isEmpty()) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(tag)
        } else {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, tag).apply()
            activity?.recreate()
        }
    }

    /** Android 12 以下で、覚えている言語を当てた Context を返す（attachBaseContext で使う）。 */
    fun wrap(base: Context): Context {
        if (Build.VERSION.SDK_INT >= 33) return base
        val tag = base.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "") ?: ""
        if (tag.isEmpty()) return base
        val locale = Locale.forLanguageTag(tag)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration).apply { setLocales(LocaleList(locale)) }
        return base.createConfigurationContext(config)
    }

    /** 端末やOSの言語を、4つのどれかにそろえる（zh-TW → zh-Hant など）。 */
    fun normalize(locale: Locale): String = when (locale.language) {
        "ja" -> "ja"
        "zh" -> when {
            locale.script == "Hant" -> "zh-Hant"
            locale.script == "Hans" -> "zh-Hans"
            locale.country in setOf("TW", "HK", "MO") -> "zh-Hant"
            else -> "zh-Hans"
        }
        "en" -> "en"
        else -> locale.toLanguageTag()
    }
}
