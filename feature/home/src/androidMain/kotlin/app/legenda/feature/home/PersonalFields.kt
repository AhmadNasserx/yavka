package app.legenda.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import app.legenda.core.data.BirthdayCheck
import app.legenda.core.design.Lg
import app.legenda.feature.home.logic.PersonalCopy
import java.time.LocalDate
import kotlinx.coroutines.launch

/** The colours of the Archive search field, shared with the name and birthday fields. */
@Composable
fun lgFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Lg.colors.primary,
    unfocusedBorderColor = Lg.colors.line,
    focusedTextColor = Lg.colors.ink,
    unfocusedTextColor = Lg.colors.ink,
    cursorColor = Lg.colors.primary,
    focusedContainerColor = Lg.colors.raised,
    unfocusedContainerColor = Lg.colors.raised,
)

/**
 * The name and birthday fields, shared by onboarding and settings. Every value is kept by the
 * caller. Day and Month move on by themselves once they have two digits.
 */
@Composable
fun PersonalFields(
    name: String,
    onName: (String) -> Unit,
    day: String,
    onDay: (String) -> Unit,
    month: String,
    onMonth: (String) -> Unit,
    year: String,
    onYear: (String) -> Unit,
    check: BirthdayCheck,
    today: LocalDate,
) {
    val dayFocus = remember { FocusRequester() }
    val monthFocus = remember { FocusRequester() }
    val yearFocus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    PersonalNameField(value = name, onValueChange = onName, onNext = { dayFocus.requestFocus() })
    Text("Your birthday", style = Lg.type.heading, color = Lg.colors.ink)
    Row(horizontalArrangement = Arrangement.spacedBy(Lg.space.sm)) {
        DateField(
            label = "Day",
            value = day,
            maxLength = 2,
            requester = dayFocus,
            imeAction = ImeAction.Next,
            modifier = Modifier.weight(1f),
            onValueChange = onDay,
            onFull = { monthFocus.requestFocus() },
            onImeAction = { monthFocus.requestFocus() },
        )
        DateField(
            label = "Month",
            value = month,
            maxLength = 2,
            requester = monthFocus,
            imeAction = ImeAction.Next,
            modifier = Modifier.weight(1f),
            onValueChange = onMonth,
            onFull = { yearFocus.requestFocus() },
            onImeAction = { yearFocus.requestFocus() },
        )
        DateField(
            label = "Year",
            value = year,
            maxLength = 4,
            requester = yearFocus,
            imeAction = ImeAction.Done,
            modifier = Modifier.weight(1.4f),
            onValueChange = onYear,
            onFull = null,
            onImeAction = { focusManager.clearFocus() },
        )
    }
    BirthdayStatus(check = check, today = today)
    Text(
        "Both are optional. They stay on this phone.",
        style = Lg.type.small,
        color = Lg.colors.inkMuted,
    )
}

/** The line under the birthday fields: the date in words once it is complete, or the reason it cannot be used. */
@Composable
fun BirthdayStatus(check: BirthdayCheck, today: LocalDate) {
    val colors = Lg.colors
    when (check) {
        is BirthdayCheck.Valid -> Text(
            PersonalCopy.birthdayLine(check.date, today),
            style = Lg.type.bodyStrong,
            color = colors.ink,
        )
        BirthdayCheck.Future, BirthdayCheck.Impossible -> Text(
            PersonalCopy.problem(check).orEmpty(),
            style = Lg.type.body,
            color = colors.red,
        )
        BirthdayCheck.Partial -> Text(
            PersonalCopy.PARTIAL,
            style = Lg.type.body,
            color = colors.inkMuted,
        )
        BirthdayCheck.Empty -> Unit
    }
}

@Composable
private fun PersonalNameField(value: String, onValueChange: (String) -> Unit, onNext: () -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth().revealWhenFocused(),
        singleLine = true,
        label = { Text("Your name", style = Lg.type.small) },
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Words,
            imeAction = ImeAction.Next,
        ),
        keyboardActions = KeyboardActions(onNext = { onNext() }),
        colors = lgFieldColors(),
    )
}

@Composable
private fun DateField(
    label: String,
    value: String,
    maxLength: Int,
    requester: FocusRequester,
    imeAction: ImeAction,
    modifier: Modifier,
    onValueChange: (String) -> Unit,
    onFull: (() -> Unit)?,
    onImeAction: () -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { raw ->
            val digits = raw.filter { it in '0'..'9' }.take(maxLength)
            onValueChange(digits)
            if (digits.length == maxLength) onFull?.invoke()
        },
        modifier = modifier.focusRequester(requester).revealWhenFocused(),
        singleLine = true,
        label = { Text(label, style = Lg.type.small) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = imeAction),
        keyboardActions = KeyboardActions(onAny = { onImeAction() }),
        colors = lgFieldColors(),
    )
}

/** Scrolls the field into view when it gets focus, so the keyboard does not cover it. */
@Composable
private fun Modifier.revealWhenFocused(): Modifier {
    val requester = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    return this
        .bringIntoViewRequester(requester)
        .onFocusChanged { if (it.isFocused) scope.launch { requester.bringIntoView() } }
}
