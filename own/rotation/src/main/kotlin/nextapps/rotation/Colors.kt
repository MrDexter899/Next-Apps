package nextapps.rotation

/**
 * One colour per state, used everywhere that state is shown: the dot and label
 * on the widget, the cells of the nine-day strip, and the settings preview.
 */
object Colors {

    const val REPORT = 0xFFA9741F.toInt()   // ochre
    const val WORK = 0xFF6A5C97.toInt()     // indigo
    const val HANDOVER = 0xFF2F6E93.toInt() // teal blue
    const val VACATION = 0xFF3E8156.toInt() // forest

    const val ON_COLOUR = 0xFF000000.toInt()

    fun of(kind: Kind): Int = when (kind) {
        Kind.DAY1 -> REPORT
        Kind.WORK -> WORK
        Kind.CLEAR -> HANDOVER
        Kind.LEAVE -> VACATION
    }

    /** Full strength for today, a dark tint of the same hue for the days ahead. */
    fun cell(kind: Kind, today: Boolean): Int = if (today) full(kind) else muted(kind)

    fun textOn(kind: Kind, today: Boolean): Int = if (today) ON_COLOUR else of(kind)

    /**
     * The cell tint and today's ring. The drawable carries the tone; on
     * Android 12+ res/drawable-v31 swaps in the system's Material You tone for
     * the same name, so the palette follows the wallpaper without any code.
     */
    fun fill(kind: Kind): Int = when (kind) {
        Kind.DAY1 -> R.drawable.day_report
        Kind.WORK -> R.drawable.day_work
        Kind.CLEAR -> R.drawable.day_handover
        Kind.LEAVE -> R.drawable.day_vacation
    }

    fun ring(kind: Kind): Int = when (kind) {
        Kind.DAY1 -> R.drawable.ring_report
        Kind.WORK -> R.drawable.ring_work
        Kind.CLEAR -> R.drawable.ring_handover
        Kind.LEAVE -> R.drawable.ring_vacation
    }

    private fun full(kind: Kind): Int = when (kind) {
        Kind.DAY1 -> R.drawable.cell_report
        Kind.WORK -> R.drawable.cell_work
        Kind.CLEAR -> R.drawable.cell_handover
        Kind.LEAVE -> R.drawable.cell_vacation
    }

    private fun muted(kind: Kind): Int = when (kind) {
        Kind.DAY1 -> R.drawable.cell_report_m
        Kind.WORK -> R.drawable.cell_work_m
        Kind.CLEAR -> R.drawable.cell_handover_m
        Kind.LEAVE -> R.drawable.cell_vacation_m
    }
}
