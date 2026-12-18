package io.github.lifeofaitor.kitapagon.core.language

import kotlin.test.Test
import kotlin.test.assertEquals

class BasqueNumbersTest {
    // 1994, 1995, 5 and 7 are the examples of rule 37 of Euskaltzaindia.
    @Test
    fun theEndingOfAYearDependsOnHowItIsSaid() {
        val years = listOf(1994, 1995, 2000, 2021, 2025, 2026, 2027, 2028, 2029, 2030, 2031, 2035, 2040, 2100)

        assertEquals(
            listOf(
                "1994ko",
                "1995eko",
                "2000ko",
                "2021eko",
                "2025eko",
                "2026ko",
                "2027ko",
                "2028ko",
                "2029ko",
                "2030eko",
                "2031ko",
                "2035eko",
                "2040ko",
                "2100eko",
            ),
            years.map(BasqueNumbers::of),
        )
    }

    @Test
    fun theDaysOfAPeriodToo() {
        assertEquals("5etik 7ra", "${BasqueNumbers.from(5)} ${BasqueNumbers.to(7)}")
        assertEquals("1etik 15era", "${BasqueNumbers.from(1)} ${BasqueNumbers.to(15)}")
        assertEquals("11tik 20ra", "${BasqueNumbers.from(11)} ${BasqueNumbers.to(20)}")
        assertEquals("21etik 30era", "${BasqueNumbers.from(21)} ${BasqueNumbers.to(30)}")
    }

    @Test
    fun elevenAndThirtyOneAlreadyEndInTheArticle() {
        val withoutArticle = (1..31).filter { day -> BasqueNumbers.the(day) == "$day" }

        assertEquals(listOf(11, 31), withoutArticle)
        assertEquals("7a", BasqueNumbers.the(7))
    }
}
