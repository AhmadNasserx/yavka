package app.legenda.core.data

import java.time.LocalDate
import kotlinx.serialization.Serializable

@Serializable
data class LegendProfile(
    val first: String,
    val patronymic: String,
    val surname: String,
    val gender: String,
    val townRu: String,
    val jobRu: String,
    /** Keys are "islandId.key", values are the chosen option in Russian. */
    val slots: Map<String, String>,
)

data class AppSettings(
    val onboarded: Boolean,
    /** One of 20, 40, 70, 110. */
    val dailyGoalXp: Int,
    val reminderHour: Int,
    val remindersOn: Boolean,
    val speaking: Boolean,
    val sounds: Boolean,
    val haptics: Boolean,
    val stressMarks: Boolean,
    /** Shows how each Russian word is said, in English letters, under the Russian text. */
    val pronunciation: Boolean,
    /** Russian labels in the UI. */
    val immersion: Boolean,
    val speechRate: Float,
    /** One of system, light, dark. */
    val theme: String,
    val legend: LegendProfile?,
    /** The learner's own name, cleaned by [Birthday.cleanName]. Empty when not given. */
    val realName: String,
    /** The learner's birthday. Null when not given. */
    val birthday: LocalDate?,
) {
    companion object {
        val Defaults = AppSettings(
            onboarded = false,
            dailyGoalXp = 40,
            reminderHour = 19,
            remindersOn = false,
            speaking = true,
            sounds = true,
            haptics = true,
            stressMarks = true,
            pronunciation = true,
            immersion = false,
            speechRate = 1f,
            theme = "system",
            legend = null,
            realName = "",
            birthday = null,
        )
    }
}
