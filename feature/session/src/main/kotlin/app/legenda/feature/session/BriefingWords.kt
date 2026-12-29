package app.legenda.feature.session

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.legenda.core.design.Lg
import app.legenda.core.design.PronunciationText
import app.legenda.core.design.QuietButton
import app.legenda.core.design.RussianText
import app.legenda.core.design.SpeakerButton
import app.legenda.core.engine.model.Word

/** The unit's words, collapsed by default. Each row plays its word. */
@Composable
internal fun BriefingWords(words: List<Word>, onPlay: (String, Boolean) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    val colors = Lg.colors
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Lg.space.xs)) {
        QuietButton(
            text = if (open) "Hide the ${words.size} words" else "Show the ${words.size} words",
            onClick = { open = !open },
        )
        AnimatedVisibility(
            visible = open,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Column {
                words.forEach { word ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .padding(vertical = Lg.space.xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            RussianText(word.ru, style = Lg.type.bodyStrong, color = colors.ink)
                            PronunciationText(ru = word.ru)
                            Text(word.en, style = Lg.type.small, color = colors.inkMuted)
                        }
                        SpeakerButton(onClick = { onPlay(word.ru, false) }, contentDescription = "Play word")
                    }
                }
            }
        }
    }
}
