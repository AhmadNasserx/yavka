package app.legenda.feature.home

import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.legenda.core.data.AppGraph
import app.legenda.core.data.AppSettings
import app.legenda.core.data.Birthday
import app.legenda.core.data.BirthdayCheck
import app.legenda.core.design.Lg
import app.legenda.core.design.PressButton
import app.legenda.core.design.QuietButton
import app.legenda.core.design.Screen
import app.legenda.core.design.Tone
import app.legenda.feature.home.logic.Pace
import java.time.LocalDate

private val SPEED_OPTIONS = listOf(0.8f to "Slower", 1.0f to "Normal", 1.2f to "Faster")
private val THEME_OPTIONS = listOf("system" to "System", "light" to "Light", "dark" to "Dark")
private const val APP_VERSION_FALLBACK = "Yavka"

/** Every setting the app keeps. The audio flags are applied to the player by the app itself. */
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val model: SettingsViewModel = viewModel { SettingsViewModel(AppGraph.get(context.applicationContext)) }
    val settings by model.settings.collectAsStateWithLifecycle()
    var resetAsked by rememberSaveable { mutableStateOf(false) }
    var reminderNote by rememberSaveable { mutableStateOf<String?>(null) }
    val requestReminder = rememberReminderPermission { granted ->
        if (granted) {
            model.update { it.copy(remindersOn = true) }
            reminderNote = null
        } else {
            model.update { it.copy(remindersOn = false) }
            reminderNote = "Notifications are off for Yavka. Turn them on in Android settings to get reminders."
        }
    }

    Screen(title = "Settings", onBack = onBack) { padding ->
        val current = settings
        if (current == null) {
            LoadingPlaceholder(modifier = Modifier.padding(padding).padding(Lg.space.gutter))
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = Lg.space.gutter, vertical = Lg.space.md)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(Lg.space.lg),
            ) {
                YouGroup(
                    settings = current,
                    today = model.today(),
                    onSave = { name, birthday -> model.saveYou(name, birthday) },
                )
                GoalAndReminder(
                    settings = current,
                    onGoal = { xp -> model.update { it.copy(dailyGoalXp = xp) } },
                    onReminderToggle = { on ->
                        if (on) {
                            reminderNote = null
                            requestReminder()
                        } else {
                            model.update { it.copy(remindersOn = false) }
                        }
                    },
                    onHour = { hour -> model.update { it.copy(reminderHour = hour) } },
                    note = reminderNote,
                    onOpenNotifications = { openNotificationSettings(context) },
                )
                SettingsGroup("Sound and feel") {
                    SwitchRow("Speaking", current.speaking, { v -> model.update { it.copy(speaking = v) } },
                        supporting = "Say sentences aloud and check them.")
                    SwitchRow("Sounds", current.sounds, { v -> model.update { it.copy(sounds = v) } })
                    SwitchRow("Haptics", current.haptics, { v -> model.update { it.copy(haptics = v) } })
                    SwitchRow("Stress marks", current.stressMarks, { v -> model.update { it.copy(stressMarks = v) } },
                        supporting = "Show the accent on Russian words.")
                    SwitchRow("Pronunciation", current.pronunciation, { v -> model.update { it.copy(pronunciation = v) } },
                        supporting = "How a word sounds, in English letters. Capitals carry the stress.")
                    SwitchRow("Russian labels", current.immersion, { v -> model.update { it.copy(immersion = v) } },
                        supporting = "Tab names in Russian, without stress marks.")
                }
                SettingsGroup("Speech speed") {
                    ChoiceRow(SPEED_OPTIONS, selected = nearestSpeed(current.speechRate)) { rate ->
                        model.update { it.copy(speechRate = rate) }
                    }
                }
                SettingsGroup("Theme") {
                    ChoiceRow(THEME_OPTIONS, selected = current.theme) { theme ->
                        model.update { it.copy(theme = theme) }
                    }
                }
                SettingsGroup("Russian voice") {
                    VoiceStatus()
                }
                SettingsGroup("Progress") {
                    Text(
                        "Reset clears your words, streak, XP and rank, the matchbox labels, the cipher, stage unlocks and high scores. Settings and your cover stay.",
                        style = Lg.type.small,
                        color = Lg.colors.inkMuted,
                    )
                    PressButton(
                        text = "Reset progress",
                        onClick = { resetAsked = true },
                        tone = Tone.RED,
                    )
                }
                AboutGroup()
            }
        }
    }

    if (resetAsked) {
        ResetDialog(
            onConfirm = {
                model.resetProgress()
                resetAsked = false
            },
            onDismiss = { resetAsked = false },
        )
    }
}

