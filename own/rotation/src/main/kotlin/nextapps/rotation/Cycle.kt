package nextapps.rotation

import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

enum class Kind { DAY1, WORK, CLEAR, LEAVE }

data class Rotation(val day1: Int, val work: Int, val clear: Int, val leave: Int) {

    fun length(kind: Kind): Int = when (kind) {
        Kind.DAY1 -> day1
        Kind.WORK -> work
        Kind.CLEAR -> clear
        Kind.LEAVE -> leave
    }

    val total: Int get() = day1 + work + clear + leave

    fun next(kind: Kind): Kind = when (kind) {
        Kind.DAY1 -> Kind.WORK
        Kind.WORK -> Kind.CLEAR
        Kind.CLEAR -> Kind.LEAVE
        Kind.LEAVE -> Kind.DAY1
    }

    fun previous(kind: Kind): Kind = when (kind) {
        Kind.DAY1 -> Kind.LEAVE
        Kind.WORK -> Kind.DAY1
        Kind.CLEAR -> Kind.WORK
        Kind.LEAVE -> Kind.CLEAR
    }

    companion object {
        val DEFAULT = Rotation(day1 = 1, work = 4, clear = 1, leave = 3)
    }
}

/**
 * A change made by hand. By default it touches that one day only and the cycle
 * goes on as before; with [restart] the cycle starts again from that day.
 */
data class Override(val date: LocalDate, val kind: Kind, val restart: Boolean = false)

/** One square of the month grid. */
data class DayCell(val date: LocalDate, val kind: Kind?, val inMonth: Boolean)

data class Segment(val start: LocalDate, val kind: Kind, val days: Int) {
    /** First day of the state that follows this one. */
    val end: LocalDate get() = start.plusDays(days.toLong())
}

data class Snapshot(
    val kind: Kind,
    val dayIndex: Int,
    val daysLeft: Int,
    val nextKind: Kind,
    val nextDate: LocalDate,
    val leaveStart: LocalDate?,
    val leaveEnd: LocalDate?,
    /** The Report Day that follows the vacation. */
    val returnDate: LocalDate?,
    /** The first Work day after that. */
    val nextShift: LocalDate?
) {
    val onLeave: Boolean get() = kind == Kind.LEAVE
}

object Cycle {

    /** Dates follow the time zone of the phone. */
    val ZONE: ZoneId get() = ZoneId.systemDefault()

    fun today(): LocalDate = LocalDate.now(ZONE)

    /** Where counting stops when the whole cycle is one state. */
    private const val LONGEST = 366L

    /** The state the cycle gives a date, before single-day changes. */
    private fun cycleKind(rotation: Rotation, anchor: LocalDate, overrides: List<Override>, date: LocalDate): Kind? {
        if (rotation.total <= 0) return null
        var start = anchor
        var kind = Kind.DAY1
        val restart = overrides.filter { it.restart && !it.date.isAfter(date) }.maxByOrNull { it.date }
        if (restart != null) {
            if (restart.date == date) return restart.kind
            start = restart.date
            kind = restart.kind
            // A state that lasts no days in the cycle still holds the one day it was put on.
            if (rotation.length(kind) == 0) {
                start = start.plusDays(1)
                kind = rotation.next(kind)
            }
        }
        // Whole cycles are skipped by arithmetic, so a start date years away works the same.
        var offset = Math.floorMod(ChronoUnit.DAYS.between(start, date), rotation.total.toLong()).toInt()
        while (offset >= rotation.length(kind)) {
            offset -= rotation.length(kind)
            kind = rotation.next(kind)
        }
        return kind
    }

    /** What one date is, with changes made by hand. */
    fun kindOn(rotation: Rotation, anchor: LocalDate, overrides: List<Override>, date: LocalDate): Kind? {
        if (rotation.total <= 0) return null
        return overrides.lastOrNull { !it.restart && it.date == date }?.kind
            ?: cycleKind(rotation, anchor, overrides, date)
    }

    /** The states around and after today, in order: the first one is today's. */
    fun timeline(
        rotation: Rotation,
        anchor: LocalDate,
        overrides: List<Override>,
        today: LocalDate,
        limit: Int = 16
    ): List<Segment> {
        fun at(date: LocalDate) = kindOn(rotation, anchor, overrides, date)
        val kind = at(today) ?: return emptyList()
        var start = today
        while (at(start.minusDays(1)) == kind && ChronoUnit.DAYS.between(start, today) < LONGEST) start = start.minusDays(1)
        val out = ArrayList<Segment>()
        var current: Kind = kind
        while (out.size < limit) {
            var end = start.plusDays(1)
            while (at(end) == current && ChronoUnit.DAYS.between(start, end) < LONGEST) end = end.plusDays(1)
            out.add(Segment(start, current, ChronoUnit.DAYS.between(start, end).toInt()))
            start = end
            current = at(end)!!
        }
        return out
    }

    /** The state of each of the next [count] days, starting at [first]. */
    fun days(
        rotation: Rotation,
        anchor: LocalDate,
        overrides: List<Override>,
        first: LocalDate,
        count: Int
    ): List<Pair<LocalDate, Kind>> = (0 until count).mapNotNull { n ->
        val date = first.plusDays(n.toLong())
        kindOn(rotation, anchor, overrides, date)?.let { date to it }
    }

    /**
     * The 42 squares of a month, Sunday first, including the days of the
     * neighbouring months that fill the first and last week.
     */
    fun monthGrid(
        rotation: Rotation,
        anchor: LocalDate,
        overrides: List<Override>,
        year: Int,
        month: Int
    ): List<DayCell> {
        val first = LocalDate.of(year, month, 1)
        // DayOfWeek is Monday=1..Sunday=7, so value % 7 is the number of days
        // since the Sunday that starts the week.
        val start = first.minusDays((first.dayOfWeek.value % 7).toLong())
        val days = days(rotation, anchor, overrides, start, 42)
        val cells = ArrayList<DayCell>(42)
        for (i in 0 until 42) {
            val date = start.plusDays(i.toLong())
            cells.add(DayCell(date, days.getOrNull(i)?.second, date.monthValue == month))
        }
        return cells
    }

    fun snapshot(
        rotation: Rotation,
        anchor: LocalDate,
        overrides: List<Override>,
        today: LocalDate
    ): Snapshot? {
        if (rotation.total <= 0) return null
        val segments = timeline(rotation, anchor, overrides, today)
        val index = segments.indexOfFirst { !today.isBefore(it.start) && today.isBefore(it.end) }
        if (index < 0) return null
        val current = segments[index]
        val dayIndex = ChronoUnit.DAYS.between(current.start, today).toInt() + 1
        val next = segments.getOrNull(index + 1)
        val leave = if (current.kind == Kind.LEAVE) {
            current
        } else {
            segments.drop(index + 1).firstOrNull { it.kind == Kind.LEAVE }
        }
        val returnDate = leave?.end
        val nextShift = if (returnDate == null) {
            null
        } else {
            segments.firstOrNull { it.kind == Kind.WORK && !it.start.isBefore(returnDate) }?.start
        }
        return Snapshot(
            kind = current.kind,
            dayIndex = dayIndex,
            daysLeft = current.days - dayIndex + 1,
            nextKind = next?.kind ?: rotation.next(current.kind),
            nextDate = current.end,
            leaveStart = leave?.start,
            leaveEnd = leave?.end?.minusDays(1),
            returnDate = returnDate,
            nextShift = nextShift
        )
    }
}
