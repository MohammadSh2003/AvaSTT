package com.example.data.model

enum class SpeechLanguage(
    val code: String,
    val localeTag: String,
    val displayNameFa: String,
    val nativeName: String,
    val shortBadge: String,
    val primaryModelName: String,
    val runtimeEngine: String,
    val modelSizeEstimate: String,
    val altModelName: String,
    val repoUrl: String
) {
    PERSIAN(
        code = "fa",
        localeTag = "fa-IR",
        displayNameFa = "فارسی",
        nativeName = "فارسی",
        shortBadge = "FA",
        primaryModelName = "Shenava-Koochik v1.5 (RNNT)",
        runtimeEngine = "sherpa-onnx",
        modelSizeEstimate = "~115 MB (INT8)",
        altModelName = "Shenava-Rizeh (~32 MB)",
        repoUrl = "https://github.com/Reza2kn/shenava-1"
    ),
    ENGLISH(
        code = "en",
        localeTag = "en-US",
        displayNameFa = "انگلیسی",
        nativeName = "English",
        shortBadge = "EN",
        primaryModelName = "Zipformer Streaming EN",
        runtimeEngine = "sherpa-onnx",
        modelSizeEstimate = "~43 MB (INT8)",
        altModelName = "NVIDIA Parakeet-TDT 0.6B v2 (~631 MB)",
        repoUrl = "https://github.com/k2-fsa/sherpa-onnx"
    ),
    CHINESE(
        code = "zh",
        localeTag = "zh-CN",
        displayNameFa = "چینی",
        nativeName = "中文",
        shortBadge = "ZH",
        primaryModelName = "SenseVoice Small INT8",
        runtimeEngine = "sherpa-onnx",
        modelSizeEstimate = "~228 MB (INT8)",
        altModelName = "Streaming Zipformer ZH / Paraformer",
        repoUrl = "https://huggingface.co/csukuangfj/sherpa-onnx-sense-voice-zh-en-ja-ko-yue-int8-2025-09-09"
    ),
    JAPANESE(
        code = "ja",
        localeTag = "ja-JP",
        displayNameFa = "ژاپنی",
        nativeName = "日本語",
        shortBadge = "JA",
        primaryModelName = "SenseVoice Small INT8",
        runtimeEngine = "sherpa-onnx",
        modelSizeEstimate = "~228 MB (INT8)",
        altModelName = "Zipformer JA ReazonSpeech",
        repoUrl = "https://k2-fsa.github.io/sherpa/onnx/pretrained_models/index.html"
    );

    companion object {
        fun fromCode(code: String): SpeechLanguage =
            entries.firstOrNull { it.code == code } ?: PERSIAN
    }
}

enum class HistoryLayoutMode(
    val key: String,
    val labelFa: String,
    val columns: Int
) {
    LIST("list", "فهرست", 1),
    GRID_2X2("grid_2x2", "شبکه ۲×۲", 2),
    GRID_3X4("grid_3x4", "شبکه ۳×۴", 3);

    companion object {
        fun fromKey(key: String): HistoryLayoutMode =
            entries.firstOrNull { it.key == key } ?: LIST
    }
}

enum class SourceType(val key: String, val labelFa: String) {
    MICROPHONE("mic", "ضبط زنده"),
    AUDIO_FILE("audio", "فایل صوتی"),
    VIDEO_FILE("video", "ویدیو"),
    TELEGRAM_VOICE("telegram", "ویس تلگرام");

    companion object {
        fun fromKey(key: String): SourceType =
            entries.firstOrNull { it.key == key } ?: AUDIO_FILE
    }
}

enum class TicketStatus(val key: String, val labelFa: String) {
    PENDING("pending", "در صف ارسال"),
    SENT("sent", "ارسال شده"),
    LOCAL_ONLY("local", "ذخیره محلی"),
    FAILED("failed", "خطا در ارسال");

    companion object {
        fun fromKey(key: String): TicketStatus =
            entries.firstOrNull { it.key == key } ?: LOCAL_ONLY
    }
}

enum class TicketCategory(val key: String, val labelFa: String) {
    BUG("bug", "گزارش خطا"),
    MODEL("model", "کیفیت مدل صوتی"),
    PURCHASE("purchase", "مشکل خرید / پرداخت"),
    FEATURE("feature", "پیشنهاد ویژگی")
}
