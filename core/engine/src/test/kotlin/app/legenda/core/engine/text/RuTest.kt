package app.legenda.core.engine.text

import org.junit.Assert.assertEquals
import org.junit.Test

class RuTest {

    @Test
    fun stripRemovesEveryStressMark() {
        assertEquals("привет", Ru.strip("приве\u0301т"))
        assertEquals("как то", Ru.strip("ка\u0301к то\u0301"))
    }

    @Test
    fun stripKeepsYoAndCase() {
        assertEquals("Ёлка", Ru.strip("Ё\u0301лка"))
    }

    @Test
    fun normalizeLowercasesStripsAndMapsYo() {
        assertEquals("елка еж", Ru.normalize("Ёлка, ёж!"))
        assertEquals("привет", Ru.normalize("Приве\u0301т"))
    }

    @Test
    fun normalizeDropsPunctuationAndCollapsesSpaces() {
        assertEquals("да нет", Ru.normalize("  Да ,,   нет.  "))
        assertEquals("", Ru.normalize(" ?! "))
        assertEquals("", Ru.normalize(""))
    }

    @Test
    fun normalizeKeepsInnerHyphenInsideWords() {
        assertEquals("как-то", Ru.normalize("Как-то!"))
        assertEquals("как-то", Ru.normalize("ка\u0301к-то\u0301"))
        assertEquals("перевод-чик", Ru.normalize("перевод-чик"))
    }

    @Test
    fun normalizeDropsStandaloneDashes() {
        assertEquals("дом школа", Ru.normalize("дом - школа"))
        assertEquals("дом школа", Ru.normalize("дом \u2014 школа"))
        assertEquals("дом", Ru.normalize("дом-"))
        assertEquals("дом", Ru.normalize("-дом"))
        assertEquals("", Ru.normalize("-"))
    }

    @Test
    fun normalizeMapsUnicodeHyphensToHyphen() {
        assertEquals("как-то", Ru.normalize("как\u2010то"))
    }

    @Test
    fun tokensKeepStressAndCase() {
        assertEquals(listOf("Приве\u0301т", "как", "дела\u0301"), Ru.tokens("Приве\u0301т, как дела\u0301?"))
    }

    @Test
    fun tokensKeepInnerHyphenAndDropStandaloneDashes() {
        assertEquals(listOf("как-то", "да"), Ru.tokens("как-то \u2014 да"))
        assertEquals(listOf("да"), Ru.tokens("- да -"))
    }

    @Test
    fun tokensOfBlankTextAreEmpty() {
        assertEquals(emptyList<String>(), Ru.tokens("  ...  "))
    }

    @Test
    fun latinTransliteratesPassportStyle() {
        assertEquals("Alexei", Ru.latin("Алексе\u0301й"))
        assertEquals("Sokolov", Ru.latin("Соколо\u0301в"))
        assertEquals("Yulia", Ru.latin("Юлия"))
        assertEquals("Andrei", Ru.latin("Андре\u0301й"))
        assertEquals("Dmitry", Ru.latin("Дмитрий"))
        assertEquals("Ryabinin", Ru.latin("Ряби\u0301нин"))
        assertEquals("Snegiryova", Ru.latin("Снегирёва"))
    }

    @Test
    fun latinHandlesKsAndHardLetters() {
        assertEquals("Maxim", Ru.latin("Макси\u0301м"))
        assertEquals("Xenia", Ru.latin("Ксения"))
        assertEquals("Zhukov", Ru.latin("Жуков"))
        assertEquals("Shchuka", Ru.latin("Щука"))
        assertEquals("Kharkov", Ru.latin("Харьков"))
        assertEquals("Ilyas", Ru.latin("Ильяс"))
    }

    @Test
    fun latinIotatedLettersDependOnContext() {
        assertEquals("Yelena", Ru.latin("Еле\u0301на"))
        assertEquals("Lyosha", Ru.latin("Лёша"))
        assertEquals("Yolka", Ru.latin("Ёлка"))
        assertEquals("Olga", Ru.latin("О\u0301льга"))
        assertEquals("Maria", Ru.latin("Мари\u0301я"))
    }

    @Test
    fun latinDropsSoftAndHardSigns() {
        assertEquals("obyekt", Ru.latin("объект"))
        assertEquals("Belozyorov", Ru.latin("Белозёров"))
    }

    @Test
    fun latinKeepsCapitalsAndKeepsOtherText() {
        assertEquals("IVAN", Ru.latin("ИВАН"))
        assertEquals("Ivan Petrov", Ru.latin("Иван Петров"))
        assertEquals("Ivan-Petr", Ru.latin("Иван-Петр"))
        assertEquals("Ivan 25", Ru.latin("Иван 25"))
    }
}
