package com.example.domain

/**
 * Converts spoken Persian and English number phrases into digits.
 * Examples:
 *  - "بیست و دو" -> "22"
 *  - "صد و بیست و پنج" -> "125"
 *  - "یک هزار و چهارصد و پنج" -> "1405"
 *  - "twenty two" -> "22"
 *  - "three hundred and fifteen" -> "315"
 */
object NumberWordsConverter {

    private val faUnits = mapOf(
        "صفر" to 0L,
        "یک" to 1L,
        "یه" to 1L,
        "دو" to 2L,
        "سه" to 3L,
        "چهار" to 4L,
        "پنج" to 5L,
        "شش" to 6L,
        "شیش" to 6L,
        "هفت" to 7L,
        "هشت" to 8L,
        "نه" to 9L,
        "ده" to 10L,
        "یازده" to 11L,
        "دوازده" to 12L,
        "سیزده" to 13L,
        "چهارده" to 14L,
        "پانزده" to 15L,
        "پونزده" to 15L,
        "شانزده" to 16L,
        "شونزده" to 16L,
        "هفده" to 17L,
        "هجده" to 18L,
        "نوزده" to 19L,
        "بیست" to 20L,
        "سی" to 30L,
        "چهل" to 40L,
        "پنجاه" to 50L,
        "شصت" to 60L,
        "هفتاد" to 70L,
        "هشتاد" to 80L,
        "نود" to 90L,
        "صد" to 100L,
        "یکصد" to 100L,
        "دویست" to 200L,
        "سیصد" to 300L,
        "چهارصد" to 400L,
        "پانصد" to 500L,
        "پونصد" to 500L,
        "ششصد" to 600L,
        "هفتصد" to 700L,
        "هشتصد" to 800L,
        "نهصد" to 900L
    )

    private val faScales = mapOf(
        "هزار" to 1_000L,
        "میلیون" to 1_000_000L,
        "میلیارد" to 1_000_000_000L
    )

    private val enUnits = mapOf(
        "zero" to 0L,
        "one" to 1L,
        "two" to 2L,
        "three" to 3L,
        "four" to 4L,
        "five" to 5L,
        "six" to 6L,
        "seven" to 7L,
        "eight" to 8L,
        "nine" to 9L,
        "ten" to 10L,
        "eleven" to 11L,
        "twelve" to 12L,
        "thirteen" to 13L,
        "fourteen" to 14L,
        "fifteen" to 15L,
        "sixteen" to 16L,
        "seventeen" to 17L,
        "eighteen" to 18L,
        "nineteen" to 19L,
        "twenty" to 20L,
        "thirty" to 30L,
        "forty" to 40L,
        "fifty" to 50L,
        "sixty" to 60L,
        "seventy" to 70L,
        "eighty" to 80L,
        "ninety" to 90L
    )

    private val enScales = mapOf(
        "hundred" to 100L,
        "thousand" to 1_000L,
        "million" to 1_000_000L,
        "billion" to 1_000_000_000L
    )

    fun convert(input: String): String {
        val afterPersian = convertPersianNumbers(input)
        return convertEnglishNumbers(afterPersian)
    }

