package me.m4sak1.wadachi.ui

import me.m4sak1.wadachi.R
import androidx.compose.ui.res.stringResource
import me.m4sak1.wadachi.ui.common.Sym
import me.m4sak1.wadachi.ui.common.notice

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.togetherWith
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.blur.hazeBlur
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.clickable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import me.m4sak1.wadachi.domain.timer.TimerMode
import me.m4sak1.wadachi.ui.celebrate.CelebrationScreen
import me.m4sak1.wadachi.ui.home.HomeScreen
import me.m4sak1.wadachi.ui.log.LogScreen
import me.m4sak1.wadachi.ui.settings.BackupScreen
import me.m4sak1.wadachi.ui.settings.GoalScreen
import me.m4sak1.wadachi.ui.settings.LicensesScreen
import me.m4sak1.wadachi.ui.settings.PomodoroScreen
import me.m4sak1.wadachi.ui.settings.RemindersScreen
import me.m4sak1.wadachi.ui.settings.SettingsScreen
import me.m4sak1.wadachi.ui.start.StartSheet
import me.m4sak1.wadachi.ui.subjects.SubjectsScreen
import me.m4sak1.wadachi.ui.timer.TimerScreen
import me.m4sak1.wadachi.ui.trail.TrailScreen
import me.m4sak1.wadachi.ui.timer.TimerViewModel

private enum class Route(val depth: Int, val sub: Boolean = false) {
    LOADING(0), ONBOARD(0), CELEBRATION(0), TIMER(0), MAIN(0),
    SETTINGS(1, true), SUBJECTS(2, true), GOAL(2, true), POMODORO(2, true), REMINDERS(2, true), BACKUP(2, true), LICENSES(2, true),
}

/** 画面の入れ替え。深いほうへ進むときは右から入り、戻るときは右へ抜ける。それ以外は、ふわっと切り替える。 */
private fun routeTransition(from: Route, to: Route, reduce: Boolean = false): androidx.compose.animation.ContentTransform {
    // 動きを減らすときは、動かさずにふわっと替える
    if (reduce) return androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(150)) togetherWith androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(150))
    val dp = 36
    val slide = androidx.compose.animation.core.tween<androidx.compose.ui.unit.IntOffset>(320, easing = androidx.compose.animation.core.CubicBezierEasing(0.2f, 0f, 0f, 1f))
    val fade = androidx.compose.animation.core.tween<Float>(220)
    val fromSub = from.sub || from == Route.MAIN
    val toSub = to.sub || to == Route.MAIN
    return if (fromSub && toSub && from.depth != to.depth) {
        val forward = to.depth > from.depth
        val sign = if (forward) 1 else -1
        (androidx.compose.animation.slideInHorizontally(slide) { sign * dp * 3 } + androidx.compose.animation.fadeIn(fade)) togetherWith
            (androidx.compose.animation.slideOutHorizontally(slide) { -sign * dp * 3 } + androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(160)))
    } else {
        (androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(260, 60)) + androidx.compose.animation.scaleIn(androidx.compose.animation.core.tween(260, 60), 0.96f)) togetherWith
            androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(140))
    }
}

/** タブの切り替え。進む向きに合わせて、横にずれながら入れ替わる。 */
private fun tabTransition(from: Tab, to: Tab, reduce: Boolean = false): androidx.compose.animation.ContentTransform {
    if (reduce) return androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(150)) togetherWith androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(150))
    val sign = if (to.ordinal > from.ordinal) 1 else -1
    val slide = androidx.compose.animation.core.tween<androidx.compose.ui.unit.IntOffset>(300, easing = androidx.compose.animation.core.CubicBezierEasing(0.2f, 0f, 0f, 1f))
    return (androidx.compose.animation.slideInHorizontally(slide) { sign * it / 8 } + androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(240, 40))) togetherWith
        (androidx.compose.animation.slideOutHorizontally(slide) { -sign * it / 8 } + androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(140)))
}

private enum class SubScreen { NONE, SETTINGS, SUBJECTS, GOAL, POMODORO, REMINDERS, BACKUP, LICENSES }

