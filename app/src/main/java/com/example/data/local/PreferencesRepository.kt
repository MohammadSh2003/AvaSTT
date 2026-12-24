package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.HistoryLayoutMode
import com.example.data.model.SpeechLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.avaDataStore: DataStore<Preferences> by preferencesDataStore(name = "ava_settings")

data class UserPreferences(
    val selectedLanguage: SpeechLanguage = SpeechLanguage.PERSIAN,
    val selectedEnglishModelId: String = DEFAULT_ENGLISH_MODEL_ID,
    val layoutMode: HistoryLayoutMode = HistoryLayoutMode.LIST,
    val spellCorrectionEnabled: Boolean = true,
    val punctuationEnabled: Boolean = true,
    val wordsToDigitsEnabled: Boolean = true,
    val trialSecondsRemaining: Int = DEFAULT_TRIAL_SECONDS,
    val isPurchased: Boolean = false,
    val ticketWebhookUrl: String = DEFAULT_TICKET_WEBHOOK_URL
) {
    companion object {
        const val DEFAULT_TRIAL_SECONDS = 15 * 60 // 15 minutes free for new installs
        const val PURCHASE_PRICE_TOMAN = 75_000
        const val DEFAULT_TICKET_WEBHOOK_URL = "https://formspree.io/f/xkjbpzdr"
        const val DEFAULT_ENGLISH_MODEL_ID = "zipformer_en"
        const val PARAKEET_ENGLISH_MODEL_ID = "parakeet_en"
    }
}

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_code")
        val ENGLISH_MODEL_ID = stringPreferencesKey("selected_english_model_id")
        val LAYOUT_MODE = stringPreferencesKey("history_layout_mode")
        val SPELL_CORRECTION = booleanPreferencesKey("spell_correction_enabled")
        val PUNCTUATION = booleanPreferencesKey("punctuation_enabled")
        val WORDS_TO_DIGITS = booleanPreferencesKey("words_to_digits_enabled")
        val TRIAL_SECONDS = intPreferencesKey("trial_seconds_remaining")
        val IS_PURCHASED = booleanPreferencesKey("is_purchased")
        val TICKET_WEBHOOK_URL = stringPreferencesKey("ticket_webhook_url")
    }

    val preferencesFlow: Flow<UserPreferences> = context.avaDataStore.data.map { prefs ->
        val savedWebhook = prefs[Keys.TICKET_WEBHOOK_URL]
        UserPreferences(
            selectedLanguage = SpeechLanguage.fromCode(
                prefs[Keys.LANGUAGE] ?: SpeechLanguage.PERSIAN.code
            ),
            selectedEnglishModelId = prefs[Keys.ENGLISH_MODEL_ID]
                ?.takeIf { it.isNotBlank() }
                ?: UserPreferences.DEFAULT_ENGLISH_MODEL_ID,
            layoutMode = HistoryLayoutMode.fromKey(
                prefs[Keys.LAYOUT_MODE] ?: HistoryLayoutMode.LIST.key
            ),
            spellCorrectionEnabled = prefs[Keys.SPELL_CORRECTION] ?: true,
            punctuationEnabled = prefs[Keys.PUNCTUATION] ?: true,
            wordsToDigitsEnabled = prefs[Keys.WORDS_TO_DIGITS] ?: true,
            trialSecondsRemaining = (prefs[Keys.TRIAL_SECONDS]
                ?: UserPreferences.DEFAULT_TRIAL_SECONDS).coerceAtLeast(0),
            isPurchased = prefs[Keys.IS_PURCHASED] ?: false,
            ticketWebhookUrl = if (savedWebhook.isNullOrBlank()) {
                UserPreferences.DEFAULT_TICKET_WEBHOOK_URL
            } else {
                savedWebhook
            }
        )
    }

    suspend fun setLanguage(language: SpeechLanguage) {
        context.avaDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setEnglishModelId(modelId: String) {
        context.avaDataStore.edit { it[Keys.ENGLISH_MODEL_ID] = modelId }
    }

    suspend fun setLayoutMode(mode: HistoryLayoutMode) {
        context.avaDataStore.edit { it[Keys.LAYOUT_MODE] = mode.key }
    }

    suspend fun setSpellCorrection(enabled: Boolean) {
        context.avaDataStore.edit { it[Keys.SPELL_CORRECTION] = enabled }
    }

    suspend fun setPunctuation(enabled: Boolean) {
        context.avaDataStore.edit { it[Keys.PUNCTUATION] = enabled }
    }

    suspend fun setWordsToDigits(enabled: Boolean) {
        context.avaDataStore.edit { it[Keys.WORDS_TO_DIGITS] = enabled }
    }

    suspend fun consumeTrialSeconds(seconds: Int) {
        if (seconds <= 0) return
        context.avaDataStore.edit { prefs ->
            if (prefs[Keys.IS_PURCHASED] == true) return@edit
            val current = prefs[Keys.TRIAL_SECONDS] ?: UserPreferences.DEFAULT_TRIAL_SECONDS
            prefs[Keys.TRIAL_SECONDS] = (current - seconds).coerceAtLeast(0)
        }
    }

    suspend fun setPurchased(purchased: Boolean) {
        context.avaDataStore.edit { it[Keys.IS_PURCHASED] = purchased }
    }

    suspend fun setTicketWebhookUrl(url: String) {
        context.avaDataStore.edit { it[Keys.TICKET_WEBHOOK_URL] = url.trim() }
    }
}
