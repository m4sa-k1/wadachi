package me.m4sak1.wadachi.ui

import me.m4sak1.wadachi.ui.common.Sym

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.size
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

private enum class SubScreen { NONE, SETTINGS, SUBJECTS, GOAL, POMODORO, REMINDERS, BACKUP, LICENSES }

private enum class Tab(val label: String, val icon: ImageVector) {
    HOME("ホーム", Sym.Home),
    LOG("記録", Sym.History),
    TRAIL("統計", Sym.DirectionsWalk),
}

/** 画面の入り口。下部のナビと FAB、計測開始シート、計測画面をつなぐ。 */
@Composable
fun WadachiRoot(openStart: Boolean = false, onOpenStartHandled: () -> Unit = {}, adjustSignal: Int = 0, vm: TimerViewModel = hiltViewModel()) {
    val timer by vm.timer.collectAsStateWithLifecycle()
    val subjects by vm.subjects.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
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

    // 計測が終わったら、計測画面を閉じる
    LaunchedEffect(timer == null) { if (timer == null) showTimer = false }

    val celebrating by vm.celebration.pending.collectAsStateWithLifecycle()
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        val t = timer
        val cel = celebrating
        if (onboardingDone == null) {
            // 設定を読み込むまで、何も出さない
        } else if (onboardingDone == false || replay) {
            Box(Modifier.safeDrawingPadding()) {
                me.m4sak1.wadachi.ui.onboarding.OnboardingScreen(onFinished = { replay = false; screen = SubScreen.NONE })
            }
        } else if (cel != null) {
            CelebrationScreen(
                c = cel,
                onHome = { vm.celebration.dismiss(); tab = Tab.HOME; screen = SubScreen.NONE },
                onContinue = { vm.celebration.dismiss(); startSubject = null; showStart = true },
            )
        } else if (screen != SubScreen.NONE && !(t != null && showTimer)) {
            androidx.activity.compose.BackHandler {
                screen = if (screen == SubScreen.SETTINGS) SubScreen.NONE else SubScreen.SETTINGS
            }
            Box(Modifier.safeDrawingPadding()) {
                when (screen) {
                    SubScreen.SETTINGS -> SettingsScreen(
                        onBack = { screen = SubScreen.NONE }, onSubjects = { screen = SubScreen.SUBJECTS },
                        onGoal = { screen = SubScreen.GOAL }, onPomodoro = { screen = SubScreen.POMODORO }, onReminders = { screen = SubScreen.REMINDERS }, onBackup = { screen = SubScreen.BACKUP }, onLicenses = { screen = SubScreen.LICENSES }, onOnboarding = { replay = true },
                    )
                    SubScreen.GOAL -> GoalScreen(onBack = { screen = SubScreen.SETTINGS })
                    SubScreen.REMINDERS -> RemindersScreen(onBack = { screen = SubScreen.SETTINGS })
                    SubScreen.BACKUP -> BackupScreen(onBack = { screen = SubScreen.SETTINGS })
                    SubScreen.LICENSES -> LicensesScreen(onBack = { screen = SubScreen.SETTINGS })
                    SubScreen.POMODORO -> PomodoroScreen(onBack = { screen = SubScreen.SETTINGS })
                    else -> SubjectsScreen(onBack = { screen = SubScreen.SETTINGS })
                }
            }
        } else if (t != null && showTimer) {
            Box(Modifier.safeDrawingPadding()) {
                TimerScreen(
                    timer = t, subjects = subjects, nowProvider = vm::now,
                    onBack = { showTimer = false },
                    onTogglePause = vm::togglePause, onNextPhase = vm::nextPhase,
                    onFinish = { save, sid, memo, endAt -> vm.finish(save, sid, memo, endAt) },
                    adjustSignal = adjustSignal,
                )
            }
        } else {
            val rail = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 600
            val fabClick = { if (t != null) vm.togglePause() else { startSubject = null; showStart = true } }
            Row(Modifier.fillMaxSize()) {
              if (rail) NavRail(
                tab = tab, onTab = { tab = it }, fabColor = Color(settings.fabColor),
                running = t != null, paused = t?.isPaused == true, onFab = fabClick,
                modifier = Modifier.safeDrawingPadding(), onFabBounds = { fabBounds = it },
              )
              Box(Modifier.weight(1f).fillMaxSize()) {
                Box(Modifier.safeDrawingPadding().fillMaxSize()) {
                    when (tab) {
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

        // FAB の形が、計測開始シートの形へ広がる（閉じるときは逆に、FAB へ縮む）
        val morph by androidx.compose.animation.core.animateFloatAsState(
            if (showStart && timer == null) 1f else 0f,
            androidx.compose.animation.core.tween(320, easing = androidx.compose.animation.core.CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)),
            label = "fabMorph",
        )
        val fb = fabBounds
        if (morph > 0.001f && fb != null) {
            val from = Color(settings.fabColor); val to = MaterialTheme.colorScheme.surfaceContainerLow
            androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                val top = size.height * 0.38f
                val l = androidx.compose.ui.util.lerp(fb.left, 0f, morph); val t = androidx.compose.ui.util.lerp(fb.top, top, morph)
                val r = androidx.compose.ui.util.lerp(fb.right, size.width, morph); val b = androidx.compose.ui.util.lerp(fb.bottom, size.height, morph)
                val rad = androidx.compose.ui.util.lerp(32.dp.toPx(), 28.dp.toPx(), morph)
                drawRoundRect(androidx.compose.ui.graphics.lerp(from, to, morph), androidx.compose.ui.geometry.Offset(l, t), androidx.compose.ui.geometry.Size(r - l, b - t), androidx.compose.ui.geometry.CornerRadius(rad))
            }
        }

        if (showStart && timer == null) {
            StartSheet(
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
    val fabOn = if (fabColor.luminance() > 0.55f) Color(0xFF1F1A16) else Color.White
    androidx.compose.foundation.layout.Column(
        modifier.fillMaxHeight().padding(horizontal = 16.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        val fabShape = RoundedCornerShape(28.dp)
        Box(
            Modifier.size(80.dp).onGloballyPositioned { onFabBounds(it.boundsInRoot()) }.shadow(6.dp, fabShape).clip(fabShape).background(fabColor).clickable(onClick = onFab)
                .semantics { contentDescription = if (!running) "勉強を始める" else if (paused) "再開" else "一時停止" },
            contentAlignment = Alignment.Center,
        ) { Icon(if (running && !paused) Sym.Pause else Sym.PlayArrow, null, Modifier.size(44.dp), tint = fabOn) }
        androidx.compose.foundation.layout.Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Tab.entries.forEachIndexed { i, t ->
                val on = t == tab
                val shape = when {
                    on -> RoundedCornerShape(999.dp)
                    i == Tab.entries.lastIndex -> RoundedCornerShape(12.dp, 12.dp, 32.dp, 32.dp)
                    else -> RoundedCornerShape(12.dp)
                }
                Box(
                    Modifier.size(64.dp).shadow(2.dp, shape).clip(shape)
                        .background(if (on) colors.primary else colors.primaryContainer)
                        .clickable { onTab(t) }
                        .semantics { contentDescription = t.label },
                    contentAlignment = Alignment.Center,
                ) { Icon(t.icon, null, tint = if (on) colors.onPrimary else colors.onPrimaryContainer) }
            }
        }
    }
}

@Composable
private fun BottomBar(
    tab: Tab, onTab: (Tab) -> Unit, fabColor: Color, running: Boolean, paused: Boolean,
    onFab: () -> Unit, modifier: Modifier = Modifier, onFabBounds: (androidx.compose.ui.geometry.Rect) -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    val fabOn = if (fabColor.luminance() > 0.55f) Color(0xFF1F1A16) else Color.White
    Row(
        modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.Bottom,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Tab.entries.forEachIndexed { i, t ->
                val on = t == tab
                val shape = when {
                    on -> RoundedCornerShape(999.dp)
                    i == Tab.entries.lastIndex -> RoundedCornerShape(12.dp, 32.dp, 32.dp, 12.dp)
                    else -> RoundedCornerShape(12.dp)
                }
                Box(
                    Modifier.size(64.dp).shadow(2.dp, shape).clip(shape)
                        .background(if (on) colors.primary else colors.primaryContainer)
                        .clickable { onTab(t) }
                        .semantics { contentDescription = t.label },
                    contentAlignment = Alignment.Center,
                ) { Icon(t.icon, null, tint = if (on) colors.onPrimary else colors.onPrimaryContainer) }
            }
        }
        val fabShape = RoundedCornerShape(32.dp)
        Box(
            Modifier.size(104.dp).onGloballyPositioned { onFabBounds(it.boundsInRoot()) }.shadow(6.dp, fabShape).clip(fabShape).background(fabColor).clickable(onClick = onFab)
                .semantics { contentDescription = if (!running) "勉強を始める" else if (paused) "再開" else "一時停止" },
            contentAlignment = Alignment.Center,
        ) {
            Icon(if (running && !paused) Sym.Pause else Sym.PlayArrow, null, Modifier.size(52.dp), tint = fabOn)
        }
    }
}

private fun Color.luminance(): Float = 0.299f * red + 0.587f * green + 0.114f * blue
