using System;
using System.IO;
using System.Linq;
using System.Net.Http;
using System.Threading.Tasks;
using System.Windows;
using System.Text.Json;
using System.Security.Cryptography;
using System.Diagnostics;
using Microsoft.Web.WebView2.Core;

namespace FreeIPTV.Windows
{
  public partial class MainWindow : Window
  {
    private static readonly HttpClient Http = new();
    public MainWindow()
    {
      InitializeComponent();
      Loaded += async (_, _) => await InitAsync();
    }

    // فحص تحديث آمن — v48: فشل الفحص = كمّل عادي. التحديث بموافقة المستخدم، والتحقق من SHA-256 قبل أي تثبيت.
    // WebView2 Runtime نفسه بيتحدث تلقائيًا عبر آلية Evergreen الرسمية من Microsoft — مفيش كود مطلوب لكده.
    private async Task CheckUpdateAsync()
    {
      try
      {
        const string UPDATE_URL = "https://raw.githubusercontent.com/USERNAME/REPO/main/version.json";
        if (UPDATE_URL.Contains("USERNAME")) return; // ⚠️ غيّر USERNAME/REPO لاسم حسابك ومستودعك قبل النشر
        const string CURRENT = "48.0";
        using var hc = new HttpClient { Timeout = TimeSpan.FromSeconds(15) };
        var json = await hc.GetStringAsync(UPDATE_URL);
        var win = JsonDocument.Parse(json).RootElement.GetProperty("windows");
        if (!Version.TryParse(win.GetProperty("version").GetString(), out var remote) || remote <= new Version(CURRENT)) return;
        var notes = win.TryGetProperty("changelog", out var c) ? c.GetString() : "";
        var res = MessageBox.Show("تحديث جديد متوفر v" + remote + (string.IsNullOrEmpty(notes) ? "" : "\n\n" + notes) + "\n\nتنزيل التحديث الآن؟", "Free IPTV — تحديث", MessageBoxButton.YesNo, MessageBoxImage.Information);
        if (res != MessageBoxResult.Yes) return;
        var url = win.GetProperty("url").GetString();
        var sha = win.GetProperty("sha256").GetString();
        var downloads = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.UserProfile), "Downloads");
        var zipPath = Path.Combine(downloads, "FreeIPTV-Windows-v" + remote + ".zip");
        var bytes = await hc.GetByteArrayAsync(url);
        var hash = Convert.ToHexString(SHA256.HashData(bytes)).ToLowerInvariant();
        if (hash != sha.Trim().ToLowerInvariant()) { MessageBox.Show("التحقق فشل — الملف غير موثوق، تم إلغاء التحديث.", "Free IPTV", MessageBoxButton.OK, MessageBoxImage.Warning); return; }
        await File.WriteAllBytesAsync(zipPath, bytes);
        MessageBox.Show("تم تنزيل التحديث والتحقق منه.\nفك ضغط الملف وشغّل FreeIPTV.exe — والنسخة القديمة محفوظة للرجوع إليها.", "Free IPTV", MessageBoxButton.OK, MessageBoxImage.Information);
        Process.Start("explorer.exe", downloads);
      }
      catch { /* فشل الفحص = كمّل عادي، البرنامج شغال */ }
    }

    private async Task InitAsync()
    {
      await Web.EnsureCoreWebView2Async();
      var core = Web.CoreWebView2;
      // أي طلب http/https من الصفحة (EPG / ترجمة / قوائم) بيتنفذ بـ HttpClient الأصلي
      // ويرجع للصفحة — وكده مفيش CORS، من غير بروكسي.
      core.AddWebResourceRequestedFilter("*", CoreWebView2WebResourceContext.All);
      core.WebResourceRequested += async (_, e) =>
      {
        var url = e.Request.Uri;
        if (!url.StartsWith("http://") && !url.StartsWith("https://")) return;
        try
        {
          var req = new HttpRequestMessage(new HttpMethod(e.Request.Method), url);
          foreach (var h in e.Request.Headers) req.Headers.TryAddWithoutValidation(h.Key, h.Value);
          var deferral = e.GetDeferral();
          var res = await Http.SendAsync(req, HttpCompletionOption.ResponseHeadersRead);
          var stream = await res.Content.ReadAsStreamAsync();
          var headers = "Access-Control-Allow-Origin: *\nAccess-Control-Allow-Methods: GET, POST, OPTIONS\nAccess-Control-Allow-Headers: *\n"
            + string.Join("", res.Content.Headers.SelectMany(h => h.Value.Select(v => h.Key + ": " + v + "\n")));
          e.Response = core.Environment.CreateWebResourceResponse(stream, (int)res.StatusCode, res.ReasonPhrase, headers);
          deferral.Complete();
        }
        catch { /* سيب الطلب يمشي عادي لو فشل */ }
      };
      var html = Path.Combine(AppDomain.CurrentDomain.BaseDirectory, "Assets", "player.html");
      core.Navigate("file:///" + html.Replace("\\", "/"));
      _ = CheckUpdateAsync(); // فحص التحديث عند الفتح فقط — مش أثناء المشاهدة
    }
  }
}
