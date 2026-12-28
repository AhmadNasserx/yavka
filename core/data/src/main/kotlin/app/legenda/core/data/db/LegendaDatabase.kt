package app.legenda.core.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        CardEntity::class,
        DayEntity::class,
        StepEntity::class,
        OrderEntity::class,
        GameEntity::class,
        CipherEntity::class,
        TotalsEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class LegendaDatabase : RoomDatabase() {
    abstract fun cards(): CardDao
    abstract fun days(): DayDao
    abstract fun steps(): StepDao
    abstract fun orders(): OrderDao
    abstract fun games(): GameDao
    abstract fun cipher(): CipherDao
    abstract fun totals(): TotalsDao

    companion object {
        const val FILE_NAME = "legenda.db"

        fun build(context: Context): LegendaDatabase =
            Room.databaseBuilder(context.applicationContext, LegendaDatabase::class.java, FILE_NAME).build()

        fun inMemory(context: Context): LegendaDatabase =
            Room.inMemoryDatabaseBuilder(context.applicationContext, LegendaDatabase::class.java).build()
    }
}
