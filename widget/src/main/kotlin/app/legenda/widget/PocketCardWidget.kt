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
    val meaning = if (card.revealed) card.word.en else context.getString(R.string.widget_reveal)
    val wordSize = if (expanded) 26.sp else 18.sp
    val meaningSize = if (expanded) 15.sp else 13.sp

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(WidgetColors.surface)
            .cornerRadius(6.dp)
            .padding(6.dp),
    ) {
        Box(
            modifier = GlanceModifier
                .defaultWeight()
                .fillMaxWidth()
                .background(WidgetColors.line)
                .padding(1.dp)
                .clickable(
                    if (card.revealed) {
                        actionStartActivity(WidgetLinks.open(context, Route.Session(SessionKind.REVIEW)))
                    } else {
                        actionRunCallback<PocketRevealAction>(actionParametersOf(PocketKeys.WORD to wordId))
                    },
                ),
        ) {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(WidgetColors.raised)
                    .cornerRadius(5.dp)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Row(verticalAlignment = Alignment.Vertical.CenterVertically) {
                    Text(
                        text = word,
                        style = textStyle(WidgetColors.ink, wordSize, FontWeight.Bold),
                        maxLines = 1,
                    )
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    Text(text = tag, style = textStyle(WidgetColors.inkMuted, 11.sp), maxLines = 1)
                }
                Text(
                    text = meaning,
                    style = textStyle(WidgetColors.inkMuted, meaningSize),
                    maxLines = 1,
                )
            }
        }
        if (card.revealed) {
            Spacer(modifier = GlanceModifier.height(4.dp))
            if (card.source == PocketSource.DUE) {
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
}
