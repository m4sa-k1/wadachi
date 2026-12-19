package me.m4sak1.wadachi.ui.subjects

import me.m4sak1.wadachi.R
import androidx.compose.ui.res.stringResource
import me.m4sak1.wadachi.ui.common.barsPadding
import me.m4sak1.wadachi.ui.common.Sym

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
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

private val suggestions = listOf(R.string.subj_chemistry, R.string.subj_biology, R.string.subj_jp_history, R.string.subj_world_history, R.string.subj_geography, R.string.subj_it)

/** 科目の画面（docs/spec.md §4.3）。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubjectsScreen(onBack: () -> Unit, modifier: Modifier = Modifier, vm: SubjectsViewModel = hiltViewModel()) {
    val st by vm.state.collectAsStateWithLifecycle()
    val upLabel = stringResource(R.string.move_up)
    val downLabel = stringResource(R.string.move_down)
    val colors = MaterialTheme.colorScheme
    val dark = isSystemInDarkTheme()
    var editor by remember { mutableStateOf<SubjectEntity?>(null) }
    var adding by remember { mutableStateOf(false) }

    Box(modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = barsPadding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item { ScreenHeader(stringResource(R.string.subjects), "SUBJECTS", onBack) }
            item {
                Text(
                    stringResource(R.string.subj_reorder_hint),
                    style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GroupTitle(stringResource(R.string.subj_active))
                    if (st.active.isEmpty()) {
                        Text(stringResource(R.string.subj_none), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant, modifier = Modifier.padding(horizontal = 4.dp))
                    }
                    var local by remember(st.active) { mutableStateOf(st.active) }
                    var dragId by remember { mutableStateOf<String?>(null) }
                    var dragDy by remember { mutableFloatStateOf(0f) }
                    var rowPx by remember { mutableFloatStateOf(0f) }
                    val gapPx = with(androidx.compose.ui.platform.LocalDensity.current) { 2.dp.toPx() }
                    // 並べ替えで押しのけられた行と、離した行は、元の場所からなめらかに動く
                    val scope = androidx.compose.runtime.rememberCoroutineScope()
                    val shifts = remember { mutableMapOf<String, androidx.compose.animation.core.Animatable<Float, androidx.compose.animation.core.AnimationVector1D>>() }
                    fun shiftOf(id: String) = shifts.getOrPut(id) { androidx.compose.animation.core.Animatable(0f) }
                    val settle = androidx.compose.animation.core.spring<Float>(dampingRatio = 0.85f, stiffness = 600f)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        local.forEachIndexed { i, r ->
                            androidx.compose.runtime.key(r.subject.id) {
                                val dragging = dragId == r.subject.id
                                // 持ち上げた行は、角をすべて丸くして、その形のまま影を落とす
                                val rowShape = if (dragging) RoundedCornerShape(20.dp) else groupShape(i, local.size)
                                SettingRow(
                                    shape = rowShape,
                                    modifier = Modifier
                                        .onGloballyPositioned { if (rowPx == 0f) rowPx = it.size.height.toFloat() }
                                        .zIndex(if (dragging) 1f else 0f)
                                        .graphicsLayer {
                                            translationY = if (dragging) dragDy else shiftOf(r.subject.id).value
                                            shadowElevation = if (dragging) 8.dp.toPx() else 0f
                                            shape = rowShape
                                            clip = false
                                            val lift = if (dragging) 1.02f else 1f
                                            scaleX = lift; scaleY = lift
                                        }
                                        .semantics {
                                            customActions = listOf(
                                                CustomAccessibilityAction(upLabel) { vm.move(r.subject.id, -1); true },
                                                CustomAccessibilityAction(downLabel) { vm.move(r.subject.id, 1); true },
                                            )
                                        },
                                    icon = { SubjectInitial(r.subject, dark) },
                                    title = r.subject.name,
                                    subtitle = stringResource(R.string.subj_stats, hmText(r.monthSec), hmText(r.totalSec)),
                                    onClick = { editor = r.subject },
                                    trailing = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                Sym.DragHandle, stringResource(R.string.drag_reorder), tint = colors.onSurfaceVariant,
                                                modifier = Modifier.size(40.dp).padding(8.dp).pointerInput(r.subject.id) {
                                                    detectDragGesturesAfterLongPress(
                                                        onDragStart = { dragId = r.subject.id; dragDy = 0f },
                                                        onDrag = { change, d ->
                                                            change.consume()
                                                            dragDy += d.y
                                                            val step = rowPx + gapPx
                                                            val idx = local.indexOfFirst { it.subject.id == r.subject.id }
                                                            if (step > 0f && idx >= 0) {
                                                                val target = (idx + (dragDy / step).roundToInt()).coerceIn(0, local.lastIndex)
                                                                if (target != idx) {
                                                                    // 押しのけられる行: 元の位置から始めて、新しい位置へ動かす
                                                                    val dir = if (target > idx) 1 else -1
                                                                    val moved = if (dir > 0) local.subList(idx + 1, target + 1) else local.subList(target, idx)
                                                                    moved.map { it.subject.id }.forEach { id ->
                                                                        val a = shiftOf(id)
                                                                        scope.launch { a.snapTo(a.value + dir * step); a.animateTo(0f, settle) }
                                                                    }
                                                                    local = local.toMutableList().also { it.add(target, it.removeAt(idx)) }
                                                                    dragDy -= (target - idx) * step
                                                                }
                                                            }
                                                        },
                                                        onDragEnd = {
                                                            // 離した行は、指の位置から並びの位置へ吸い付く
                                                            val id = r.subject.id; val from = dragDy
                                                            val a = shiftOf(id)
                                                            scope.launch { a.snapTo(from); dragId = null; dragDy = 0f; a.animateTo(0f, settle) }
                                                            vm.reorder(local.map { it.subject.id })
                                                        },
                                                        onDragCancel = { dragId = null; dragDy = 0f; local = st.active },
                                                    )
                                                },
                                            )
                                            Icon(Sym.ChevronRight, null, tint = colors.onSurfaceVariant)
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GroupTitle(stringResource(R.string.archive))
                    val n = st.archived.size + 1
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        st.archived.forEachIndexed { i, r ->
                            SettingRow(
                                shape = groupShape(i, n),
                                icon = { SubjectInitial(r.subject, dark) },
                                title = r.subject.name,
                                subtitle = stringResource(R.string.subj_archived_stats, hmText(r.totalSec)),
                                trailing = {
                                    TextButton({ vm.archive(r.subject.id, false) }) { Icon(Sym.Unarchive, null); Text(stringResource(R.string.restore), Modifier.padding(start = 6.dp)) }
                                },
                            )
                        }
                        SettingRow(
                            shape = groupShape(n - 1, n),
                            icon = { Icon(Sym.Help, null, tint = colors.onSurfaceVariant) },
                            iconPrimary = false,
                            title = stringResource(R.string.uncategorized),
                            subtitle = stringResource(R.string.subj_uncat_desc),
                        )
                    }
                }
            }
        }
        Button(
            onClick = { adding = true },
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(16.dp).height(56.dp),
        ) { Icon(Sym.Add, null); Text(stringResource(R.string.add_subject), Modifier.padding(start = 8.dp)) }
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
    ) { Text(s.name.take(1), style = MaterialTheme.typography.titleMedium, color = SubjectColors.onColor(dark)) }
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
    val colorCd = stringResource(R.string.color)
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
                    Text(stringResource(if (existing == null) R.string.add_subject else R.string.edit_subject), style = MaterialTheme.typography.headlineSmall)
                    Text(if (existing == null) "ADD SUBJECT" else "EDIT SUBJECT", style = WadachiTheme.text.eyebrow, color = colors.onSurfaceVariant)
                }
                Row(
                    Modifier.height(40.dp).clip(CircleShape).background(colors.primaryContainer).padding(start = 14.dp, end = 16.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(SubjectColors.color(colorKey, dark)))
                    Text(name.ifBlank { stringResource(R.string.new_subject) }, style = MaterialTheme.typography.titleSmall, color = colors.onPrimaryContainer)
                }
            }
            OutlinedTextField(
                name, { name = it }, label = { Text(stringResource(R.string.name)) },
                placeholder = { Text(stringResource(R.string.subj_name_hint)) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            if (existing == null) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.subj_suggest), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        suggestions.forEach { sr ->
                            val s = stringResource(sr)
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
                GroupTitle(stringResource(R.string.color))
                FlowRow(
                    Modifier.fillMaxWidth().semantics { contentDescription = colorCd },
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    maxItemsInEachRow = 6,
                ) {
                    SubjectColors.presets.forEach { p ->
                        val on = p.key == colorKey
                        val pName = stringResource(p.name)
                        Box(
                            Modifier.size(44.dp).clip(if (on) RoundedCornerShape(16.dp) else CircleShape)
                                .background(SubjectColors.color(p.key, dark))
                                .clickable { colorKey = p.key }
                                .semantics { contentDescription = pName },
                            contentAlignment = Alignment.Center,
                        ) { if (on) Icon(Sym.Check, null, tint = SubjectColors.onColor(dark)) }
                    }
                }
            }
            if (existing != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton({ onArchive?.invoke() }) { Icon(Sym.Archive, null); Text(stringResource(R.string.archive), Modifier.padding(start = 6.dp)) }
                    TextButton({ confirmDelete = true }) { Icon(Sym.Delete, null); Text(stringResource(R.string.delete_short), Modifier.padding(start = 6.dp)) }
                }
            }
            Button(
                onClick = { onSave(name.trim(), colorKey) },
                enabled = name.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(56.dp),
            ) { Text(stringResource(if (existing == null) R.string.add else R.string.save)) }
        }
    }
    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text(stringResource(R.string.subj_delete_q)) },
        text = { Text(stringResource(R.string.subj_delete_desc)) },
        confirmButton = { TextButton({ confirmDelete = false; onDelete?.invoke() }) { Text(stringResource(R.string.delete)) } },
        dismissButton = { TextButton({ confirmDelete = false }) { Text(stringResource(R.string.stop)) } },
    )
}
