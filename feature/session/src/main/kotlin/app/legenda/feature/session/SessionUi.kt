package app.legenda.feature.session

import app.legenda.core.audio.TtsStatus
import app.legenda.core.engine.model.CourseUnit
import app.legenda.core.engine.model.UnitStep
import app.legenda.core.engine.progress.SessionResult
import app.legenda.core.engine.progress.SessionReward
import app.legenda.core.engine.session.Exercise
import app.legenda.core.engine.session.SessionKind
import app.legenda.core.engine.text.SpeechScore

/** Where the session screen is: loading, playing, saving the result, or showing the debrief. */
enum class Phase { LOADING, FAILED, EMPTY, START, RUNNING, SAVING, SAVE_FAILED, DEBRIEF }

/** Everything the session screen draws. The ViewModel publishes a new copy after each change. */
data class SessionUi(
    val kind: SessionKind? = null,
    val phase: Phase = Phase.LOADING,
    val message: String? = null,
    val item: Exercise? = null,
    /** Changes whenever a new item is shown, so the screen can animate it. */
    val presentation: Int = 0,
    val outcome: Outcome? = null,
    val progress: Float = 0f,
    val combo: Int = 0,
    /** 5, 10 or 15 while the combo strip is showing. */
    val comboBanner: Int? = null,
    val answered: Int = 0,
    val praise: Int? = null,
    val ttsStatus: TtsStatus = TtsStatus.CHECKING,
    val showModel: Boolean = false,
    val typed: String = "",
    val placed: List<Int> = emptyList(),
    val matched: Set<Int> = emptySet(),
    val matchLeft: Int? = null,
    val matchRight: Int? = null,
    val matchFlash: Pair<Int, Int>? = null,
    val listening: Boolean = false,
    val level: Float = 0f,
    val heard: SpeechScore? = null,
    val noSpeech: Boolean = false,
    val speakRetry: Boolean = false,
    val speakFallback: Boolean = false,
    val speakOff: Boolean = false,
    val confirmClose: Boolean = false,
    val result: SessionResult? = null,
    val reward: SessionReward? = null,
    val examPassed: Boolean? = null,
    /** The stage an exam opens when passed; null when it was the last stage. */
    val examNextStage: Int? = null,
    /** The exam's stage and question count, for its start card. */
    val examStage: Int? = null,
    val examQuestions: Int = 0,
)

/** A briefing page: the unit and the steps of it the learner has finished. */
data class BriefingUi(
    val loading: Boolean = true,
    val message: String? = null,
    val unit: CourseUnit? = null,
    val done: Set<UnitStep> = emptySet(),
)
