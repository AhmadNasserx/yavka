package app.legenda.feature.home

import android.Manifest
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import app.legenda.core.design.Lg
import app.legenda.feature.home.logic.Format

/**
 * Asks for notification permission, only when the learner asks for reminders. Before Android 13
 * no permission exists, so it answers granted at once. [onResult] gets true when reminders may run.
 */
@Composable
fun rememberReminderPermission(onResult: (Boolean) -> Unit): () -> Unit {
    val context = LocalContext.current
    val latest by rememberUpdatedState(onResult)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        latest(granted)
    }
    return remember(context) {
        {
            val granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED
            if (granted) {
                latest(true)
            } else {
                launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}

/** Opens this app's notification settings, for when the permission was refused for good. */
fun openNotificationSettings(context: Context): Boolean = try {
    context.startActivity(
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    )
    true
} catch (_: ActivityNotFoundException) {
    false
}

/** The hour as a poster numeral between two 48dp steps: earlier on the left, later on the right. */
@Composable
fun ReminderHourStepper(hour: Int, onChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = Lg.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        StepSquare(glyph = "−", description = "Earlier hour", onClick = { onChange((hour + 23) % 24) })
        Text(
            Format.hour(hour),
            style = Lg.type.poster.copy(fontSize = 64.sp, lineHeight = 66.sp),
            color = colors.ink,
            modifier = Modifier
                .padding(horizontal = Lg.space.md)
                .semantics { contentDescription = "Reminder at ${Format.hour(hour)}" },
        )
        StepSquare(glyph = "+", description = "Later hour", onClick = { onChange((hour + 1) % 24) })
    }
}

@Composable
private fun StepSquare(glyph: String, description: String, onClick: () -> Unit) {
    val colors = Lg.colors
    Box(
        modifier = Modifier
            .size(48.dp)
            .border(1.5.dp, colors.line, Lg.shape.medium)
            .background(colors.raised, Lg.shape.medium)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(glyph, style = Lg.type.title, color = colors.ink)
    }
}