    fun convertPersianNumbers(input: String): String {
        val tokens = input.split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return input

        val result = mutableListOf<String>()
        var i = 0
        while (i < tokens.size) {
            val raw = tokens[i]
            val (core, trailingPunct) = splitTrailingPunctuation(raw)
            if (isFaNumberWord(core)) {
                var total = 0L
                var current = 0L
                var j = i
                var lastPunct = trailingPunct
                var consumedAny = false
                var sawConnectorBeforeEnd = false

                while (j < tokens.size) {
                    val (word, punct) = splitTrailingPunctuation(tokens[j])
                    when {
                        word == "و" && consumedAny && j + 1 < tokens.size -> {
                            val (nextWord, _) = splitTrailingPunctuation(tokens[j + 1])
                            if (isFaNumberWord(nextWord)) {
                                sawConnectorBeforeEnd = false
                                j++
                                continue
                            } else {
                                break
                            }
                        }
                        faUnits.containsKey(word) -> {
                            current += faUnits.getValue(word)
                            lastPunct = punct
                            consumedAny = true
                            j++
                            if (punct.isNotEmpty()) break
                        }
                        faScales.containsKey(word) -> {
                            val scale = faScales.getValue(word)
                            val multiplier = if (current == 0L) 1L else current
                            total += multiplier * scale
                            current = 0L
                            lastPunct = punct
                            consumedAny = true
                            j++
                            if (punct.isNotEmpty()) break
                        }
                        else -> break
                    }
                }
                if (consumedAny && !sawConnectorBeforeEnd) {
                    val finalNumber = total + current
                    // Avoid turning isolated single "یه" unless paired with another number word
                    if (core == "یه" && j == i + 1) {
                        result.add(raw)
                    } else {
                        result.add("$finalNumber$lastPunct")
                    }
                    i = j
                    continue
                }
            }
            result.add(raw)
            i++
        }
        return result.joinToString(" ")
    }

    fun convertEnglishNumbers(input: String): String {
        val tokens = input.split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return input

        val result = mutableListOf<String>()
        var i = 0
        while (i < tokens.size) {
            val raw = tokens[i]
            val (core, trailingPunct) = splitTrailingPunctuation(raw)
            val lower = core.lowercase()

            if (isEnNumberWord(lower) || lower.contains("-") && lower.split("-").all { enUnits.containsKey(it) }) {
                var total = 0L
                var current = 0L
                var j = i
                var lastPunct = trailingPunct
                var consumed = 0

                while (j < tokens.size) {
                    val (word, punct) = splitTrailingPunctuation(tokens[j])
                    val w = word.lowercase()
                    when {
                        w == "and" && consumed > 0 && j + 1 < tokens.size -> {
                            val (nextWord, _) = splitTrailingPunctuation(tokens[j + 1])
                            if (isEnNumberWord(nextWord.lowercase())) {
                                j++
                                continue
                            } else {
                                break
                            }
                        }
                        w.contains("-") && w.split("-").all { enUnits.containsKey(it) } -> {
                            w.split("-").forEach { part -> current += enUnits.getValue(part) }
                            lastPunct = punct
                            consumed++
                            j++
                            if (punct.isNotEmpty()) break
                        }
                        enUnits.containsKey(w) -> {
                            current += enUnits.getValue(w)
                            lastPunct = punct
                            consumed++
                            j++
                            if (punct.isNotEmpty()) break
                        }
                        w == "hundred" -> {
                            val base = if (current == 0L) 1L else current
                            current = base * 100L
                            lastPunct = punct
                            consumed++
                            j++
                            if (punct.isNotEmpty()) break
                        }
                        enScales.containsKey(w) -> {
                            val scale = enScales.getValue(w)
                            val base = if (current == 0L) 1L else current
                            total += base * scale
                            current = 0L
                            lastPunct = punct
                            consumed++
                            j++
                            if (punct.isNotEmpty()) break
                        }
                        else -> break
                    }
                }
                if (consumed > 0) {
                    // Don't convert standalone "one" when used idiomatically unless paired
                    if (consumed == 1 && lower == "one") {
                        result.add(raw)
                    } else {
                        result.add("${total + current}$lastPunct")
                    }
                    i = j
                    continue
                }
            }
            result.add(raw)
            i++
        }
        return result.joinToString(" ")
    }

    private fun isFaNumberWord(word: String): Boolean =
        faUnits.containsKey(word) || faScales.containsKey(word)

    private fun isEnNumberWord(word: String): Boolean =
        enUnits.containsKey(word) || enScales.containsKey(word)

    private fun splitTrailingPunctuation(token: String): Pair<String, String> {
        val punctChars = setOf('.', ',', '،', '؛', '؟', '?', '!', '。', '、', '！', '？', ':', ')', '(')
        var end = token.length
        while (end > 0 && token[end - 1] in punctChars) {
            end--
        }
        return token.substring(0, end) to token.substring(end)
    }
}
