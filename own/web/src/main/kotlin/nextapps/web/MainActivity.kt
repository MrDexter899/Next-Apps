package nextapps.web

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.Toast
import nextapps.shared.Page

class MainActivity : Activity() {

    private val sites by lazy { Sites(this) }

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        show()
    }

    private fun show() {
        val page = Page(this, getString(R.string.title))
        page.note(getString(R.string.intro))
        sites.all().forEach { site ->
            val open = page.button(site.name) { open(site) }
            val more = page.button("\u22ee", quiet = true) {}
            more.contentDescription = getString(R.string.more, site.name)
            more.setOnClickListener {
                PopupMenu(this, more).apply {
                    menu.add(0, 1, 0, R.string.clear)
                    menu.add(0, 2, 1, R.string.remove)
                    setOnMenuItemClickListener {
                        if (it.itemId == 1) sites.erase(site.slot) else sites.remove(site)
                        show()
                        true
                    }
                }.show()
            }
            page.card(LinearLayout(this).apply {
                addView(open, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = page.dp(10) })
                addView(more, LinearLayout.LayoutParams(page.dp(48), -2))
            })
        }
        page.wide(getString(R.string.add), quiet = true) { add(page) }
        page.about(getString(R.string.about))
    }

    private fun open(site: Site) = startActivity(
        Intent().setClassName(this, "nextapps.web.Site${site.slot}")
            .putExtra("name", site.name).putExtra("address", site.address)
    )

    private fun add(page: Page) {
        val name = page.field(getString(R.string.name), InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS)
        val address = page.field(getString(R.string.address), InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI)
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(page.dp(20), page.dp(12), page.dp(20), 0)
            addView(name); addView(address)
        }
        AlertDialog.Builder(this).setTitle(R.string.add).setView(box)
            .setPositiveButton(R.string.save) { _, _ ->
                val clean = Rules.clean(address.text.toString())
                if (clean == null) toast(R.string.bad_address)
                else if (!sites.add(name.text.toString().trim(), clean)) toast(R.string.full)
                else show()
            }
            .setNegativeButton(R.string.cancel, null).show()
    }

    private fun toast(text: Int) = Toast.makeText(this, text, Toast.LENGTH_LONG).show()
}
