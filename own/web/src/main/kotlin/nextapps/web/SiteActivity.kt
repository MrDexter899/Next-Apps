package nextapps.web

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowInsets
import android.webkit.CookieManager
import android.webkit.PermissionRequest
import android.webkit.ServiceWorkerClient
import android.webkit.ServiceWorkerController
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import java.util.concurrent.atomic.AtomicInteger

/** One site in its own process. The ten small classes below only differ in the process they run in. */
@SuppressLint("SetJavaScriptEnabled")
abstract class SiteActivity : Activity() {

    private lateinit var web: WebView
    private lateinit var title: TextView
    private lateinit var progress: ProgressBar
    private lateinit var address: String
    private lateinit var site: String
    private lateinit var trackers: Set<String>
    private val stopped = AtomicInteger()
    private var picked: ValueCallback<Array<Uri>>? = null

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        address = intent.getStringExtra("address") ?: return finish()
        site = Uri.parse("https://$address").host ?: return finish()
        trackers = assets.open("trackers.txt").bufferedReader().useLines { lines -> lines.filter { it.isNotEmpty() && it[0] != '#' }.toHashSet() }
        screen(intent.getStringExtra("name") ?: site)
        ServiceWorkerController.getInstance().apply {
            setServiceWorkerClient(object : ServiceWorkerClient() {
                override fun shouldInterceptRequest(request: WebResourceRequest) = check(request)
            })
        }
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, false)
        web.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = false
            allowContentAccess = false
            setGeolocationEnabled(false)
            mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
            setSupportMultipleWindows(false)
            builtInZoomControls = true
            displayZoomControls = false
            if (Build.VERSION.SDK_INT >= 33) isAlgorithmicDarkeningAllowed = true
        }
        web.webViewClient = Client()
        web.webChromeClient = Chrome()
        web.setDownloadListener { url, _, _, _, _ -> outside(url) }
        if (state == null || web.restoreState(state) == null) web.loadUrl("https://$address")
    }

    private fun screen(name: String) {
        val dp = resources.displayMetrics.density
        val pad = (14 * dp).toInt()
        web = WebView(this)
        title = TextView(this).apply {
            text = name
            textSize = 17f
            setTextColor(getColor(nextapps.shared.R.color.ink))
            setPadding(pad, pad, pad, pad)
        }
        val menu = TextView(this).apply {
            text = "\u22ee"
            textSize = 22f
            setTextColor(getColor(nextapps.shared.R.color.ink))
            contentDescription = getString(R.string.more, name)
            setPadding(pad, pad / 2, pad, pad / 2)
            setOnClickListener { menu(this) }
        }
        progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal)
        val bar = LinearLayout(this).apply {
            gravity = android.view.Gravity.CENTER_VERTICAL
            addView(title, LinearLayout.LayoutParams(0, -2, 1f))
            addView(menu)
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(getColor(nextapps.shared.R.color.page))
            addView(bar)
            addView(progress, LinearLayout.LayoutParams(-1, (3 * dp).toInt()))
            addView(web, LinearLayout.LayoutParams(-1, 0, 1f))
        }
        if (Build.VERSION.SDK_INT >= 30) {
            window.setDecorFitsSystemWindows(false)
            root.setOnApplyWindowInsetsListener { view, insets ->
                val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.ime() or WindowInsets.Type.displayCutout())
                view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
                WindowInsets.CONSUMED
            }
        }
        setContentView(root)
    }

    private fun menu(anchor: View) = PopupMenu(this, anchor).apply {
        menu.add(0, 1, 0, R.string.reload)
        menu.add(0, 2, 1, R.string.home)
        menu.add(0, 3, 2, getString(R.string.blocked, stopped.get())).isEnabled = false
        setOnMenuItemClickListener {
            if (it.itemId == 1) web.reload() else web.loadUrl("https://$address")
            true
        }
    }.show()

    private fun check(request: WebResourceRequest): WebResourceResponse? {
        val host = request.url.host ?: return null
        // a form can lead out of the site without asking shouldOverrideUrlLoading, and the bar would still show this site's name
        if (request.isForMainFrame) return if (Rules.mayFill(site, request.url.scheme, host)) null
            else WebResourceResponse("text/plain", "utf-8", 403, "Blocked", emptyMap(), getString(R.string.left, host).byteInputStream())
        if (!Rules.blocked(site, host, request.url.path.orEmpty(), trackers)) return null
        stopped.incrementAndGet()
        return WebResourceResponse("text/plain", "utf-8", 403, "Blocked", emptyMap(), "".byteInputStream())
    }

    /** Opens an address in the person's own browser. Other apps can not be started by a page. */
    private fun outside(url: String) {
        val target = Uri.parse(Rules.unwrap(url))
        if (target.scheme !in setOf("https", "http", "mailto", "tel")) return
        try {
            startActivity(Intent(Intent.ACTION_VIEW, target).addCategory(Intent.CATEGORY_BROWSABLE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, target.toString(), Toast.LENGTH_LONG).show()
        }
    }

    private inner class Client : WebViewClient() {
        override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest) = check(request)

        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
            if (!request.isForMainFrame) return false
            val url = Rules.unwrap(request.url.toString())
            val target = Uri.parse(url)
            if (target.scheme == "https" && target.host?.let { Rules.belongs(site, it) } == true) return false
            if (target.scheme == "http" && target.host?.let { Rules.belongs(site, it) } == true) {
                view.loadUrl(target.buildUpon().scheme("https").build().toString())
                return true
            }
            // a page may only send people out when they touched something
            if (request.hasGesture() || request.isRedirect) outside(url)
            return true
        }

        override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
            if (request.isForMainFrame) Toast.makeText(this@SiteActivity, R.string.failed, Toast.LENGTH_LONG).show()
        }
    }

    private inner class Chrome : WebChromeClient() {
        override fun onProgressChanged(view: WebView, value: Int) {
            progress.progress = value
            progress.visibility = if (value == 100) View.INVISIBLE else View.VISIBLE
        }

        override fun onPermissionRequest(request: PermissionRequest) = request.deny()

        override fun onShowFileChooser(view: WebView, result: ValueCallback<Array<Uri>>, params: FileChooserParams): Boolean {
            picked?.onReceiveValue(null)
            picked = result
            return try {
                startActivityForResult(params.createIntent(), 1)
                true
            } catch (e: ActivityNotFoundException) {
                picked = null
                false
            }
        }
    }

    override fun onActivityResult(request: Int, result: Int, data: Intent?) {
        picked?.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(result, data))
        picked = null
    }

    override fun onSaveInstanceState(out: Bundle) {
        super.onSaveInstanceState(out)
        if (::web.isInitialized) web.saveState(out)
    }

    @Deprecated("The page goes back first")
    override fun onBackPressed() {
        if (web.canGoBack()) web.goBack() else @Suppress("DEPRECATION") super.onBackPressed()
    }

    override fun onStop() {
        super.onStop()
        CookieManager.getInstance().flush()
    }

    override fun onDestroy() {
        if (::web.isInitialized) web.destroy()
        super.onDestroy()
    }
}

class Site1 : SiteActivity()
class Site2 : SiteActivity()
class Site3 : SiteActivity()
class Site4 : SiteActivity()
class Site5 : SiteActivity()
class Site6 : SiteActivity()
class Site7 : SiteActivity()
class Site8 : SiteActivity()
class Site9 : SiteActivity()
class Site10 : SiteActivity()
