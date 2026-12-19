package me.m4sak1.wadachi

import me.m4sak1.wadachi.ui.theme.systemReducesMotion
import android.os.Bundle
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.flow.MutableStateFlow
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import me.m4sak1.wadachi.data.settings.AppSettings
import me.m4sak1.wadachi.data.settings.DarkMode
import me.m4sak1.wadachi.data.settings.SettingsRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import me.m4sak1.wadachi.service.TimerController
import me.m4sak1.wadachi.ui.WadachiRoot
import me.m4sak1.wadachi.ui.theme.WadachiTheme

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var timer: TimerController
    @Inject lateinit var settingsRepo: SettingsRepository

    private var openStart by mutableStateOf(false)
    private var adjustSignal by mutableStateOf(0)
    private var openTimerSignal by mutableStateOf(0)

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(me.m4sak1.wadachi.reminder.ReminderReceiver.EXTRA_OPEN_START, false)) openStart = true
        if (intent.getBooleanExtra(me.m4sak1.wadachi.service.TimerNotifier.EXTRA_ADJUST_END, false)) adjustSignal++
        if (intent.getBooleanExtra(me.m4sak1.wadachi.service.TimerNotifier.EXTRA_OPEN_TIMER, false)) openTimerSignal++
    }

    private val settingsLoaded = MutableStateFlow(false)

    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(me.m4sak1.wadachi.i18n.AppLanguage.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // 設定を読み込むまで、OS の起動画面を出したままにする
        installSplashScreen().setKeepOnScreenCondition { !settingsLoaded.value }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        timer.resumeServiceIfNeeded()
        if (intent?.getBooleanExtra(me.m4sak1.wadachi.reminder.ReminderReceiver.EXTRA_OPEN_START, false) == true) openStart = true
        if (intent?.getBooleanExtra(me.m4sak1.wadachi.service.TimerNotifier.EXTRA_ADJUST_END, false) == true) adjustSignal++
        if (intent?.getBooleanExtra(me.m4sak1.wadachi.service.TimerNotifier.EXTRA_OPEN_TIMER, false) == true) openTimerSignal++
        setContent {
            val settings by settingsRepo.settings.collectAsState(initial = AppSettings())
            val loaded by settingsRepo.settings.let { f -> androidx.compose.runtime.produceState(false) { f.collect { value = true; settingsLoaded.value = true } } }
            var splashDone by rememberSaveable { mutableStateOf(false) }
            val dark = when (settings.darkMode) {
                DarkMode.AUTO -> isSystemInDarkTheme()
                DarkMode.LIGHT -> false
                DarkMode.DARK -> true
            }
            // 画面の動きを減らす。選んでいなければ、端末の「アニメーションを削除」に合わせる
            val ctx = androidx.compose.ui.platform.LocalContext.current
            val reduce = settings.reduceMotion ?: androidx.compose.runtime.remember(ctx) { ctx.systemReducesMotion() }
            WadachiTheme(darkTheme = dark, reduceMotion = reduce) {
                WadachiRoot(openStart = openStart, onOpenStartHandled = { openStart = false }, adjustSignal = adjustSignal, openTimerSignal = openTimerSignal)
                if (loaded && !splashDone) {
                    if (settings.splash) me.m4sak1.wadachi.ui.splash.SplashOverlay(onFinished = { splashDone = true })
                    else androidx.compose.runtime.LaunchedEffect(Unit) { splashDone = true }
                }
            }
        }
    }
}
