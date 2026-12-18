package me.m4sak1.wadachi.ui.subjects

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Help
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import me.m4sak1.wadachi.data.db.SubjectEntity
import me.m4sak1.wadachi.ui.common.GroupTitle
import me.m4sak1.wadachi.ui.common.ScreenHeader
import me.m4sak1.wadachi.ui.common.SettingRow
import me.m4sak1.wadachi.ui.common.groupShape
import me.m4sak1.wadachi.ui.common.hmText
import me.m4sak1.wadachi.ui.theme.SubjectColors
import me.m4sak1.wadachi.ui.theme.WadachiTheme

private val suggestions = listOf("化学", "生物", "日本史", "世界史", "地理", "情報")

/** 科目の画面（docs/spec.md §4.3）。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubjectsScreen(onBack: () -> Unit, modifier: Modifier = Modifier, vm: SubjectsViewModel = hiltViewModel()) {
    val st by vm.state.collectAsStateWithLifecycle()
    val colors = MaterialTheme.colorScheme
    val dark = isSystemInDarkTheme()
    var editor by remember { mutableStateOf<SubjectEntity?>(null) }
    var adding by remember { mutableStateOf(false) }

    Box(modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item { ScreenHeader("科目", "SUBJECTS", onBack) }
            item {
                Text(
                    "上下の矢印で並べ替えられます。この順で、計測開始シートに並びます。",
                    style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GroupTitle("使っている科目")
                    if (st.active.isEmpty()) {
                        Text("まだ科目がありません", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant, modifier = Modifier.padding(horizontal = 4.dp))
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        st.active.forEachIndexed { i, r ->
                            SettingRow(
                                shape = groupShape(i, st.active.size),
                                icon = { SubjectInitial(r.subject, dark) },
                                title = r.subject.name,
                                subtitle = "今月 ${hmText(r.monthSec)} · 全体 ${hmText(r.totalSec)}",
                                onClick = { editor = r.subject },
                                trailing = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton({ vm.move(r.subject.id, -1) }, enabled = i > 0) { Icon(Icons.Rounded.KeyboardArrowUp, "上へ") }
                                        IconButton({ vm.move(r.subject.id, 1) }, enabled = i < st.active.lastIndex) { Icon(Icons.Rounded.KeyboardArrowDown, "下へ") }
                                        Icon(Icons.Rounded.ChevronRight, null, tint = colors.onSurfaceVariant)
                                    }
                                },
                            )
                        }
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GroupTitle("アーカイブ")
                    val n = st.archived.size + 1
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        st.archived.forEachIndexed { i, r ->
                            SettingRow(
                                shape = groupShape(i, n),
                                icon = { SubjectInitial(r.subject, dark) },
                                title = r.subject.name,
                                subtitle = "記録は残っています · 全体 ${hmText(r.totalSec)}",
                                trailing = {
                                    TextButton({ vm.archive(r.subject.id, false) }) { Icon(Icons.Rounded.Unarchive, null); Text("戻す", Modifier.padding(start = 6.dp)) }
                                },
                            )
                        }
                        SettingRow(
                            shape = groupShape(n - 1, n),
                            icon = { Icon(Icons.Rounded.Help, null, tint = colors.onSurfaceVariant) },
                            iconPrimary = false,
                            title = "未分類",
                            subtitle = "科目を選ばなかった記録。消したり名前を変えたりはできません",
                        )
                    }
                }
            }
        }
        Button(
            onClick = { adding = true },
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(16.dp).height(56.dp),
        ) { Icon(Icons.Rounded.Add, null); Text("科目を追加", Modifier.padding(start = 8.dp)) }
    }

    if (adding) SubjectEditorSheet(
        existing = null, usedColors = st.active.map { it.subject.colorKey }.toSet(),
        onDismiss = { adding = false },
        onSave = { name, key -> vm.add(name, key); adding = false },
    )
    editor?.let { s ->
        SubjectEditorSheet(
            existing = s, usedColors = emptySet(),
            onDismiss = { editor = null },
            onSave = { name, key -> vm.edit(s.id, name, key); editor = null },
            onArchive = { vm.archive(s.id, true); editor = null },
            onDelete = { vm.delete(s.id); editor = null },
        )
    }
}

@Composable
private fun SubjectInitial(s: SubjectEntity, dark: Boolean) {
    Box(
        Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(SubjectColors.color(s.colorKey, dark)),
        contentAlignment = Alignment.Center,
    ) { Text(s.name.take(1), style = MaterialTheme.typography.titleMedium, color = Color.White) }
}

/** 科目の追加・編集（下から出るシート）。色は18色、選ぶと丸から角丸に変わる。 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SubjectEditorSheet(
    existing: SubjectEntity?,
    usedColors: Set<String>,
    onDismiss: () -> Unit,
    onSave: (name: String, colorKey: String) -> Unit,
    onArchive: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val dark = isSystemInDarkTheme()
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var colorKey by remember {
        mutableStateOf(
            existing?.colorKey
                ?: SubjectColors.presets.firstOrNull { it.key !in usedColors }?.key
                ?: SubjectColors.DEFAULT_KEY,
        )
    }
    var confirmDelete by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surfaceContainerLow,
    ) {
        Column(
            Modifier.navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(if (existing == null) "科目を追加" else "科目の編集", style = MaterialTheme.typography.headlineSmall)
                    Text(if (existing == null) "ADD SUBJECT" else "EDIT SUBJECT", style = WadachiTheme.text.eyebrow, color = colors.onSurfaceVariant)
                }
                Row(
                    Modifier.height(40.dp).clip(CircleShape).background(colors.primaryContainer).padding(start = 14.dp, end = 16.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(SubjectColors.color(colorKey, dark)))
                    Text(name.ifBlank { "新しい科目" }, style = MaterialTheme.typography.titleSmall, color = colors.onPrimaryContainer)
                }
            }
            OutlinedTextField(
                name, { name = it }, label = { Text("名前") },
                placeholder = { Text("例: 化学") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            if (existing == null) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("よく使われる科目から選ぶこともできます", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        suggestions.forEach { s ->
                            Text(
                                s, style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.clip(CircleShape).background(colors.surfaceContainerHigh)
                                    .clickable { name = s }.padding(horizontal = 16.dp, vertical = 10.dp),
                            )
                        }
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                GroupTitle("色")
                FlowRow(
                    Modifier.fillMaxWidth().semantics { contentDescription = "色" },
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    maxItemsInEachRow = 6,
                ) {
                    SubjectColors.presets.forEach { p ->
                        val on = p.key == colorKey
                        Box(
                            Modifier.size(44.dp).clip(if (on) RoundedCornerShape(16.dp) else CircleShape)
                                .background(SubjectColors.color(p.key, dark))
                                .clickable { colorKey = p.key }
                                .semantics { contentDescription = p.name },
                            contentAlignment = Alignment.Center,
                        ) { if (on) Icon(Icons.Rounded.Check, null, tint = Color.White) }
                    }
                }
            }
            if (existing != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton({ onArchive?.invoke() }) { Icon(Icons.Rounded.Archive, null); Text("アーカイブ", Modifier.padding(start = 6.dp)) }
                    TextButton({ confirmDelete = true }) { Icon(Icons.Rounded.Delete, null); Text("削除", Modifier.padding(start = 6.dp)) }
                }
            }
            Button(
                onClick = { onSave(name.trim(), colorKey) },
                enabled = name.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(56.dp),
            ) { Text(if (existing == null) "追加する" else "保存する") }
        }
    }
    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("この科目を削除しますか？") },
        text = { Text("記録は消えません。「未分類」になります。") },
        confirmButton = { TextButton({ confirmDelete = false; onDelete?.invoke() }) { Text("削除する") } },
        dismissButton = { TextButton({ confirmDelete = false }) { Text("やめる") } },
    )
}
