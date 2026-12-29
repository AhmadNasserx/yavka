package app.legenda.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.legenda.core.design.Lg
import app.legenda.core.design.PressButton
import app.legenda.core.design.QuietButton
import app.legenda.core.design.Tone
import app.legenda.feature.home.logic.Format
import app.legenda.feature.home.logic.Pace

/** The daily pace as rows: the minutes as a numeral on the left, the honest line on the right. */
@Composable
fun PaceStep(selected: Int, onSelect: (Int) -> Unit) {
    Pace.entries.forEachIndexed { index, pace ->
        PaceRow(pace = pace, selected = index == selected, onClick = { onSelect(index) })
    }
}

@Composable
private fun PaceRow(pace: Pace, selected: Boolean, onClick: () -> Unit) {
    val colors = Lg.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 88.dp)
            .background(if (selected) colors.primarySoft else colors.raised, Lg.shape.medium)
            .border(if (selected) 2.dp else 1.5.dp, if (selected) colors.primary else colors.line, Lg.shape.medium)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = Lg.space.lg, vertical = Lg.space.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.width(96.dp)) {
            Text(
                "${pace.minutes}",
                style = Lg.type.poster.copy(fontSize = 52.sp, lineHeight = 54.sp),
                color = colors.ink,
            )
            Text("minutes", style = Lg.type.label, color = colors.inkMuted)
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Lg.space.xs)) {
            Text(pace.courseLine(), style = Lg.type.bodyStrong, color = colors.ink)
            Text("${pace.xp} XP a day", style = Lg.type.small, color = colors.inkMuted)
        }
    }
}

/**
 * The reminder time as a poster numeral between two steps. Remind me and Not now belong to it.
 * The permission is asked only when Remind me is tapped. The voice check is one line.
 */
@Composable
fun ReminderStep(
    hour: Int,
    onHour: (Int) -> Unit,
    choice: ReminderChoice,
    onRemindMe: () -> Unit,
    onNotNow: () -> Unit,
    error: String?,
) {
    val colors = Lg.colors
    ReminderHourStepper(hour = hour, onChange = onHour)
    when (choice) {
        ReminderChoice.UNASKED -> Row(horizontalArrangement = Arrangement.spacedBy(Lg.space.sm)) {
            PressButton(text = "Remind me", onClick = onRemindMe, modifier = Modifier.weight(1f))
            QuietButton(text = "Not now", onClick = onNotNow)
        }
        ReminderChoice.ON -> Text(
            "Reminders are on at ${Format.hour(hour)}.",
            style = Lg.type.bodyStrong,
            color = colors.ink,
        )
        ReminderChoice.OFF -> Text(
            "Reminders stay off. You can turn them on in Settings.",
            style = Lg.type.body,
            color = colors.inkMuted,
        )
    }
    VoiceStatus()
    error?.let { Text(it, style = Lg.type.body, color = colors.red) }
}

/** The last step's action, pinned under the content. */
@Composable
fun ReminderFinish(enabled: Boolean, saving: Boolean, onFinish: () -> Unit) {
    PressButton(
        text = if (saving) "Saving" else "Start learning",
        onClick = onFinish,
        enabled = enabled && !saving,
        tone = Tone.PRIMARY,
    )
}
