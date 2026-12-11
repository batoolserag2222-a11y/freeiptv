package com.freeiptv

import android.app.Activity
import android.app.AlertDialog
import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Environment
import android.widget.Toast
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

/**
 * فحص تحديث آمن — v48.
 * - بيشتغل مرة واحدة عند فتح التطبيق (قبل أي تشغيل، فمش بيقطع المشاهدة).
 * - لو الفحص فشل (مفيش إنترنت / السيرفر واقع) بيتجاهل بهدوء والبرنامج بيكمل عادي.
 * - التحديث بموافقة المستخدم فقط — مفيش تثبيت صامت.
 * - قبل التثبيت: التحقق من SHA-256. وأندرويد نفسه بيتحقق من التوقيع (لازم نفس الـ Keystore).
 * - بيانات المستخدم وإعداداته مش بتتلمس — التحديث فوق النسخة القديمة.
 */
object UpdateChecker {
  // ⚠️ غيّر USERNAME/REPO لاسم حسابك ومستودعك على GitHub قبل النشر — طول ما USERNAME موجود الفحص مش هيشتغل
  private const val UPDATE_URL = "https://raw.githubusercontent.com/USERNAME/REPO/main/version.json"
  private var checked = false

  fun check(activity: Activity) {
    if (checked || UPDATE_URL.contains("USERNAME")) return
    checked = true
    Thread {
      try {
        val http = OkHttpClient.Builder().connectTimeout(10, TimeUnit.SECONDS).readTimeout(15, TimeUnit.SECONDS).build()
        val res = http.newCall(Request.Builder().url(UPDATE_URL).build()).execute()
        val json = JSONObject(res.body?.string() ?: return@Thread)
        val remote = json.optInt("versionCode", 0)
        @Suppress("DEPRECATION")
        val current = activity.packageManager.getPackageInfo(activity.packageName, 0).versionCode
        if (remote <= current) return@Thread
        val name = json.optString("versionName", "")
        val notes = json.optString("changelog", "")
        val apkUrl = json.optString("apkUrl", "")
        val sha = json.optString("sha256", "")
        if (apkUrl.isEmpty() || sha.isEmpty()) return@Thread
        activity.runOnUiThread {
          AlertDialog.Builder(activity)
            .setTitle("تحديث جديد متوفر" + if (name.isNotEmpty()) " v$name" else "")
            .setMessage((if (notes.isNotEmpty()) notes + "\n\n" else "") + "سيتم تنزيل التحديث والتحقق منه قبل التثبيت. بياناتك وإعداداتك لن تتأثر.")
            .setPositiveButton("تحديث الآن") { _, _ -> download(activity, apkUrl, sha, name) }
            .setNegativeButton("لاحقًا", null)
            .show()
        }
      } catch (_: Exception) { /* فشل الفحص = كمّل عادي */ }
    }.start()
  }

  private fun download(activity: Activity, url: String, sha: String, name: String) {
    try {
      val dm = activity.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
      val fileName = "FreeIPTV-v$name.apk"
      val req = DownloadManager.Request(Uri.parse(url))
        .setTitle("Free IPTV v$name")
        .setDescription("جارٍ تنزيل التحديث…")
        .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
        .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
      val id = dm.enqueue(req)
      val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, intent: Intent) {
          if (intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1) != id) return
          try { activity.unregisterReceiver(this) } catch (_: Exception) {}
          val uri = dm.getUriForDownloadedFile(id) ?: run { Toast.makeText(activity, "فشل التنزيل", Toast.LENGTH_LONG).show(); return }
          if (!verifySha(activity, uri, sha)) { Toast.makeText(activity, "التحقق فشل — الملف غير موثوق، تم إلغاء التثبيت", Toast.LENGTH_LONG).show(); return }
          val install = Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
          activity.startActivity(install)
        }
      }
      activity.registerReceiver(receiver, IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE))
    } catch (e: Exception) { Toast.makeText(activity, "تعذر بدء التنزيل: " + e.message, Toast.LENGTH_LONG).show() }
  }

  private fun verifySha(activity: Activity, uri: Uri, expected: String): Boolean {
    return try {
      val md = MessageDigest.getInstance("SHA-256")
      activity.contentResolver.openInputStream(uri)?.use { ins ->
        val buf = ByteArray(8192); var n: Int
        while (ins.read(buf).also { n = it } > 0) md.update(buf, 0, n)
      }
      md.digest().joinToString("") { "%02x".format(it) }.equals(expected.trim(), ignoreCase = true)
    } catch (_: Exception) { false }
  }
}
