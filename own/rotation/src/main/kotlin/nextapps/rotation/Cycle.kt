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

/** One date that starts a given state, overriding the rotation from there on. */
data class Override(val date: LocalDate, val kind: Kind)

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

    /**
     * The states from today onwards, in order, with overrides cutting a state
     * short and restarting the rotation on the date they name.
     */
    fun timeline(
        rotation: Rotation,
        anchor: LocalDate,
        overrides: List<Override>,
        today: LocalDate,
        limit: Int = 16
    ): List<Segment> {
        var start = anchor
        var kind = Kind.DAY1

        val latest = overrides.filter { !it.date.isAfter(today) }.maxByOrNull { it.date }
        if (latest != null) {
            start = latest.date
            kind = latest.kind
        }

        // An anchor the user picked in the future still has to resolve.
        var guard = 0
        while (today.isBefore(start) && guard++ < 2000) {
            kind = rotation.previous(kind)
            start = start.minusDays(rotation.length(kind).toLong())
        }

        val out = ArrayList<Segment>()
        var cursor = start
        var current = kind
        guard = 0
        while (out.size < limit && guard++ < 400) {
            val length = rotation.length(current)
            if (length <= 0) {
                current = rotation.next(current)
                continue
            }
            val natural = cursor.plusDays(length.toLong())
            val cut = overrides
                .filter { it.date.isAfter(cursor) && it.date.isBefore(natural) }
                .minByOrNull { it.date }
            val end = cut?.date ?: natural
            val days = ChronoUnit.DAYS.between(cursor, end).toInt()
            if (days > 0) out.add(Segment(cursor, current, days))
            cursor = end
            current = cut?.kind ?: rotation.next(current)
        }
        return out
    }

    /** The state of each of the next [count] days, starting today. */
    fun days(
        rotation: Rotation,
        anchor: LocalDate,
        overrides: List<Override>,
        today: LocalDate,
        count: Int
    ): List<Pair<LocalDate, Kind>> {
        val segments = timeline(rotation, anchor, overrides, today, limit = count + 8)
        val out = ArrayList<Pair<LocalDate, Kind>>(count)
        var i = 0
        for (n in 0 until count) {
            val date = today.plusDays(n.toLong())
            while (i < segments.size && !date.isBefore(segments[i].end)) i++
            val segment = segments.getOrNull(i) ?: break
            if (date.isBefore(segment.start)) break
            out.add(date to segment.kind)
        }
        return out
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
            segments.firstOrNull { it.kind == Kind.WORK && it.start.isAfter(returnDate) }?.start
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
