package mx.eamr.cifra

import android.Manifest
import android.annotation.SuppressLint
import android.os.Build
import android.os.Bundle
import android.webkit.*
import android.webkit.JavascriptInterface
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.webkit.WebViewAssetLoader
import androidx.webkit.WebViewClientCompat
import org.json.JSONArray

class MainActivity : AppCompatActivity() {
    private lateinit var web: WebView
    private lateinit var bt: BluetoothTransport
    private var pendingPub: String? = null
    private val origin = "https://appassets.androidplatform.net"
    private val hexRe = Regex("^[0-9a-f]{64}$")

    private fun btPerms(): List<String> = buildList {
        if (Build.VERSION.SDK_INT >= 31) { add(Manifest.permission.BLUETOOTH_SCAN); add(Manifest.permission.BLUETOOTH_ADVERTISE); add(Manifest.permission.BLUETOOTH_CONNECT) }
        if (Build.VERSION.SDK_INT <= 32) add(Manifest.permission.ACCESS_FINE_LOCATION)
        if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.NEARBY_WIFI_DEVICES)
    }
    private fun hasBt() = btPerms().all { ContextCompat.checkSelfPermission(this, it) == android.content.pm.PackageManager.PERMISSION_GRANTED }

    private val askPerms = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (hasBt()) pendingPub?.let { bt.start(it) }
    }

    inner class Bridge {
        @JavascriptInterface fun start(pub: String) {
            if (!hexRe.matches(pub)) return
            pendingPub = pub
            if (hasBt()) bt.start(pub) else runOnUiThread { askPerms.launch((btPerms() + Manifest.permission.CAMERA).toTypedArray()) }
        }
        @JavascriptInterface fun setContacts(json: String) {
            val a = JSONArray(json); bt.setContacts((0 until a.length()).map { a.getString(it) }.toSet())
        }
        @JavascriptInterface fun sendTo(pub: String, packet: String): Boolean = hexRe.matches(pub) && bt.sendTo(pub, packet)
        @JavascriptInterface fun stop() { bt.stop() }
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        web = WebView(this); setContentView(web)
        bt = BluetoothTransport(this) { js -> runOnUiThread { web.evaluateJavascript(js, null) } }
        val loader = WebViewAssetLoader.Builder().addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this)).build()
        web.settings.apply { javaScriptEnabled = true; domStorageEnabled = true; allowFileAccess = false; allowContentAccess = false; mediaPlaybackRequiresUserGesture = false }
        web.webViewClient = object : WebViewClientCompat() {
            override fun shouldInterceptRequest(v: WebView, r: WebResourceRequest) = loader.shouldInterceptRequest(r.url)
            override fun shouldOverrideUrlLoading(v: WebView, r: WebResourceRequest) = !r.url.toString().startsWith(origin)
        }
        web.webChromeClient = object : WebChromeClient() {
            override fun onPermissionRequest(r: PermissionRequest) {
                if (r.origin.toString().startsWith(origin)) r.grant(r.resources) else r.deny()
            }
        }
        web.addJavascriptInterface(Bridge(), "CifraNative")
        web.loadUrl("$origin/assets/index.html")
    }

    override fun onDestroy() { bt.stop(); web.destroy(); super.onDestroy() }
}