private enum class Tab(val label: Int, val icon: ImageVector) {
    HOME(R.string.tab_home, Sym.Home),
    LOG(R.string.tab_log, Sym.History),
    TRAIL(R.string.tab_trail, Sym.DirectionsWalk),
}

/** 画面の入り口。下部のナビと FAB、計測開始シート、計測画面をつなぐ。 */
@Composable
fun WadachiRoot(openStart: Boolean = false, onOpenStartHandled: () -> Unit = {}, adjustSignal: Int = 0, openTimerSignal: Int = 0, vm: TimerViewModel = hiltViewModel()) {
    val timer by vm.timer.collectAsStateWithLifecycle()
    val msgRecorded = stringResource(R.string.n_recorded)
    val msgDiscarded = stringResource(R.string.n_discarded)
    val subjects by vm.subjects.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val todaySaved by vm.todaySavedSec.collectAsStateWithLifecycle()
    var tab by remember { mutableStateOf(Tab.HOME) }
    var showStart by remember { mutableStateOf(false) }
    var startSubject by remember { mutableStateOf<String?>(null) }
    var showTimer by remember { mutableStateOf(false) }
    var fabBounds by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
    var screen by remember { mutableStateOf(SubScreen.NONE) }
    var replay by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    val onboardingVm: me.m4sak1.wadachi.ui.onboarding.OnboardingViewModel = hiltViewModel()
    val onboardingDone by onboardingVm.done.collectAsStateWithLifecycle()
    val context = androidx.compose.ui.platform.LocalContext.current

    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    // リマインダーの「始める」から開いたとき
    LaunchedEffect(openStart) {
        if (openStart) { if (timer == null) { startSubject = null; showStart = true }; onOpenStartHandled() }
    }

    // 止め忘れの通知の「時刻を直す」から開いたとき、計測画面を出す
    LaunchedEffect(adjustSignal, timer != null) { if (adjustSignal > 0 && timer != null) showTimer = true }
    // 通知を押したときは、計測画面を開く
    LaunchedEffect(openTimerSignal, timer != null) { if (openTimerSignal > 0 && timer != null) showTimer = true }
    val rootSnackbar = remember { androidx.compose.material3.SnackbarHostState() }
    val rootScope = androidx.compose.runtime.rememberCoroutineScope()

    // 計測が終わったら、計測画面を閉じる
    LaunchedEffect(timer == null) { if (timer == null) showTimer = false }

    val celebrating by vm.celebration.pending.collectAsStateWithLifecycle()
    val reduce = me.m4sak1.wadachi.ui.theme.reduceMotion()
    val sideInsets = androidx.compose.foundation.layout.WindowInsets.safeDrawing.only(androidx.compose.foundation.layout.WindowInsetsSides.Horizontal)
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        val t = timer
        val cel = celebrating
        // 画面が入れ替わるあいだ、消えていく側が空にならないよう、最後の値を持っておく
        var lastTimer by remember { mutableStateOf(t) }
        if (t != null) lastTimer = t
        var lastCel by remember { mutableStateOf(cel) }
        if (cel != null) lastCel = cel
        val route = when {
            onboardingDone == null -> Route.LOADING
            onboardingDone == false || replay -> Route.ONBOARD
            cel != null -> Route.CELEBRATION
            screen != SubScreen.NONE && !(t != null && showTimer) -> Route.valueOf(screen.name)
            t != null && showTimer -> Route.TIMER
            else -> Route.MAIN
        }
        androidx.compose.animation.AnimatedContent(
            targetState = route,
            transitionSpec = { routeTransition(initialState, targetState, reduce) },
            label = "route",
        ) { r ->
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        if (r == Route.LOADING) {
            // 設定を読み込むまで、何も出さない
        } else if (r == Route.ONBOARD) {
            // 設定から見返しているときは、最初のページで戻ると設定に戻る（2ページ目以降は使い方の中で1つ前へ）
            androidx.activity.compose.BackHandler(enabled = r == route && replay) { replay = false }
            Box(Modifier.safeDrawingPadding()) {
                me.m4sak1.wadachi.ui.onboarding.OnboardingScreen(onFinished = { replay = false; screen = SubScreen.NONE })
            }
        } else if (r == Route.CELEBRATION) {
            val leave = {
                val replaying = (cel ?: lastCel)?.replay == true
                vm.celebration.dismiss()
                // 記録から見返したときは、記録の画面のまま
                if (!replaying) { tab = Tab.HOME; screen = SubScreen.NONE }
            }
            // 戻るは「ホームへ」と同じ（アプリは閉じない）
            androidx.activity.compose.BackHandler(enabled = r == route) { leave() }
            CelebrationScreen(
                c = (cel ?: lastCel)!!,
                onHome = leave,
                onContinue = { vm.celebration.dismiss(); startSubject = null; showStart = true },
            )
        } else if (r.sub) {
            androidx.activity.compose.BackHandler(enabled = r == route) {
                screen = if (screen == SubScreen.SETTINGS) SubScreen.NONE else SubScreen.SETTINGS
            }
            // 上下はバーの下まで内容を流す（各画面の一覧の contentPadding で避ける）。横だけ root で避ける
            Box(Modifier.windowInsetsPadding(sideInsets)) {
                when (r) {
                    Route.SETTINGS -> SettingsScreen(
                        onBack = { screen = SubScreen.NONE }, onSubjects = { screen = SubScreen.SUBJECTS },
                        onGoal = { screen = SubScreen.GOAL }, onPomodoro = { screen = SubScreen.POMODORO }, onReminders = { screen = SubScreen.REMINDERS }, onBackup = { screen = SubScreen.BACKUP }, onLicenses = { screen = SubScreen.LICENSES }, onOnboarding = { replay = true },
                    )
                    Route.GOAL -> GoalScreen(onBack = { screen = SubScreen.SETTINGS })
                    Route.REMINDERS -> RemindersScreen(onBack = { screen = SubScreen.SETTINGS })
                    Route.BACKUP -> BackupScreen(onBack = { screen = SubScreen.SETTINGS })
                    Route.LICENSES -> LicensesScreen(onBack = { screen = SubScreen.SETTINGS })
                    Route.POMODORO -> PomodoroScreen(onBack = { screen = SubScreen.SETTINGS })
                    else -> SubjectsScreen(onBack = { screen = SubScreen.SETTINGS })
                }
            }
        } else if (r == Route.TIMER) {
            Box(Modifier.safeDrawingPadding()) {
                TimerScreen(
                    timer = (t ?: lastTimer)!!, subjects = subjects, nowProvider = vm::now,
                    todaySavedSec = todaySaved,
                    onBack = { showTimer = false },
                    onTogglePause = vm::togglePause, onNextPhase = vm::nextPhase,
                    onFinish = { save, sid, memo, endAt ->
                        vm.finish(save, sid, memo, endAt)
                        rootScope.launch { rootSnackbar.notice(if (save) msgRecorded else msgDiscarded, if (save) Sym.Check else Sym.Delete) }
                    },
                    adjustSignal = adjustSignal,
                )
            }
        } else {
            val rail = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 600
            // 記録・軌跡のタブで戻ると、まずホームのタブに戻る。ホームで戻ったときだけアプリを閉じる
            androidx.activity.compose.BackHandler(enabled = r == route && tab != Tab.HOME) { tab = Tab.HOME }
            val fabClick = { if (t != null) showTimer = true else { startSubject = null; showStart = true } }
            Row(Modifier.fillMaxSize()) {
              if (rail) NavRail(
                tab = tab, onTab = { tab = it }, fabColor = Color(settings.fabColor),
                running = t != null, paused = t?.isPaused == true, onFab = fabClick,
                modifier = Modifier.safeDrawingPadding(), onFabBounds = { fabBounds = it },
              )
              Box(Modifier.weight(1f).fillMaxSize()) {
                val haze = dev.chrisbanes.haze.rememberHazeState()
                Box(Modifier.windowInsetsPadding(sideInsets).fillMaxSize().then(if (!rail) Modifier.hazeSource(haze) else Modifier)) {
                    androidx.compose.animation.AnimatedContent(
                        targetState = tab,
                        transitionSpec = { tabTransition(initialState, targetState, reduce) },
                        label = "tab",
                    ) { tb ->
                    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                    when (tb) {
                        Tab.HOME -> HomeScreen(
                            onStartWithSubject = { id ->
                                if (timer == null) { startSubject = id; showStart = true }
                            },
                            onOpenTimer = if (t != null) ({ showTimer = true }) else null,
                            onOpenSettings = { screen = SubScreen.SETTINGS },
                        )
                        Tab.LOG -> LogScreen(onStart = { if (timer == null) { startSubject = null; showStart = true } })
                        Tab.TRAIL -> TrailScreen()
                    }
                    }
                    }
                }
                if (!rail) BottomBlurBand(haze, Modifier.align(Alignment.BottomCenter))
                if (!rail) BottomBar(
                    tab = tab, onTab = { tab = it },
                    fabColor = Color(settings.fabColor),
                    running = t != null, paused = t?.isPaused == true,
                    onFab = fabClick,
                    modifier = Modifier.align(Alignment.BottomCenter), onFabBounds = { fabBounds = it },
                )
              }
            }
        }
        }
        }

        Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.BottomCenter) {
            // 下のナビ（FAB）に重ならない高さに出す
            val narrow = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 600
            me.m4sak1.wadachi.ui.common.NoticeHost(rootSnackbar, Modifier.padding(bottom = if (narrow) NoticeAboveBlur else 24.dp, start = 16.dp, end = 16.dp))
        }
        run {
            StartSheet(
                visible = showStart && timer == null, fabBounds = fabBounds, fabColor = Color(settings.fabColor),
                subjects = subjects, pomodoro = settings.pomodoro, initialSubjectId = startSubject,
                onDismiss = { showStart = false },
                onStart = { mode: TimerMode, sid, plan ->
                    showStart = false
                    if (Build.VERSION.SDK_INT >= 33 &&
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                        != android.content.pm.PackageManager.PERMISSION_GRANTED
                    ) notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    vm.start(mode, sid, plan)
                    showTimer = true
                },
            )
        }
    }
}

