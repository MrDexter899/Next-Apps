package nextapps.shared

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.WindowInsets
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** The simple page all the family's own apps are drawn with: a title and rounded cards, light or dark. */
class Page(private val activity: Activity, title: String) {

    private val column = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }

    init {
        val scroll = ScrollView(activity).apply {
            setBackgroundColor(activity.getColor(R.color.page))
            isFillViewport = true
            addView(column)
        }
        val side = dp(20)
        column.setPadding(side, dp(24), side, dp(24))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            activity.window.setDecorFitsSystemWindows(false)
            scroll.setOnApplyWindowInsetsListener { view, insets ->
                val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.ime())
                view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
                insets
            }
        }
        column.addView(text(title, 28f, R.color.ink, bold = true))
        activity.setContentView(scroll)
    }

    fun dp(value: Int) = (value * activity.resources.displayMetrics.density + 0.5f).toInt()

    fun text(value: String, size: Float = 16f, colour: Int = R.color.ink, bold: Boolean = false) =
        TextView(activity).apply {
            text = value
            textSize = size
            setTextColor(activity.getColor(colour))
            if (bold) typeface = Typeface.DEFAULT_BOLD
            textAlignment = View.TEXT_ALIGNMENT_VIEW_START
        }

    fun card(vararg views: View): LinearLayout {
        val card = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(R.color.card)
            setPadding(dp(16), dp(14), dp(16), dp(14))
        }
        views.forEach { card.addView(it, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT)) }
        column.addView(card, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(16) })
        return card
    }

    fun note(value: String): TextView {
        val view = text(value, 14f, R.color.dim)
        column.addView(view, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(12) })
        return view
    }

    /** A name on one side and its value on the other. */
    fun row(name: String, value: String) = LinearLayout(activity).apply {
        setPadding(0, dp(6), 0, dp(6))
        addView(text(name, 15f, R.color.dim), LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        addView(text(value, 16f, R.color.ink, bold = true))
    }

    fun field(hint: String, type: Int, value: String = "") = EditText(activity).apply {
        this.hint = hint
        inputType = type
        setText(value)
        setSingleLine()
        setTextColor(activity.getColor(R.color.ink))
        setHintTextColor(activity.getColor(R.color.dim))
        textAlignment = View.TEXT_ALIGNMENT_VIEW_START
    }

    fun button(label: String, quiet: Boolean = false, action: () -> Unit) = Button(activity).apply {
        text = label
        isAllCaps = false
        stateListAnimator = null
        gravity = Gravity.CENTER
        setTextColor(activity.getColor(if (quiet) R.color.ink else R.color.on_accent))
        background = rounded(if (quiet) R.color.hairline else R.color.accent)
        setOnClickListener { action() }
    }

    /** A button on the page itself, under the last card. */
    fun wide(label: String, quiet: Boolean = false, action: () -> Unit): Button {
        val view = button(label, quiet, action)
        column.addView(view, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(12) })
        return view
    }

    fun about(label: String) = wide(label, quiet = true) {
        activity.startActivity(Intent().setComponent(ComponentName(activity, "nextapps.about.AboutActivity")))
    }

    private fun rounded(colour: Int) = GradientDrawable().apply {
        cornerRadius = dp(18).toFloat()
        setColor(activity.getColor(colour))
    }
}
