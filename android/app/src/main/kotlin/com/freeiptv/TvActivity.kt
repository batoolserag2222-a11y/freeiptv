package com.freeiptv

import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.webkit.WebView
import androidx.appcompat.app.AppCompatActivity
import androidx.media3.ui.PlayerView

/** نسخة Android TV: ملء الشاشة + تركيز ريموت (D-pad) على WebView + الشاشة مفتوحة طول التشغيل. */
class TvActivity : AppCompatActivity() {
  private lateinit var webView: WebView
  private lateinit var playerView: PlayerView

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY)
    setContentView(R.layout.activity_app)
    webView = findViewById(R.id.webView)
    playerView = findViewById(R.id.playerView)
    webView.isFocusable = true; webView.isFocusableInTouchMode = true
    AppCore.setup(this, webView, playerView)
    UpdateChecker.check(this) // فحص التحديث عند الفتح فقط — قبل أي تشغيل
    webView.requestFocus()
  }

  @Deprecated("back button")
  override fun onBackPressed() {
    if (webView.canGoBack()) webView.goBack() else super.onBackPressed()
  }

  override fun onPause() { super.onPause(); webView.onPause() }
  override fun onResume() { super.onResume(); webView.onResume() }
  override fun onDestroy() { super.onDestroy(); webView.destroy() }
}
