package com.freeiptv

import android.annotation.SuppressLint
import android.app.Activity
import android.graphics.Color
import android.view.View
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * قلب التطبيق المشترك بين الموبايل والـ TV.
 * 1) WebView بتعرض نفس صفحة الويب (player.html = v46) بنفس الشكل والإعدادات.
 * 2) كل طلب http/https من الصفحة (EPG / ترجمة / قوائم) بيعدّي على OkHttp الأصلي
 *    وبيرجع للصفحة — وكده مفيش CORS أصلًا، من غير أي بروكسي.
 * 3) الفيديو بيتشغّل بـ ExoPlayer تحت WebView شفاف، والواجهة والترجمة والـ EPG
 *    بيفضلوا HTML فوقه (الصفحة بتخفي عنصر video وبتخلي الخلفية شفافة لما المشغل الأصلي يشتغل).
 */
object AppCore {
  private val http = OkHttpClient.Builder()
    .connectTimeout(20, TimeUnit.SECONDS).readTimeout(60, TimeUnit.SECONDS)
    .followRedirects(true).followSslRedirects(true).build()

  @SuppressLint("SetJavaScriptEnabled")
  fun setup(activity: Activity, webView: WebView, playerView: PlayerView) {
    val bridge = NativePlayerBridge(activity, webView, playerView)
    webView.setBackgroundColor(Color.TRANSPARENT)
    webView.setLayerType(View.LAYER_TYPE_HARDWARE, null)
    val s = webView.settings
    s.javaScriptEnabled = true; s.domStorageEnabled = true
    s.mediaPlaybackRequiresUserGesture = false
    s.allowFileAccess = true; s.allowContentAccess = true
    s.allowUniversalAccessFromFileURLs = true; s.allowFileAccessFromFileURLs = true
    s.cacheMode = android.webkit.WebSettings.LOAD_DEFAULT
    webView.addJavascriptInterface(bridge, "NativePlayer")
    webView.webViewClient = object : WebViewClient() {
      // CORS bypass: أي طلب شبكة من الصفحة بيتنفذ بـ OkHttp الأصلي ويرجع للصفحة.
      override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
        val url = request.url.toString()
        if (!url.startsWith("http://") && !url.startsWith("https://")) return null
        return try {
          val rb = Request.Builder().url(url).method(request.method, null)
          for ((k, v) in request.requestHeaders) {
            if (!k.equals("host", true) && !k.equals("connection", true) && !k.equals("content-length", true)) rb.addHeader(k, v)
          }
          val res = http.newCall(rb.build()).execute()
          val ct = res.header("Content-Type") ?: "application/octet-stream"
          val mime = ct.substringBefore(";").trim()
          val enc = ct.substringAfter("charset=", "").substringBefore(";").trim().ifEmpty { "utf-8" }
          val headers = mutableMapOf<String, String>()
          for ((k, v) in res.headers) headers[k] = v
          headers["Access-Control-Allow-Origin"] = "*"
          WebResourceResponse(mime, enc, res.code, res.message, headers, res.body?.byteStream())
        } catch (e: Exception) { null }
      }
    }
    webView.loadUrl("file:///android_asset/player.html")
  }
}

class NativePlayerBridge(
  private val activity: Activity,
  private val webView: WebView,
  private val playerView: PlayerView
) {
  private var player: ExoPlayer? = null
  private var playing = false

  @JavascriptInterface
  fun play(url: String) {
    activity.runOnUiThread {
      try {
        release()
        val p = ExoPlayer.Builder(activity).build()
        // v48: ExoPlayer يبلّغ صفحة الويب بالخطأ/الجاهزية — من غير ده الـ Fallback مكنش شغال
        p.addListener(object : Player.Listener {
          override fun onPlaybackStateChanged(state: Int) {
            if (state == Player.STATE_READY) activity.runOnUiThread { try { webView.evaluateJavascript("window.__nativePlayerReady && window.__nativePlayerReady()", null) } catch (_: Exception) {} }
          }
          override fun onPlayerError(error: PlaybackException) {
            playing = false
            val kind = if (error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED || error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT || error.errorCode == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS || error.errorCode == PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND) "network" else "engine"
            activity.runOnUiThread { try { webView.evaluateJavascript("window.__nativePlayerError && window.__nativePlayerError('$kind')", null) } catch (_: Exception) {} }
          }
        })
        player = p
        playerView.player = p
        playerView.visibility = View.VISIBLE
        playerView.useController = false // التحكم من واجهة HTML نفسها
        p.setMediaItem(MediaItem.fromUri(url))
        p.prepare(); p.play()
        playing = true
      } catch (e: Exception) {
        Toast.makeText(activity, "Native player error: " + e.message, Toast.LENGTH_SHORT).show()
      }
    }
  }

  @JavascriptInterface
  fun stop() {
    activity.runOnUiThread {
      try { player?.stop(); player?.release() } catch (_: Exception) {}
      player = null; playing = false
      playerView.visibility = View.GONE
      playerView.player = null
    }
  }

  @JavascriptInterface
  fun pause() { activity.runOnUiThread { player?.pause() } }

  @JavascriptInterface
  fun resume() { activity.runOnUiThread { player?.play() } }

  @JavascriptInterface
  fun isPlaying(): Boolean = playing

  fun release() { try { player?.release() } catch (_: Exception) {}; player = null; playing = false }
}
