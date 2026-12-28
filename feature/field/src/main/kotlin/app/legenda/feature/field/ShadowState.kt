package app.legenda.feature.field

import app.legenda.core.audio.TtsStatus
import app.legenda.core.engine.model.Sentence
import app.legenda.core.engine.model.UnitSummary
import app.legenda.core.engine.progress.SessionResult
import app.legenda.core.engine.text.SpeechScore

enum class ShadowStage { LOADING, CHOOSE, EMPTY, RUN, DONE, FAILED }

/** What the learner can do with the current phrase. */
enum class Beat { LISTENING, READY, ALONG, LISTENING_ALONE, SCORED }

data class ShadowOption(val unitId: String?, val title: String, val detail: String) {
    companion object {
        /** The learned-sentences choice first, then one entry per learned unit. */
        fun forUnits(learned: List<UnitSummary>): List<ShadowOption> =
            listOf(ShadowOption(null, "Learned sentences", "From the ${learned.size} units with a lesson done")) +
                learned.map { ShadowOption(it.id, it.title, "Stage ${it.stage}, unit ${it.order}") }
    }
}

data class ShadowUi(
    val stage: ShadowStage = ShadowStage.LOADING,
    val options: List<ShadowOption> = emptyList(),
    val unitId: String? = null,
    val runTitle: String = "",
    val phrases: List<Sentence> = emptyList(),
    val index: Int = 0,
    val beat: Beat = Beat.LISTENING,
    val alongDone: Boolean = false,
    val rate: Float = DEFAULT_RATE,
    val highlight: Int = -1,
    val score: SpeechScore? = null,
    val micNote: String? = null,
    val speakOn: Boolean = false,
    val level: Float = 0f,
    val voice: TtsStatus = TtsStatus.CHECKING,
    val heard: Set<Int> = emptySet(),
    val spoken: Set<Int> = emptySet(),
    val done: Int = 0,
    val result: SessionResult? = null,
    val leaving: Boolean = false,
) {
    val current: Sentence? get() = phrases.getOrNull(index)
    val voiceReady: Boolean get() = voice == TtsStatus.READY
    val started: Boolean get() = done > 0
    val canSayAlone: Boolean get() = speakOn && (beat == Beat.READY || beat == Beat.SCORED)

    companion object {
        const val DEFAULT_RATE = 0.85f
    }
}
