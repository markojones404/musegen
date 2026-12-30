package app.slotku

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import android.webkit.*
import android.widget.*
import androidx.webkit.ProfileStore
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import org.json.JSONObject

class MainActivity : Activity() {
    private val max = 10
    private val prefs by lazy { getSharedPreferences("slots", MODE_PRIVATE) }
    private val webs = mutableMapOf<String, WebView>()
    private var current: String? = null
    private var upload: ValueCallback<Array<Uri>>? = null
    private lateinit var list: LinearLayout
    private lateinit var home: View
    private lateinit var page: LinearLayout
    private lateinit var holder: FrameLayout

    private fun t(id: String, en: String) = if (prefs.getBoolean("en", false)) en else id
    private fun ids() = prefs.getString("ids", "")!!.split(",").filter { it.isNotEmpty() }
    private fun name(id: String) = prefs.getString("n_$id", "Slot $id")!!
    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()
    private fun button(label: String, action: () -> Unit) =
        Button(this).apply { text = label; isAllCaps = false; setOnClickListener { action() } }
    private fun column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)) {
            setContentView(TextView(this).apply {
                text = "Perbarui Android System WebView: HP ini belum mendukung sesi terpisah."
                setPadding(48, 48, 48, 48)
            })
            return
        }
        draw()
    }

    private fun draw() {
        val root = FrameLayout(this)
        list = column()
        home = ScrollView(this).apply { addView(list) }
        holder = FrameLayout(this)
        page = column().apply {
            visibility = View.GONE
            addView(button("← " + t("Daftar akun", "Accounts")) { showHome() })
            addView(holder, LinearLayout.LayoutParams(-1, 0, 1f))
        }
        webs.values.forEach { (it.parent as? FrameLayout)?.removeView(it); holder.addView(it) }
        root.addView(home)
        root.addView(page)
        setContentView(root)
        refresh()
    }

    private fun refresh() {
        list.removeAllViews()
        list.addView(TextView(this).apply { text = "SlotKu"; textSize = 28f; setPadding(32, 32, 32, 16) })
        for (id in ids()) {
            val mark = if (webs.containsKey(id)) "● " else "○ "
            list.addView(button(mark + name(id)) { open(id) }.apply {
                setOnLongClickListener { edit(id); true }
            })
        }
        list.addView(button(t("+ Tambah akun", "+ Add account")) { add() })
        list.addView(button("Broadcast") { broadcast() })
        list.addView(button(t("Mode tetap hidup: nyalakan", "Keep alive: on")) {
            if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"), 2)
            startForegroundService(Intent(this, KeepService::class.java))
        })
        list.addView(button(t("Mode tetap hidup: matikan", "Keep alive: off")) {
            stopService(Intent(this, KeepService::class.java))
        })
        list.addView(button("Indonesia / English") {
            prefs.edit().putBoolean("en", !prefs.getBoolean("en", false)).apply(); draw()
        })
        list.addView(TextView(this).apply {
            text = t("Tekan lama akun untuk ganti nama atau hapus.", "Long press to rename or delete.")
            setPadding(32, 16, 32, 32)
        })
    }

    private fun add() {
        if (ids().size >= max) return toast(t("Maksimal 10 akun", "Maximum 10 accounts"))
        val next = prefs.getInt("next", 1)
        prefs.edit().putInt("next", next + 1).putString("ids", (ids() + "$next").joinToString(",")).apply()
        refresh()
    }

    private fun edit(id: String) {
        val input = EditText(this).apply { setText(name(id)) }
        AlertDialog.Builder(this).setTitle(t("Akun", "Account")).setView(input)
            .setPositiveButton(t("Simpan", "Save")) { _, _ ->
                prefs.edit().putString("n_$id", input.text.toString()).apply(); refresh()
            }
            .setNegativeButton(t("Hapus + logout", "Delete + sign out")) { _, _ ->
                val profile = ProfileStore.getInstance().getOrCreateProfile("slot$id")
                profile.cookieManager.removeAllCookies(null)
                profile.webStorage.deleteAllData()
                webs.remove(id)?.let { holder.removeView(it); it.destroy() }
                prefs.edit().remove("n_$id").putString("ids", (ids() - id).joinToString(",")).apply()
                refresh()
            }
            .setNeutralButton(t("Batal", "Cancel"), null).show()
    }

    private fun web(id: String) = webs.getOrPut(id) {
        WebView(this).also { w ->
            WebViewCompat.setProfile(w, "slot$id")
            w.settings.javaScriptEnabled = true
            w.settings.domStorageEnabled = true
            w.settings.allowFileAccess = false
            w.webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(v: WebView, r: WebResourceRequest) = r.url.scheme != "https"
            }
            w.webChromeClient = object : WebChromeClient() {
                override fun onShowFileChooser(v: WebView, cb: ValueCallback<Array<Uri>>, p: FileChooserParams): Boolean {
                    upload?.onReceiveValue(null)
                    upload = cb
                    startActivityForResult(p.createIntent(), 1)
                    return true
                }
            }
            holder.addView(w)
            w.loadUrl("https://muse.ai")
        }
    }

    private fun open(id: String) {
        val target = web(id)
        webs.values.forEach { it.visibility = if (it === target) View.VISIBLE else View.GONE }
        current = id
        home.visibility = View.GONE
        page.visibility = View.VISIBLE
    }

    private fun showHome() {
        current = null
        page.visibility = View.GONE
        home.visibility = View.VISIBLE
        refresh()
    }

    private fun broadcast() {
        if (webs.isEmpty()) return toast(t("Buka dulu akun yang mau dikirimi", "Open the accounts first"))
        val input = EditText(this)
        AlertDialog.Builder(this).setTitle("Broadcast (${webs.size})").setView(input)
            .setPositiveButton(t("Kirim", "Send")) { _, _ -> send(input.text.toString()) }
            .setNegativeButton(t("Batal", "Cancel"), null).show()
    }

    private fun send(message: String) {
        if (message.isBlank()) return
        val js = """(function(m){
          if(!/(^|\.)muse\.ai$/.test(location.hostname)) return false;
          var b=[].slice.call(document.querySelectorAll('textarea,[contenteditable="true"]'))
            .filter(function(e){return e.offsetParent!==null}).pop();
          if(!b) return false;
          b.focus();
          if(b.tagName==='TEXTAREA'){
            Object.getOwnPropertyDescriptor(HTMLTextAreaElement.prototype,'value').set.call(b,m);
            b.dispatchEvent(new Event('input',{bubbles:true}));
          } else document.execCommand('insertText',false,m);
          setTimeout(function(){
            var s=document.querySelector('button[aria-label*="send" i],button[aria-label*="kirim" i],button[type="submit"]');
            if(s) s.click(); else b.dispatchEvent(new KeyboardEvent('keydown',{key:'Enter',keyCode:13,bubbles:true}));
          },400);
          return true;
        })(${JSONObject.quote(message)})"""
        webs.forEach { (id, w) ->
            w.evaluateJavascript(js) { ok -> if (ok != "true") toast(name(id) + t(": kolom pesan tidak ditemukan", ": no message box")) }
        }
    }

    override fun onActivityResult(request: Int, result: Int, data: Intent?) {
        if (request == 1) {
            upload?.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(result, data))
            upload = null
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        val w = current?.let { webs[it] }
        when {
            w == null -> super.onBackPressed()
            w.canGoBack() -> w.goBack()
            else -> showHome()
        }
    }
}
