package nextapps.rotation

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews

class WidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) manager.updateAppWidget(id, render(context, id))
        Scheduler.schedule(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle?
    ) {
        manager.updateAppWidget(appWidgetId, render(context, appWidgetId))
    }

    override fun onEnabled(context: Context) {
        Scheduler.schedule(context)
    }

    override fun onDisabled(context: Context) {
        Scheduler.cancel(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_TICK -> {
                refreshAll(context)
                Scheduler.schedule(context)
            }
            ACTION_PREV -> {
                Prefs.setMonthOffset(context, Prefs.monthOffset(context) - 1)
                refreshAll(context)
            }
            ACTION_NEXT -> {
                Prefs.setMonthOffset(context, Prefs.monthOffset(context) + 1)
                refreshAll(context)
            }
            ACTION_TODAY -> {
                Prefs.setMonthOffset(context, 0)
                refreshAll(context)
            }
        }
    }

    companion object {

        const val ACTION_TICK = "nextapps.rotation.TICK"
        const val ACTION_PREV = "nextapps.rotation.PREV"
        const val ACTION_NEXT = "nextapps.rotation.NEXT"
        const val ACTION_TODAY = "nextapps.rotation.TODAY"

        private const val WHITE = 0xFFFFFFFF.toInt()
        private const val NUM = 0xF2FFFFFF.toInt()
        private const val WORD = 0xF2FFFFFF.toInt()
        private const val NUM_DIM = 0x59FFFFFF.toInt()
        private const val WORD_DIM = 0xB3FFFFFF.toInt()

        private val WEEKDAYS = intArrayOf(
            R.id.wd0, R.id.wd1, R.id.wd2, R.id.wd3, R.id.wd4, R.id.wd5, R.id.wd6
        )

        private val CELLS = intArrayOf(
            R.id.cell0, R.id.cell1, R.id.cell2,
            R.id.cell3, R.id.cell4, R.id.cell5,
            R.id.cell6, R.id.cell7, R.id.cell8,
            R.id.cell9, R.id.cell10, R.id.cell11,
            R.id.cell12, R.id.cell13, R.id.cell14,
            R.id.cell15, R.id.cell16, R.id.cell17,
            R.id.cell18, R.id.cell19, R.id.cell20,
            R.id.cell21, R.id.cell22, R.id.cell23,
            R.id.cell24, R.id.cell25, R.id.cell26,
            R.id.cell27, R.id.cell28, R.id.cell29,
            R.id.cell30, R.id.cell31, R.id.cell32,
            R.id.cell33, R.id.cell34, R.id.cell35,
            R.id.cell36, R.id.cell37, R.id.cell38,
            R.id.cell39, R.id.cell40, R.id.cell41
        )

        private val FILLS = intArrayOf(
            R.id.fill0, R.id.fill1, R.id.fill2,
            R.id.fill3, R.id.fill4, R.id.fill5,
            R.id.fill6, R.id.fill7, R.id.fill8,
            R.id.fill9, R.id.fill10, R.id.fill11,
            R.id.fill12, R.id.fill13, R.id.fill14,
            R.id.fill15, R.id.fill16, R.id.fill17,
            R.id.fill18, R.id.fill19, R.id.fill20,
            R.id.fill21, R.id.fill22, R.id.fill23,
            R.id.fill24, R.id.fill25, R.id.fill26,
            R.id.fill27, R.id.fill28, R.id.fill29,
            R.id.fill30, R.id.fill31, R.id.fill32,
            R.id.fill33, R.id.fill34, R.id.fill35,
            R.id.fill36, R.id.fill37, R.id.fill38,
            R.id.fill39, R.id.fill40, R.id.fill41
        )

        private val RINGS = intArrayOf(
            R.id.ring0, R.id.ring1, R.id.ring2,
            R.id.ring3, R.id.ring4, R.id.ring5,
            R.id.ring6, R.id.ring7, R.id.ring8,
            R.id.ring9, R.id.ring10, R.id.ring11,
            R.id.ring12, R.id.ring13, R.id.ring14,
            R.id.ring15, R.id.ring16, R.id.ring17,
            R.id.ring18, R.id.ring19, R.id.ring20,
            R.id.ring21, R.id.ring22, R.id.ring23,
            R.id.ring24, R.id.ring25, R.id.ring26,
            R.id.ring27, R.id.ring28, R.id.ring29,
            R.id.ring30, R.id.ring31, R.id.ring32,
            R.id.ring33, R.id.ring34, R.id.ring35,
            R.id.ring36, R.id.ring37, R.id.ring38,
            R.id.ring39, R.id.ring40, R.id.ring41
        )

        private val NUMS = intArrayOf(
            R.id.num0, R.id.num1, R.id.num2,
            R.id.num3, R.id.num4, R.id.num5,
            R.id.num6, R.id.num7, R.id.num8,
            R.id.num9, R.id.num10, R.id.num11,
            R.id.num12, R.id.num13, R.id.num14,
            R.id.num15, R.id.num16, R.id.num17,
            R.id.num18, R.id.num19, R.id.num20,
            R.id.num21, R.id.num22, R.id.num23,
            R.id.num24, R.id.num25, R.id.num26,
            R.id.num27, R.id.num28, R.id.num29,
            R.id.num30, R.id.num31, R.id.num32,
            R.id.num33, R.id.num34, R.id.num35,
            R.id.num36, R.id.num37, R.id.num38,
            R.id.num39, R.id.num40, R.id.num41
        )

        private val WORDS = intArrayOf(
            R.id.word0, R.id.word1, R.id.word2,
            R.id.word3, R.id.word4, R.id.word5,
            R.id.word6, R.id.word7, R.id.word8,
            R.id.word9, R.id.word10, R.id.word11,
            R.id.word12, R.id.word13, R.id.word14,
            R.id.word15, R.id.word16, R.id.word17,
            R.id.word18, R.id.word19, R.id.word20,
            R.id.word21, R.id.word22, R.id.word23,
            R.id.word24, R.id.word25, R.id.word26,
            R.id.word27, R.id.word28, R.id.word29,
            R.id.word30, R.id.word31, R.id.word32,
            R.id.word33, R.id.word34, R.id.word35,
            R.id.word36, R.id.word37, R.id.word38,
            R.id.word39, R.id.word40, R.id.word41
        )

        /** One line of the settings summary: a colour, a label, a value. */
        data class Row(val labelRes: Int, val kind: Kind, val value: String)

        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, WidgetProvider::class.java))
            if (ids == null || ids.isEmpty()) return
            for (id in ids) manager.updateAppWidget(id, render(context, id))
        }

        /** The short form that fits inside a calendar cell. */
        fun shortLabel(kind: Kind): Int = when (kind) {
            Kind.DAY1 -> R.string.short_day1
            Kind.WORK -> R.string.short_work
            Kind.CLEAR -> R.string.short_clear
            Kind.LEAVE -> R.string.short_leave
        }

        fun stateLabel(kind: Kind): Int = when (kind) {
            Kind.DAY1 -> R.string.state_day1
            Kind.WORK -> R.string.state_work
            Kind.CLEAR -> R.string.state_clear
            Kind.LEAVE -> R.string.state_leave
        }

        /** Used by the settings screen's summary card. */
        fun rows(context: Context, snapshot: Snapshot): List<Row> {
            val dash = "\u2014"
            val vacation = if (snapshot.leaveStart != null && snapshot.leaveEnd != null) {
                Names.range(context, snapshot.leaveStart, snapshot.leaveEnd)
            } else {
                dash
            }
            val back = snapshot.returnDate?.let { Names.dayMonth(context, it) } ?: dash
            val shift = snapshot.nextShift?.let { Names.dayMonth(context, it) } ?: dash
            return listOf(
                Row(R.string.row_vacation, Kind.LEAVE, vacation),
                Row(R.string.row_return, Kind.DAY1, back),
                Row(R.string.row_shift, Kind.WORK, shift)
            )
        }

        private fun broadcast(context: Context, action: String, code: Int): PendingIntent {
            val intent = Intent(context, WidgetProvider::class.java).setAction(action)
            return PendingIntent.getBroadcast(
                context,
                code,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun render(context: Context, id: Int): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget)
            val today = Cycle.today()
            // The rotation is always worked out from the anchor, so browsing to
            // another month cannot shift a single day's state.
            val shown = today.plusMonths(Prefs.monthOffset(context).toLong())
            views.setTextViewText(R.id.month, Names.monthYear(context, shown))

            // Everything scales with the slot it is given: the cells fill the
            // height, and the type is derived from the room a cell actually has.
            val options = AppWidgetManager.getInstance(context)?.getAppWidgetOptions(id)
            val widthDp = (options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0) ?: 0)
            val heightDp = (options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0) ?: 0)
            val chrome = 36 + 38 + 10 + 14 + 8
            val rowDp = ((heightDp - chrome) / 6f).coerceIn(28f, 120f)
            val cellDp = ((widthDp - 36) / 7f - 6f).coerceIn(20f, 80f)
            val numSize = minOf(rowDp * 0.30f, cellDp * 0.62f).coerceIn(11f, 24f)
            val wordSize = minOf(rowDp * 0.30f, cellDp * 0.24f).coerceIn(6.5f, 12f)

            val week = context.resources.getStringArray(R.array.week_grid)
            for (i in WEEKDAYS.indices) views.setTextViewText(WEEKDAYS[i], week[i])

            val grid = Cycle.monthGrid(
                Prefs.rotation(context),
                Prefs.anchor(context),
                Prefs.overrides(context),
                shown.year,
                shown.monthValue
            )
            for (i in CELLS.indices) {
                val cell = grid[i]
                val kind = cell.kind
                val isToday = cell.date == today
                val label = if (kind == null || !cell.inMonth) "" else context.getString(shortLabel(kind))

                if (!cell.inMonth || kind == null) {
                    // Neighbouring months are not a fifth state: no plate, no
                    // state word, just a faint numeral that recedes.
                    views.setViewVisibility(FILLS[i], View.INVISIBLE)
                    views.setViewVisibility(RINGS[i], View.INVISIBLE)
                    views.setTextColor(NUMS[i], NUM_DIM)
                    views.setTextColor(WORDS[i], WORD_DIM)
                } else {
                    views.setViewVisibility(FILLS[i], View.VISIBLE)
                    views.setInt(FILLS[i], "setBackgroundResource", Colors.fill(kind))
                    views.setViewVisibility(RINGS[i], if (isToday) View.VISIBLE else View.INVISIBLE)
                    if (isToday) views.setInt(RINGS[i], "setBackgroundResource", Colors.ring(kind))
                    views.setTextColor(NUMS[i], if (isToday) WHITE else NUM)
                    views.setTextColor(WORDS[i], if (isToday) WHITE else WORD)
                }
                views.setTextViewText(NUMS[i], cell.date.dayOfMonth.toString())
                views.setTextViewText(WORDS[i], label)
                views.setTextViewTextSize(NUMS[i], TypedValue.COMPLEX_UNIT_SP, numSize)
                views.setTextViewTextSize(WORDS[i], TypedValue.COMPLEX_UNIT_SP, wordSize)
            }

            views.setOnClickPendingIntent(R.id.prev, broadcast(context, ACTION_PREV, 1))
            views.setOnClickPendingIntent(R.id.next, broadcast(context, ACTION_NEXT, 2))
            views.setOnClickPendingIntent(R.id.month, broadcast(context, ACTION_TODAY, 3))

            val open = Intent(context, SettingsActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            val pending = PendingIntent.getActivity(
                context,
                0,
                open,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.root, pending)
            return views
        }
    }
}
