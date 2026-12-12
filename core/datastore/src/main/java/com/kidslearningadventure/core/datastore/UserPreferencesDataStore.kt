package com.kidslearningadventure.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private val Context.adventureDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "kids_learning_adventure_preferences",
)

data class AppPreferences(
    val isVoiceEnabled: Boolean = true,
    val isMusicEnabled: Boolean = true,
    val isSfxEnabled: Boolean = true,
    val musicVolume: Float = 0.7f,
    val sfxVolume: Float = 0.85f,
    val dailyPlaytimeLimitMinutes: Int = 30,
    val isDailyLimitEnabled: Boolean = true,
    val totalPlaytimeSeconds: Long = 0L,
    val todayPlaytimeSeconds: Long = 0L,
    val lastPlaytimeDay: Long = 0L,
)

@Singleton
class UserPreferencesDataStore @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    private object Keys {
        val VOICE_ENABLED = booleanPreferencesKey("voice_enabled")
        val MUSIC_ENABLED = booleanPreferencesKey("music_enabled")
        val SFX_ENABLED = booleanPreferencesKey("sfx_enabled")
        val MUSIC_VOLUME = floatPreferencesKey("music_volume")
        val SFX_VOLUME = floatPreferencesKey("sfx_volume")
        val DAILY_PLAYTIME_LIMIT_MINUTES = intPreferencesKey("daily_playtime_limit_minutes")
        val DAILY_LIMIT_ENABLED = booleanPreferencesKey("daily_limit_enabled")
        val TOTAL_PLAYTIME_SECONDS = longPreferencesKey("total_playtime_seconds")
        val TODAY_PLAYTIME_SECONDS = longPreferencesKey("today_playtime_seconds")
        val LAST_PLAYTIME_DAY = longPreferencesKey("last_playtime_day")
    }

    val preferencesFlow: Flow<AppPreferences> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val currentDay = currentDayNumber()
            val storedDay = prefs[Keys.LAST_PLAYTIME_DAY] ?: currentDay
            val rawToday = prefs[Keys.TODAY_PLAYTIME_SECONDS] ?: 0L
            val effectiveToday = if (storedDay == currentDay) rawToday else 0L

            AppPreferences(
                isVoiceEnabled = prefs[Keys.VOICE_ENABLED] ?: true,
                isMusicEnabled = prefs[Keys.MUSIC_ENABLED] ?: true,
                isSfxEnabled = prefs[Keys.SFX_ENABLED] ?: true,
                musicVolume = prefs[Keys.MUSIC_VOLUME] ?: 0.7f,
                sfxVolume = prefs[Keys.SFX_VOLUME] ?: 0.85f,
                dailyPlaytimeLimitMinutes = prefs[Keys.DAILY_PLAYTIME_LIMIT_MINUTES] ?: 30,
                isDailyLimitEnabled = prefs[Keys.DAILY_LIMIT_ENABLED] ?: true,
                totalPlaytimeSeconds = prefs[Keys.TOTAL_PLAYTIME_SECONDS] ?: 0L,
                todayPlaytimeSeconds = effectiveToday,
                lastPlaytimeDay = storedDay,
            )
        }

    suspend fun setVoiceEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.VOICE_ENABLED] = enabled }
    }

    suspend fun setMusicEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.MUSIC_ENABLED] = enabled }
    }

    suspend fun setSfxEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.SFX_ENABLED] = enabled }
    }

    suspend fun setMusicVolume(volume: Float) {
        dataStore.edit { it[Keys.MUSIC_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setSfxVolume(volume: Float) {
        dataStore.edit { it[Keys.SFX_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setDailyPlaytimeLimitMinutes(minutes: Int) {
        dataStore.edit { it[Keys.DAILY_PLAYTIME_LIMIT_MINUTES] = minutes.coerceIn(5, 180) }
    }

    suspend fun setDailyLimitEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.DAILY_LIMIT_ENABLED] = enabled }
    }

    suspend fun addPlaytimeSeconds(secondsToAdd: Long) {
        if (secondsToAdd <= 0L) return
        val today = currentDayNumber()
        dataStore.edit { prefs ->
            val currentTotal = prefs[Keys.TOTAL_PLAYTIME_SECONDS] ?: 0L
            val storedDay = prefs[Keys.LAST_PLAYTIME_DAY] ?: today
            val currentToday = if (storedDay == today) {
                prefs[Keys.TODAY_PLAYTIME_SECONDS] ?: 0L
            } else {
                0L
            }
            prefs[Keys.TOTAL_PLAYTIME_SECONDS] = currentTotal + secondsToAdd
            prefs[Keys.TODAY_PLAYTIME_SECONDS] = currentToday + secondsToAdd
            prefs[Keys.LAST_PLAYTIME_DAY] = today
        }
    }

    suspend fun resetTodayPlaytime() {
        val today = currentDayNumber()
        dataStore.edit { prefs ->
            prefs[Keys.TODAY_PLAYTIME_SECONDS] = 0L
            prefs[Keys.LAST_PLAYTIME_DAY] = today
        }
    }

    suspend fun resetPlaytime() {
        val today = currentDayNumber()
        dataStore.edit { prefs ->
            prefs[Keys.TOTAL_PLAYTIME_SECONDS] = 0L
            prefs[Keys.TODAY_PLAYTIME_SECONDS] = 0L
            prefs[Keys.LAST_PLAYTIME_DAY] = today
        }
    }

    private fun currentDayNumber(): Long = System.currentTimeMillis() / 86_400_000L
}

@Module
@InstallIn(SingletonComponent::class)
object DataStoreModule {

    @Provides
    @Singleton
    fun providePreferencesDataStore(
        @ApplicationContext context: Context,
    ): DataStore<Preferences> = context.adventureDataStore
}
