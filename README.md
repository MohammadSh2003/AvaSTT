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



English:
# آوا (Ava STT)

An open-source Android app for **local (offline)** speech-to-text, supporting **Persian, English, Chinese, and Japanese**, with a design inspired by the classic **Sony Ericsson Walkman** look.

---

## Suggested offline STT models (based on the shared `sherpa-onnx` engine)

All 4 languages are supported by a single engine (`sherpa-onnx`), which makes a future port to **Windows and Linux** very easy.

| Language | Primary model | Alternative model | Approx. size (INT8) | Source |
| --- | --- | --- | --- | --- |
| **Persian** | `Shenava-Koochik v1.5 (RNNT)` | `Shenava-Rizeh (~32 MB)` | ~115 MB | [Reza2kn/shenava-1](https://github.com/Reza2kn/shenava-1) |
| **English** | `Zipformer Streaming EN` | `SenseVoice Small INT8` | ~68 MB | [k2-fsa/sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx) |
| **Chinese** | `SenseVoice Small INT8` | `Streaming Zipformer ZH / Paraformer` | ~228 MB | [SenseVoice INT8](https://huggingface.co/csukuangfj/sherpa-onnx-sense-voice-zh-en-ja-ko-yue-int8-2025-09-09) |
| **Japanese** | `SenseVoice Small INT8` | `Zipformer JA ReazonSpeech` | ~228 MB | [Sherpa-ONNX Models](https://k2-fsa.github.io/sherpa/onnx/pretrained_models/index.html) |

### How to place the offline models
Put each language's `.onnx` files and `tokens.txt` in the following paths inside the app's internal storage:
- `filesDir/models/fa/` (Shenava model)
- `filesDir/models/en/` (Zipformer EN model)
- `filesDir/models/zh/` (SenseVoice / Zipformer ZH model)
- `filesDir/models/ja/` (SenseVoice / Zipformer JA model)

---

## Key features
- **Walkman** theme with a dark navy background and blue, purple, and pink sound waves that react to the microphone
- Live recording from the microphone + importing audio files, video, and Telegram voice messages (`.ogg` / `.opus` / `.mp3` / `.wav` / `.m4a` / `.mp4`)
- History layout can be changed in settings: **list**, **2×2 grid**, and **3×4 grid**
- Copy to clipboard, sharing, and real export to **TXT**, **PDF** (with the Vazirmatn font, RTL) and **Word (DOCX)**
- 3 local text-processing switches: **spelling correction**, **punctuation**, and **numbers to digits** (`بیست و دو → 22`)
- **Personal dictionary** ("fixed and technical words that must be written correctly")
- 15 minutes of free speech-to-text + a permanent purchase of the full version (**75,000 Toman**) via **Cafe Bazaar**
- Online **support ticket** section that can connect to an HTTPS webhook

---

## Suggestions for connecting the online ticket system (free and fast)
1. **Cloudflare Worker → GitHub Issues API** (best option for an open-source project on GitHub; every user ticket becomes an Issue in your private repo!)
2. **Formspree** (sends tickets straight to your email without writing any server code)
3. **Supabase** (free database, plus an admin panel for managing and answering tickets)
4. **Telegram Bot API (via a Worker)** (receive tickets instantly in your own Telegram chat)

---

## Building with GitHub Actions
The workflow is ready at `.github/workflows/android-build.yml`. On every `push` to the `main` branch:
1. Unit tests are run.
2. A debug APK is built and can be downloaded from the **Artifacts** section.





Chinese:
# Ava STT（آوا）

一款开源的 Android 应用，支持**本地（离线）**语音转文字，支持**波斯语、英语、中文和日语**，设计灵感来自经典的 **Sony Ericsson Walkman** 风格。

---

## 推荐的离线 STT 模型（基于通用引擎 `sherpa-onnx`）

这 4 种语言都由同一个引擎（`sherpa-onnx`）支持，因此将来移植到 **Windows 和 Linux** 会非常容易。

| 语言 | 主要模型 | 备选模型 | 大致体积（INT8） | 来源 |
| --- | --- | --- | --- | --- |
| **波斯语** | `Shenava-Koochik v1.5 (RNNT)` | `Shenava-Rizeh (~32 MB)` | ~115 MB | [Reza2kn/shenava-1](https://github.com/Reza2kn/shenava-1) |
| **英语** | `Zipformer Streaming EN` | `SenseVoice Small INT8` | ~68 MB | [k2-fsa/sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx) |
| **中文** | `SenseVoice Small INT8` | `Streaming Zipformer ZH / Paraformer` | ~228 MB | [SenseVoice INT8](https://huggingface.co/csukuangfj/sherpa-onnx-sense-voice-zh-en-ja-ko-yue-int8-2025-09-09) |
| **日语** | `SenseVoice Small INT8` | `Zipformer JA ReazonSpeech` | ~228 MB | [Sherpa-ONNX Models](https://k2-fsa.github.io/sherpa/onnx/pretrained_models/index.html) |

### 如何放置离线模型
将每种语言的 `.onnx` 文件和 `tokens.txt` 放到应用内部存储的以下路径：
- `filesDir/models/fa/`（Shenava 模型）
- `filesDir/models/en/`（Zipformer EN 模型）
- `filesDir/models/zh/`（SenseVoice / Zipformer ZH 模型）
- `filesDir/models/ja/`（SenseVoice / Zipformer JA 模型）

---

## 主要功能
- **Walkman** 主题：深海军蓝背景，蓝色、紫色和粉色的声波会随麦克风声音而变化
- 通过麦克风实时录音 + 导入音频文件、视频和 Telegram 语音消息（`.ogg` / `.opus` / `.mp3` / `.wav` / `.m4a` / `.mp4`）
- 可在设置中更改历史记录的布局：**列表**、**2×2 网格**和 **3×4 网格**
- 复制到剪贴板、分享，以及真正导出为 **TXT**、**PDF**（使用 Vazirmatn 字体，从右到左）和 **Word（DOCX）**
- 3 个本地文本处理开关：**拼写纠正**、**标点符号**和**数字转阿拉伯数字**（`بیست و دو → 22`）
- **个人词典**（“必须写对的固定词汇和专业术语”）
- 15 分钟免费语音转文字 + 通过 **Cafe Bazaar** 一次性购买完整版（**75,000 土曼**）
- 在线**支持工单**功能，可连接到 HTTPS Webhook

---

## 在线工单对接建议（免费且快速）
1. **Cloudflare Worker → GitHub Issues API**（适合 GitHub 上开源项目的最佳选择；每个用户工单都会变成你私有仓库中的一个 Issue！）
2. **Formspree**（无需编写服务器代码，直接把工单发送到你的邮箱）
3. **Supabase**（免费数据库，并提供用于管理和回复工单的管理面板）
4. **Telegram Bot API（通过 Worker）**（在你自己的 Telegram 聊天中即时接收工单）

---

## 使用 GitHub Actions 构建
工作流位于 `.github/workflows/android-build.yml`，已准备就绪。每次推送（`push`）到 `main` 分支时：
1. 运行单元测试。
2. 构建调试版 APK，可在 **Artifacts** 部分下载。










Japanese:
# Ava STT（آوا）

**ローカル（オフライン）**で音声をテキストに変換する、オープンソースの Android アプリです。**ペルシャ語、英語、中国語、日本語**に対応し、クラシックな **Sony Ericsson Walkman** の雰囲気をモチーフにしたデザインです。

---

## おすすめのオフライン STT モデル（共通エンジン `sherpa-onnx` ベース）

4 つの言語すべてが 1 つのエンジン（`sherpa-onnx`）に対応しているため、将来の **Windows と Linux** への移植が非常に簡単になります。

| 言語 | メインモデル | 代替モデル | おおよそのサイズ（INT8） | 出典 |
| --- | --- | --- | --- | --- |
| **ペルシャ語** | `Shenava-Koochik v1.5 (RNNT)` | `Shenava-Rizeh (~32 MB)` | ~115 MB | [Reza2kn/shenava-1](https://github.com/Reza2kn/shenava-1) |
| **英語** | `Zipformer Streaming EN` | `SenseVoice Small INT8` | ~68 MB | [k2-fsa/sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx) |
| **中国語** | `SenseVoice Small INT8` | `Streaming Zipformer ZH / Paraformer` | ~228 MB | [SenseVoice INT8](https://huggingface.co/csukuangfj/sherpa-onnx-sense-voice-zh-en-ja-ko-yue-int8-2025-09-09) |
| **日本語** | `SenseVoice Small INT8` | `Zipformer JA ReazonSpeech` | ~228 MB | [Sherpa-ONNX Models](https://k2-fsa.github.io/sherpa/onnx/pretrained_models/index.html) |

### オフラインモデルの配置方法
各言語の `.onnx` ファイルと `tokens.txt` を、アプリの内部ストレージの次のパスに置いてください。
- `filesDir/models/fa/`（Shenava モデル）
- `filesDir/models/en/`（Zipformer EN モデル）
- `filesDir/models/zh/`（SenseVoice / Zipformer ZH モデル）
- `filesDir/models/ja/`（SenseVoice / Zipformer JA モデル）

---

## 主な機能
- **Walkman** テーマ：ダークネイビーの背景に、マイクの音に反応する青・紫・ピンクの音波
- マイクからのライブ録音 + 音声ファイル、動画、Telegram のボイスメッセージの取り込み（`.ogg` / `.opus` / `.mp3` / `.wav` / `.m4a` / `.mp4`）
- 履歴のレイアウトは設定で変更可能：**リスト**、**2×2 グリッド**、**3×4 グリッド**
- クリップボードへのコピー、共有、そして **TXT**、**PDF**（Vazirmatn フォント、RTL 対応）、**Word（DOCX）** への実際のエクスポート
- ローカルで動作する 3 つのテキスト処理スイッチ：**スペル修正**、**句読点**、**数字を数字表記に変換**（`بیست و دو → 22`）
- **個人辞書**（「正しく書かれる必要がある固定語や専門用語」）
- 15 分間の無料音声テキスト変換 + **Cafe Bazaar** 経由での完全版の買い切り購入（**75,000 トマン**）
- HTTPS Webhook に接続できるオンラインの**サポートチケット**機能

---

## オンラインチケット接続の提案（無料で手早い方法）
1. **Cloudflare Worker → GitHub Issues API**（GitHub 上のオープンソースプロジェクトに最適です。ユーザーのチケットが、あなたの非公開リポジトリの Issue になります！）
2. **Formspree**（サーバーコードを書かずに、チケットをあなたのメールへ直接送信）
3. **Supabase**（無料のデータベースに加え、チケットの管理と返信のための管理パネルも利用可能）
4. **Telegram Bot API（Worker 経由）**（チケットをあなた自身の Telegram チャットですぐに受信）

---

## GitHub Actions でのビルド
ワークフローは `.github/workflows/android-build.yml` に用意されています。`main` ブランチへの `push` のたびに：
1. 単体テストが実行されます。
2. デバッグ版 APK がビルドされ、**Artifacts** セクションからダウンロードできます。
