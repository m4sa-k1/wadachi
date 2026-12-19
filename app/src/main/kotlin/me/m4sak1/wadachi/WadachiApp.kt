package me.m4sak1.wadachi

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class WadachiApp : Application() {
    @javax.inject.Inject lateinit var widgetUpdater: me.m4sak1.wadachi.widget.WidgetUpdater

    @javax.inject.Inject lateinit var updateChecker: me.m4sak1.wadachi.data.update.UpdateChecker

    override fun attachBaseContext(base: android.content.Context) {
        super.attachBaseContext(me.m4sak1.wadachi.i18n.AppLanguage.wrap(base))
    }

    override fun onCreate() {
        super.onCreate()
        widgetUpdater.start()
        updateChecker.checkOnLaunch()
    }
}
