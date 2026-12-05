package fr.vexia.app

import android.Manifest
import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import org.json.JSONObject

class MainActivity : Activity() {
    private lateinit var webView: WebView
    private var requestedListening = false

    private val transcriptReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val transcript = intent?.getStringExtra(VoiceService.EXTRA_TRANSCRIPT) ?: return
            val quoted = JSONObject.quote(transcript)
            webView.evaluateJavascript("window.onNativeTranscript && window.onNativeTranscript($quoted)", null)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        webView = WebView(this)
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.settings.allowFileAccess = true
        webView.webViewClient = WebViewClient()
        webView.webChromeClient = WebChromeClient()
        webView.addJavascriptInterface(Bridge(), "VexiaNative")
        setContentView(webView)
        webView.loadUrl("file:///android_asset/index.html")

        val filter = IntentFilter(VoiceService.ACTION_TRANSCRIPT)
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(transcriptReceiver, filter, RECEIVER_NOT_EXPORTED)
        else @Suppress("DEPRECATION") registerReceiver(transcriptReceiver, filter)

        if (getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean(KEY_LISTENING, false)) {
            requestedListening = true
            webView.postDelayed({ startListeningIfAllowed() }, 500)
        }
    }

    override fun onDestroy() {
        try { unregisterReceiver(transcriptReceiver) } catch (_: IllegalArgumentException) { }
        webView.destroy()
        super.onDestroy()
    }

    private fun setListening(enabled: Boolean) {
        requestedListening = enabled
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean(KEY_LISTENING, enabled).apply()
        if (!enabled) {
            stopService(Intent(this, VoiceService::class.java))
            return
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), REQ_AUDIO)
        } else {
            startListeningIfAllowed()
        }
    }

    private fun startListeningIfAllowed() {
        if (!requestedListening || ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) return
        try {
            val intent = Intent(this, VoiceService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) ContextCompat.startForegroundService(this, intent)
            else startService(intent)
        } catch (_: Exception) {
            webView.evaluateJavascript("window.onNativeError && window.onNativeError('Impossible de démarrer l’écoute. Vérifie les autorisations Android.')", null)
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQ_AUDIO) {
            if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) startListeningIfAllowed()
            else {
                requestedListening = false
                getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean(KEY_LISTENING, false).apply()
                webView.evaluateJavascript("window.onNativeError && window.onNativeError('Autorise le microphone pour activer l’écoute.')", null)
            }
        }
    }

    inner class Bridge {
        @JavascriptInterface fun setListening(enabled: Boolean) { runOnUiThread { this@MainActivity.setListening(enabled) } }
        @JavascriptInterface fun isAndroidApp(): Boolean = true
    }

    companion object {
        private const val REQ_AUDIO = 4102
        private const val PREFS = "vexia"
        private const val KEY_LISTENING = "wake_enabled"
    }
}
