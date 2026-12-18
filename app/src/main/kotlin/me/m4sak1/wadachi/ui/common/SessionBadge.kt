package me.m4sak1.wadachi.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import me.m4sak1.wadachi.data.db.SessionSource
import me.m4sak1.wadachi.ui.theme.SubjectColors

/** 記録の左の四角。科目の色の地に、記録のしかた（ポモドーロ・ストップウォッチ・手入力）のアイコンを載せる。 */
@Composable
fun SessionBadge(color: Color, source: SessionSource?) {
    val dark = isSystemInDarkTheme()
    Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(color), contentAlignment = Alignment.Center) {
        val icon = when (source) {
            SessionSource.POMODORO -> Sym.Timer
            SessionSource.STOPWATCH -> Sym.Schedule
            SessionSource.MANUAL -> Sym.Edit
            null -> null
        }
        if (icon != null) Icon(icon, null, Modifier.size(20.dp), tint = SubjectColors.onColor(dark))
    }
}
