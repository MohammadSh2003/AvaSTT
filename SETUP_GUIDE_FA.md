# راهنمای کامل راه‌اندازی، دانلود و انتشار اپلیکیشن آوا (Ava STT)

این فایل شامل راهنمای قدم‌به‌قدم برای:
1. دانلود APK و سورس پروژه بدون انتشار در گوگل پلی
2. اتصال بخش **تیکت پشتیبانی آنلاین** (رایگان)
3. افزودن مدل‌های آفلاین صوتی (`Shenava`، `Sherpa-ONNX`، `SenseVoice`)
4. اتصال درگاه پرداخت درون‌برنامه‌ای **کافه‌بازار (Poolakey)**

---

## ۱. چطور اپلیکیشن را دانلود و نصب کنید؟

### روش اول: از طریق GitHub Actions (توصیه‌شده)
1. دکمه **GitHub** را بزنید و پروژه را روی یک مخزن (Repository) در گیت‌هاب خودتان Push کنید.
2. وارد تب **Actions** در مخزن گیت‌هاب شوید.
3. ورک‌فلو **`Build Ava STT Android APK`** به‌صورت خودکار اجرا می‌شود (در غیر این صورت روی آن بزنید و **Run workflow** را انتخاب کنید).
4. پس از سبز شدن تیک اجرا، در پایین همان صفحه از بخش **Artifacts** فایل **`ava-stt-debug-apk`** را دانلود و از حالت ZIP خارج کنید تا فایل `.apk` آماده نصب روی گوشی اندروید باشد.

### روش دوم: دانلود مستقیم از AI Studio
- از منوی تنظیمات بالای صفحه AI Studio می‌توانید کل پروژه را به‌صورت **ZIP** دانلود کنید یا خروجی **APK/AAB** بگیرید و مستقیماً روی گوشی نصب کنید.

---

## ۲. راهنمای اتصال بخش «تیکت پشتیبانی آنلاین»

داخل اپلیکیشن (تنظیمات ← تیکت پشتیبانی آنلاین ← آیکون تنظیمات بالا سمت چپ)، یک کادر آدرس سرور **`HTTPS Webhook`** وجود دارد. هر تیکتی که کاربر بزند به‌صورت JSON با فیلدهای زیر ارسال می‌شود:

```json
{
  "subject": "موضوع تیکت",
  "category": "گزارش خطا",
  "message": "متن کاربر",
  "contact": "ایمیل یا تلگرام",
  "language": "fa",
  "app_version": "1.0",
  "device": "Samsung SM-A546E (API 34)",
  "created_at": 1766390000000
}
```

### گزینه ۱ (ساده‌ترین): Formspree — ارسال تیکت به ایمیل شما
1. در [formspree.io](https://formspree.io) یک اکانت رایگان بسازید.
2. یک فرم جدید ایجاد کنید و لینک دریافتی مثل `https://formspree.io/f/xxxxxxx` را کپی کنید.
3. این آدرس را در تنظیمات تیکت اپلیکیشن (یا به‌عنوان مقدار پیش‌فرض در `PreferencesRepository.kt`) قرار دهید.

### گزینه ۲ (حرفه‌ای و رایگان): Cloudflare Worker → GitHub Issues
با این روش هر تیکت کاربر تبدیل به یک **Issue** در مخزن گیت‌هاب شما می‌شود (می‌توانید مخزن خصوصی بسازید):

```js
export default {
  async fetch(request, env) {
    if (request.method !== "POST") return new Response("Method Not Allowed", { status: 405 });
    const data = await request.json();
    const res = await fetch(`https://api.github.com/repos/${env.GITHUB_REPO}/issues`, {
      method: "POST",
      headers: {
        "Authorization": `Bearer ${env.GITHUB_TOKEN}`,
        "Accept": "application/vnd.github+json",
        "User-Agent": "AvaSTT-Ticket-Worker"
      },
      body: JSON.stringify({
        title: `[${data.category}] ${data.subject}`,
        body: `${data.message}\n\n---\n**راه ارتباطی:** ${data.contact}\n**زبان:** ${data.language}\n**دستگاه:** ${data.device}`
      })
    });
    return new Response(JSON.stringify({ ok: res.ok }), {
      status: res.ok ? 200 : 500,
      headers: { "Content-Type": "application/json" }
    });
  }
};
```

### گزینه ۳: دریافت آنی در ربات تلگرام (از طریق Cloudflare Worker)
یک ربات در `@BotFather` بسازید و توکن و `CHAT_ID` خودتان را داخل Worker قرار دهید تا هر تیکت مستقیم به پیوی تلگرام شما پیامک شود.

---

## ۳. افزودن مدل‌های آفلاین STT (برای تبدیل فایل‌های صوتی/ویدیویی)

هر ۴ زبان روی یک موتور واحد **`sherpa-onnx`** اجرا می‌شوند:

| زبان | مدل پیشنهادی | مسیر روی گوشی |
| --- | --- | --- |
| **فارسی** | `Shenava-Koochik v1.5 (RNNT)` یا `Shenava-Rizeh` | `filesDir/models/fa/` |
| **انگلیسی** | `sherpa-onnx-streaming-zipformer-en` | `filesDir/models/en/` |
| **چینی** | `SenseVoice Small INT8` یا `Zipformer ZH` | `filesDir/models/zh/` |
| **ژاپنی** | `SenseVoice Small INT8` یا `Zipformer JA ReazonSpeech` | `filesDir/models/ja/` |

کد تشخیص وجود مدل در `app/src/main/java/com/example/domain/SttEngine.kt` (`SherpaOnnxModelRegistry`) آماده است. برای فعال‌سازی دیکود آفلاین فایل‌های `.mp3/.ogg/.mp4`، فایل `sherpa-onnx-*.aar` را به `app/libs/` اضافه کرده و `OfflineRecognizer` را به `SherpaOnnxModelRegistry` متصل کنید.

---

## ۴. اتصال پرداخت کافه‌بازار (`Poolakey`) برای ۷۵,۰۰۰ تومان

در کلاس `app/src/main/java/com/example/domain/BazaarBillingManager.kt`:
- شناسه محصول (`SKU`): `ava_stt_full_unlock`
- مبلغ: `75,000` تومان
- هنگام انتشار در پیشخوان کافه‌بازار، کتابخانه **`ir.cafebazaar.poolakey`** و کلید **RSA** دریافتی از پنل توسعه‌دهندگان بازار را جایگزین فراخوانی Intent در `launchPurchaseFlow()` کنید تا پس از پرداخت موفق، `preferences.setPurchased(true)` اجرا شود.
