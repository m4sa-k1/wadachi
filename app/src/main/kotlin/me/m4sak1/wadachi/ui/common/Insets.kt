package me.m4sak1.wadachi.ui.common

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** 状態バー（と切り欠き）の高さ。 */
@Composable
fun topInset(): Dp = WindowInsets.systemBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Top).asPaddingValues().calculateTopPadding()

/** ナビゲーションバーの高さ。 */
@Composable
fun bottomInset(): Dp = WindowInsets.systemBars.only(WindowInsetsSides.Bottom).asPaddingValues().calculateBottomPadding()

/**
 * 内容を状態バーとナビゲーションバーの下まで流すための余白。
 * 画面の root では上下の余白を付けず、スクロールする一覧の contentPadding に、バーの高さを足して使う。
 */
@Composable
fun barsPadding(start: Dp = 0.dp, top: Dp = 0.dp, end: Dp = 0.dp, bottom: Dp = 0.dp): PaddingValues =
    PaddingValues(start = start, end = end, top = top + topInset(), bottom = bottom + bottomInset())
