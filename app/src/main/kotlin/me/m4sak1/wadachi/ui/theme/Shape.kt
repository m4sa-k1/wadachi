package me.m4sak1.wadachi.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.dp

/** 形（デザインキャンバスの角丸に合わせる）。 */
val WadachiShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp), // つながった行の内側
    small = RoundedCornerShape(10.dp), // ボタングループの内側
    medium = RoundedCornerShape(16.dp), // 入力欄、統計カード
    large = RoundedCornerShape(20.dp), // つながった行の外側
    extraLarge = RoundedCornerShape(28.dp), // カード、シート
)

@Immutable
object WadachiExtraShapes {
    val pill = RoundedCornerShape(percent = 50)
    /** FAB（大きな角丸四角）。 */
    val fab = RoundedCornerShape(32.dp)
    /** ナビの端のボタン（外側は大きく、内側は小さく）。 */
    val navStart = RoundedCornerShape(topStart = 32.dp, bottomStart = 32.dp, topEnd = 12.dp, bottomEnd = 12.dp)
    val navMiddle = RoundedCornerShape(12.dp)
}
