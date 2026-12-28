package app.legenda.feature.session

import app.legenda.core.engine.session.Exercise
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/**
 * Puts the engine's current item on screen: resets the item's local state, starts its audio, marks it
 * ready when the audio ends and publishes the engine's state.
 */
internal class SessionStage(
    private val playback: SessionPlayback,
    private val state: MutableStateFlow<SessionUi>,
    private val grades: GradeWriter,
    private val now: () -> Long,
) {
    var engine: SessionEngine? = null

    private var shown = -1
    private val seenDrills = mutableSetOf<String>()

    /** Shows the current item. [onFinished] runs when the engine has nothing left. */
    fun present(onFinished: () -> Unit) {
        val e = engine ?: return
        if (e.presentation == shown) {
            publish()
            return
        }
        shown = e.presentation
        playback.interruptedByPause = false
        playback.stopAll()
        state.update {
            it.copy(
                typed = "", placed = emptyList(), listening = false, level = 0f, heard = null,
                noSpeech = false, showModel = false, matchFlash = null,
            )
        }
        publish()
        val item = e.current
        if (item == null) {
            onFinished()
            return
        }
        start(e, item)
    }

    /** Copies what the screen needs from the engine. Also writes any grades the engine has produced. */
    fun publish() {
        val e = engine ?: return
        val match = e.currentMatch
        state.update {
            it.copy(
                item = e.current,
                presentation = e.presentation,
                outcome = e.outcome,
                progress = e.progress,
                combo = e.combo,
                answered = e.total,
                speakRetry = e.speakRetryOpen,
                speakOff = e.speakDisabled,
                matched = match?.matched?.toSet().orEmpty(),
                matchLeft = match?.selectedLeft,
                matchRight = match?.selectedRight,
            )
        }
        grades.write(e.drainRecords())
    }

    fun startDrill() {
        val e = engine ?: return
        val item = e.current as? Exercise.DrillCard ?: return
        seenDrills += item.instruction
        state.update { it.copy(showModel = false) }
        e.ready(now(), audible = false)
        publish()
    }

    private fun start(e: SessionEngine, item: Exercise) {
        when (item) {
            is Exercise.DrillCard ->
                if (item.instruction in seenDrills) e.ready(now(), audible = false)
                else state.update { it.copy(showModel = true) }
            is Exercise.Teach -> autoPlay(e, item.word.ru)
            is Exercise.PickMeaning -> autoPlay(e, item.word.ru)
            is Exercise.ListenPick -> autoPlay(e, item.word.ru)
            is Exercise.Speak -> autoPlay(e, item.sentence.ru)
            is Exercise.Build -> if (item.audioOnly) autoPlay(e, item.sentence.ru) else e.ready(now(), audible = false)
            else -> e.ready(now(), audible = false)
        }
    }

    private fun autoPlay(e: SessionEngine, text: String) {
        val presentation = e.presentation
        playback.autoPlay(text) { audible ->
            if (engine === e && e.presentation == presentation) e.ready(now(), audible)
        }
    }
}
