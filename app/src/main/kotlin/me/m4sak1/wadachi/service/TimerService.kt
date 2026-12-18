package me.m4sak1.wadachi.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.ServiceCompat
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import me.m4sak1.wadachi.data.repo.SubjectRepository
import me.m4sak1.wadachi.data.settings.SettingsRepository

/** 計測を続けるフォアグラウンドサービス。通知を出し、段階の終わりや止め忘れの時刻に合わせて目を覚ます。 */
@AndroidEntryPoint
class TimerService : Service() {
    @Inject lateinit var controller: TimerController
    @Inject lateinit var settings: SettingsRepository
    @Inject lateinit var subjects: SubjectRepository

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var notifier: TimerNotifier
    private var names: Map<String, String> = emptyMap()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        notifier = TimerNotifier(this) { id -> id?.let(names::get) ?: "科目なし" }
        notifier.createChannels()

        // 通知が出るまでの間に落ちないよう、まず仮の通知を出す
        val t = controller.state.value
        if (t != null) startForegroundWith(t) else startBare()

        scope.launch { subjects.active.collectLatest { list -> names = list.associate { it.id to it.name } } }
        scope.launch {
            controller.state.collectLatest { st ->
                if (st == null) {
                    notifier.cancelAlerts()
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                    return@collectLatest
                }
                startForegroundWith(st)
                // 次に調べる時刻まで待って、tick する
                val limit = settings.settings.first().overrunCheckHours
                val next = listOfNotNull(st.phaseEndsAt(), st.overrunAt(limit)).minOrNull()
                if (next != null) {
                    delay((next - controller.now()).coerceAtLeast(0) + 50)
                    controller.tick()
                }
            }
        }
        scope.launch {
            controller.events.collect { e ->
                val s = settings.settings.first()
                when (e) {
                    is TimerEvent.PhaseChanged -> {
                        notifier.phaseChanged(e.timer, s.pomodoro.sound, s.vibration)
                        if (s.vibration) vibrate()
                    }
                    TimerEvent.Overrun -> notifier.overrun(s.overrunCheckHours)
                }
            }
        }
    }

    /** 計測がもうないときでも、起動から5秒以内に通知を出す決まりを守る。 */
    private fun startBare() {
        val n = androidx.core.app.NotificationCompat.Builder(this, TimerNotifier.CH_TIMER)
            .setSmallIcon(me.m4sak1.wadachi.R.drawable.ic_stat_wadachi).setContentTitle("wadachi").build()
        ServiceCompat.startForeground(this, TimerNotifier.ID_TIMER, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
    }

    private fun startForegroundWith(t: me.m4sak1.wadachi.domain.timer.ActiveTimer) {
        ServiceCompat.startForeground(
            this, TimerNotifier.ID_TIMER, notifier.timerNotification(t, controller.now()),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // 通知のボタン
        when (intent?.action) {
            TimerNotifier.ACTION_PAUSE -> scope.launch { controller.pause() }
            TimerNotifier.ACTION_RESUME -> scope.launch { controller.resume() }
            TimerNotifier.ACTION_NEXT -> scope.launch { notifier.cancelAlerts(); controller.nextPhase() }
            TimerNotifier.ACTION_KEEP -> notifier.cancelAlerts()
            TimerNotifier.ACTION_FINISH -> controller.finishFromNotification()
        }
        // 状態がなければ（保存もない）すぐ止める
        if (controller.state.value == null) {
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    private fun vibrate() {
        val v: Vibrator = getSystemService(VibratorManager::class.java).defaultVibrator
        v.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 200, 120, 200), -1))
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
