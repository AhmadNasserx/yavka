package app.legenda.core.data

import app.legenda.core.engine.model.Alphabet
import app.legenda.core.engine.model.CourseIndex
import app.legenda.core.engine.model.CourseUnit
import app.legenda.core.engine.model.LegendPack
import app.legenda.core.engine.model.MethodPack
import app.legenda.core.engine.model.SurvivalPack
import app.legenda.core.engine.model.TrayPack

interface CourseRepository {
    suspend fun index(): CourseIndex
    suspend fun unit(id: String): CourseUnit
    suspend fun alphabet(): Alphabet
    suspend fun legend(): LegendPack
    suspend fun trays(): TrayPack
    suspend fun survival(): SurvivalPack
    suspend fun methods(): MethodPack
}
