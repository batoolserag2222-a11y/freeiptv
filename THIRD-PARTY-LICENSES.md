# تراخيص المكونات الخارجية — Free IPTV v48

كل المكونات مجانية 100% — مفيش اشتراك ولا رسوم ولا فترة تجريبية ولا تاريخ انتهاء.
كود البرنامج نفسه (player.html / Kotlin / C#) ملك صاحبه، ولا مكتبة من دول بتفرض تغيير ترخيصه.

## Android + Android TV
| المكون | الإصدار | الترخيص | المصدر |
|---|---|---|---|
| AndroidX Media3 / ExoPlayer | 1.11.1 | Apache 2.0 | developer.android.com/jetpack/androidx/releases/media3 |
| Media3 HLS / DASH / UI | 1.11.1 | Apache 2.0 | نفس المصدر |
| OkHttp | 4.12.0 | Apache 2.0 | square.github.io/okhttp |
| AndroidX Core / AppCompat | 1.13.1 / 1.7.0 | Apache 2.0 | developer.android.com/jetpack |
| Kotlin + Android Gradle Plugin | أداة بناء فقط | Apache 2.0 | kotlinlang.org |

## Windows
| المكون | الإصدار | الترخيص | ملاحظة |
|---|---|---|---|
| .NET 8 + WPF | 8.0 | MIT | مفتوح المصدر |
| Microsoft.Web.WebView2 (SDK) | 1.0.2739.15 | BSD 3-Clause | مفتوح المصدر |
| WebView2 Runtime (محرك العرض) | Evergreen | Proprietary Free (مجاني مملوك) | **المكون الوحيد غير مفتوح المصدر** — مجاني، قابل لإعادة التوزيع، بيتحدث تلقائيًا عبر Evergreen، ومش بيفرض أي شرط على ترخيص البرنامج |

## محركات الويب (التلات نسخ)
| المكون | الإصدار | الترخيص | المصدر |
|---|---|---|---|
| hls.js | 1.7.4 | Apache 2.0 | github.com/video-dev/hls.js |
| Shaka Player | 5.3.6 | Apache 2.0 | github.com/shaka-project/shaka-player |
| mpegts.js | 1.7.3 | Apache 2.0 | github.com/xqq/mpegts.js |

## البديل المؤجل (مش مستخدم)
LibVLCSharp + libVLC — LGPL-2.1 (مجاني ومفتوح، بشروط الربط الديناميكي + إرفاق الترخيص). مش مضاف لعدم وجود فائدة مثبتة.

## قواعد أي ترقية مستقبلية
1. الترخيص اتغيّر؟ → يقف ويتعرض على صاحب المشروع.
2. فيه اشتراك/رسوم/انتهاء جديد؟ → مرفوض فورًا.
3. اعتماديات غير مباشرة جديدة؟ → تتفحص بـ `gradle app:dependencies` و `dotnet list package --include-transitive` قبل الاعتماد.
