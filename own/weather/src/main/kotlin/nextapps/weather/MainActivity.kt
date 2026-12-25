package nextapps.weather

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Bundle
import android.text.InputType
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import nextapps.shared.Page
import kotlin.concurrent.thread

class MainActivity : Activity() {

    private lateinit var page: Page
    private lateinit var preview: FrameLayout
    private lateinit var results: LinearLayout
    private lateinit var message: TextView

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        page = Page(this, getString(R.string.title))
        val name = page.field(getString(R.string.city_hint), InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS)
        name.imeOptions = EditorInfo.IME_ACTION_SEARCH
        name.setOnEditorActionListener { _, _, _ -> search(name.text.toString()); true }
        message = page.text("", 14f, nextapps.shared.R.color.dim)
        results = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        preview = FrameLayout(this)
        page.card(name, page.button(getString(R.string.search)) { search(name.text.toString()) }, message, results)
        page.card(preview).setPadding(0, 0, 0, 0)
        page.wide(getString(R.string.add_widget)) { addWidget() }
        page.note(getString(R.string.credit))
        page.about(getString(R.string.about))
        show()
    }

    override fun onResume() {
        super.onResume()
        if (Store(this).city != null && System.currentTimeMillis() - Store(this).time > 10 * 60000) refresh()
    }

    private fun search(name: String) {
        if (name.isBlank()) return
        getSystemService(InputMethodManager::class.java).hideSoftInputFromWindow(results.windowToken, 0)
        message.text = getString(R.string.waiting)
        results.removeAllViews()
        val language = resources.configuration.locales[0].language
        thread {
            val found = runCatching { Parse.cities(Source.search(name.trim(), language)) }
            runOnUiThread {
                val cities = found.getOrNull()
                message.text = getString(
                    if (cities == null) R.string.failed else if (cities.isEmpty()) R.string.none_found else R.string.choose
                )
                results.removeAllViews()
                cities?.forEach { city ->
                    results.addView(page.button("${city.name}\n${city.place}", quiet = true) {
                        Store(this).city = city
                        results.removeAllViews()
                        refresh()
                    })
                }
            }
        }
    }

    private fun refresh() {
        message.text = getString(R.string.waiting)
        show()
        thread {
            val ok = runCatching { Store(this).refresh() }.isSuccess
            WidgetProvider.draw(this)
            runOnUiThread {
                message.text = if (ok) "" else getString(R.string.failed)
                show()
            }
        }
    }

    private fun show() {
        preview.removeAllViews()
        val view = WidgetProvider.views(this).apply(this, preview)
        view.isClickable = false
        preview.addView(view, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, page.dp(200)))
    }

    private fun addWidget() {
        val manager = getSystemService(AppWidgetManager::class.java)
        if (!manager.isRequestPinAppWidgetSupported ||
            !manager.requestPinAppWidget(ComponentName(this, WidgetProvider::class.java), null, null)
        ) Toast.makeText(this, R.string.add_by_hand, Toast.LENGTH_LONG).show()
    }
}
