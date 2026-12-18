package me.m4sak1.wadachi.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

/** 画面の入り口。ナビゲーションと各画面はここから足していく（docs/progress.md の「4. 画面」）。 */
@Composable
fun WadachiRoot() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = "wadachi", style = MaterialTheme.typography.displayMedium)
    }
}