@Composable
private fun Placeholder(title: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(title, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** 広い画面の左のナビゲーションレール。上に FAB、その下にタブ（縦に並ぶつながったボタン）。 */
@Composable
private fun NavRail(
    tab: Tab, onTab: (Tab) -> Unit, fabColor: Color, running: Boolean, paused: Boolean,
    onFab: () -> Unit, modifier: Modifier = Modifier, onFabBounds: (androidx.compose.ui.geometry.Rect) -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    val fabCd = stringResource(if (!running) R.string.start_studying else R.string.open_timer)
    val fabOn = if (fabColor.luminance() > 0.55f) Color(0xFF1F1A16) else Color.White
    androidx.compose.foundation.layout.Column(
        modifier.fillMaxHeight().padding(horizontal = 16.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        val fabShape = RoundedCornerShape(28.dp)
        Box(
            Modifier.size(80.dp).onGloballyPositioned { onFabBounds(it.boundsInRoot()) }.shadow(6.dp, fabShape).clip(fabShape).background(fabColor).clickable(onClick = onFab)
                .semantics { contentDescription = fabCd },
            contentAlignment = Alignment.Center,
        ) { Icon(if (running) Sym.Timer else Sym.PlayArrow, null, Modifier.size(44.dp), tint = fabOn) }
        androidx.compose.foundation.layout.Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Tab.entries.forEachIndexed { i, t -> NavTabButton(t, i, Tab.entries.size, t == tab, vertical = true) { onTab(t) } }
        }
    }
}

@Composable
private fun BottomBar(
    tab: Tab, onTab: (Tab) -> Unit, fabColor: Color, running: Boolean, paused: Boolean,
    onFab: () -> Unit, modifier: Modifier = Modifier, onFabBounds: (androidx.compose.ui.geometry.Rect) -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    val fabCd = stringResource(if (!running) R.string.start_studying else R.string.open_timer)
    val fabOn = if (fabColor.luminance() > 0.55f) Color(0xFF1F1A16) else Color.White
    Row(
        modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.Bottom,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Tab.entries.forEachIndexed { i, t -> NavTabButton(t, i, Tab.entries.size, t == tab, vertical = false) { onTab(t) } }
        }
        val fabShape = RoundedCornerShape(32.dp)
        Box(
            Modifier.size(104.dp).onGloballyPositioned { onFabBounds(it.boundsInRoot()) }.shadow(6.dp, fabShape).clip(fabShape).background(fabColor).clickable(onClick = onFab)
                .semantics { contentDescription = fabCd },
            contentAlignment = Alignment.Center,
        ) {
            Icon(if (running) Sym.Timer else Sym.PlayArrow, null, Modifier.size(52.dp), tint = fabOn)
        }
    }
}

/**
 * 下のナビの後ろの帯（設計書 Main.dc.html の .pb）。高さ190dp で、下へ向かうほど強くぼかし、
 * その上に背景色を薄く重ねる（20% で透明 → 70% で半分 → 下端で 0.7）。
 */
/** お知らせを、下のぼかしの帯（190dp）に重ならないよう、その少し上に出す高さ。 */
val NoticeAboveBlur = 198.dp

@Composable
private fun BottomBlurBand(state: dev.chrisbanes.haze.HazeState, modifier: Modifier = Modifier) {
    val bg = MaterialTheme.colorScheme.background
    val style = remember(bg) {
        dev.chrisbanes.haze.blur.HazeBlurStyle {
            blurRadius(32.dp)
            noiseFactor(0f)
            backgroundColor(bg)
            progressive(dev.chrisbanes.haze.HazeProgressive.verticalGradient(startIntensity = 0f, endIntensity = 1f))
        }
    }
    Box(
        modifier.fillMaxWidth().height(190.dp)
            .hazeBlur(dev.chrisbanes.haze.HazeInput.Sources(state), style)
            .background(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    0.2f to bg.copy(alpha = 0f), 0.7f to bg.copy(alpha = 0.5f), 1f to bg.copy(alpha = 0.7f),
                ),
            ),
    )
}

