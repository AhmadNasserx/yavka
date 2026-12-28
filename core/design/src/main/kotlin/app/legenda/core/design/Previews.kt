package app.legenda.core.design

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

@Preview(name = "Gallery light", showBackground = true, widthDp = 360, heightDp = 1400)
@Composable
private fun GalleryLight() {
    LegendaTheme(dark = false) { Gallery() }
}

@Preview(name = "Gallery dark", showBackground = true, widthDp = 360, heightDp = 1400)
@Composable
private fun GalleryDark() {
    LegendaTheme(dark = true) { Gallery() }
}

@Composable
private fun Gallery() {
    Screen(title = "Gallery", onBack = null) { padding ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(padding)
                .padding(horizontal = Lg.space.gutter)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Lg.space.md),
        ) {
            Text("Легенда", style = Lg.type.poster, color = Lg.colors.ink)
            RussianText("Маршру\u0301т", style = Lg.type.russianHero)
            CursiveText("Легенда")
            PressButton(text = "Continue: Lesson 2", onClick = {}, icon = LgIcon.PLAY)
            PressButton(text = "Wrong answer, retry", onClick = {}, tone = Tone.RED)
            PressButton(text = "Pass the crossing", onClick = {}, tone = Tone.MUSTARD)
            PressButton(text = "Unavailable", onClick = {}, enabled = false)
            ChoiceCard(text = "сестра", state = ChoiceState.IDLE, onClick = {}, russian = true)
            ChoiceCard(text = "книга", state = ChoiceState.SELECTED, onClick = {}, supporting = "book")
            ChoiceCard(text = "дверь", state = ChoiceState.CORRECT, onClick = {}, russian = true)
            ChoiceCard(text = "окно", state = ChoiceState.WRONG, onClick = {}, russian = true)
            ChoiceCard(text = "стол", state = ChoiceState.DIMMED, onClick = {}, russian = true)
            Row(horizontalArrangement = Arrangement.spacedBy(Lg.space.sm)) {
                Tile(text = "да", onClick = {})
                Tile(text = "нет", onClick = {}, state = ChoiceState.CORRECT)
                Tile(text = "мама", onClick = {}, state = ChoiceState.WRONG)
            }
            Panel(onClick = {}) {
                Text("Panel with a button role", style = Lg.type.bodyStrong, color = Lg.colors.ink)
            }
            ProgressStrip(progress = 0.6f)
            WeekBars(values = listOf(10, 40, 20, 70, 0, 55, 30), goal = 40)
            Waveform(level = 0.6f)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Lg.space.md),
            ) {
                SpeakerButton(onClick = {})
                SpeakerButton(onClick = {}, playing = true, large = true)
                Spacer(Modifier.width(Lg.space.xs))
                StreakMatch(count = 12, lit = true)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Lg.space.md),
            ) {
                Voron(mood = VoronMood.GLAD, modifier = Modifier.size(64.dp))
                MatchboxLabel(unitId = "s1u01")
            }
            CyrillicKeyboard(onKey = {}, onBackspace = {}, onSpace = {}, dimmed = setOf('ъ'))
        }
    }
}
