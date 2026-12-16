package com.asiradnan.tasbihcounter.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.tasbihDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "tasbih_preferences"
)

interface TasbihStore {
    val preferencesFlow: Flow<TasbihPreferences>
    suspend fun setCount(dhikrId: String, count: Int)
    suspend fun removeCount(dhikrId: String)
    suspend fun setSelectedDhikrId(dhikrId: String)
    suspend fun setCustomDhikrs(items: List<DhikrItem>)
    suspend fun setHistory(dailyHistory: Map<String, Int>, lifetimeTotal: Long)
    suspend fun setLeftHandEnabled(enabled: Boolean)
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setHapticsEnabled(enabled: Boolean)
    suspend fun setSoundEnabled(enabled: Boolean)
    suspend fun setVolumeKeyCountEnabled(enabled: Boolean)
    suspend fun setKeepScreenOnEnabled(enabled: Boolean)
}

class TasbihPreferencesRepository(context: Context) : TasbihStore {
    private val dataStore = context.applicationContext.tasbihDataStore

    private object Keys {
        val SELECTED_PRESET = stringPreferencesKey("selected_preset")
        val CUSTOM_DHIKRS = stringPreferencesKey("custom_dhikrs")
        val DAILY_HISTORY = stringPreferencesKey("daily_history")
        val LIFETIME_TOTAL = longPreferencesKey("lifetime_total")
        val LEFT_HAND_ENABLED = booleanPreferencesKey("left_hand_enabled")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val VOLUME_KEY_COUNT_ENABLED = booleanPreferencesKey("volume_key_count_enabled")
        val KEEP_SCREEN_ON_ENABLED = booleanPreferencesKey("keep_screen_on_enabled")

        fun countFor(dhikrId: String): Preferences.Key<Int> =
            intPreferencesKey("count_$dhikrId")
    }

    override val preferencesFlow: Flow<TasbihPreferences> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val customDhikrs = StorageCodec.decodeCustomDhikrs(prefs[Keys.CUSTOM_DHIKRS])
            val allDhikrs = BuiltInDhikr.list + customDhikrs
            val counts = allDhikrs.associate { item ->
                item.id to (prefs[Keys.countFor(item.id)] ?: 0).coerceAtLeast(0)
            }
            val selectedId = prefs[Keys.SELECTED_PRESET]
                ?.takeIf { id -> allDhikrs.any { it.id == id } }
                ?: BuiltInDhikr.GENERAL_ID

            TasbihPreferences(
                selectedDhikrId = selectedId,
                customDhikrs = customDhikrs,
                counts = counts,
                dailyHistory = StorageCodec.decodeDailyHistory(prefs[Keys.DAILY_HISTORY]),
                lifetimeTotal = (prefs[Keys.LIFETIME_TOTAL] ?: 0L).coerceAtLeast(0L),
                leftHandEnabled = prefs[Keys.LEFT_HAND_ENABLED] ?: false,
                themeMode = ThemeMode.fromStored(prefs[Keys.THEME_MODE]),
                hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
                soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
                volumeKeyCountEnabled = prefs[Keys.VOLUME_KEY_COUNT_ENABLED] ?: false,
                keepScreenOnEnabled = prefs[Keys.KEEP_SCREEN_ON_ENABLED] ?: false
            )
        }

    override suspend fun setCount(dhikrId: String, count: Int) {
        val safeCount = count.coerceAtLeast(0)
        dataStore.edit { prefs ->
            prefs[Keys.countFor(dhikrId)] = safeCount
        }
    }

    override suspend fun removeCount(dhikrId: String) {
        dataStore.edit { prefs ->
            prefs.remove(Keys.countFor(dhikrId))
        }
    }

    override suspend fun setSelectedDhikrId(dhikrId: String) {
        dataStore.edit { prefs ->
            prefs[Keys.SELECTED_PRESET] = dhikrId
        }
    }

    override suspend fun setCustomDhikrs(items: List<DhikrItem>) {
        dataStore.edit { prefs ->
            prefs[Keys.CUSTOM_DHIKRS] = StorageCodec.encodeCustomDhikrs(items)
        }
    }

    override suspend fun setHistory(dailyHistory: Map<String, Int>, lifetimeTotal: Long) {
        dataStore.edit { prefs ->
            prefs[Keys.DAILY_HISTORY] = StorageCodec.encodeDailyHistory(dailyHistory)
            prefs[Keys.LIFETIME_TOTAL] = lifetimeTotal.coerceAtLeast(0L)
        }
    }

    override suspend fun setLeftHandEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.LEFT_HAND_ENABLED] = enabled
        }
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    override suspend fun setHapticsEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.HAPTICS_ENABLED] = enabled
        }
    }

    override suspend fun setSoundEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.SOUND_ENABLED] = enabled
        }
    }

    override suspend fun setVolumeKeyCountEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.VOLUME_KEY_COUNT_ENABLED] = enabled
        }
    }

    override suspend fun setKeepScreenOnEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.KEEP_SCREEN_ON_ENABLED] = enabled
        }
    }
}
