package me.m4sak1.wadachi.data.update

import java.net.HttpURLConnection
import java.net.URL
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.m4sak1.wadachi.BuildConfig
import me.m4sak1.wadachi.data.settings.SettingsRepository
import org.json.JSONObject

data class LatestRelease(val version: String, val url: String)

/** バージョン名の比較と、GitHub の応答の読み取り。通信しないので単体テストできる。 */
object UpdateLogic {
    /** "v1.2.3" や "1.2.3-beta" を、数字の並びにする。読めなければ null。 */
    fun parse(version: String): List<Int>? {
        val core = version.trim().removePrefix("v").removePrefix("V").substringBefore('-').substringBefore('+')
        val parts = core.split('.').map { it.toIntOrNull() ?: return null }
        return parts.takeIf { it.isNotEmpty() }
    }

    /** ハイフンの後ろ（"0.1.0-11" の "11"）。無ければ null。 */
    private fun pre(version: String): List<String>? =
        version.trim().substringBefore('+').substringAfter('-', "").takeIf { it.isNotEmpty() }?.split('.')

    /**
     * [latest] が [current] より新しいか。SemVer と同じく、ハイフン付きはその版より前の試験版として扱う
     * （0.1.0-11 < 0.1.0 < 0.1.1）。
     */
    fun isNewer(latest: String, current: String): Boolean {
        val a = parse(latest) ?: return false
        val b = parse(current) ?: return false
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        val pa = pre(latest); val pb = pre(current)
        if (pa == null || pb == null) return pa == null && pb != null
        for (i in 0 until maxOf(pa.size, pb.size)) {
            val x = pa.getOrNull(i) ?: return false
            val y = pb.getOrNull(i) ?: return true
            val xn = x.toIntOrNull(); val yn = y.toIntOrNull()
            val c = when {
                xn != null && yn != null -> xn.compareTo(yn)
                xn != null -> -1
                yn != null -> 1
                else -> x.compareTo(y)
            }
            if (c != 0) return c > 0
        }
        return false
    }

    fun parseRelease(json: String): LatestRelease? = try {
        val o = JSONObject(json)
        if (o.optBoolean("draft") || o.optBoolean("prerelease")) null
        else LatestRelease(o.getString("tag_name"), o.getString("html_url"))
    } catch (_: Exception) { null }
}

/** 起動したとき（最大1日1回）に、GitHub の最新リリースを確かめる（docs/spec.md §9）。送るのは問い合わせだけで、記録は送らない。 */
@Singleton
class UpdateChecker @Inject constructor(
    private val settings: SettingsRepository,
    private val clock: Clock,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _available = MutableStateFlow<LatestRelease?>(null)
    val available: StateFlow<LatestRelease?> = _available

    fun checkOnLaunch() {
        scope.launch {
            val s = settings.settings.first()
            if (!s.updateCheckEnabled) return@launch
            if (clock.millis() - s.lastUpdateCheckAt < DAY_MS) return@launch
            val body = fetch() ?: return@launch
            settings.update { it.copy(lastUpdateCheckAt = clock.millis()) }
            UpdateLogic.parseRelease(body)
                ?.takeIf { UpdateLogic.isNewer(it.version, BuildConfig.VERSION_NAME) }
                ?.let { _available.value = it }
        }
    }

    private suspend fun fetch(): String? = withContext(Dispatchers.IO) {
        try {
            val c = URL(API).openConnection() as HttpURLConnection
            c.connectTimeout = 8_000
            c.readTimeout = 8_000
            c.setRequestProperty("Accept", "application/vnd.github+json")
            try {
                if (c.responseCode == 200) c.inputStream.bufferedReader().use { it.readText() } else null
            } finally { c.disconnect() }
        } catch (_: Exception) { null }
    }

    private companion object {
        const val API = "https://api.github.com/repos/m4sa-k1/wadachi/releases/latest"
        const val DAY_MS = 24L * 60 * 60 * 1000
    }
}
