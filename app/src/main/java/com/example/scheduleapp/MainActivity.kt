package com.example.scheduleapp

import android.app.AlertDialog
import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.text.InputType
import android.view.Menu
import android.view.MenuItem
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.google.android.material.appbar.MaterialToolbar

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private lateinit var swipeRefresh: SwipeRefreshLayout
    private lateinit var prefs: SharedPreferences

    companion object {
        private const val PREFS_NAME = "schedule_prefs"
        private const val KEY_SERVER = "server_address"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)

        webView = findViewById(R.id.webView)
        swipeRefresh = findViewById(R.id.swipeRefresh)

        setupWebView()

        swipeRefresh.setOnRefreshListener {
            webView.reload()
        }

        val savedAddress = prefs.getString(KEY_SERVER, null)
        if (savedAddress.isNullOrBlank()) {
            showSettingsDialog(forceEntry = true)
        } else {
            loadServer(savedAddress)
        }
    }

    private fun setupWebView() {
        val settings = webView.settings
        settings.javaScriptEnabled = true
        // Потрібно для localStorage, щоб зберігались вибрані фільтри у веб-сторінці
        settings.domStorageEnabled = true
        settings.useWideViewPort = true
        settings.loadWithOverviewMode = true
        settings.setSupportZoom(true)
        settings.builtInZoomControls = true
        settings.displayZoomControls = false

        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                swipeRefresh.isRefreshing = false
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                super.onReceivedError(view, request, error)
                if (request?.isForMainFrame == true) {
                    swipeRefresh.isRefreshing = false
                    Toast.makeText(
                        this@MainActivity,
                        "Не вдалося підключитися до сервера. Перевірте адресу та мережу.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun normalizeAddress(input: String): String {
        var address = input.trim()
        if (!address.startsWith("http://") && !address.startsWith("https://")) {
            address = "http://$address"
        }
        while (address.endsWith("/")) {
            address = address.dropLast(1)
        }
        return address
    }

    private fun loadServer(address: String) {
        val url = normalizeAddress(address)
        webView.loadUrl(url)
    }

    private fun showSettingsDialog(forceEntry: Boolean = false) {
        val input = EditText(this)
        input.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
        input.hint = "192.168.1.100:5000"
        input.setText(prefs.getString(KEY_SERVER, ""))

        val builder = AlertDialog.Builder(this)
            .setTitle("Адреса сервера розкладу")
            .setMessage("Введіть IP-адресу або ім'я комп'ютера у локальній мережі, де запущено сервер (наприклад: 192.168.1.100:5000)")
            .setView(input)
            .setPositiveButton("Зберегти") { _, _ ->
                val value = input.text.toString().trim()
                if (value.isNotEmpty()) {
                    prefs.edit().putString(KEY_SERVER, value).apply()
                    loadServer(value)
                }
            }

        if (!forceEntry) {
            builder.setNegativeButton("Скасувати", null)
        } else {
            builder.setCancelable(false)
        }

        builder.show()
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == R.id.action_settings) {
            showSettingsDialog()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        if (webView.canGoBack()) {
            webView.goBack()
        } else {
            super.onBackPressed()
        }
    }
}
