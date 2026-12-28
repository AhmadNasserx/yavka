package app.legenda.core.engine.text

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class IslandTextTest {

    private val male = LegendValues(
        first = "Алексе\u0301й",
        patronymic = "Дми\u0301триевич",
        surname = "Соколо\u0301в",
        gender = "m",
        town = "Каза\u0301нь",
        townPrep = "в Каза\u0301ни",
        townGen = "из Каза\u0301ни",
        job = "перево\u0301дчик",
        jobInstr = "перево\u0301дчиком",
    )

    private val female = male.copy(first = "А\u0301нна", surname = "Снегирёва", gender = "f")

    @Test
    fun fillsBuiltInSlots() {
        assertEquals(
            "Меня зову\u0301т Алексе\u0301й Соколо\u0301в, я перево\u0301дчик из Каза\u0301ни.",
            IslandText.render(
                "Меня зову\u0301т {first} {surname}, я {job} {townGen}.",
                male,
                emptyMap(),
            ),
        )
    }

    @Test
    fun fillsIslandSlots() {
        assertEquals(
            "Я пью чай без са\u0301хара.",
            IslandText.render("Я пью {drink}.", male, mapOf("drink" to "чай без са\u0301хара")),
        )
    }

    @Test
    fun genderVariantFollowsLegendGender() {
        val line = "Я {g:роди\u0301лся|родила\u0301сь} {townPrep}."
        assertEquals("Я роди\u0301лся в Каза\u0301ни.", IslandText.render(line, male, emptyMap()))
        assertEquals("Я родила\u0301сь в Каза\u0301ни.", IslandText.render(line, female, emptyMap()))
    }

    @Test
    fun capitalisesValueAtStartOfLine() {
        assertEquals(
            "Чай без са\u0301хара.",
            IslandText.render("{drink} без са\u0301хара.", male, mapOf("drink" to "чай")),
        )
        assertEquals(
            "Алексе\u0301й живёт здесь.",
            IslandText.render("{first} живёт здесь.", male, emptyMap()),
        )
    }

    @Test
    fun capitalisesValueAfterSentenceEnd() {
        val slots = mapOf("drink" to "чай")
        assertEquals("Да. Чай дома.", IslandText.render("Да. {drink} дома.", male, slots))
        assertEquals("Да! Чай дома.", IslandText.render("Да! {drink} дома.", male, slots))
        assertEquals("Ну? Чай дома.", IslandText.render("Ну? {drink} дома.", male, slots))
    }

    @Test
    fun doesNotCapitaliseMidSentence() {
        assertEquals(
            "Я пью чай.",
            IslandText.render("Я пью {drink}.", male, mapOf("drink" to "чай")),
        )
    }

    @Test
    fun capitalisesGenderVariantAtStart() {
        assertEquals(
            "Роди\u0301лся здесь.",
            IslandText.render("{g:роди\u0301лся|родила\u0301сь} здесь.", male, emptyMap()),
        )
    }

    @Test
    fun unknownPlaceholderIsRemovedWithoutBraces() {
        val result = IslandText.render("Привет, {nope}!", male, emptyMap())
        assertEquals("Привет, !", result)
        assertFalse(result.contains('{') || result.contains('}'))
    }

    @Test
    fun lineWithoutPlaceholdersIsUnchanged() {
        assertEquals("Здравствуйте.", IslandText.render("Здравствуйте.", male, emptyMap()))
    }

    @Test
    fun repeatedAndAdjacentPlaceholdersAreAllFilled() {
        assertEquals(
            "Алексе\u0301й Алексе\u0301й.",
            IslandText.render("{first} {first}.", male, emptyMap()),
        )
        assertEquals("Чайчай", IslandText.render("{drink}{drink}", male, mapOf("drink" to "чай")))
    }

    @Test
    fun englishValuesFillTheSameWay() {
        val english = LegendValues(
            first = "Alexei",
            patronymic = "Dmitrievich",
            surname = "Sokolov",
            gender = "m",
            town = "Kazan",
            townPrep = "in Kazan",
            townGen = "from Kazan",
            job = "translator",
            jobInstr = "translator",
        )
        assertEquals(
            "My name is Alexei Sokolov, a translator from Kazan.",
            IslandText.render("My name is {first} {surname}, a {job} {townGen}.", english, emptyMap()),
        )
    }
}
