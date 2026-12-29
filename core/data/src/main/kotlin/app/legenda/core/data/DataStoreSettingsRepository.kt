package app.legenda.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

internal val Context.settingsStore: DataStore<Preferences> by preferencesDataStore(name = "legenda_settings")

class DataStoreSettingsRepository(private val store: DataStore<Preferences>) : SettingsRepository {

    override val settings: Flow<AppSettings> = store.data.map { it.toAppSettings() }.distinctUntilChanged()

    override suspend fun update(transform: (AppSettings) -> AppSettings) {
        store.edit { prefs -> prefs.writeSettings(transform(prefs.toAppSettings())) }
    }
}

private val legendJson = Json { ignoreUnknownKeys = true }
private val GOAL_OPTIONS = setOf(20, 40, 70, 110)
private val THEMES = setOf("system", "light", "dark")

private object Keys {
    val ONBOARDED = booleanPreferencesKey("onboarded")
    val DAILY_GOAL = intPreferencesKey("daily_goal_xp")
    val REMINDER_HOUR = intPreferencesKey("reminder_hour")
    val REMINDERS_ON = booleanPreferencesKey("reminders_on")
    val SPEAKING = booleanPreferencesKey("speaking")
    val SOUNDS = booleanPreferencesKey("sounds")
    val HAPTICS = booleanPreferencesKey("haptics")
    val STRESS_MARKS = booleanPreferencesKey("stress_marks")
    val PRONUNCIATION = booleanPreferencesKey("pronunciation")
    val IMMERSION = booleanPreferencesKey("immersion")
    val SPEECH_RATE = floatPreferencesKey("speech_rate")
    val THEME = stringPreferencesKey("theme")
    val LEGEND = stringPreferencesKey("legend")
    val REAL_NAME = stringPreferencesKey("real_name")
    val BIRTHDAY = stringPreferencesKey("birthday")
}

private fun Preferences.toAppSettings(): AppSettings {
    val defaults = AppSettings.Defaults
    val legendRaw = this[Keys.LEGEND]
    return AppSettings(
        onboarded = this[Keys.ONBOARDED] ?: defaults.onboarded,
        dailyGoalXp = this[Keys.DAILY_GOAL]?.takeIf { it in GOAL_OPTIONS } ?: defaults.dailyGoalXp,
        reminderHour = this[Keys.REMINDER_HOUR]?.takeIf { it in 0..23 } ?: defaults.reminderHour,
        remindersOn = this[Keys.REMINDERS_ON] ?: defaults.remindersOn,
        speaking = this[Keys.SPEAKING] ?: defaults.speaking,
        sounds = this[Keys.SOUNDS] ?: defaults.sounds,
        haptics = this[Keys.HAPTICS] ?: defaults.haptics,
        stressMarks = this[Keys.STRESS_MARKS] ?: defaults.stressMarks,
        pronunciation = this[Keys.PRONUNCIATION] ?: defaults.pronunciation,
        immersion = this[Keys.IMMERSION] ?: defaults.immersion,
        speechRate = this[Keys.SPEECH_RATE] ?: defaults.speechRate,
        theme = this[Keys.THEME]?.takeIf { it in THEMES } ?: defaults.theme,
        legend = legendRaw?.let { raw ->
            runCatching { legendJson.decodeFromString(LegendProfile.serializer(), raw) }.getOrNull()
        },
        realName = this[Keys.REAL_NAME] ?: defaults.realName,
        birthday = this[Keys.BIRTHDAY]?.let { raw -> runCatching { LocalDate.parse(raw) }.getOrNull() },
    )
}

private fun MutablePreferences.writeSettings(value: AppSettings) {
    this[Keys.ONBOARDED] = value.onboarded
    this[Keys.DAILY_GOAL] = value.dailyGoalXp
    this[Keys.REMINDER_HOUR] = value.reminderHour
    this[Keys.REMINDERS_ON] = value.remindersOn
    this[Keys.SPEAKING] = value.speaking
    this[Keys.SOUNDS] = value.sounds
    this[Keys.HAPTICS] = value.haptics
    this[Keys.STRESS_MARKS] = value.stressMarks
    this[Keys.PRONUNCIATION] = value.pronunciation
    this[Keys.IMMERSION] = value.immersion
    this[Keys.SPEECH_RATE] = value.speechRate
    this[Keys.THEME] = value.theme
    val legend = value.legend
    if (legend == null) {
        remove(Keys.LEGEND)
    } else {
        this[Keys.LEGEND] = legendJson.encodeToString(LegendProfile.serializer(), legend)
    }
    this[Keys.REAL_NAME] = value.realName
    val birthday = value.birthday
    if (birthday == null) {
        remove(Keys.BIRTHDAY)
    } else {
        this[Keys.BIRTHDAY] = birthday.toString()
    }
}
