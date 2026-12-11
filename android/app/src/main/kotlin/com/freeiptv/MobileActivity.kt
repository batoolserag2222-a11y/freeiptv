package com.freeiptv

import android.os.Bundle
import android.webkit.WebView
import androidx.appcompat.app.AppCompatActivity
import androidx.media3.ui.PlayerView

class MobileActivity : AppCompatActivity() {
  private lateinit var webView: WebView
  private lateinit var playerView: PlayerView

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setContentView(R.layout.activity_app)
    webView = findViewById(R.id.webView)
    playerView = findViewById(R.id.playerView)
    AppCore.setup(this, webView, playerView)
    UpdateChecker.check(this) // فحص التحديث عند الفتح فقط — قبل أي تشغيل
  }

  @Deprecated("back button")
  override fun onBackPressed() {
    if (webView.canGoBack()) webView.goBack() else super.onBackPressed()
  }

  override fun onPause() { super.onPause(); webView.onPause() }
  override fun onResume() { super.onResume(); webView.onResume() }
  override fun onDestroy() { super.onDestroy(); webView.destroy() }
}
