package app.legenda.feature.home.logic

import app.legenda.core.engine.model.LegendPack
import kotlin.random.Random

/** Indexes into [LegendPack] lists. Stored as numbers so the choice survives rotation. */
data class IdentityDeal(val nameIndex: Int, val townIndex: Int, val jobIndex: Int)

object Identities {
    val GENDERS: List<String> = listOf("m", "f")

    fun namesFor(pack: LegendPack, gender: String): List<Int> =
        pack.names.indices.filter { pack.names[it].gender == gender }

    /** A new cover: a name of [gender], a town and a job. Never repeats the current name when another exists. */
    fun shuffle(pack: LegendPack, gender: String, current: IdentityDeal?, random: Random): IdentityDeal {
        val names = namesFor(pack, gender)
        val others = names.filter { it != current?.nameIndex }.ifEmpty { names }
        return IdentityDeal(
            nameIndex = others.random(random),
            townIndex = pack.towns.indices.random(random),
            jobIndex = pack.jobs.indices.random(random),
        )
    }

    /** Switches the gender of the cover. The town and the job stay, the name is drawn from the new set. */
    fun switchGender(pack: LegendPack, gender: String, current: IdentityDeal, random: Random): IdentityDeal =
        current.copy(nameIndex = namesFor(pack, gender).random(random))
}
