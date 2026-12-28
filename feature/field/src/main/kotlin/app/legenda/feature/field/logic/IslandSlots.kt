package app.legenda.feature.field.logic

import app.legenda.core.engine.model.Island
import app.legenda.core.engine.model.Pair2
import app.legenda.core.engine.model.Slot

/**
 * Slot choices live in the legend profile as "islandId.key" = option ru, and "islandId.owned" = "yes".
 * The key "owned" is reserved, so it is never read as a slot.
 */
object IslandSlots {
    const val OWNED = "owned"
    const val YES = "yes"

    fun savedKey(islandId: String, key: String): String = "$islandId.$key"

    fun ownedKey(islandId: String): String = savedKey(islandId, OWNED)

    fun isOwned(islandId: String, saved: Map<String, String>): Boolean = saved[ownedKey(islandId)] == YES

    /** Slot key to the chosen option. A stale or missing value falls back to the first option. */
    fun chosen(island: Island, saved: Map<String, String>): Map<String, Pair2> =
        island.slots.filter { it.key != OWNED && it.options.isNotEmpty() }.associate { slot ->
            slot.key to optionFor(island.id, slot, saved)
        }

    /** The text each slot shows in Russian or English. */
    fun texts(island: Island, saved: Map<String, String>, english: Boolean): Map<String, String> =
        chosen(island, saved).mapValues { (_, option) -> if (english) option.en else option.ru }

    fun withChoice(saved: Map<String, String>, islandId: String, key: String, ru: String): Map<String, String> =
        saved + (savedKey(islandId, key) to ru)

    fun withOwned(saved: Map<String, String>, islandId: String, owned: Boolean): Map<String, String> =
        if (owned) saved + (ownedKey(islandId) to YES) else saved - ownedKey(islandId)

    private fun optionFor(islandId: String, slot: Slot, saved: Map<String, String>): Pair2 {
        val ru = saved[savedKey(islandId, slot.key)]
        return slot.options.firstOrNull { it.ru == ru } ?: slot.options.first()
    }
}
