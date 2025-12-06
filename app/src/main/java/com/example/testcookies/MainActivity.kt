package com.example.testcookies

import android.icu.text.SimpleDateFormat
import android.icu.util.TimeZone
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.Toast
import android.util.Log
import androidx.core.net.toUri
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {
    private lateinit var tokenEditText: EditText
    private lateinit var urlSpinner: Spinner
    private lateinit var openButton: Button
    private lateinit var webView: WebView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        tokenEditText = findViewById(R.id.tokenEditText)
        urlSpinner = findViewById(R.id.urlSpinner)
        openButton = findViewById(R.id.openButton)
        webView = findViewById(R.id.webView)

        setupSpinner()
        setupWebView()

        openButton.setOnClickListener {
            openSelectedUrl()
        }
    }

    private fun setupSpinner() {
        val urls = resources.getStringArray(R.array.webview_urls)
        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            urls
        )
        urlSpinner.adapter = adapter
    }

    private fun setupWebView() {
        webView.settings.javaScriptEnabled = true
        webView.webViewClient = WebViewClient()

        CookieManager.getInstance().setAcceptCookie(true)
    }

    private fun openSelectedUrl() {
        val token = tokenEditText.text.toString().trim()
        if (token.isEmpty()) {
            Toast.makeText(this, "Please enter JWT token", Toast.LENGTH_SHORT).show()
            return
        }

        val url = urlSpinner.selectedItem as String

        injectAuthCookie(url, token)

        webView.loadUrl(url)
        Log.d("TestCookies", "JWT token: $token (length=${token.length})")
    }

    private fun injectAuthCookie(url: String, token: String, isProduction: Boolean = true) {
        val cookieManager = CookieManager.getInstance()
        cookieManager.setAcceptCookie(true)

        val expiryMillis = System.currentTimeMillis() + 30L * 24 * 60 * 60 * 1000
        val expiryDate = Date(expiryMillis)

        val dateFormat = SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss 'GMT'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("GMT")
        }
        val expires = dateFormat.format(expiryDate)

        val sameSite = if (isProduction) "None" else "Lax"

        val appUri = url.toUri()
        val appBase = "${appUri.scheme}://${appUri.host}"

        val apiBase = "https://dev.api.vanguardpragueapp.cz"

        val cookie = buildString {
            append("auth=$token; ")
            append("Path=/; ")
            append("Expires=$expires; ")
            append("HttpOnly; ")
            if (isProduction) {
                append("Secure; ")
            }
            append("SameSite=$sameSite")
        }

        Log.d("TestCookies", "Setting cookie for $appBase -> $cookie")
        cookieManager.setCookie(appBase, cookie)

        Log.d("TestCookies", "Setting cookie for $apiBase -> $cookie")
        cookieManager.setCookie(apiBase, cookie)

        cookieManager.flush()

        val storedApp = cookieManager.getCookie(appBase)
        val storedApi = cookieManager.getCookie(apiBase)
        Log.d("TestCookies", "Stored cookies for $appBase: $storedApp")
        Log.d("TestCookies", "Stored cookies for $apiBase: $storedApi")
    }
}