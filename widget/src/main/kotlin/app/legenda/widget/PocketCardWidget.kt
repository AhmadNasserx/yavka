package app.legenda.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import app.legenda.core.engine.nav.Route
import app.legenda.core.engine.session.SessionKind
import app.legenda.core.engine.srs.Grade
import app.legenda.core.engine.text.Ru
import kotlinx.coroutines.flow.map

class PocketCardWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(DpSize(250.dp, 110.dp), DpSize(250.dp, 180.dp)),
    )

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        Widgets.ensureRefreshScheduled(context)
        val initial = loadWidgetState(context)
        val card = if (initial is WidgetState.Ready) PocketActions.sync(context, id) else null
        provideContent { PocketLive(initial, card, id) }
    }
}

class PocketCardWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PocketCardWidget()
}

/**
 * The card starts from the value synced in [PocketCardWidget.provideGlance] and is reloaded from the store
 * whenever [PocketChanges] moves, so reveals, grades and refreshes show on the live session.
 */
@Composable
private fun PocketLive(initial: WidgetState, card: PocketCard?, id: GlanceId) {
    val state = rememberWidgetState(initial)
    val context = LocalContext.current
    val live = remember(context, id) {
        PocketChanges.revision.map { PocketActions.peek(context, id) }
    }.collectAsState(initial = card).value
    PocketContent(state, live)
}

@Composable
internal fun PocketContent(state: WidgetState, card: PocketCard?) {
    val context = LocalContext.current
    when (state) {
        WidgetState.NotOnboarded -> OpenAppPanel(context.getString(R.string.widget_open_to_start))
        WidgetState.Unavailable -> OpenAppPanel(context.getString(R.string.widget_unavailable))
        is WidgetState.Ready -> if (card == null) {
            OpenAppPanel(context.getString(R.string.widget_pocket_empty))
        } else {
            PocketReady(card, stressMarks = state.settings.stressMarks)
        }
    }
}

/**
 * The word is the hero, centred. A long word steps down from 30sp so it is never cut. The tag sits in the top
 * corner, and the bottom line is a printed button: "Tap to reveal", then the grades.
 */
@Composable
private fun PocketReady(card: PocketCard, stressMarks: Boolean) {
    val context = LocalContext.current
    val expanded = LocalSize.current.height >= 150.dp
    val wordId = card.word.id
    val word = if (stressMarks) card.word.ru else Ru.strip(card.word.ru)
    val tag = context.getString(
        when (card.source) {
            PocketSource.DUE -> R.string.widget_tag_due
            PocketSource.PRACTICE -> R.string.widget_tag_practice
            PocketSource.PREVIEW -> R.string.widget_tag_preview
        },
    )
    val compact = LocalSize.current.height < 120.dp
    val wordSize = fitSp(wordSize(word.length, expanded, card.revealed), compact)
    val meaningSize = fitSp(if (expanded) 20f else 16f, compact)
    val tagSize = fitSp(11f, compact)

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(WidgetColors.surface)
            .cornerRadius(6.dp)
            .padding(horizontal = 10.dp, vertical = 2.dp),
    ) {
        Box(
            modifier = GlanceModifier
                .defaultWeight()
                .fillMaxWidth()
                .clickable(
                    if (card.revealed) {
                        actionStartActivity(WidgetLinks.open(context, Route.Session(SessionKind.REVIEW)))
                    } else {
                        actionRunCallback<PocketRevealAction>(actionParametersOf(PocketKeys.WORD to wordId))
                    },
                ),
        ) {
            Column(
                modifier = GlanceModifier.fillMaxSize(),
                horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
            ) {
                Spacer(modifier = GlanceModifier.defaultWeight())
                Text(
                    text = word,
                    style = textStyle(WidgetColors.ink, wordSize, FontWeight.Bold, TextAlign.Center),
                    maxLines = 2,
                )
                if (card.revealed) {
                    Text(
                        text = card.word.en,
                        style = textStyle(WidgetColors.ink, meaningSize, FontWeight.Bold, TextAlign.Center),
                        maxLines = 2,
                    )
                }
                Spacer(modifier = GlanceModifier.defaultWeight())
            }
            Box(modifier = GlanceModifier.fillMaxSize(), contentAlignment = Alignment.TopEnd) {
                Text(text = tag, style = textStyle(WidgetColors.inkMuted, tagSize), maxLines = 1)
            }
        }
        Spacer(modifier = GlanceModifier.height(4.dp))
        if (!card.revealed) {
            InkButton(
                text = context.getString(R.string.widget_reveal),
                action = actionRunCallback<PocketRevealAction>(actionParametersOf(PocketKeys.WORD to wordId)),
                face = WidgetColors.primary,
                edge = WidgetColors.primaryEdge,
                textColor = WidgetColors.onPrimary,
                modifier = GlanceModifier.fillMaxWidth(),
            )
        } else if (card.source == PocketSource.DUE) {
            Row(modifier = GlanceModifier.fillMaxWidth()) {
                InkButton(
                    text = context.getString(R.string.widget_forgot),
                    action = actionRunCallback<PocketGradeAction>(
                        actionParametersOf(
                            PocketKeys.WORD to wordId,
                            PocketKeys.GRADE to Grade.AGAIN.name,
                        ),
                    ),
                    face = WidgetColors.redSoft,
                    edge = WidgetColors.redEdge,
                    textColor = WidgetColors.ink,
                    modifier = GlanceModifier.defaultWeight(),
                )
                Spacer(modifier = GlanceModifier.width(6.dp))
                InkButton(
                    text = context.getString(R.string.widget_knew_it),
                    action = actionRunCallback<PocketGradeAction>(
                        actionParametersOf(
                            PocketKeys.WORD to wordId,
                            PocketKeys.GRADE to Grade.GOOD.name,
                        ),
                    ),
                    face = WidgetColors.primary,
                    edge = WidgetColors.primaryEdge,
                    textColor = WidgetColors.onPrimary,
                    modifier = GlanceModifier.defaultWeight(),
                )
            }
        } else {
            InkButton(
                text = context.getString(R.string.widget_next),
                action = actionRunCallback<PocketAdvanceAction>(actionParametersOf(PocketKeys.WORD to wordId)),
                face = WidgetColors.primary,
                edge = WidgetColors.primaryEdge,
                textColor = WidgetColors.onPrimary,
                modifier = GlanceModifier.fillMaxWidth(),
            )
        }
    }
}

/** The hero size: 30sp for a short word, stepping down to 18sp for a long one. A revealed card gives up 4sp so the meaning fits. */
private fun wordSize(length: Int, expanded: Boolean, revealed: Boolean): Float {
    val base = when {
        length <= 12 -> 30f
        length <= 18 -> 24f
        length <= 24 -> 20f
        else -> 18f
    }
    val scaled = if (expanded) base + 10f else base
    return if (revealed && base == 30f) scaled - 6f else scaled
}
