package app.legenda.feature.session

import app.legenda.core.engine.progress.SessionResult
import app.legenda.core.engine.session.SessionKind

/** The pass mark of an exam, as a share of items answered right on the first try. */
internal const val EXAM_PASS_PERCENT = 80

/** What the session achieved, as the progress rules need it. Called once, when the last item is done. */
internal fun summarize(plan: SessionPlan, engine: SessionEngine, durationMs: Long): SessionResult = SessionResult(
    kind = plan.kind,
    source = plan.source,
    unitId = plan.unitId,
    step = plan.step,
    correct = engine.correct,
    total = engine.total,
    fastAnswers = engine.fastAnswers,
    bestCombo = engine.bestCombo,
    spoken = engine.spoken,
    listened = engine.listened,
    durationMs = durationMs,
)

/** Null for every session except an exam, which passes at [EXAM_PASS_PERCENT]. */
internal fun examPassed(result: SessionResult): Boolean? {
    if (result.kind != SessionKind.EXAM) return null
    return result.total > 0 && result.correct * 100 >= result.total * EXAM_PASS_PERCENT
}
