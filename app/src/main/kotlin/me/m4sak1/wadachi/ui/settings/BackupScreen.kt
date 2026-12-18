package me.m4sak1.wadachi.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.launch
import me.m4sak1.wadachi.data.backup.BackupFormatException
import me.m4sak1.wadachi.data.backup.BackupManager
import me.m4sak1.wadachi.ui.common.GroupTitle
import me.m4sak1.wadachi.ui.common.ScreenHeader
import me.m4sak1.wadachi.ui.common.SettingRow
import me.m4sak1.wadachi.ui.common.groupShape

@HiltViewModel
class BackupViewModel @Inject constructor(
    private val manager: BackupManager,
    private val clock: Clock,
) : ViewModel() {
    var message by mutableStateOf<String?>(null)
        private set

    fun today(): String = LocalDate.now(clock).toString()
    fun dismiss() { message = null }

    private fun run(done: String, block: suspend () -> String?) {
        viewModelScope.launch {
            message = try { block() ?: done } catch (e: BackupFormatException) { e.message } catch (e: Exception) { "うまくいきませんでした" }
        }
    }

    fun exportJson(uri: android.net.Uri) = run("書き出しました") { manager.exportJson(uri); null }
    fun exportCsv(uri: android.net.Uri) = run("書き出しました") { manager.exportCsv(uri); null }
    fun import(uri: android.net.Uri) = run("") { "記録 ${manager.importJson(uri)} 件を読み込みました" }
}

/** バックアップ（docs/spec.md §3 F9）。 */
@Composable
fun BackupScreen(onBack: () -> Unit, modifier: Modifier = Modifier, vm: BackupViewModel = hiltViewModel()) {
    val json = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { it?.let(vm::exportJson) }
    val csv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { it?.let(vm::exportCsv) }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(vm::import) }
    var confirmImport by remember { mutableStateOf(false) }

    data class Row(val icon: androidx.compose.ui.graphics.vector.ImageVector, val title: String, val sub: String, val onClick: () -> Unit)
    val rows = listOf(
        Row(Icons.Rounded.FileDownload, "全データを書き出す", "記録・科目・目標・リマインダーを JSON で保存") { json.launch("wadachi-${vm.today()}.json") },
        Row(Icons.Rounded.FileUpload, "ファイルから読み込む", "書き出した JSON から戻す") { confirmImport = true },
        Row(Icons.Rounded.TableChart, "記録を CSV で書き出す", "表計算ソフトで見る用") { csv.launch("wadachi-sessions-${vm.today()}.csv") },
    )

    LazyColumn(
        modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item { ScreenHeader("バックアップ", "BACKUP", onBack) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                GroupTitle("手動")
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    rows.forEachIndexed { i, r ->
                        SettingRow(
                            shape = groupShape(i, rows.size),
                            icon = { Icon(r.icon, null, tint = MaterialTheme.colorScheme.onPrimaryContainer) },
                            title = r.title, subtitle = r.sub, onClick = r.onClick,
                        )
                    }
                }
            }
        }
        item {
            Text(
                "Android の自動バックアップ（Google ドライブ）にも、記録と設定が含まれます。機種変更のときは自動で戻ります。",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }

    if (confirmImport) AlertDialog(
        onDismissRequest = { confirmImport = false },
        title = { Text("読み込みますか？") },
        text = { Text("同じ記録は、ファイルの内容で上書きします。ほかの記録は消えません。") },
        confirmButton = { TextButton({ confirmImport = false; open.launch(arrayOf("application/json", "*/*")) }) { Text("ファイルを選ぶ") } },
        dismissButton = { TextButton({ confirmImport = false }) { Text("やめる") } },
    )
    vm.message?.let { m ->
        AlertDialog(onDismissRequest = vm::dismiss, text = { Text(m) }, confirmButton = { TextButton(vm::dismiss) { Text("閉じる") } })
    }
}
