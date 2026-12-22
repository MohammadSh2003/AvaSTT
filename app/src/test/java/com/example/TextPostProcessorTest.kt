package com.example

import com.example.data.local.GlossaryTermEntity
import com.example.data.model.SpeechLanguage
import com.example.domain.NumberWordsConverter
import com.example.domain.PostProcessConfig
import com.example.domain.TextPostProcessor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TextPostProcessorTest {

    @Test
    fun convertsPersianNumberWordsToDigits() {
        assertEquals("عدد 22 است", NumberWordsConverter.convertPersianNumbers("عدد بیست و دو است"))
        assertEquals("سال 1405", NumberWordsConverter.convertPersianNumbers("سال یک هزار و چهارصد و پنج"))
        assertEquals("125 تومان", NumberWordsConverter.convertPersianNumbers("صد و بیست و پنج تومان"))
    }

    @Test
    fun convertsEnglishNumberWordsToDigits() {
        assertEquals("chapter 22", NumberWordsConverter.convertEnglishNumbers("chapter twenty two"))
        assertEquals("total 315", NumberWordsConverter.convertEnglishNumbers("total three hundred and fifteen"))
    }

    @Test
    fun appliesSpellCheckPunctuationAndGlossary() {
        val raw = "من مي خواهم به شنوا و بيست و دو پروژه بروم"
        val glossary = listOf(
            GlossaryTermEntity(canonicalWord = "شناوا", wrongVariant = "شنوا")
        )
        val processed = TextPostProcessor.process(
            rawInput = raw,
            config = PostProcessConfig(
                language = SpeechLanguage.PERSIAN,
                spellCorrection = true,
                punctuation = true,
                wordsToDigits = true,
                glossaryTerms = glossary
            )
        )
        assertTrue("Expected ZWNJ spell fix: $processed", processed.contains("می\u200Cخواهم"))
        assertTrue("Expected glossary replacement: $processed", processed.contains("شناوا"))
        assertTrue("Expected number conversion: $processed", processed.contains("22"))
        assertTrue("Expected terminal period: $processed", processed.endsWith("."))
    }
}
