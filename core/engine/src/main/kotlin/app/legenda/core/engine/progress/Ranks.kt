package app.legenda.core.engine.progress

object Ranks {
    val all: List<Rank> = listOf(
        Rank(0, "Recruit", "Новобра́нец", 0),
        Rank(1, "Courier", "Курье́р", 150),
        Rank(2, "Observer", "Наблюда́тель", 500),
        Rank(3, "Listener", "Слуха́ч", 1200),
        Rank(4, "Go-between", "Связно́й", 2500),
        Rank(5, "Interpreter", "Перево́дчик", 5000),
        Rank(6, "Insider", "Свой челове́к", 9000),
        Rank(7, "Resident", "Резиде́нт", 15000),
        Rank(8, "Ghost", "Неви́димка", 24000),
        Rank(9, "Legend", "Леге́нда", 40000),
    )

    fun of(xp: Int): Rank = all.lastOrNull { it.minXp <= xp } ?: all.first()

    fun next(xp: Int): Rank? = all.firstOrNull { it.minXp > xp }
}
