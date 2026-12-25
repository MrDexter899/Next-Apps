package nextapps.rotation

import android.app.Activity
import android.app.AlertDialog
import android.app.DatePickerDialog
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.time.LocalDate

class SettingsActivity : Activity() {

    private lateinit var root: LinearLayout
    private lateinit var content: LinearLayout
    private lateinit var previewDot: TextView
    private lateinit var previewState: TextView
    private lateinit var previewCount: TextView
    private lateinit var previewCaption: TextView
    private lateinit var previewRowDots: List<TextView>
    private lateinit var previewRowLabels: List<TextView>
    private lateinit var previewRowValues: List<TextView>
    private lateinit var previewCells: List<TextView>
    private lateinit var anchorValue: TextView
    private lateinit var overridesBox: LinearLayout
    private val steppers = LinkedHashMap<Kind, TextView>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        build()
        setContentView(root)
        Ui.applyInsets(this, root)
        refresh()
    }

    override fun onPause() {
        super.onPause()
        WidgetProvider.refreshAll(this)
    }

    private fun build() {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Ui.BLACK)
            layoutDirection = View.LAYOUT_DIRECTION_LTR
        }

        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Ui.BLACK)
        }
        val title = Ui.text(this, getString(R.string.settings_title), 18f, Ui.WHITE, true).apply {
            setPadding(Ui.dp(this@SettingsActivity, 20), 0, 0, 0)
        }
        val done = Ui.text(this, getString(R.string.done), 15f, Ui.ACCENT, true).apply {
            gravity = Gravity.CENTER
            setPadding(Ui.dp(this@SettingsActivity, 20), Ui.dp(this@SettingsActivity, 14), Ui.dp(this@SettingsActivity, 20), Ui.dp(this@SettingsActivity, 14))
            isClickable = true
            background = Ui.ripple(this@SettingsActivity)
            setOnClickListener { finish() }
        }
        bar.addView(title, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        bar.addView(done, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        root.addView(bar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 56)))
        root.addView(Ui.hairline(this), Ui.divider(this))

        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(Ui.dp(this@SettingsActivity, 20), Ui.dp(this@SettingsActivity, 18), Ui.dp(this@SettingsActivity, 20), Ui.dp(this@SettingsActivity, 30))
        }
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            addView(content, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        content.addView(buildPreview())
        content.addView(spacer(20))

        content.addView(sectionHeader(R.string.anchor_title, R.string.anchor_desc))
        content.addView(buildAnchorRow())

        content.addView(spacer(18))
        content.addView(sectionHeader(R.string.cycle_title, 0))
        content.addView(buildStepper(Kind.DAY1, R.string.k_day1))
        content.addView(buildStepper(Kind.WORK, R.string.k_work))
        content.addView(buildStepper(Kind.CLEAR, R.string.k_clear))
        content.addView(buildStepper(Kind.LEAVE, R.string.k_leave))

        content.addView(spacer(18))
        content.addView(sectionHeader(R.string.overrides_title, R.string.overrides_desc))
        overridesBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(overridesBox)
        content.addView(buildAddOverride())

        val footer = Ui.text(this, getString(R.string.app_name) + "  " + versionName(), 11f, Ui.DIM).apply {
            gravity = Gravity.CENTER
            setPadding(0, Ui.dp(this@SettingsActivity, 26), 0, 0)
        }
        content.addView(footer, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
    }

    private fun buildPreview(): View {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = Ui.rounded(this@SettingsActivity, Ui.CARD, Ui.HAIRLINE, 22)
            setPadding(Ui.dp(this@SettingsActivity, 16), Ui.dp(this@SettingsActivity, 14), Ui.dp(this@SettingsActivity, 16), Ui.dp(this@SettingsActivity, 14))
        }

        val stateRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        previewDot = dot(7)
        previewState = Ui.text(this, "", 11f, Ui.ACCENT, true).apply {
            letterSpacing = 0.04f
            setPadding(Ui.dp(this@SettingsActivity, 6), 0, 0, 0)
        }
        stateRow.addView(previewDot)
        stateRow.addView(previewState)
        card.addView(stateRow)

        val numbers = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        previewCount = Ui.text(this, "", 30f, Ui.WHITE)
        previewCaption = Ui.text(this, "", 11f, Ui.DIM).apply {
            setPadding(Ui.dp(this@SettingsActivity, 8), 0, 0, 0)
        }
        numbers.addView(previewCount)
        numbers.addView(previewCaption)
        card.addView(numbers)

        val rule = Ui.hairline(this)
        val ruleParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 1))
        ruleParams.topMargin = Ui.dp(this, 8)
        ruleParams.bottomMargin = Ui.dp(this, 5)
        card.addView(rule, ruleParams)

        val dots = ArrayList<TextView>()
        val labels = ArrayList<TextView>()
        val values = ArrayList<TextView>()
        for (i in 0 until 3) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, Ui.dp(this@SettingsActivity, 3), 0, Ui.dp(this@SettingsActivity, 3))
            }
            val mark = dot(6)
            val label = Ui.text(this, "", 9f, Ui.DIM, true).apply {
                letterSpacing = 0.08f
                setPadding(Ui.dp(this@SettingsActivity, 7), 0, 0, 0)
            }
            val value = Ui.text(this, "", 12f, Ui.WHITE)
            row.addView(mark)
            row.addView(label, LinearLayout.LayoutParams(Ui.dp(this, 62), ViewGroup.LayoutParams.WRAP_CONTENT))
            row.addView(value, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            dots.add(mark)
            labels.add(label)
            values.add(value)
            card.addView(row)
        }
        previewRowDots = dots
        previewRowLabels = labels
        previewRowValues = values

        val strip = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val cells = ArrayList<TextView>()
        for (i in 0 until 9) {
            val cell = TextView(this).apply {
                gravity = Gravity.CENTER
                textSize = 9f
                setTypeface(typeface, Typeface.BOLD)
                includeFontPadding = false
                setTextColor(Ui.WHITE)
            }
            val params = LinearLayout.LayoutParams(0, Ui.dp(this, 17), 1f)
            if (i < 8) params.marginEnd = Ui.dp(this, 2)
            strip.addView(cell, params)
            cells.add(cell)
        }
        previewCells = cells
        val stripParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        stripParams.topMargin = Ui.dp(this, 9)
        card.addView(strip, stripParams)

        return card
    }

    private fun dot(sizeDp: Int): TextView = TextView(this).apply {
        layoutParams = LinearLayout.LayoutParams(Ui.dp(this@SettingsActivity, sizeDp), Ui.dp(this@SettingsActivity, sizeDp))
        background = getDrawable(R.drawable.cell_report_m)
    }

    private fun buildAnchorRow(): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = Ui.rounded(this@SettingsActivity, Ui.CARD, Ui.HAIRLINE, 16)
            setPadding(Ui.dp(this@SettingsActivity, 16), Ui.dp(this@SettingsActivity, 14), Ui.dp(this@SettingsActivity, 16), Ui.dp(this@SettingsActivity, 14))
            isClickable = true
            isFocusable = true
            setOnClickListener { pickAnchor() }
        }
        val label = Ui.text(this, getString(R.string.anchor_title), 15f, Ui.WHITE)
        anchorValue = Ui.text(this, "", 14f, Ui.ACCENT, true).apply { gravity = Gravity.END }
        row.addView(label, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(anchorValue, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        return row
    }

    private fun buildStepper(kind: Kind, titleRes: Int): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, Ui.dp(this@SettingsActivity, 9), 0, Ui.dp(this@SettingsActivity, 9))
        }
        row.addView(
            Ui.text(this, getString(titleRes), 15f, Ui.WHITE),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        )
        row.addView(chip("−") { step(kind, -1) })
        val value = Ui.text(this, "", 16f, Ui.WHITE, true).apply { gravity = Gravity.CENTER }
        row.addView(value, LinearLayout.LayoutParams(Ui.dp(this, 40), ViewGroup.LayoutParams.WRAP_CONTENT))
        row.addView(chip("+") { step(kind, 1) })
        steppers[kind] = value
        return row
    }

    private fun chip(label: String, onClick: () -> Unit): TextView {
        val size = Ui.dp(this, 36)
        val view = Ui.text(this, label, 18f, Ui.WHITE, true).apply {
            gravity = Gravity.CENTER
            background = Ui.rounded(this@SettingsActivity, 0xFF141414.toInt(), Ui.HAIRLINE, 12)
            isClickable = true
            isFocusable = true
            setOnClickListener { onClick() }
        }
        view.layoutParams = LinearLayout.LayoutParams(size, size)
        return view
    }

    private fun buildAddOverride(): View {
        val view = Ui.text(this, getString(R.string.add_override), 14f, Ui.ACCENT, true).apply {
            gravity = Gravity.CENTER
            background = Ui.rounded(this@SettingsActivity, Ui.CARD, Ui.HAIRLINE, 16)
            setPadding(0, Ui.dp(this@SettingsActivity, 14), 0, Ui.dp(this@SettingsActivity, 14))
            isClickable = true
            isFocusable = true
            setOnClickListener { pickOverrideDate() }
        }
        val params = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        params.topMargin = Ui.dp(this, 10)
        view.layoutParams = params
        return view
    }

    private fun sectionHeader(titleRes: Int, descRes: Int): View {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, 0, Ui.dp(this@SettingsActivity, 10))
        }
        box.addView(Ui.text(this, getString(titleRes), 12f, Ui.ACCENT, true).apply { letterSpacing = 0.06f })
        if (descRes != 0) {
            box.addView(Ui.text(this, getString(descRes), 12f, Ui.DIM).apply {
                setPadding(0, Ui.dp(this@SettingsActivity, 4), 0, 0)
            })
        }
        return box
    }

    private fun spacer(heightDp: Int): View {
        val view = View(this)
        view.layoutParams = LinearLayout.LayoutParams(1, Ui.dp(this@SettingsActivity, heightDp))
        return view
    }

    private fun refresh() {
        val rotation = Prefs.rotation(this)
        val anchor = Prefs.anchor(this)
        val overrides = Prefs.overrides(this)

        anchorValue.text = Names.dayMonth(this, anchor)
        for ((kind, view) in steppers) view.text = rotation.length(kind).toString()

        val snapshot = Prefs.snapshot(this)
        if (snapshot == null) {
            previewDot.visibility = View.GONE
            previewState.text = getString(R.string.state_unset)
            previewState.setTextColor(Ui.DIM)
            previewCount.text = "—"
            previewCaption.text = getString(R.string.tap_to_set)
            for (value in previewRowValues) value.text = "—"
            for (cell in previewCells) cell.visibility = View.INVISIBLE
        } else {
            previewDot.visibility = View.VISIBLE
            previewDot.setBackgroundResource(Colors.cell(snapshot.kind, true))
            previewState.text = getString(WidgetProvider.stateLabel(snapshot.kind))
            previewState.setTextColor(Colors.of(snapshot.kind))
            previewCount.text = snapshot.daysLeft.toString()
            previewCaption.text = getString(
                if (snapshot.daysLeft == 1) R.string.days_left_one else R.string.days_left_many
            )
            val rows = WidgetProvider.rows(this, snapshot)
            for (i in rows.indices) {
                previewRowDots[i].setBackgroundResource(Colors.cell(rows[i].kind, true))
                previewRowLabels[i].text = getString(rows[i].labelRes)
                previewRowValues[i].text = rows[i].value
            }
            val days = Cycle.days(rotation, anchor, overrides, Cycle.today(), previewCells.size)
            for (i in previewCells.indices) {
                val day = days.getOrNull(i)
                if (day == null) {
                    previewCells[i].visibility = View.INVISIBLE
                } else {
                    previewCells[i].visibility = View.VISIBLE
                    previewCells[i].setBackgroundResource(Colors.cell(day.second, i == 0))
                    previewCells[i].setTextColor(Colors.textOn(day.second, i == 0))
                    previewCells[i].text = day.first.dayOfMonth.toString()
                }
            }
        }

        renderOverrides(overrides)
    }

    private fun renderOverrides(overrides: List<Override>) {
        overridesBox.removeAllViews()
        if (overrides.isEmpty()) {
            overridesBox.addView(Ui.text(this, getString(R.string.no_overrides), 13f, Ui.DIM).apply {
                setPadding(0, Ui.dp(this@SettingsActivity, 6), 0, 0)
            })
            return
        }
        for (override in overrides.sortedBy { it.date }) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, Ui.dp(this@SettingsActivity, 11), 0, Ui.dp(this@SettingsActivity, 11))
            }
            val mark = dot(6)
            val label = Ui.text(this, getString(WidgetProvider.stateLabel(override.kind)), 14f, Colors.of(override.kind), true).apply {
                setPadding(Ui.dp(this@SettingsActivity, 8), 0, Ui.dp(this@SettingsActivity, 10), 0)
            }
            row.addView(mark)
            row.addView(label)
            row.addView(
                Ui.text(this, Names.dayMonth(this, override.date), 13f, Ui.DIM),
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            )
            val remove = Ui.text(this, getString(R.string.delete), 13f, Ui.ACCENT, true).apply {
                setPadding(Ui.dp(this@SettingsActivity, 12), Ui.dp(this@SettingsActivity, 4), 0, Ui.dp(this@SettingsActivity, 4))
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    val next = Prefs.overrides(this@SettingsActivity).filterNot { it.date == override.date }
                    Prefs.setOverrides(this@SettingsActivity, next)
                    refresh()
                    WidgetProvider.refreshAll(this@SettingsActivity)
                }
            }
            row.addView(remove, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            overridesBox.addView(row)
        }
    }

    private fun step(kind: Kind, delta: Int) {
        val rotation = Prefs.rotation(this)
        val next = (rotation.length(kind) + delta).coerceIn(0, 30)
        if (next == rotation.length(kind)) return
        Prefs.setLength(this, kind, next)
        refresh()
        WidgetProvider.refreshAll(this)
    }

    private fun pickAnchor() {
        val anchor = Prefs.anchor(this)
        DatePickerDialog(
            this,
            { _, year, month, day ->
                Prefs.setAnchor(this, LocalDate.of(year, month + 1, day))
                refresh()
                WidgetProvider.refreshAll(this)
            },
            anchor.year,
            anchor.monthValue - 1,
            anchor.dayOfMonth
        ).apply {
            setMessage(getString(R.string.anchor_desc))
            show()
        }
    }

    private fun pickOverrideDate() {
        val today = Cycle.today()
        DatePickerDialog(
            this,
            { _, year, month, day -> pickOverrideKind(LocalDate.of(year, month + 1, day)) },
            today.year,
            today.monthValue - 1,
            today.dayOfMonth
        ).show()
    }

    private fun pickOverrideKind(date: LocalDate) {
        val labels = arrayOf(
            getString(R.string.state_day1),
            getString(R.string.state_work),
            getString(R.string.state_clear),
            getString(R.string.state_leave)
        )
        val kinds = arrayOf(Kind.DAY1, Kind.WORK, Kind.CLEAR, Kind.LEAVE)
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.pick_kind) + "  " + Names.dayMonth(this, date))
            .setItems(labels) { _, which ->
                val list = Prefs.overrides(this).filterNot { it.date == date } + Override(date, kinds[which])
                Prefs.setOverrides(this, list)
                refresh()
                WidgetProvider.refreshAll(this)
            }
            .setNegativeButton(getString(R.string.cancel), null)
            .show()
    }

    private fun versionName(): String = try {
        packageManager.getPackageInfo(packageName, 0).versionName ?: ""
    } catch (e: Exception) {
        ""
    }
}
