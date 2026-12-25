package nextapps.rotation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CycleTest {
    private val r = Rotation.DEFAULT // Report, Work x4, Handover, Vacation x3
    private val start = LocalDate.of(2026, 1, 1)
    private fun day(n: Long) = start.plusDays(n)
    private fun word(from: LocalDate, count: Int, o: List<Override> = emptyList(), rotation: Rotation = r) =
        Cycle.days(rotation, start, o, from, count).joinToString("") { it.second.name.take(1) }

    @Test fun nineDayCycle() = assertEquals("DWWWWCLLL" + "DWWWWCLLL", word(start, 18))

    @Test fun daysBeforeTheStart() = assertEquals("LLL" + "DWWWWCLLL", word(day(-3), 12))

    /** Bug in the first version: about four months after the start the calendar went empty. */
    @Test fun yearsAfterTheStart() {
        assertEquals("DWWWWCLLL", word(day(9L * 300), 9))
        assertEquals(42, Cycle.monthGrid(r, start, emptyList(), 2035, 6).count { it.kind != null })
        assertEquals(Kind.DAY1, Cycle.snapshot(r, start, emptyList(), day(9L * 300))!!.kind)
    }

    /** Bug in the first version: changing one day moved every day after it. */
    @Test fun oneDayChangeTouchesOneDay() =
        assertEquals("DWLWWCLLLD", word(start, 10, listOf(Override(day(2), Kind.LEAVE))))

    @Test fun restartMovesTheCycle() =
        assertEquals("DWDWWWWCLLLD", word(start, 12, listOf(Override(day(2), Kind.DAY1, restart = true))))

    /** Bug in the first version: a change on the day a state was due to end was ignored. */
    @Test fun restartOnABoundary() =
        assertEquals("DWWWWLLLDW", word(start, 10, listOf(Override(day(5), Kind.LEAVE, restart = true))))

    @Test fun restartOnAStateWithNoDays() =
        assertEquals("DCLL", word(start, 4, listOf(Override(day(1), Kind.CLEAR, restart = true)), Rotation(1, 2, 0, 3)))

    @Test fun emptyCycle() {
        assertNull(Cycle.snapshot(Rotation(0, 0, 0, 0), start, emptyList(), start))
        assertTrue(Cycle.monthGrid(Rotation(0, 0, 0, 0), start, emptyList(), 2026, 1).all { it.kind == null })
    }

    @Test fun onlyWorkNeverEnds() = assertEquals("WWWWW", word(start, 5, rotation = Rotation(0, 1, 0, 0)))

    /** Bug: with no Report Day the next work day was shown a whole cycle late. */
    @Test fun nextShiftWithoutAReportDay() =
        assertEquals(day(8), Cycle.snapshot(Rotation(0, 4, 1, 3), start, emptyList(), start)!!.nextShift)

    @Test fun snapshotOfTheThirdWorkDay() {
        val s = Cycle.snapshot(r, start, emptyList(), day(3))!!
        assertEquals(listOf(Kind.WORK, 3, 2), listOf(s.kind, s.dayIndex, s.daysLeft))
        assertEquals(listOf(day(6), day(8), day(9), day(10)), listOf(s.leaveStart, s.leaveEnd, s.returnDate, s.nextShift))
    }
}
