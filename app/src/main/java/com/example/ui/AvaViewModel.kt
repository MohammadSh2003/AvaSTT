package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.AvaApplication
import com.example.data.local.GlossaryTermEntity
import com.example.data.local.SupportTicketEntity
import com.example.data.local.TranscriptEntity
import com.example.data.local.UserPreferences
import com.example.data.model.HistoryLayoutMode
import com.example.data.model.SourceType
import com.example.data.model.SpeechLanguage
import com.example.data.model.TicketCategory
import com.example.data.remote.TicketSubmitResult
import com.example.domain.AndroidLocalSpeechController
import com.example.domain.BazaarBillingManager
import com.example.domain.BazaarPurchaseResult
import com.example.domain.ExportFormat
import com.example.domain.MediaFileInspector
import com.example.domain.ModelDownloadState
import com.example.domain.OfflineModelPackage
import com.example.domain.PostProcessConfig
import com.example.domain.SherpaMicSession
import com.example.domain.SherpaOnnxModelRegistry
import com.example.domain.TextPostProcessor
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class RecordingUiState(
    val isListening: Boolean = false,
    val isDecoding: Boolean = false,
    val rmsLevel: Float = 0f,
    val elapsedSeconds: Int = 0,
    val livePartialText: String = "",
    val lastError: String? = null
)

class AvaViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as AvaApplication
    private val repository = app.repository
    private val preferences = app.preferences
    val exporter = app.exporter
    val modelManager = app.modelDownloadManager
    private val sherpaEngine = app.sherpaEngine

    val modelPackages: List<OfflineModelPackage> = modelManager.packages
    val modelStates: StateFlow<Map<String, ModelDownloadState>> = modelManager.states

    val userPreferences: StateFlow<UserPreferences> = preferences.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserPreferences()
        )

    val transcripts: StateFlow<List<TranscriptEntity>> = repository.transcripts
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val glossaryTerms: StateFlow<List<GlossaryTermEntity>> = repository.glossaryTerms
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val tickets: StateFlow<List<SupportTicketEntity>> = repository.tickets
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    private val _recordingState = MutableStateFlow(RecordingUiState())
    val recordingState: StateFlow<RecordingUiState> = _recordingState.asStateFlow()

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessage = _toastMessage.asSharedFlow()

    private val _isSubmittingTicket = MutableStateFlow(false)
    val isSubmittingTicket: StateFlow<Boolean> = _isSubmittingTicket.asStateFlow()

    private val _processingFileMessage = MutableStateFlow<String?>(null)
    val processingFileMessage: StateFlow<String?> = _processingFileMessage.asStateFlow()

    private val _openTranscriptEvent = MutableSharedFlow<Long>(extraBufferCapacity = 1)
    val openTranscriptEvent = _openTranscriptEvent.asSharedFlow()

    private var timerJob: Job? = null
    private var activeSherpaMic: SherpaMicSession? = null
    @Volatile
    private var lastMicDurationSeconds: Int = 1

    private val speechController = AndroidLocalSpeechController(
        context = application,
        onRmsLevel = { level ->
            _recordingState.value = _recordingState.value.copy(rmsLevel = level)
        },
        onPartialText = { partial ->
            _recordingState.value = _recordingState.value.copy(livePartialText = partial)
        },
        onFinalText = { finalText ->
            handleFinalTranscript(finalText)
        },
        onError = { error ->
            stopTimer()
            _recordingState.value = RecordingUiState(
                isListening = false,
                rmsLevel = 0f,
                elapsedSeconds = 0,
                livePartialText = "",
                lastError = error
            )
            emitMessage(error)
        }
    )

    fun hasTrialAccess(): Boolean {
        val prefs = userPreferences.value
        return prefs.isPurchased || prefs.trialSecondsRemaining > 0
    }

    fun isModelInstalled(language: SpeechLanguage): Boolean {
        return modelManager.isLanguageInstalled(language)
    }

    fun downloadModel(pkg: OfflineModelPackage) {
        viewModelScope.launch {
            val result = modelManager.downloadPackage(pkg)
            result.onSuccess {
                sherpaEngine.release()
                emitMessage("مدل «${pkg.title}» با موفقیت دانلود و آماده استفاده شد.")
            }.onFailure { err ->
                if (err !is kotlinx.coroutines.CancellationException) {
                    emitMessage(err.localizedMessage ?: "خطا در دانلود مدل.")
                }
            }
        }
    }

    fun cancelModelDownload(packageId: String) {
        modelManager.cancelDownload(packageId)
        emitMessage("دانلود مدل لغو شد.")
    }

    fun deleteModel(pkg: OfflineModelPackage) {
        sherpaEngine.release()
        modelManager.deletePackage(pkg)
        emitMessage("فایل‌های مدل «${pkg.title}» حذف شد.")
    }

    fun importModelFiles(pkg: OfflineModelPackage, uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val result = modelManager.importLocalFiles(pkg, uris)
            result.onSuccess { count ->
                sherpaEngine.release()
                emitMessage("$count فایل به پوشه مدل «${pkg.title}» اضافه شد.")
            }.onFailure { err ->
                emitMessage("خطا در وارد کردن فایل مدل: ${err.localizedMessage.orEmpty()}")
            }
        }
    }

    fun toggleRecording() {
        val current = _recordingState.value
        if (current.isDecoding) {
            emitMessage("در حال تبدیل آفلاین صدا به متن، لطفاً چند لحظه صبر کنید...")
            return
        }
        if (current.isListening) {
            val sherpaMic = activeSherpaMic
            if (sherpaMic != null) {
                lastMicDurationSeconds = current.elapsedSeconds.coerceAtLeast(1)
                stopTimer()
                _recordingState.update {
                    it.copy(
                        isListening = false,
                        isDecoding = true,
                        rmsLevel = 0f
                    )
                }
                sherpaMic.stopAndTranscribe()
                return
            }

            val partial = current.livePartialText
            if (partial.isNotBlank()) {
                lastMicDurationSeconds = current.elapsedSeconds.coerceAtLeast(1)
                speechController.stopListeningAndWait()
                // Safety fallback: if recognizer doesn't return onResults quickly
                viewModelScope.launch {
                    delay(1200)
                    if (_recordingState.value.isListening) {
                        handleFinalTranscript(partial, lastMicDurationSeconds)
                        speechController.stop()
                    }
                }
            } else {
                stopRecording()
            }
        } else {
            startRecording()
        }
    }

    private fun startRecording() {
        val prefs = userPreferences.value
        if (!prefs.isPurchased && prefs.trialSecondsRemaining <= 0) {
            emitMessage("اعتبار ۱۵ دقیقه رایگان شما به پایان رسیده است. از بخش تنظیمات نسخه کامل را فعال کنید.")
            return
        }

        lastMicDurationSeconds = 1
        _recordingState.value = RecordingUiState(isListening = true, rmsLevel = 0.1f)
        startTimer()

        if (modelManager.isLanguageInstalled(prefs.selectedLanguage)) {
            val session = SherpaMicSession(
                engine = sherpaEngine,
                language = prefs.selectedLanguage,
                onRmsLevel = { level ->
                    _recordingState.update { state ->
                        if (state.isListening) state.copy(rmsLevel = level) else state
                    }
                },
                onPartialText = { partial ->
                    _recordingState.update { state ->
                        if (state.isListening || state.isDecoding) state.copy(livePartialText = partial) else state
                    }
                },
                onFinalText = { finalText ->
                    val duration = maxOf(lastMicDurationSeconds, _recordingState.value.elapsedSeconds).coerceAtLeast(1)
                    activeSherpaMic = null
                    handleFinalTranscript(finalText, duration)
                },
                onError = { error ->
                    activeSherpaMic = null
                    stopTimer()
                    _recordingState.value = RecordingUiState(lastError = error)
                    emitMessage(error)
                }
            )
            activeSherpaMic = session
            session.start()
        } else {
            activeSherpaMic = null
            speechController.start(prefs.selectedLanguage)
        }
    }

    fun stopRecording() {
        stopTimer()
        activeSherpaMic?.cancel()
        activeSherpaMic = null
        speechController.stop()
        _recordingState.value = RecordingUiState()
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (_recordingState.value.isListening) {
                delay(1000)
                val next = _recordingState.value.elapsedSeconds + 1
                lastMicDurationSeconds = next
                _recordingState.update { state ->
                    if (state.isListening) state.copy(elapsedSeconds = next) else state
                }
                val prefs = userPreferences.value
                if (!prefs.isPurchased && next >= prefs.trialSecondsRemaining) {
                    emitMessage("اعتبار رایگان به پایان رسید.")
                    toggleRecording()
                    break
                }
            }
        }
    }

    private fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
    }

    private fun handleFinalTranscript(rawText: String, overrideDurationSeconds: Int? = null) {
        val duration = (overrideDurationSeconds ?: _recordingState.value.elapsedSeconds).coerceAtLeast(1)
        stopTimer()
        _recordingState.value = RecordingUiState()

        viewModelScope.launch {
            val prefs = preferences.preferencesFlow.first()
            val glossary = repository.getGlossaryOnce()
            val processed = TextPostProcessor.process(
                rawInput = rawText,
                config = PostProcessConfig(
                    language = prefs.selectedLanguage,
                    spellCorrection = prefs.spellCorrectionEnabled,
                    punctuation = prefs.punctuationEnabled,
                    wordsToDigits = prefs.wordsToDigitsEnabled,
                    glossaryTerms = glossary
                )
            )
            val stamp = SimpleDateFormat("HH:mm - yyyy/MM/dd", Locale.US).format(Date())
            val title = "ضبط زنده $stamp"
            val id = repository.saveTranscript(
                TranscriptEntity(
                    title = title,
                    rawText = rawText,
                    processedText = processed,
                    languageCode = prefs.selectedLanguage.code,
                    modelName = prefs.selectedLanguage.primaryModelName,
                    sourceType = SourceType.MICROPHONE.key,
                    durationSeconds = duration,
                    needsModelDecoding = false
                )
            )
            preferences.consumeTrialSeconds(duration)
            emitMessage("متن با موفقیت ذخیره شد.")
            _openTranscriptEvent.tryEmit(id)
        }
    }

    fun importMediaFile(uri: Uri) {
        if (_processingFileMessage.value != null) {
            emitMessage("یک فایل در حال پردازش است، لطفاً صبر کنید.")
            return
        }
        viewModelScope.launch {
            val prefs = preferences.preferencesFlow.first()
            if (!prefs.isPurchased && prefs.trialSecondsRemaining <= 0) {
                emitMessage("اعتبار ۱۵ دقیقه رایگان تمام شده است. لطفاً نسخه کامل را تهیه کنید.")
                return@launch
            }

            val meta = MediaFileInspector.inspect(app, uri)
            val modelReady = modelManager.isLanguageInstalled(prefs.selectedLanguage)
            val cleanTitle = meta.displayName.substringBeforeLast('.').ifBlank { meta.displayName }

            if (modelReady) {
                _processingFileMessage.value = "در حال تبدیل آفلاین «${meta.displayName}»..."
                val decodeResult = try {
                    sherpaEngine.transcribeMediaUri(uri, prefs.selectedLanguage)
                } finally {
                    _processingFileMessage.value = null
                }

                decodeResult.onSuccess { rawText ->
                    val trimmed = rawText.trim()
                    if (trimmed.isEmpty()) {
                        emitMessage("متنی در فایل «${meta.displayName}» تشخیص داده نشد.")
                        return@launch
                    }
                    val glossary = repository.getGlossaryOnce()
                    val processed = TextPostProcessor.process(
                        rawInput = trimmed,
                        config = PostProcessConfig(
                            language = prefs.selectedLanguage,
                            spellCorrection = prefs.spellCorrectionEnabled,
                            punctuation = prefs.punctuationEnabled,
                            wordsToDigits = prefs.wordsToDigitsEnabled,
                            glossaryTerms = glossary
                        )
                    )
                    val entity = TranscriptEntity(
                        title = cleanTitle,
                        rawText = trimmed,
                        processedText = processed,
                        languageCode = prefs.selectedLanguage.code,
                        modelName = prefs.selectedLanguage.primaryModelName,
                        sourceType = meta.sourceType.key,
                        sourceFileName = meta.displayName,
                        sourceUri = uri.toString(),
                        mimeType = meta.mimeType,
                        durationSeconds = meta.durationSeconds,
                        fileSizeBytes = meta.fileSizeBytes,
                        needsModelDecoding = false
                    )
                    val id = repository.saveTranscript(entity)
                    preferences.consumeTrialSeconds(meta.durationSeconds.coerceAtLeast(1))
                    emitMessage("فایل «${meta.displayName}» با موفقیت به متن تبدیل شد.")
                    _openTranscriptEvent.tryEmit(id)
                }.onFailure { err ->
                    val reason = err.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "فرمت فایل پشتیبانی نمی‌شود یا فایل خراب است."
                    emitMessage("خطا در تبدیل فایل: $reason")
                }
            } else {
                val noteText = "مدل آفلاین زبان ${prefs.selectedLanguage.displayNameFa} " +
                    "(${prefs.selectedLanguage.primaryModelName}) هنوز روی گوشی دانلود نشده است.\n\n" +
                    "برای تبدیل خودکار این فایل به متن، از بخش «تنظیمات ← مدیریت مدل‌های آفلاین» مدل زبان موردنظر را دانلود یا وارد کنید.\n\n" +
                    "هم‌اکنون می‌توانید متن دلخواه خود را اینجا ویرایش کرده و از ابزارهای اصلاح املا، نقطه‌گذاری، عدد به رقم و خروجی TXT/PDF/Word استفاده کنید."

                val entity = TranscriptEntity(
                    title = cleanTitle,
                    rawText = noteText,
                    processedText = noteText,
                    languageCode = prefs.selectedLanguage.code,
                    modelName = prefs.selectedLanguage.primaryModelName,
                    sourceType = meta.sourceType.key,
                    sourceFileName = meta.displayName,
                    sourceUri = uri.toString(),
                    mimeType = meta.mimeType,
                    durationSeconds = meta.durationSeconds,
                    fileSizeBytes = meta.fileSizeBytes,
                    needsModelDecoding = true
                )
                val id = repository.saveTranscript(entity)
                emitMessage("برای تبدیل آفلاین، ابتدا مدل زبان ${prefs.selectedLanguage.displayNameFa} را دانلود کنید.")
                _openTranscriptEvent.tryEmit(id)
            }
        }
    }

    fun saveManualTextTranscript(title: String, rawText: String) {
        if (rawText.isBlank()) return
        viewModelScope.launch {
            val prefs = preferences.preferencesFlow.first()
            val glossary = repository.getGlossaryOnce()
            val processed = TextPostProcessor.process(
                rawInput = rawText,
                config = PostProcessConfig(
                    language = prefs.selectedLanguage,
                    spellCorrection = prefs.spellCorrectionEnabled,
                    punctuation = prefs.punctuationEnabled,
                    wordsToDigits = prefs.wordsToDigitsEnabled,
                    glossaryTerms = glossary
                )
            )
            val id = repository.saveTranscript(
                TranscriptEntity(
                    title = title.ifBlank { "متن جدید" },
                    rawText = rawText,
                    processedText = processed,
                    languageCode = prefs.selectedLanguage.code,
                    modelName = "ویرایشگر هوشمند آوا",
                    sourceType = SourceType.AUDIO_FILE.key
                )
            )
            emitMessage("متن پردازش و ذخیره شد.")
            _openTranscriptEvent.tryEmit(id)
        }
    }

    fun observeTranscript(id: Long) = repository.observeTranscript(id)

    fun updateTranscriptText(transcript: TranscriptEntity, newTitle: String, newRawText: String, reapplyRules: Boolean) {
        viewModelScope.launch {
            val prefs = preferences.preferencesFlow.first()
            val glossary = repository.getGlossaryOnce()
            val lang = SpeechLanguage.fromCode(transcript.languageCode)
            val processed = if (reapplyRules) {
                TextPostProcessor.process(
                    rawInput = newRawText,
                    config = PostProcessConfig(
                        language = lang,
                        spellCorrection = prefs.spellCorrectionEnabled,
                        punctuation = prefs.punctuationEnabled,
                        wordsToDigits = prefs.wordsToDigitsEnabled,
                        glossaryTerms = glossary
                    )
                )
            } else {
                newRawText
            }
            repository.updateTranscript(
                transcript.copy(
                    title = newTitle.ifBlank { transcript.title },
                    rawText = newRawText,
                    processedText = processed,
                    needsModelDecoding = false
                )
            )
            emitMessage(if (reapplyRules) "تنظیمات متنی و واژه‌نامه اعمال شد." else "تغییرات ذخیره شد.")
        }
    }

    fun reapplyPostProcessing(transcript: TranscriptEntity) {
        viewModelScope.launch {
            val prefs = preferences.preferencesFlow.first()
            val glossary = repository.getGlossaryOnce()
            val lang = SpeechLanguage.fromCode(transcript.languageCode)
            val processed = TextPostProcessor.process(
                rawInput = transcript.rawText,
                config = PostProcessConfig(
                    language = lang,
                    spellCorrection = prefs.spellCorrectionEnabled,
                    punctuation = prefs.punctuationEnabled,
                    wordsToDigits = prefs.wordsToDigitsEnabled,
                    glossaryTerms = glossary
                )
            )
            repository.updateTranscript(transcript.copy(processedText = processed))
            emitMessage("اصلاح املا، نقطه‌گذاری، اعداد و واژه‌نامه بازاعمال شد.")
        }
    }

    fun deleteTranscript(id: Long) {
        viewModelScope.launch {
            repository.deleteTranscript(id)
            emitMessage("آیتم از تاریخچه حذف شد.")
        }
    }

    fun exportToUri(transcript: TranscriptEntity, format: ExportFormat, uri: Uri) {
        viewModelScope.launch {
            val result = exporter.writeToUri(transcript, format, uri)
            result.onSuccess {
                emitMessage("${format.labelFa} با موفقیت ذخیره شد.")
            }.onFailure { err ->
                emitMessage("خطا در ذخیره فایل: ${err.localizedMessage.orEmpty()}")
            }
        }
    }

    fun prepareShareFile(transcript: TranscriptEntity, format: ExportFormat, onReady: (File) -> Unit) {
        viewModelScope.launch {
            exporter.exportToCacheFile(transcript, format)
                .onSuccess { onReady(it) }
                .onFailure { emitMessage("خطا در ساخت فایل خروجی: ${it.localizedMessage.orEmpty()}") }
        }
    }

    // Settings mutations
    fun setLanguage(language: SpeechLanguage) {
        viewModelScope.launch {
            preferences.setLanguage(language)
            emitMessage("زبان فعال به ${language.displayNameFa} تغییر یافت.")
        }
    }

    fun setLayoutMode(mode: HistoryLayoutMode) {
        viewModelScope.launch { preferences.setLayoutMode(mode) }
    }

    fun setSpellCorrection(enabled: Boolean) {
        viewModelScope.launch { preferences.setSpellCorrection(enabled) }
    }

    fun setPunctuation(enabled: Boolean) {
        viewModelScope.launch { preferences.setPunctuation(enabled) }
    }

    fun setWordsToDigits(enabled: Boolean) {
        viewModelScope.launch { preferences.setWordsToDigits(enabled) }
    }

    fun setTicketWebhookUrl(url: String) {
        viewModelScope.launch {
            preferences.setTicketWebhookUrl(url)
            emitMessage("آدرس سرور پشتیبانی ذخیره شد.")
        }
    }

    // Glossary mutations
    fun addGlossaryTerm(canonical: String, wrongVariant: String, note: String) {
        if (canonical.isBlank()) {
            emitMessage("لطفاً کلمه اصلی را وارد کنید.")
            return
        }
        viewModelScope.launch {
            repository.addGlossaryTerm(canonical, wrongVariant, note)
            emitMessage("کلمه «$canonical» به واژه‌نامه شخصی اضافه شد.")
        }
    }

    fun deleteGlossaryTerm(term: GlossaryTermEntity) {
        viewModelScope.launch {
            repository.deleteGlossaryTerm(term)
            emitMessage("کلمه از واژه‌نامه حذف شد.")
        }
    }

    // Support Tickets
    fun submitTicket(subject: String, category: TicketCategory, message: String, contact: String) {
        if (subject.isBlank() || message.isBlank()) {
            emitMessage("موضوع و شرح مشکل را کامل وارد کنید.")
            return
        }
        viewModelScope.launch {
            _isSubmittingTicket.value = true
            val prefs = preferences.preferencesFlow.first()
            val result = repository.submitSupportTicket(
                subject = subject,
                category = category.labelFa,
                message = message,
                contact = contact,
                webhookUrl = prefs.ticketWebhookUrl,
                activeLanguage = prefs.selectedLanguage.code
            )
            _isSubmittingTicket.value = false
            when (result) {
                is TicketSubmitResult.Sent -> emitMessage("تیکت شما با موفقیت برای پشتیبانی ارسال شد.")
                is TicketSubmitResult.StoredLocally -> emitMessage(result.reason)
                is TicketSubmitResult.Failed -> emitMessage(result.error)
            }
        }
    }

    fun retryTicket(ticket: SupportTicketEntity) {
        viewModelScope.launch {
            val prefs = preferences.preferencesFlow.first()
            val result = repository.retryTicket(
                ticket = ticket,
                webhookUrl = prefs.ticketWebhookUrl,
                activeLanguage = prefs.selectedLanguage.code
            )
            when (result) {
                is TicketSubmitResult.Sent -> emitMessage("تیکت ارسال شد.")
                is TicketSubmitResult.StoredLocally -> emitMessage(result.reason)
                is TicketSubmitResult.Failed -> emitMessage(result.error)
            }
        }
    }

    fun deleteTicket(id: Long) {
        viewModelScope.launch { repository.deleteTicket(id) }
    }

    // Cafe Bazaar Purchase
    fun launchCafeBazaarPurchase() {
        when (val result = BazaarBillingManager.launchPurchaseFlow(app)) {
            is BazaarPurchaseResult.Launched -> emitMessage(result.message)
            is BazaarPurchaseResult.BazaarNotInstalled -> emitMessage(result.message)
            is BazaarPurchaseResult.Error -> emitMessage(result.message)
        }
    }

    fun emitMessage(msg: String) {
        _toastMessage.tryEmit(msg)
    }

    override fun onCleared() {
        super.onCleared()
        stopTimer()
        activeSherpaMic?.cancel()
        activeSherpaMic = null
        speechController.stop()
        sherpaEngine.release()
    }
}
