package me.m4sak1.wadachi.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Singleton
import me.m4sak1.wadachi.data.db.BackupDao
import me.m4sak1.wadachi.data.db.GoalDao
import me.m4sak1.wadachi.data.db.ReminderDao
import me.m4sak1.wadachi.data.db.SessionDao
import me.m4sak1.wadachi.data.db.SubjectDao
import me.m4sak1.wadachi.data.db.WadachiDatabase

@Module
@InstallIn(SingletonComponent::class)
object DataModule {
    @Provides @Singleton
    fun database(@ApplicationContext context: Context): WadachiDatabase =
        Room.databaseBuilder(context, WadachiDatabase::class.java, "wadachi.db")
            .addMigrations(me.m4sak1.wadachi.data.db.MIGRATION_1_2).build()

    @Provides fun subjectDao(db: WadachiDatabase): SubjectDao = db.subjectDao()
    @Provides fun sessionDao(db: WadachiDatabase): SessionDao = db.sessionDao()
    @Provides fun goalDao(db: WadachiDatabase): GoalDao = db.goalDao()
    @Provides fun reminderDao(db: WadachiDatabase): ReminderDao = db.reminderDao()
    @Provides fun backupDao(db: WadachiDatabase): BackupDao = db.backupDao()

    @Provides @Singleton
    fun settingsStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create { context.preferencesDataStoreFile("settings") }

    @Provides @Singleton
    fun clock(): Clock = Clock.systemDefaultZone()
}
