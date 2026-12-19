package me.m4sak1.wadachi.ui.settings

import me.m4sak1.wadachi.R
import androidx.compose.ui.res.stringResource
import me.m4sak1.wadachi.ui.common.barsPadding
import me.m4sak1.wadachi.ui.common.Sym

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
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
    @dagger.hilt.android.qualifiers.ApplicationContext private val app: android.content.Context,
) : ViewModel() {
    var message by mutableStateOf<String?>(null)
        private set

    fun today(): String = LocalDate.now(clock).toString()
    fun dismiss() { message = null }

    private fun run(done: String, block: suspend () -> String?) {
        viewModelScope.launch {
            message = try { block() ?: done } catch (e: BackupFormatException) {
                app.getString(when (e.reason) {
                    BackupFormatException.Reason.NOT_WADACHI -> R.string.bk_not_wadachi
                    BackupFormatException.Reason.TOO_NEW -> R.string.bk_too_new
                    BackupFormatException.Reason.UNREADABLE -> R.string.bk_unreadable
                })
            } catch (e: Exception) { app.getString(R.string.bk_failed) }
        }
    }

    fun exportJson(uri: android.net.Uri) = run(app.getString(R.string.bk_exported)) { manager.exportJson(uri); null }
    fun exportCsv(uri: android.net.Uri) = run(app.getString(R.string.bk_exported)) { manager.exportCsv(uri); null }
    fun import(uri: android.net.Uri) = run("") { app.getString(R.string.bk_imported, manager.importJson(uri)) }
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
        Row(Sym.FileDownload, stringResource(R.string.bk_export_all), stringResource(R.string.bk_export_all_sub)) { json.launch("wadachi-${vm.today()}.json") },
        Row(Sym.FileUpload, stringResource(R.string.bk_import), stringResource(R.string.bk_import_sub)) { confirmImport = true },
        Row(Sym.TableChart, stringResource(R.string.bk_csv), stringResource(R.string.bk_csv_sub)) { csv.launch("wadachi-sessions-${vm.today()}.csv") },
    )

    LazyColumn(
        modifier,
        contentPadding = barsPadding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item { ScreenHeader(stringResource(R.string.backup), "BACKUP", onBack) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                GroupTitle(stringResource(R.string.bk_manual))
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
                stringResource(R.string.bk_auto_note),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }

    if (confirmImport) AlertDialog(
        onDismissRequest = { confirmImport = false },
        title = { Text(stringResource(R.string.bk_import_q)) },
        text = { Text(stringResource(R.string.bk_import_desc)) },
        confirmButton = { TextButton({ confirmImport = false; open.launch(arrayOf("application/json", "*/*")) }) { Text(stringResource(R.string.pick_file)) } },
        dismissButton = { TextButton({ confirmImport = false }) { Text(stringResource(R.string.stop)) } },
    )
    vm.message?.let { m ->
        AlertDialog(onDismissRequest = vm::dismiss, text = { Text(m) }, confirmButton = { TextButton(vm::dismiss) { Text(stringResource(R.string.close)) } })
    }
}
