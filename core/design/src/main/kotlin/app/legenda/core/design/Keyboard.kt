package app.legenda.core.design

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val RepeatDelayMillis = 400L
private const val RepeatIntervalMillis = 60L

private val LetterRows = listOf(
    "йцукенгшщзхъ" to 0f,
    "фывапролджэ" to 0.5f,
    "ячсмитьбю" to 1.5f,
)

/**
 * Russian letter keyboard. Every key emits its lowercase letter. Each letter row spans 12 equal
 * slots, shorter rows are centred with half and one-and-a-half slot spacers. [dimmed] keys
 * (lowercase letters) are disabled and drawn weaker. Holding Delete repeats it.
 */
@Composable
fun CyrillicKeyboard(
    onKey: (Char) -> Unit,
    onBackspace: () -> Unit,
    onSpace: () -> Unit,
    modifier: Modifier = Modifier,
    dimmed: Set<Char> = emptySet(),
) {
    val disabled = remember(dimmed) { dimmed.mapTo(HashSet()) { it.lowercaseChar() } }
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        LetterRows.forEach { (letters, inset) ->
            Row(modifier = Modifier.fillMaxWidth()) {
                if (inset > 0f) Spacer(Modifier.weight(inset))
                letters.forEach { letter ->
                    KeyCell(
                        label = letter.toString(),
                        enabled = letter !in disabled,
                        dimmed = letter in disabled,
                        modifier = Modifier.weight(1f),
                    ) { onKey(letter) }
                }
                if (inset > 0f) Spacer(Modifier.weight(inset))
            }
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            KeyCell(
                label = "ё",
                enabled = 'ё' !in disabled,
                dimmed = 'ё' in disabled,
                modifier = Modifier.weight(1f),
            ) { onKey('ё') }
            Spacer(Modifier.weight(0.5f))
            SpaceKey(onSpace = onSpace, modifier = Modifier.weight(5f))
            Spacer(Modifier.weight(0.5f))
            DeleteKey(onBackspace = onBackspace, modifier = Modifier.weight(2.5f))
        }
    }
}

@Composable
private fun KeyCell(
    label: String,
    enabled: Boolean,
    dimmed: Boolean,
    modifier: Modifier = Modifier,
    onPress: () -> Unit,
) {
    val colors = Lg.colors
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val face = when {
        dimmed -> colors.surface
        pressed -> colors.line
        else -> colors.raised
    }
    Box(
        modifier = modifier
            .padding(horizontal = 2.dp)
            .defaultMinSize(minHeight = KeyHeight)
            .clip(Lg.shape.small)
            .background(face)
            .clickable(
                interactionSource = source,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onPress,
            )
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = Lg.type.bodyStrong,
            color = if (dimmed) colors.inkMuted else colors.ink,
        )
    }
}

@Composable
private fun SpaceKey(onSpace: () -> Unit, modifier: Modifier = Modifier) {
    val colors = Lg.colors
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    Box(
        modifier = modifier
            .padding(horizontal = 2.dp)
            .defaultMinSize(minHeight = KeyHeight)
            .clip(Lg.shape.small)
            .background(if (pressed) colors.line else colors.raised)
            .clickable(
                interactionSource = source,
                indication = null,
                role = Role.Button,
                onClick = onSpace,
            )
            .semantics { contentDescription = "Space" },
        contentAlignment = Alignment.Center,
    ) {
        Text("Space", style = Lg.type.label, color = colors.ink)
    }
}

@Composable
private fun DeleteKey(onBackspace: () -> Unit, modifier: Modifier = Modifier) {
    val colors = Lg.colors
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val currentBackspace by rememberUpdatedState(onBackspace)
    Box(
        modifier = modifier
            .padding(horizontal = 2.dp)
            .defaultMinSize(minHeight = KeyHeight)
            .clip(Lg.shape.small)
            .background(if (pressed) colors.line else colors.raised)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        currentBackspace()
                        coroutineScope {
                            val repeating = launch {
                                delay(RepeatDelayMillis)
                                while (true) {
                                    currentBackspace()
                                    delay(RepeatIntervalMillis)
                                }
                            }
                            tryAwaitRelease()
                            repeating.cancel()
                        }
                    },
                )
            }
            .semantics {
                contentDescription = "Delete"
                role = Role.Button
                onClick(label = "Delete") {
                    currentBackspace()
                    true
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Text("Delete", style = Lg.type.label, color = colors.ink)
    }
}

private val KeyHeight = 48.dp