/**
 * The name and birthday, prefilled from the settings. A complete valid date is saved, clearing all
 * three date fields removes the birthday, and a partial or impossible date keeps the saved one.
 */
@Composable
private fun YouGroup(settings: AppSettings, today: LocalDate, onSave: (String, LocalDate?) -> Unit) {
    var name by rememberSaveable { mutableStateOf(settings.realName) }
    var day by rememberSaveable { mutableStateOf(settings.birthday?.dayOfMonth?.toString().orEmpty()) }
    var month by rememberSaveable { mutableStateOf(settings.birthday?.monthValue?.toString().orEmpty()) }
    var year by rememberSaveable { mutableStateOf(settings.birthday?.year?.toString().orEmpty()) }
    val check = Birthday.check(day, month, year, today)
    val cleaned = Birthday.cleanName(name)
    val birthday = when (check) {
        BirthdayCheck.Empty -> null
        is BirthdayCheck.Valid -> check.date
        else -> settings.birthday
    }
    LaunchedEffect(cleaned, birthday) {
        onSave(cleaned, birthday)
    }
    SettingsGroup("You") {
        PersonalFields(
            name = name,
            onName = { name = it },
            day = day,
            onDay = { day = it },
            month = month,
            onMonth = { month = it },
            year = year,
            onYear = { year = it },
            check = check,
            today = today,
        )
    }
}

@Composable
private fun GoalAndReminder(
    settings: AppSettings,
    onGoal: (Int) -> Unit,
    onReminderToggle: (Boolean) -> Unit,
    onHour: (Int) -> Unit,
    note: String?,
    onOpenNotifications: () -> Boolean,
) {
    SettingsGroup("Daily goal") {
        ChoiceRow(
            options = Pace.entries.map { pace -> pace.xp to "${pace.xp} XP, ${pace.minutes} min" },
            selected = settings.dailyGoalXp,
            onSelect = onGoal,
        )
        Text(
            "The goal is the XP you aim for each day. The pace line on the first screen explains the course length.",
            style = Lg.type.small,
            color = Lg.colors.inkMuted,
        )
    }
    SettingsGroup("Reminder") {
        SwitchRow(
            label = "Daily reminder",
            checked = settings.remindersOn,
            onChange = onReminderToggle,
            supporting = "One notification at the time you choose.",
        )
        ReminderHourStepper(hour = settings.reminderHour, onChange = onHour)
        note?.let {
            Text(it, style = Lg.type.small, color = Lg.colors.inkMuted)
            QuietButton(text = "Open notification settings", onClick = { onOpenNotifications() })
        }
    }
}

@Composable
private fun AboutGroup() {
    val context = LocalContext.current
    val version = remember(context) { versionName(context) }
    SettingsGroup("About") {
        Text(
            if (version != null) "Yavka $version" else APP_VERSION_FALLBACK,
            style = Lg.type.bodyStrong,
            color = Lg.colors.ink,
        )
        Text(
            "Works offline. No account, no network, no analytics.",
            style = Lg.type.small,
            color = Lg.colors.inkMuted,
        )
        Text("Fonts", style = Lg.type.heading, color = Lg.colors.ink)
        Text(
            "Rubik, Oswald and Marck Script are free fonts under the SIL Open Font License, version 1.1. " +
                "You may use, copy and share them. The licence asks that the copyright notices and the licence " +
                "text travel with the fonts. Copyright notices are in each font file. The licence text is at openfontlicense.org.",
            style = Lg.type.small,
            color = Lg.colors.inkMuted,
        )
    }
}

@Composable
private fun ResetDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val colors = Lg.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        titleContentColor = colors.ink,
        textContentColor = colors.ink,
        title = { Text("Reset progress?", style = Lg.type.heading) },
        text = {
            Text(
                "This clears your words, streak, XP, rank, matchbox labels, cipher groups, stage unlocks and high scores. " +
                    "Your settings and your cover stay as they are.",
                style = Lg.type.body,
            )
        },
        confirmButton = { PressButton(text = "Reset progress", onClick = onConfirm, tone = Tone.RED) },
        dismissButton = { QuietButton(text = "Keep my progress", onClick = onDismiss) },
    )
}

private fun nearestSpeed(rate: Float): Float =
    SPEED_OPTIONS.minByOrNull { kotlin.math.abs(it.first - rate) }?.first ?: 1f

private fun versionName(context: Context): String? = try {
    context.packageManager.getPackageInfo(context.packageName, 0).versionName
} catch (_: PackageManager.NameNotFoundException) {
    null
}
