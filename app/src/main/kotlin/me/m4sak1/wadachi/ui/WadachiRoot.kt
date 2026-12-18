package me.m4sak1.wadachi.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import me.m4sak1.wadachi.ui.theme.WadachiTheme

/**
 * 画面の入り口。ナビゲーションと各画面はここから足していく（docs/progress.md の「4. 画面」）。
 * いまは、フォントとテーマの確認用に文字の見本を出している。
 */
@Composable
fun WadachiRoot() {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.safeDrawingPadding().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("12/18 FRI", style = WadachiTheme.text.eyebrow, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("TODAY", style = WadachiTheme.text.screenTitle)
            Row(verticalAlignment = Alignment.Bottom) {
                Text("2", style = WadachiTheme.text.hero)
                Text("h", style = WadachiTheme.text.heroUnit, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("30", style = WadachiTheme.text.hero)
                Text("m", style = WadachiTheme.text.heroUnit, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("今週の轍", style = MaterialTheme.typography.titleLarge)
            Text("毎日の勉強が、轍のように積み重なっていきます。", style = MaterialTheme.typography.bodyMedium)
        }
    }
}
