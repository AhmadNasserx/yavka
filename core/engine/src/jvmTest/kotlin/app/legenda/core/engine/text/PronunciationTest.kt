package app.legenda.core.engine.text

import app.legenda.core.engine.session.ContentUnits
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PronunciationTest {

    private val stress = '\u0301'

    @Test
    fun targetWords() {
        val targets = listOf(
            "приве\u0301т" to "pree-VYET",
            "спаси\u0301бо" to "spa-SEE-ba",
            "хорошо\u0301" to "kha-ra-SHO",
            "здра\u0301вствуйте" to "ZDRAST-vooy-tye",
            "молоко\u0301" to "ma-la-KO",
            "что" to "shto",
            "нет" to "nyet",
            "да" to "da",
            "ты" to "ti",
            "вы" to "vi",
            "его\u0301" to "ye-VO",
            "сего\u0301дня" to "sye-VOD-nya",
            "коне\u0301чно" to "ka-NYESH-na",
            "пожа\u0301луйста" to "pa-ZHAL-sta",
            "со\u0301лнце" to "SON-tse",
            "се\u0301рдце" to "SYER-tse",
            "ру\u0301сский" to "ROOS-kee",
            "кра\u0301сный" to "KRAS-niy",
            "чай" to "chai",
            "вокза\u0301л" to "vag-ZAL",
            "друг" to "drook",
            "год" to "got",
            "муж" to "moosh",
            "хлеб" to "khlyep",
            "сде\u0301лать" to "ZDYE-lat",
            "учи\u0301ться" to "oo-CHEE-tsa",
            "в шко\u0301лу" to "f SHKO-loo",
            "лёгкий" to "LYOKH-kee",
            "кафе\u0301" to "ka-FE",
            "пра\u0301здник" to "PRAZ-neek",
            "счёт" to "shchot",
            "ещё" to "ye-SHCHO",
            "жена\u0301" to "zhe-NA",
            "шесть" to "shest",
            "ию\u0301нь" to "ee-YOON",
            "объе\u0301кт" to "ab-YEKT",
            "большо\u0301й" to "bal-SHOY",
        )
        for ((ru, expected) in targets) {
            assertEquals(ru, expected, Pronunciation.of(ru))
        }
    }

    @Test
    fun moreWords() {
        assertEquals("ye-VO", Pronunciation.of("его\u0301"))
        assertEquals("YOL-ka", Pronunciation.of("ёлка"))
        assertEquals("zhe-na", Pronunciation.of("жена"))
        assertEquals("ees-za", Pronunciation.of("из-за"))
        assertEquals("KTO-ta", Pronunciation.of("кто\u0301-то"))
        assertEquals("pa-ROOS-kee", Pronunciation.of("по-ру\u0301сски"))
        assertEquals("ab-YEKT", Pronunciation.of("объе\u0301кт"))
        assertEquals("VA-na", Pronunciation.of("ва\u0301нна"))
        assertEquals("STAR-shee", Pronunciation.of("ста\u0301рший"))
        assertEquals("PO-yest", Pronunciation.of("по\u0301езд"))
        assertEquals("dosht", Pronunciation.of("дождь"))
        assertEquals("KO-fe", Pronunciation.of("ко\u0301фе"))
    }

    @Test
    fun punctuationAndMixedTextKeepTheirShape() {
        assertEquals("mye-NYA za-VOOT akh-MYET.", Pronunciation.of("Меня\u0301 зову\u0301т Ахме\u0301д."))
        assertEquals("pree-VYET!", Pronunciation.of("приве\u0301т!"))
        assertEquals("kak dye-LA?", Pronunciation.of("как дела\u0301?"))
        assertEquals("ya — zhe-NA.", Pronunciation.of("я — жена\u0301."))
        assertEquals("pree-VYET, Anna: meer; OK", Pronunciation.of("приве\u0301т, Anna: мир; OK"))
        assertEquals("Hello, meer 42", Pronunciation.of("Hello, мир 42"))
        assertEquals("", Pronunciation.of(""))
        assertEquals("123 ... ", Pronunciation.of("123 ... "))
    }

    @Test
    fun doubleConsonantsAreWrittenOnce() {
        val cases = listOf(
            "алло\u0301" to "a-LO",
            "суббо\u0301та" to "soo-BO-ta",
            "пи\u0301цца" to "PEE-tsa",
            "ва\u0301нная" to "VA-na-ya",
            "идти\u0301" to "ee-TEE",
            "хо\u0301бби" to "KHO-bee",
            "колле\u0301га" to "ka-LYE-ga",
            "профе\u0301ссия" to "pra-FYE-see-ya",
            "пассажи\u0301р" to "pa-sa-ZHIR",
            "совреме\u0301нный" to "sa-vrye-MYE-niy",
            "одновреме\u0301нно" to "ad-na-vrye-MYE-na",
            "отде\u0301л" to "a-DYEL",
            "пятьдеся\u0301т" to "pya-dye-SYAT",
            "режиссёр" to "rye-zhi-SYOR",
            "стелла\u0301ж" to "stye-LASH",
        )
        for ((ru, expected) in cases) assertEquals(ru, expected, Pronunciation.of(ru))
    }

    @Test
    fun aiAndOiReadAsAiUnlessStressedOy() {
        val cases = listOf(
            "файл" to "fahyl",
            "хайп" to "khahyp",
            "вайб" to "vahyp",
            "чай" to "chai",
            "трамва\u0301й" to "tram-VAI",
            "тайни\u0301к" to "tai-NEEK",
            "пойти\u0301" to "pai-TEE",
            "укра\u0301дкой" to "oo-KRAT-kai",
            "яйцо\u0301" to "yai-TSO",
            "большо\u0301й" to "bal-SHOY",
        )
        for ((ru, expected) in cases) assertEquals(ru, expected, Pronunciation.of(ru))
    }

    @Test
    fun hardEOnlyInListedWholeWords() {
        val cases = listOf(
            "купе\u0301" to "koo-PE",
            "купе\u0301ц" to "koo-PYETS",
            "сейф" to "seyf",
            "бассе\u0301йн" to "ba-SEYN",
            "те\u0301зис" to "TE-zees",
            "тест" to "test",
            "темп" to "temp",
            "шоссе\u0301" to "sha-SE",
            "пюре\u0301" to "pyoo-RE",
            "моде\u0301ль" to "ma-DEL",
            "температу\u0301ра" to "tyem-pye-ra-TOO-ra",
            "ого\u0301" to "a-GO",
        )
        for ((ru, expected) in cases) assertEquals(ru, expected, Pronunciation.of(ru))
    }

    @Test
    fun hardEInCaseFormsAndPrefixes() {
        val cases = listOf(
            "в оте\u0301ле" to "v a-TE-lye",
            "интерне\u0301те" to "een-ter-NE-tye",
            "компью\u0301тере" to "kamp-YOO-te-rye",
            "ме\u0301неджера" to "ME-ned-zhe-ra",
            "кофе\u0301йни" to "ka-FEY-nee",
            "кафе\u0301йня" to "ka-FEY-nya",
            "кофемаши\u0301на" to "ka-fe-ma-SHI-na",
            "те\u0301сто" to "TYES-ta",
            "купе\u0301ц" to "koo-PYETS",
        )
        for ((ru, expected) in cases) assertEquals(ru, expected, Pronunciation.of(ru))
    }

    @Test
    fun courseTextInvariants() {
        val texts = courseTexts()
        assertTrue("expected course text", texts.size > 1000)
        for (ru in texts) {
            val result = Pronunciation.of(ru)
            assertFalse("Cyrillic left in: $ru -> $result", result.any { isCyrillic(it) })
            assertFalse("stress mark left in: $ru -> $result", result.contains(stress))
            assertFalse("empty syllable in: $ru -> $result", result.contains("--"))
            for (token in result.split(' ')) {
                assertFalse("empty syllable at edge: $ru -> $result", token.startsWith("-") || token.endsWith("-"))
            }
            if (ru.any { isCyrillic(it) }) {
                assertTrue("blank result for: $ru", result.isNotBlank())
            }
        }
        for (ru in texts) {
            for (token in ru.split(' ')) {
                val word = token.filter { isCyrillic(it) || it == stress || it == '-' }.trim('-')
                if (!word.contains(stress)) continue
                val syllables = Pronunciation.of(word).split('-')
                if (syllables.size < 2) continue
                val capitals = syllables.count { syllable -> syllable.any { it.isUpperCase() } }
                assertEquals("capitalised syllables in $word -> ${syllables.joinToString("-")}", 1, capitals)
            }
        }
    }

    /** Every "ru" and "titleRu" string in the course units and extras. */
    private fun courseTexts(): List<String> {
        val texts = mutableListOf<String>()
        val json = Json { ignoreUnknownKeys = true }
        val content = ContentUnits.unitsDirectory().parentFile
        val folders = listOf(ContentUnits.unitsDirectory(), File(content, "extras"))
        for (folder in folders) {
            folder.listFiles { file -> file.name.endsWith(".json") }.orEmpty().forEach { file ->
                collectRu(json.parseToJsonElement(file.readText(Charsets.UTF_8)), texts)
            }
        }
        return texts
    }

    private fun collectRu(element: JsonElement, out: MutableList<String>) {
        when (element) {
            is JsonObject -> element.forEach { (key, value) ->
                val text = (value as? JsonPrimitive)?.takeIf { it.isString }?.content
                if ((key == "ru" || key == "titleRu") && text != null) out += text else collectRu(value, out)
            }
            is JsonArray -> element.forEach { collectRu(it, out) }
            else -> Unit
        }
    }

    private fun isCyrillic(c: Char): Boolean = c in '\u0410'..'\u044F' || c == '\u0401' || c == '\u0451'
}
