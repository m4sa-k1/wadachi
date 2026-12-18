package me.m4sak1.wadachi

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import me.m4sak1.wadachi.service.TimerController
import me.m4sak1.wadachi.ui.WadachiRoot
import me.m4sak1.wadachi.ui.theme.WadachiTheme

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var timer: TimerController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        timer.resumeServiceIfNeeded()
        setContent {
            WadachiTheme {
                WadachiRoot()
            }
        }
    }
}
