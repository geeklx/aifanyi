package com.example.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.model.TranslationHistory
import com.example.data.network.RetrofitClient
import com.example.data.repository.TranslationRepository
import java.io.File
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TranslationViewModel(private val repository: TranslationRepository) : ViewModel() {

    // Language selections
    var sourceLang by mutableStateOf("自动识别")
    var targetLang by mutableStateOf("英语")
    var toneMode by mutableStateOf("标准")

    // Input output flows
    var sourceText by mutableStateOf("")
    var translatedText by mutableStateOf("")
    var explanation by mutableStateOf("")
    var isLoading by mutableStateOf(false)

    // STT & Dual conversational translation mode
    var isConversationMode by mutableStateOf(false)
    var isListeningLeftBilingual by mutableStateOf(false) // Listening status for dialogue mode - Left side (e.g., Chinese)
    var isListeningRightBilingual by mutableStateOf(false) // Listening status for dialogue mode - Right side (e.g., English)
    var currentRmsdB by mutableStateOf(0f)                 // Real-time decibels from voice sensor for wavy animation
    var isLocalRecordingActive by mutableStateOf(false)
    var isTranscribingActive by mutableStateOf(false)
    var onFinishVoiceRecord: (() -> Unit)? = null

    // TTS multi-language speech settings (語速 & 音调)
    var ttsRate by mutableStateOf(1.0f) // Speech Speed (语速): 0.5f - 2.0f
    var ttsPitch by mutableStateOf(1.0f) // Speech Pitch (音调): 0.5f - 2.0f

    // Theme state (allow manual dark/light toggle in local view)
    var isDarkTheme by mutableStateOf(true)

    // Real-Time search term
    var searchQuery by mutableStateOf("")

    // API Configurations for mainland optimization & user key
    private val defaultUserKey = "AQ.Ab8RN6Io2-1b8fYuelsPRafG8KMtEVzkw1_P_0W_3IKnCjzTSw"
    var customApiKey by mutableStateOf(defaultUserKey)
    var customBaseUrl by mutableStateOf("https://generativelanguage.googleapis.com/")

    // Historical records flow
    val historyList: StateFlow<List<TranslationHistory>> = repository.allHistory
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    init {
        // Enforce base URL initially
        RetrofitClient.setBaseUrl(customBaseUrl)
    }

    fun onSourceTextChange(text: String) {
        sourceText = text
    }

    fun updateBaseUrl(newUrl: String) {
        customBaseUrl = newUrl
        RetrofitClient.setBaseUrl(newUrl)
    }

    fun swapLanguages() {
        if (sourceLang == "自动识别") {
            sourceLang = "中文"
        }
        val temp = sourceLang
        sourceLang = targetLang
        targetLang = temp
    }

    fun translate() {
        if (sourceText.trim().isEmpty()) return

        viewModelScope.launch {
            isLoading = true
            // Use user-configured key if present, fallback to BuildConfig, fallback to provided user key
            val resolvedKey = customApiKey.trim().ifEmpty {
                val configKey = BuildConfig.GEMINI_API_KEY
                if (configKey.isNotEmpty() && configKey != "MY_GEMINI_API_KEY") {
                    configKey
                } else {
                    defaultUserKey
                }
            }

            val result = repository.translateText(
                apiKey = resolvedKey,
                text = sourceText,
                sourceLang = sourceLang,
                targetLang = targetLang,
                toneMode = toneMode
            )

            translatedText = result.translation
            explanation = result.explanation
            isLoading = false

            // Save to database upon successful response
            if (!result.translation.startsWith("翻译发生错误")) {
                repository.insertHistory(
                    TranslationHistory(
                        sourceText = sourceText,
                        translatedText = result.translation,
                        explanation = result.explanation,
                        sourceLang = sourceLang,
                        targetLang = targetLang,
                        toneMode = toneMode
                    )
                )
            }
        }
    }

    fun useHistoryItem(item: TranslationHistory) {
        sourceText = item.sourceText
        translatedText = item.translatedText
        explanation = item.explanation
        sourceLang = item.sourceLang
        targetLang = item.targetLang
        toneMode = item.toneMode
    }

    fun deleteHistory(item: TranslationHistory) {
        viewModelScope.launch {
            repository.deleteHistory(item)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
        }
    }

    fun insertHistory(
        sourceText: String,
        translatedText: String,
        explanation: String,
        sourceLang: String,
        targetLang: String
    ) {
        viewModelScope.launch {
            repository.insertHistory(
                TranslationHistory(
                    sourceText = sourceText,
                    translatedText = translatedText,
                    explanation = explanation,
                    sourceLang = sourceLang,
                    targetLang = targetLang,
                    toneMode = toneMode
                )
            )
        }
    }

    suspend fun transcribeAudio(audioFile: File, prompt: String): String {
        val resolvedKey = customApiKey.trim().ifEmpty {
            val configKey = BuildConfig.GEMINI_API_KEY
            if (configKey.isNotEmpty() && configKey != "MY_GEMINI_API_KEY") {
                configKey
            } else {
                defaultUserKey
            }
        }
        return repository.transcribeAudio(resolvedKey, audioFile, prompt)
    }
}

class TranslationViewModelFactory(private val repository: TranslationRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(TranslationViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return TranslationViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
