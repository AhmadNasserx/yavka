package app.legenda.widget

import android.content.Context
import android.util.Log
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import app.legenda.core.data.AppGraph
import app.legenda.core.engine.model.Word
import app.legenda.core.engine.srs.Grade
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private const val TAG = "LegendaWidget"

internal object PocketKeys {
    val WORD = ActionParameters.Key<String>("word")
    val GRADE = ActionParameters.Key<String>("grade")
}

/** Counts every change to a pocket card. Compositions reload their card when the count moves. */
internal object PocketChanges {
    private val count = MutableStateFlow(0)

    val revision: StateFlow<Int> = count.asStateFlow()

    fun bump() {
        count.update { it + 1 }
    }
}

/**
 * The card lives in the widget's Glance state. Every change goes through [PocketActions], which holds one
 * lock and re-reads the state inside it, so a second tap on a card that is already graded does nothing.
 */
internal object PocketActions {
    private const val DUE_LIMIT = 20
    private const val PREVIEW_LIMIT = 20

    private val lock = Mutex()

    /**
     * Makes sure the widget holds a card that still fits what the app knows: fills an empty state, and replaces
     * a card that has been overtaken. Called on every render and refresh, so a card never goes stale.
     */
    suspend fun sync(context: Context, id: GlanceId): PocketCard? = lock.withLock {
        val graph = AppGraph.get(context)
        val card = load(context, id)
        val next = when {
            card == null -> pick(graph, after = null)
            overtaken(graph, card) -> pick(graph, after = card.word.id)
            else -> card
        }
        if (next != card) {
            store(context, id, next)
        }
        next
    }

    /** The card as stored now, read by compositions after every [PocketChanges] bump. */
    suspend fun peek(context: Context, id: GlanceId): PocketCard? = load(context, id)

    suspend fun reveal(context: Context, id: GlanceId, wordId: String) = lock.withLock {
        val card = load(context, id)
        if (PocketLogic.canReveal(card, wordId)) {
            store(context, id, card?.copy(revealed = true))
        }
    }

    /** Records the grade only while the word is still due; a card the app has already reviewed is just passed over. */
    suspend fun grade(context: Context, id: GlanceId, wordId: String, grade: Grade) = lock.withLock {
        val card = load(context, id)
        if (PocketLogic.canGrade(card, wordId)) {
            val graph = AppGraph.get(context)
            if (PocketLogic.isDue(graph.progress.memory(wordId), graph.clock.nowMillis())) {
                graph.progress.recordAnswer(wordId, grade)
            }
            store(context, id, pick(graph, after = wordId))
        }
    }

    suspend fun advance(context: Context, id: GlanceId, wordId: String) = lock.withLock {
        val card = load(context, id)
        if (PocketLogic.canAdvance(card, wordId)) {
            store(context, id, pick(AppGraph.get(context), after = wordId))
        }
    }

    /** Due words first, then learned words as practice, then the first course words as preview. */
    private suspend fun pick(graph: AppGraph, after: String?): PocketCard? {
        PocketLogic.firstDue(graph.progress.due(DUE_LIMIT).map { it.word }, after)?.let {
            return PocketCard(it, PocketSource.DUE, revealed = false)
        }
        PocketLogic.following(graph.progress.learned().map { it.word }, after)?.let {
            return PocketCard(it, PocketSource.PRACTICE, revealed = false)
        }
        PocketLogic.following(graph.course.index().words.take(PREVIEW_LIMIT), after)?.let {
            return PocketCard(it, PocketSource.PREVIEW, revealed = false)
        }
        return null
    }

    private suspend fun overtaken(graph: AppGraph, card: PocketCard): Boolean = PocketLogic.needsReplacement(
        card,
        isDue = PocketLogic.isDue(graph.progress.memory(card.word.id), graph.clock.nowMillis()),
        hasDueWords = graph.progress.due(1).isNotEmpty(),
        hasLearnedWords = graph.progress.learned().isNotEmpty(),
    )

    private suspend fun load(context: Context, id: GlanceId): PocketCard? =
        PocketStore.read(getAppWidgetState(context, PreferencesGlanceStateDefinition, id))

    private suspend fun store(context: Context, id: GlanceId, card: PocketCard?) {
        updateAppWidgetState(context, id) { prefs -> PocketStore.write(prefs, card) }
        PocketChanges.bump()
    }
}

internal object PocketStore {
    private val ID = stringPreferencesKey("pocket_word_id")
    private val RU = stringPreferencesKey("pocket_word_ru")
    private val EN = stringPreferencesKey("pocket_word_en")
    private val POS = stringPreferencesKey("pocket_word_pos")
    private val SOURCE = stringPreferencesKey("pocket_source")
    private val REVEALED = booleanPreferencesKey("pocket_revealed")

    fun read(prefs: Preferences): PocketCard? {
        val id = prefs[ID] ?: return null
        val source = prefs[SOURCE]?.let { name -> PocketSource.entries.firstOrNull { it.name == name } } ?: return null
        val word = Word(id = id, ru = prefs[RU].orEmpty(), en = prefs[EN].orEmpty(), pos = prefs[POS].orEmpty())
        return PocketCard(word, source, revealed = prefs[REVEALED] ?: false)
    }

    fun write(prefs: MutablePreferences, card: PocketCard?) {
        if (card == null) {
            prefs.remove(ID)
            prefs.remove(RU)
            prefs.remove(EN)
            prefs.remove(POS)
            prefs.remove(SOURCE)
            prefs.remove(REVEALED)
            return
        }
        prefs[ID] = card.word.id
        prefs[RU] = card.word.ru
        prefs[EN] = card.word.en
        prefs[POS] = card.word.pos
        prefs[SOURCE] = card.source.name
        prefs[REVEALED] = card.revealed
    }
}

/** Runs one pocket card action, then redraws the widget. A failed read or write leaves the card as it was. */
private suspend fun runPocketAction(context: Context, id: GlanceId, action: suspend () -> Unit) {
    try {
        action()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "Pocket card action failed", e)
    }
    PocketCardWidget().update(context, id)
}

class PocketRevealAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val wordId = parameters[PocketKeys.WORD] ?: return
        runPocketAction(context, glanceId) { PocketActions.reveal(context, glanceId, wordId) }
    }
}

class PocketGradeAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val wordId = parameters[PocketKeys.WORD] ?: return
        val grade = parameters[PocketKeys.GRADE]?.let { name -> Grade.entries.firstOrNull { it.name == name } } ?: return
        runPocketAction(context, glanceId) { PocketActions.grade(context, glanceId, wordId, grade) }
    }
}

class PocketAdvanceAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val wordId = parameters[PocketKeys.WORD] ?: return
        runPocketAction(context, glanceId) { PocketActions.advance(context, glanceId, wordId) }
    }
}
