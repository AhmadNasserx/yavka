package app.legenda.feature.session

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.legenda.core.design.CyrillicKeyboard
import app.legenda.core.design.Lg
import app.legenda.core.design.LgIcon
import app.legenda.core.design.QuietButton
import app.legenda.core.design.RussianText
import app.legenda.core.engine.session.Exercise

/**
 * English shown, the Russian typed on the in-app keyboard. The answer line sits above the keyboard and
 * shows a caret while open. The hint is left out in exams, where it would reveal the word.
 */
@Composable
internal fun TypeItem(
    item: Exercise.TypeWord,
    typed: String,
    answered: Boolean,
    showHint: Boolean,
    onLetter: (Char) -> Unit,
    onSpace: () -> Unit,
    onDelete: () -> Unit,
    onHint: () -> Unit,
) {
    ItemFrame(
        instruction = "Type the Russian word.",
        prompt = { EnglishPrompt(item.word.en) },
        answer = {
            AnswerLine(typed = typed, open = !answered)
            if (showHint) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    QuietButton(text = "Show next letter", onClick = onHint, icon = LgIcon.KEY)
                }
            }
            CyrillicKeyboard(onKey = onLetter, onBackspace = onDelete, onSpace = onSpace, modifier = Modifier.fillMaxWidth())
        },
    )
}

@Composable
private fun AnswerLine(typed: String, open: Boolean) {
    val colors = Lg.colors
    val label = if (typed.isEmpty()) "Your answer is empty" else "Your answer: $typed"
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .background(colors.raised, Lg.shape.medium)
            .border(1.5.dp, colors.line, Lg.shape.medium)
            .padding(horizontal = Lg.space.lg, vertical = Lg.space.md)
            .semantics { contentDescription = label },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RussianText(typed, style = Lg.type.russian, color = colors.ink)
        if (open) {
            Box(
                modifier = Modifier
                    .size(width = 2.dp, height = 28.dp)
                    .background(colors.primary),
            )
        }
    }
}
