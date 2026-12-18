package me.m4sak1.wadachi

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        timer.resumeServiceIfNeeded()
        setContent {
            val settings by settingsRepo.settings.collectAsState(initial = AppSettings())
            val dark = when (settings.darkMode) {
                DarkMode.AUTO -> isSystemInDarkTheme()
                DarkMode.LIGHT -> false
                DarkMode.DARK -> true
            }
            WadachiTheme(darkTheme = dark) {
                WadachiRoot()
            }
        }
    }
}
