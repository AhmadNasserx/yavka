package app.legenda.feature.field.logic

import app.legenda.core.data.LegendProfile
import app.legenda.core.engine.model.Job
import app.legenda.core.engine.model.LegendName
import app.legenda.core.engine.model.LegendPack
import app.legenda.core.engine.model.Town
import app.legenda.core.engine.text.LegendValues
import app.legenda.core.engine.text.Ru
import kotlin.random.Random

/** Identity helpers: picking from legend.json and turning a profile into values for the island text. */
object LegendIdentity {
    const val MALE = "m"
    const val FEMALE = "f"

    fun namesFor(pack: LegendPack, gender: String): List<LegendName> = pack.names.filter { it.gender == gender }

    fun create(pack: LegendPack, random: Random): LegendProfile {
        val name = pack.names.random(random)
        val town = pack.towns.random(random)
        val job = pack.jobs.random(random)
        return LegendProfile(
            first = name.first,
            patronymic = name.patronymic,
            surname = name.surname,
            gender = name.gender,
            townRu = town.ru,
            jobRu = job.ru,
            slots = emptyMap(),
        )
    }

    fun withGender(profile: LegendProfile, pack: LegendPack, gender: String): LegendProfile {
        val name = namesFor(pack, gender).firstOrNull() ?: return profile
        return withName(profile, name)
    }

    fun nextName(profile: LegendProfile, pack: LegendPack): LegendProfile {
        val names = namesFor(pack, profile.gender)
        if (names.isEmpty()) return profile
        val index = names.indexOfFirst { it.first == profile.first && it.patronymic == profile.patronymic && it.surname == profile.surname }
        return withName(profile, names[if (index < 0) 0 else (index + 1) % names.size])
    }

    fun nextTown(profile: LegendProfile, pack: LegendPack): LegendProfile {
        if (pack.towns.isEmpty()) return profile
        val index = pack.towns.indexOfFirst { it.ru == profile.townRu }
        return profile.copy(townRu = pack.towns[if (index < 0) 0 else (index + 1) % pack.towns.size].ru)
    }

    fun nextJob(profile: LegendProfile, pack: LegendPack): LegendProfile {
        if (pack.jobs.isEmpty()) return profile
        val index = pack.jobs.indexOfFirst { it.ru == profile.jobRu }
        return profile.copy(jobRu = pack.jobs[if (index < 0) 0 else (index + 1) % pack.jobs.size].ru)
    }

    /** Values for the island text. Russian keeps the case forms; English uses the plain word and a transliterated name. */
    fun values(profile: LegendProfile, pack: LegendPack, english: Boolean): LegendValues {
        val town = townOf(profile, pack)
        val job = jobOf(profile, pack)
        if (!english) {
            return LegendValues(
                first = profile.first,
                patronymic = profile.patronymic,
                surname = profile.surname,
                gender = profile.gender,
                town = town?.ru ?: profile.townRu,
                townPrep = town?.prep ?: profile.townRu,
                townGen = town?.gen ?: profile.townRu,
                job = job?.ru ?: profile.jobRu,
                jobInstr = job?.instr ?: profile.jobRu,
            )
        }
        val townEn = town?.en ?: profile.townRu
        return LegendValues(
            first = Ru.latin(profile.first),
            patronymic = Ru.latin(profile.patronymic),
            surname = Ru.latin(profile.surname),
            gender = profile.gender,
            town = townEn,
            townPrep = "in $townEn",
            townGen = "from $townEn",
            job = job?.en ?: profile.jobRu,
            jobInstr = job?.en ?: profile.jobRu,
        )
    }

    fun townOf(profile: LegendProfile, pack: LegendPack): Town? = pack.towns.firstOrNull { it.ru == profile.townRu }

    fun jobOf(profile: LegendProfile, pack: LegendPack): Job? = pack.jobs.firstOrNull { it.ru == profile.jobRu }

    private fun withName(profile: LegendProfile, name: LegendName): LegendProfile = profile.copy(
        first = name.first,
        patronymic = name.patronymic,
        surname = name.surname,
        gender = name.gender,
    )
}