private fun Color.luminance(): Float = 0.299f * red + 0.587f * green + 0.114f * blue

/**
 * ナビのタブ1つ分（つながったボタングループの一部）。両端の外側の角は丸く、内側の角は 12dp。
 * 選ぶと全部の角が丸くなって円になる。形と色はバネで滑らかに変わる。
 */
@Composable
private fun NavTabButton(t: Tab, index: Int, count: Int, on: Boolean, vertical: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val tabCd = stringResource(t.label)
    val sp = androidx.compose.animation.core.spring<androidx.compose.ui.unit.Dp>(0.65f, 420f)
    fun corner(outer: Boolean) = if (on || outer) 32.dp else 12.dp
    val first = index == 0
    val last = index == count - 1
    val c1 by androidx.compose.animation.core.animateDpAsState(corner(first), sp, label = "c1")     // 先頭側の1つ目の角
    val c2 by androidx.compose.animation.core.animateDpAsState(corner(first), sp, label = "c2")
    val c3 by androidx.compose.animation.core.animateDpAsState(corner(last), sp, label = "c3")
    val c4 by androidx.compose.animation.core.animateDpAsState(corner(last), sp, label = "c4")
    val shape = if (vertical) RoundedCornerShape(topStart = c1, topEnd = c2, bottomEnd = c3, bottomStart = c4)
    else RoundedCornerShape(topStart = c1, bottomStart = c2, topEnd = c3, bottomEnd = c4)
    val tween = androidx.compose.animation.core.tween<Color>(240)
    val bg by androidx.compose.animation.animateColorAsState(if (on) colors.primary else colors.primaryContainer, tween, label = "tabBg")
    val fg by androidx.compose.animation.animateColorAsState(if (on) colors.onPrimary else colors.onPrimaryContainer, tween, label = "tabFg")
    Box(
        Modifier.size(64.dp).shadow(2.dp, shape).clip(shape).background(bg)
            .clickable(onClick = onClick)
            .semantics { contentDescription = tabCd },
        contentAlignment = Alignment.Center,
    ) { Icon(t.icon, null, tint = fg) }
}
