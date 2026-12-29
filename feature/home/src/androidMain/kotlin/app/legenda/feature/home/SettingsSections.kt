package app.legenda.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.legenda.core.design.Lg
import app.legenda.core.design.LgIcon
import app.legenda.core.design.LgIconView

/** A titled group of settings in one panel, with even spacing between the rows. */
@Composable
fun SettingsGroup(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Lg.space.sm)) {
        SectionHeading(title)
        HomePanel(padding = PaddingValues(Lg.space.md)) {
            Column(verticalArrangement = Arrangement.spacedBy(Lg.space.sm), content = content)
        }
    }
}

/** A whole-row switch. The row is the touch target, so it is well above 48dp. */
@Composable
fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit, supporting: String? = null) {
    val colors = Lg.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = Lg.type.bodyStrong, color = colors.ink)
            supporting?.let { Text(it, style = Lg.type.small, color = colors.inkMuted) }
        }
        Spacer(Modifier.width(Lg.space.sm))
        Switch(checked = checked, onCheckedChange = null)
    }
}

/** Options as chips that wrap. The chosen one is marked by its border and a tick, not colour alone. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> ChoiceRow(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Lg.space.sm),
        verticalArrangement = Arrangement.spacedBy(Lg.space.sm),
    ) {
        options.forEach { (value, label) ->
            SelectChip(label = label, selected = value == selected, onClick = { onSelect(value) })
        }
    }
}

/** A choice chip: a border and a tick for the chosen one, so the state is not carried by colour alone. */
@Composable
fun SelectChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = Lg.colors
    val shape = Lg.shape.small
    Row(
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .background(if (selected) colors.primarySoft else colors.raised, shape)
            .border(if (selected) 2.dp else 1.5.dp, if (selected) colors.primary else colors.line, shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selected) {
            LgIconView(icon = LgIcon.CHECK, contentDescription = null, tint = colors.ink, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(Lg.space.xs))
        }
        Text(label, style = Lg.type.label, color = if (selected) colors.ink else colors.inkMuted)
    }
}
