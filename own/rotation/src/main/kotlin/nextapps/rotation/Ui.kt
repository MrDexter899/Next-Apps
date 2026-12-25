package nextapps.rotation

import android.app.Activity
import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.widget.LinearLayout
import android.widget.TextView

object Ui {

    const val BLACK = 0xFF000000.toInt()
    const val CARD = 0xFF0A0A0A.toInt()
    const val WHITE = 0xFFFFFFFF.toInt()
    const val DIM = 0xFF8A8F98.toInt()
    const val ACCENT = 0xFFE3B341.toInt()
    const val HAIRLINE = 0xFF1F1F1F.toInt()

    fun dp(c: Context, value: Int): Int =
        (value * c.resources.displayMetrics.density + 0.5f).toInt()

    fun text(c: Context, value: String, size: Float, color: Int, bold: Boolean = false): TextView =
        TextView(c).apply {
            text = value
            textSize = size
            setTextColor(color)
            gravity = Gravity.CENTER_VERTICAL
            includeFontPadding = false
            if (bold) typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

    fun rounded(context: Context, fill: Int, stroke: Int, radiusDp: Int): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(context, radiusDp).toFloat()
            setColor(fill)
            if (stroke != 0) setStroke(dp(context, 1), stroke)
        }

    fun ripple(context: Context): android.graphics.drawable.Drawable? {
        val out = TypedValue()
        if (!(context as Activity).theme.resolveAttribute(android.R.attr.selectableItemBackground, out, true)) return null
        return context.getDrawable(out.resourceId)
    }

    fun applyInsets(activity: Activity, root: View) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            activity.window.setDecorFitsSystemWindows(false)
            val left = root.paddingLeft
            val top = root.paddingTop
            val right = root.paddingRight
            val bottom = root.paddingBottom
            root.setOnApplyWindowInsetsListener { view, insets ->
                val bars = insets.getInsets(
                    WindowInsets.Type.systemBars() or WindowInsets.Type.ime()
                )
                view.setPadding(left + bars.left, top + bars.top, right + bars.right, bottom + bars.bottom)
                insets
            }
            root.requestApplyInsets()
        }
    }

    fun hairline(context: Context): View =
        View(context).apply { setBackgroundColor(HAIRLINE) }

    fun divider(context: Context): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(context, 1))
}
