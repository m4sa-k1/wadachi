package me.m4sak1.wadachi.ui.settings

import me.m4sak1.wadachi.R
import androidx.compose.ui.res.stringResource
import androidx.compose.animation.togetherWith
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import me.m4sak1.wadachi.ui.common.barsPadding
import me.m4sak1.wadachi.ui.common.Sym

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.m4sak1.wadachi.ui.common.GroupTitle
import me.m4sak1.wadachi.ui.common.ScreenHeader
import me.m4sak1.wadachi.ui.common.groupShape
import me.m4sak1.wadachi.ui.theme.WadachiTheme

/** 1行分。[file] は assets/licenses/ の全文、[text] はビルドで集めた全文（どちらか）。 */
private class License(val name: String, val by: String, val kind: String, val file: String? = null, val text: String? = null)

private val appGroup = listOf(License("wadachi", "m4sak1", "Apache-2.0", "Apache-2.0.txt"))
/** ライブラリではないが、参考にしたキット（手で載せる）。 */
private val references = listOf(
    License("material-3-expressive-skill", "Dinoy Raj", "MIT", "MIT-material-3-expressive-skill.txt"),
)

/**
 * 使っているライブラリ。ビルドのたびに AboutLibraries のプラグインが依存関係から集めた
 * res/raw/aboutlibraries.json を読む（手で書き足す必要はない）。
 */
@android.annotation.SuppressLint("DiscouragedApi")
private fun loadLibraries(context: android.content.Context): List<License> =
    runCatching {
        val json = context.resources.openRawResource(
            context.resources.getIdentifier("aboutlibraries", "raw", context.packageName),
        ).bufferedReader().use { it.readText() }
        com.mikepenz.aboutlibraries.Libs.Builder().withJson(json).build().libraries
            .map { lib ->
                val lic = lib.licenses.firstOrNull()
                License(
                    name = lib.name,
                    by = lib.organization?.name ?: lib.developers.mapNotNull { it.name }.joinToString("、").ifBlank { lib.uniqueId.substringBefore(':') },
                    kind = lic?.spdxId ?: lic?.name ?: "—",
                    text = lic?.licenseContent ?: lic?.url ?: context.getString(R.string.lic_none),
                )
            }
            .sortedBy { it.name.lowercase() }
    }.getOrDefault(emptyList())

private val fonts = listOf(
    License("Google Sans Flex", "Google", "OFL-1.1", "OFL-GoogleSansFlex.txt"),
    License("Google Sans Code", "Google", "OFL-1.1", "OFL-GoogleSansCode.txt"),
    License("LINE Seed JP", "LY Corporation", "OFL-1.1", "OFL-LINESeedJP.txt"),
    License("Material Symbols", "Google", "Apache-2.0", "Apache-2.0.txt"),
)

/** 一覧の1行（見出しか、ライセンスの行）。 */
private sealed interface LicenseRow {
    data class Title(val text: String) : LicenseRow
    data class Item(val license: License, val index: Int, val count: Int) : LicenseRow
}

/**
 * オープンソースライセンス（docs/spec.md §5.3）。行を押すと全文を表示する。
 * 開いたときは行が上から順にふわっと現れ、全文へは右から入り、戻ると右へ抜ける（ほかの画面の移動と同じ動き）。
 */
@Composable
fun LicensesScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf<License?>(null) }
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val reduce = me.m4sak1.wadachi.ui.theme.reduceMotion()
    val libraries = remember { loadLibraries(context) }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    val appear = remember { androidx.compose.animation.core.Animatable(if (reduce) 1f else 0f) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        appear.animateTo(1f, androidx.compose.animation.core.tween(900, easing = androidx.compose.animation.core.LinearOutSlowInEasing))
    }
    BackHandler(open != null) { open = null }

    val tApp = stringResource(R.string.lic_app)
    val tLibs = stringResource(R.string.lic_libs, libraries.size)
    val tRefs = stringResource(R.string.lic_refs)
    val tFonts = stringResource(R.string.lic_fonts)
    val unreadable = stringResource(R.string.lic_unreadable)
    val rows = remember(libraries, tApp) {
        listOf(
            tApp to appGroup,
            tLibs to libraries,
            tRefs to references,
            tFonts to fonts,
        ).filter { it.second.isNotEmpty() }.flatMap { (title, list) ->
            listOf<LicenseRow>(LicenseRow.Title(title)) + list.mapIndexed { i, l -> LicenseRow.Item(l, i, list.size) }
        }
    }

    val slide = androidx.compose.animation.core.tween<androidx.compose.ui.unit.IntOffset>(320, easing = androidx.compose.animation.core.CubicBezierEasing(0.2f, 0f, 0f, 1f))
    androidx.compose.animation.AnimatedContent(
        targetState = open,
        modifier = modifier,
        transitionSpec = {
            val sign = if (targetState != null) 1 else -1
            (androidx.compose.animation.slideInHorizontally(slide) { sign * 108 } + androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(220))) togetherWith
                (androidx.compose.animation.slideOutHorizontally(slide) { -sign * 108 } + androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(160)))
        },
        label = "licenses",
    ) { current ->
        if (current != null) {
            val text = remember(current) {
                current.text ?: runCatching { context.assets.open("licenses/${current.file}").bufferedReader().use { it.readText() } }
                    .getOrDefault(unreadable)
            }
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = barsPadding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 48.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item { ScreenHeader(current.name, current.kind, { open = null }) }
                item {
                    Text(
                        text, style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, fontSize = 12.sp, lineHeight = 17.sp),
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth().clip(groupShape(0, 1)).background(colors.surfaceContainerLow).padding(16.dp),
                    )
                }
            }
        } else {
            LazyColumn(
                Modifier.fillMaxSize(),
                state = listState,
                contentPadding = barsPadding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 48.dp),
            ) {
                item { ScreenHeader(stringResource(R.string.licenses), "LICENSES", onBack) }
                rows.forEachIndexed { n, row ->
                    // 上から順に現れる（画面に入る最初の20行ほどだけ、少しずつ遅らせる）
                    val rise = Modifier.graphicsLayer {
                        val f = ((appear.value * 1.8f - minOf(n, 20) * 0.04f) / 0.5f).coerceIn(0f, 1f)
                        alpha = f
                        translationY = (1f - f) * 24.dp.toPx()
                    }
                    when (row) {
                        is LicenseRow.Title -> item(key = "t:${row.text}") {
                            Box(rise.padding(top = 20.dp, bottom = 8.dp)) { GroupTitle(row.text) }
                        }
                        is LicenseRow.Item -> item(key = "i:${row.license.name}:${row.license.by}:$n") {
                            LicenseLine(row, rise.padding(bottom = 2.dp)) { open = row.license }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LicenseLine(row: LicenseRow.Item, modifier: Modifier, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val r = row.license
    Row(
        modifier.fillMaxWidth().heightIn(min = 60.dp).clip(groupShape(row.index, row.count))
            .background(colors.surfaceContainerLow).clickable(onClick = onClick)
            .padding(start = 16.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(r.name, style = MaterialTheme.typography.titleMedium)
            Text(r.by, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
        val primary = r.kind == "MIT"
        Text(
            r.kind, style = WadachiTheme.text.eyebrow.copy(fontSize = 11.sp),
            color = if (primary) colors.onPrimaryContainer else colors.onSurface,
            modifier = Modifier.clip(CircleShape)
                .background(if (primary) colors.primaryContainer else colors.surfaceContainerHighest)
                .padding(horizontal = 10.dp, vertical = 4.dp),
        )
        Icon(Sym.ChevronRight, null, tint = colors.onSurfaceVariant)
    }
}
