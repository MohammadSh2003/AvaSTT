package com.example.domain

import com.example.data.local.GlossaryTermEntity
import com.example.data.model.SpeechLanguage

data class PostProcessConfig(
    val language: SpeechLanguage = SpeechLanguage.PERSIAN,
    val spellCorrection: Boolean = true,
    val punctuation: Boolean = true,
    val wordsToDigits: Boolean = true,
    val glossaryTerms: List<GlossaryTermEntity> = emptyList()
)

/**
 * Local, deterministic text post-processor applied after speech recognition.
 * Runs 100% offline in memory with zero external API calls.
 */
object TextPostProcessor {

    private const val ZWNJ = "\u200C"

    private val commonPersianTypos = mapOf(
        "میشود" to "می${ZWNJ}شود",
        "میشد" to "می${ZWNJ}شد",
        "میکنم" to "می${ZWNJ}کنم",
        "میکند" to "می${ZWNJ}کند",
        "میکنیم" to "می${ZWNJ}کنیم",
        "میکنید" to "می${ZWNJ}کنید",
        "میکنند" to "می${ZWNJ}کنند",
        "میخواهم" to "می${ZWNJ}خواهم",
        "میخواهد" to "می${ZWNJ}خواهد",
        "میخواهیم" to "می${ZWNJ}خواهیم",
        "نمیشود" to "نمی${ZWNJ}شود",
        "نمیکنم" to "نمی${ZWNJ}کنم",
        "نمیدانم" to "نمی${ZWNJ}دانم",
        "انشاالله" to "ان${ZWNJ}شاءالله",
        "سپاسگذارم" to "سپاسگزارم",
        "خاهش" to "خواهش",
        "گذاشتن" to "گذاشتن",
        "مراجعه کنین" to "مراجعه کنید",
        "تکنولوزی" to "تکنولوژی",
        "اندرید" to "اندروید",
        "اپلیکیشنن" to "اپلیکیشن",
        "گرافیکی" to "گرافیکی"
    )

    private val commonEnglishTypos = mapOf(
        "teh" to "the",
        "recieve" to "receive",
        "seperate" to "separate",
        "definately" to "definitely",
        "occured" to "occurred",
        "wich" to "which",
        "becuase" to "because",
        "goverment" to "government",
        "enviroment" to "environment"
    )

    private val persianQuestionStarters = listOf(
        "آیا", "چرا", "چطور", "چگونه", "کجا", "کی", "چه کسی", "چند", "کدام"
    )

    fun process(rawInput: String, config: PostProcessConfig): String {
        var text = rawInput.trim()
        if (text.isEmpty()) return ""

        // Normalize basic whitespace first
        text = text.replace(Regex("[ \\t]+"), " ")

        if (config.spellCorrection) {
            text = applySpellCorrection(text, config.language)
        }

        if (config.wordsToDigits) {
            text = NumberWordsConverter.convert(text)
        }

        // Apply personal glossary after spell check so user's exact spelling always wins
        if (config.glossaryTerms.isNotEmpty()) {
            text = applyGlossary(text, config.glossaryTerms)
        }

        if (config.punctuation) {
            text = applyPunctuation(text, config.language)
        }

        return text.trim()
    }

    private fun applySpellCorrection(input: String, language: SpeechLanguage): String {
        var text = input
            // Normalize Arabic characters to standard Persian
            .replace('ي', 'ی')
            .replace('ك', 'ک')
            .replace('ة', 'ه')
            .replace('ۀ', 'ه')
            .replace('ؤ', 'و')

        // Fix common Persian half-space (ZWNJ) patterns: "می رود" -> "می‌رود"
        text = text.replace(Regex("""(?<![\p{L}\u200C])(ن?می)\s+(?=[آ-ی]{2,})""")) { match ->
            "${match.groupValues[1]}$ZWNJ"
        }

        // Plural suffix "ها" half-space normalization
        text = text.replace(Regex("""(?<=[آ-ی]{2})\s+(ها|های|هایی|هایم|هایت|هایش|هایمان|هایتان|هایشان)(?![\p{L}\u200C])""")) { match ->
            "$ZWNJ${match.groupValues[1]}"
        }

        // Common Persian typos dictionary
        commonPersianTypos.forEach { (wrong, correct) ->
            text = text.replace(wrong, correct)
        }

        // Common English typos (case-insensitive whole word)
        if (language == SpeechLanguage.ENGLISH || text.any { it in 'a'..'z' || it in 'A'..'Z' }) {
            commonEnglishTypos.forEach { (wrong, correct) ->
                text = text.replace(Regex("""\b$wrong\b""", RegexOption.IGNORE_CASE), correct)
            }
        }

        // Normalize Persian digits inside mixed words if needed? Keep standard digits clean.
        return text
    }

    private fun applyGlossary(input: String, terms: List<GlossaryTermEntity>): String {
        var text = input
        for (term in terms) {
            val canonical = term.canonicalWord.trim()
            if (canonical.isEmpty()) continue
            val wrong = term.wrongVariant.trim()
            if (wrong.isNotEmpty()) {
                text = text.replace(wrong, canonical, ignoreCase = true)
            } else {
                // Ensure exact capitalization/spelling match for standalone technical words
                text = text.replace(
                    Regex("""(?<!\p{L})${Regex.escape(canonical)}(?!\p{L})""", RegexOption.IGNORE_CASE),
                    canonical
                )
            }
        }
        return text
    }

    private fun applyPunctuation(input: String, language: SpeechLanguage): String {
        var text = input.trim()

        // Remove spaces before punctuation
        text = text.replace(Regex("""\s+([.,،؛؟?!。、！？」』])"""), "$1")

        // Ensure single space after punctuation when followed by a word
        text = text.replace(Regex("""([.,،؛؟?!])(?=[^\s\d.,،؛؟?!])"""), "$1 ")

        // Replace ASCII comma/question mark with Persian equivalents for Persian text
        if (language == SpeechLanguage.PERSIAN) {
            text = text.replace(Regex("""(?<=[\u0600-\u06FF]),"""), "،")
            text = text.replace(Regex("""(?<=[\u0600-\u06FF])\?"""), "؟")
        }

        // Add space after Persian comma if needed
        text = text.replace(Regex("""([،؛])(?=[^\s])"""), "$1 ")

        // Ensure sentence ends with appropriate punctuation
        val terminalChars = setOf('.', '؟', '?', '!', '。', '！', '？')
        if (text.isNotEmpty() && text.last() !in terminalChars) {
            val ending = when (language) {
                SpeechLanguage.PERSIAN -> {
                    val trimmed = text.trim()
                    val isQuestion = persianQuestionStarters.any { starter ->
                        trimmed.startsWith("$starter ")
                    } || trimmed.contains(" آیا ")
                    if (isQuestion) "؟" else "."
                }
                SpeechLanguage.ENGLISH -> {
                    val lower = text.lowercase()
                    val isQuestion = listOf("what ", "why ", "how ", "when ", "where ", "who ", "is ", "are ", "can ", "do ")
                        .any { lower.startsWith(it) }
                    if (isQuestion) "?" else "."
                }
                SpeechLanguage.CHINESE, SpeechLanguage.JAPANESE -> "。"
            }
            text += ending
        }

        // Capitalize first letter for English
        if (language == SpeechLanguage.ENGLISH && text.isNotEmpty()) {
            text = text.replaceFirstChar { it.uppercaseChar() }
        }

        return text
    }
}
