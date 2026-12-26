package com.xpremiumstore.app
import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.webkit.*
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
class MainActivity : AppCompatActivity() {
  private lateinit var webView: WebView
  private val homeUrl = "https://xpremiumstore.com/"
  @SuppressLint("SetJavaScriptEnabled")
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    val swipe = SwipeRefreshLayout(this).apply { setBackgroundColor(Color.parseColor("#0b0d14")) }
    webView = WebView(this).apply {
      setBackgroundColor(Color.parseColor("#0b0d14"))
      settings.javaScriptEnabled = true
      settings.domStorageEnabled = true
      settings.databaseEnabled = true
      settings.cacheMode = WebSettings.LOAD_DEFAULT
      settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
      settings.userAgentString = settings.userAgentString + " XPremiumStoreApp/2.0"
      webChromeClient = WebChromeClient()
      webViewClient = object : WebViewClient() {
        override fun shouldOverrideUrlLoading(view: WebView, req: WebResourceRequest): Boolean {
          val url = req.url.toString()
          val host = req.url.host?.lowercase() ?: ""
          if (host == "xpremiumstore.com" || host == "www.xpremiumstore.com") return false
          try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } catch (_: Exception) {}
          return true
        }
        override fun onPageFinished(view: WebView, url: String) { swipe.isRefreshing = false }
        override fun onReceivedError(view: WebView, req: WebResourceRequest, err: WebResourceError) {
          if (req.isForMainFrame) {
            swipe.isRefreshing = false
            view.loadDataWithBaseURL("https://xpremiumstore.com/", "<html><body style='background:#0b0d14;color:#f5f6fa;font-family:sans-serif;text-align:center;padding:40% 20px'><h3>Connection issue</h3><p style='color:#9aa0ad'>Check your internet and try again.</p><button onclick='location.href=location.origin' style='background:#e8c45a;color:#0b0d14;border:none;padding:12px 28px;border-radius:10px;font-weight:700;font-size:15px'>Retry</button></body></html>", "text/html", "UTF-8", null)
          }
        }
      }
    }
    swipe.addView(webView)
    swipe.setOnRefreshListener { webView.reload() }
    setContentView(swipe)
    webView.loadUrl(homeUrl)
    onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
      override fun handleOnBackPressed() { if (webView.canGoBack()) webView.goBack() else finish() }
    })
  }
}