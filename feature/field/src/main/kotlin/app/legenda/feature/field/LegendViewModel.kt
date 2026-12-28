package app.legenda.feature.field

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.legenda.core.data.AppGraph
import app.legenda.core.data.LegendProfile
import app.legenda.core.engine.model.LegendPack
import app.legenda.feature.field.logic.IslandSlots
import app.legenda.feature.field.logic.LegendIdentity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.random.Random

data class LegendUi(
    val loading: Boolean = true,
    val failed: Boolean = false,
    val pack: LegendPack? = null,
    val profile: LegendProfile? = null,
) {
    fun owned(islandId: String): Boolean = profile?.let { IslandSlots.isOwned(islandId, it.slots) } ?: false
}

class LegendViewModel(private val graph: AppGraph) : ViewModel() {
    private val mutable = MutableStateFlow(LegendUi())
    val ui: StateFlow<LegendUi> = mutable.asStateFlow()

    init {
        viewModelScope.launch {
            graph.settings.settings.collect { settings ->
                mutable.value = mutable.value.copy(profile = settings.legend)
            }
        }
        viewModelScope.launch { load() }
    }

    fun reload() {
        mutable.value = mutable.value.copy(loading = true, failed = false)
        viewModelScope.launch { load() }
    }

    private suspend fun load() {
        try {
            val pack = graph.course.legend()
            mutable.value = mutable.value.copy(loading = false, pack = pack)
            graph.settings.update { settings ->
                if (settings.legend != null) settings else settings.copy(legend = LegendIdentity.create(pack, Random.Default))
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            mutable.value = mutable.value.copy(loading = false, failed = true)
        }
    }

    fun setGender(gender: String) = edit { pack, profile -> LegendIdentity.withGender(profile, pack, gender) }

    fun nextName() = edit { pack, profile -> LegendIdentity.nextName(profile, pack) }

    fun nextTown() = edit { pack, profile -> LegendIdentity.nextTown(profile, pack) }

    fun nextJob() = edit { pack, profile -> LegendIdentity.nextJob(profile, pack) }

    /** Saves at once. The change is made inside update, so slots and other settings are kept. */
    private fun edit(change: (LegendPack, LegendProfile) -> LegendProfile) {
        val pack = mutable.value.pack ?: return
        viewModelScope.launch {
            graph.settings.update { settings ->
                val profile = settings.legend ?: return@update settings
                settings.copy(legend = change(pack, profile))
            }
        }
    }

    companion object {
        fun factory(application: Application): ViewModelProvider.Factory = viewModelFactory {
            initializer { LegendViewModel(AppGraph.get(application)) }
        }
    }
}
