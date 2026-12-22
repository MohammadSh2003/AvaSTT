# آوا (Ava STT)

اپلیکیشن متن‌باز اندرویدی تبدیل گفتار به متن **لوکال (آفلاین)** با پشتیبانی از **فارسی، انگلیسی، چینی و ژاپنی** و طراحی الهام‌گرفته از فضای کلاسیک **Sony Ericsson Walkman**.

---

## مدل‌های آفلاین STT پیشنهادی (مبتنی بر موتور مشترک `sherpa-onnx`)

هر ۴ زبان از یک موتور واحد (`sherpa-onnx`) پشتیبانی می‌کنند که انتقال آینده به **ویندوز و لینوکس** را بسیار ساده می‌کند:

| زبان | مدل اصلی | مدل جایگزین | حجم تقریبی (INT8) | منبع |
| --- | --- | --- | --- | --- |
| **فارسی** | `Shenava-Koochik v1.5 (RNNT)` | `Shenava-Rizeh (~32 MB)` | ~115 MB | [Reza2kn/shenava-1](https://github.com/Reza2kn/shenava-1) |
| **انگلیسی** | `Zipformer Streaming EN` | `SenseVoice Small INT8` | ~68 MB | [k2-fsa/sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx) |
| **چینی** | `SenseVoice Small INT8` | `Streaming Zipformer ZH / Paraformer` | ~228 MB | [SenseVoice INT8](https://huggingface.co/csukuangfj/sherpa-onnx-sense-voice-zh-en-ja-ko-yue-int8-2025-09-09) |
| **ژاپنی** | `SenseVoice Small INT8` | `Zipformer JA ReazonSpeech` | ~228 MB | [Sherpa-ONNX Models](https://k2-fsa.github.io/sherpa/onnx/pretrained_models/index.html) |

### نحوه قرار دادن مدل‌های آفلاین
فایل‌های `.onnx` و `tokens.txt` هر زبان را در مسیر زیر در حافظه داخلی اپلیکیشن قرار دهید:
- `filesDir/models/fa/` (مدل شناوا)
- `filesDir/models/en/` (مدل Zipformer EN)
- `filesDir/models/zh/` (مدل SenseVoice / Zipformer ZH)
- `filesDir/models/ja/` (مدل SenseVoice / Zipformer JA)

---

## ویژگی‌های کلیدی
- تم **Walkman** با پس‌زمینه سرمه‌ای تیره و موج‌های صوتی آبی، بنفش و صورتی واکنش‌گرا به صدای میکروفون
- ضبط زنده از میکروفون + ورود فایل‌های صوتی، ویدیو و ویس تلگرام (`.ogg` / `.opus` / `.mp3` / `.wav` / `.m4a` / `.mp4`)
- چیدمان تاریخچه قابل تغییر از تنظیمات: **فهرست**، **شبکه ۲×۲** و **شبکه ۳×۴**
- کپی به کلیپ‌بورد، اشتراک‌گذاری و خروجی واقعی **TXT**، **PDF** (با فونت وزیرمتن RTL) و **Word (DOCX)**
- ۳ کلید پردازش متن لوکال: **اصلاح غلط املایی**، **نقطه‌گذاری** و **عدد به رقم** (`بیست و دو → 22`)
- **واژه‌نامه شخصی** («کلمات ثابت و تخصصی که باید درست نوشته بشن»)
- ۱۵ دقیقه تبدیل گفتار به متن رایگان + خرید دائمی نسخه کامل (**۷۵,۰۰۰ تومان**) از طریق **کافه‌بازار**
- بخش **تیکت پشتیبانی آنلاین** با قابلیت اتصال به وب‌هوک HTTPS

---

## پیشنهاد برای اتصال تیکت آنلاین (رایگان و سریع)
1. **Cloudflare Worker → GitHub Issues API** (بهترین گزینه برای پروژه متن‌باز روی گیت‌هاب؛ هر تیکت کاربر تبدیل به یک Issue در ریپوی خصوصی شما می‌شود!)
2. **Formspree** (ارسال مستقیم تیکت به ایمیل شما بدون نوشتن کد سرور)
3. **Supabase** (دیتابیس رایگان و پنل مدیریت تیکت و پاسخ‌گویی)
4. **Telegram Bot API (از طریق Worker)** (دریافت فوری تیکت‌ها در چت تلگرام خودتان)

---

## بیلد با GitHub Actions
ورک‌فلو در مسیر `.github/workflows/android-build.yml` آماده است. با هر `push` روی شاخه `main`:
1. تست‌های واحد اجرا می‌شوند.
2. فایل APK دیباگ ساخته می‌شود و در بخش **Artifacts** قابل دانلود است.
