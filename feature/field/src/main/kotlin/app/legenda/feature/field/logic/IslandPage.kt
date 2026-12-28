package app.legenda.feature.field.logic

import app.legenda.core.data.LegendProfile
import app.legenda.core.engine.model.Island
import app.legenda.core.engine.model.LegendPack
import app.legenda.core.engine.text.IslandText

/** The lines of an island as the learner sees them, with the slots and identity filled in. */
object IslandPage {
    fun lines(island: Island, profile: LegendProfile, pack: LegendPack, english: Boolean): List<String> {
        val values = LegendIdentity.values(profile, pack, english)
        val slots = IslandSlots.texts(island, profile.slots, english)
        return island.lines.map { line ->
            IslandText.render(if (english) line.en else line.ru, values, slots)
        }
    }
}
