package app.legenda.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.legenda.core.data.AppGraph
import app.legenda.core.data.LegendProfile
import app.legenda.core.data.localDate
import app.legenda.core.engine.model.LegendPack
import app.legenda.core.engine.model.Pair2
import app.legenda.feature.home.logic.OnboardingPlan
import app.legenda.feature.home.logic.Pace
import app.legenda.feature.home.logic.Placement
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class OnboardingReference(
    val decode: List<Pair2>,
    val cipherGroups: List<String>,
    val legend: LegendPack,
)

class OnboardingViewModel(private val graph: AppGraph) : ViewModel() {
    private val reference = ReferenceLoader(viewModelScope) {
        val alphabet = graph.course.alphabet()
        OnboardingReference(
            decode = alphabet.groups.first().decode,
            cipherGroups = alphabet.groups.map { it.id },
            legend = graph.course.legend(),
        )
    }

    val state: StateFlow<Load<OnboardingReference>> = reference.state

    /** True while the choices are being written, so a second tap does nothing. */
    val saving = MutableStateFlow(false)

    /** Set when the write fails. Calm text for the learner, not a stack trace. */
    val saveError = MutableStateFlow<String?>(null)

    fun retry() = reference.retry()

    fun today(): LocalDate = graph.days.localDate()

    /**
     * Writes the placement, then the settings in one go, and only then leaves. Nothing is written
     * on the way, so a failure leaves the learner where they were.
     */
    fun finish(
        placement: Placement,
        pace: Pace,
        hour: Int,
        remindersOn: Boolean,
        legend: LegendProfile,
        groups: List<String>,
        realName: String,
        birthday: LocalDate?,
        onDone: () -> Unit,
    ) {
        if (saving.value) return
        saving.value = true
        saveError.value = null
        viewModelScope.launch {
            try {
                val write = OnboardingPlan.placementWrite(placement, groups)
                write.cipherGroups.forEach { graph.progress.finishCipher(it) }
                write.unlockStage?.let { graph.progress.setStageUnlocked(it) }
                graph.settings.update {
                    it.copy(
                        onboarded = true,
                        dailyGoalXp = pace.xp,
                        reminderHour = hour,
                        remindersOn = remindersOn,
                        legend = legend,
                        realName = realName,
                        birthday = birthday,
                    )
                }
                saving.value = false
                onDone()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                saving.value = false
                saveError.value = "Your choices did not save. Try again."
            }
        }
    }
}
