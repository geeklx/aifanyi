package com.example

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicNone
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.database.TranslationDatabase
import com.example.data.model.TranslationHistory
import com.example.data.repository.TranslationRepository
import com.example.ui.TranslationViewModel
import com.example.ui.TranslationViewModelFactory
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.SlateDarkBorder
import kotlinx.coroutines.launch
import java.util.Locale
import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material.icons.filled.MicOff
import android.media.MediaRecorder
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay

// Data model representing conversational bilingual dialog cards
data class DialogueMessage(
    val id: Long = System.currentTimeMillis() + (0..1000).random(),
    val sender: String, // "Left" (Chinese standard speaker) or "Right" (English speaker)
    val text: String,
    val translation: String,
    val voiceLang: String,
    val isInterpreting: Boolean = false
)

class MainActivity : ComponentActivity() {

    private var tts: TextToSpeech? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private lateinit var viewModel: TranslationViewModel
    private var mediaRecorder: MediaRecorder? = null
    private var recordingFile: java.io.File? = null
    private var isLocalRecording = false
    private var recordingJob: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = TranslationDatabase.getDatabase(applicationContext)
        val repository = TranslationRepository(database.translationDao())

        // Setup Speech Synthesizer (TTS)
        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.ENGLISH
            }
        }

        val vm: TranslationViewModel by viewModels {
            TranslationViewModelFactory(repository)
        }
        viewModel = vm

        setContent {
            MyApplicationTheme(darkTheme = vm.isDarkTheme) {
                Scaffold(
                    modifier = Modifier.fillMaxSize()
                ) { innerPadding ->
                    TranslationAppScreen(
                        viewModel = vm,
                        onSpeak = { text, lang -> speakText(text, lang, vm.ttsRate, vm.ttsPitch) },
                        onVoiceSearch = { langCode, onStart, onResult, onError, onRmsdB, fallbackLauncher ->
                            startSpeechRecognition(langCode, onStart, onResult, onError, onRmsdB, fallbackLauncher)
                        },
                        onCancelVoiceSearch = {
                            runOnUiThread {
                                try {
                                    speechRecognizer?.cancel()
                                    speechRecognizer?.destroy()
                                } catch (e: Exception) {}
                                if (isLocalRecording) {
                                    isLocalRecording = false
                                    recordingJob?.cancel()
                                    recordingJob = null
                                    try {
                                        mediaRecorder?.stop()
                                        mediaRecorder?.release()
                                        mediaRecorder = null
                                    } catch (e: Exception) {}
                                    vm.isLocalRecordingActive = false
                                    vm.isTranscribingActive = false
                                }
                            }
                        },
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }

    private fun speakText(text: String, lang: String, rate: Float, pitch: Float) {
        if (text.isEmpty()) return
        val locale = when (lang) {
            "中文", "中文(简体)" -> Locale.CHINESE
            "日语" -> Locale.JAPANESE
            "韩语" -> Locale.KOREAN
            "法语" -> Locale.FRENCH
            "德语" -> Locale.GERMAN
            "西班牙语" -> Locale.forLanguageTag("es")
            "俄语" -> Locale.forLanguageTag("ru")
            else -> Locale.ENGLISH
        }
        tts?.setSpeechRate(rate)
        tts?.setPitch(pitch)
        tts?.language = locale
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "AIFanyiTTS")
    }

    private fun startSpeechRecognition(
        languageCode: String,
        onStart: () -> Unit,
        onResult: (String) -> Unit,
        onError: (String) -> Unit,
        onRmsdB: (Float) -> Unit,
        fallbackLauncher: () -> Unit
    ) {
        runOnUiThread {
            try {
                if (!SpeechRecognizer.isRecognitionAvailable(this)) {
                    startCustomAudioRecording(languageCode, onStart, onResult, onError, onRmsdB)
                    return@runOnUiThread
                }

                speechRecognizer?.destroy()
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this).apply {
                    setRecognitionListener(object : android.speech.RecognitionListener {
                        override fun onReadyForSpeech(params: Bundle?) {
                            onStart()
                        }
                        override fun onBeginningOfSpeech() {}
                        override fun onRmsChanged(rmsdB: Float) {
                            onRmsdB(rmsdB)
                        }
                        override fun onBufferReceived(buffer: ByteArray?) {}
                        override fun onEndOfSpeech() {}
                        override fun onError(error: Int) {
                            if (error == SpeechRecognizer.ERROR_CLIENT ||
                                error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ||
                                error == SpeechRecognizer.ERROR_AUDIO ||
                                error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT ||
                                error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY) {
                                startCustomAudioRecording(languageCode, onStart, onResult, onError, onRmsdB)
                            } else {
                                val errorDetail = when (error) {
                                    SpeechRecognizer.ERROR_NO_MATCH -> "没听清您刚才说什么，请重试"
                                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "网络或连线异常"
                                    else -> "无法采集声音 (错误码 $error)"
                                }
                                onError(errorDetail)
                            }
                        }
                        override fun onResults(results: Bundle?) {
                            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            val recognized = matches?.firstOrNull() ?: ""
                            if (recognized.isNotEmpty()) {
                                onResult(recognized)
                            } else {
                                onError("未能匹配声音")
                            }
                        }
                        override fun onPartialResults(partialResults: Bundle?) {}
                        override fun onEvent(eventType: Int, params: Bundle?) {}
                    })

                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageCode)
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageCode)
                    }
                    startListening(intent)
                }
            } catch (e: Exception) {
                startCustomAudioRecording(languageCode, onStart, onResult, onError, onRmsdB)
            }
        }
    }

    private fun startCustomAudioRecording(
        languageCode: String,
        onStart: () -> Unit,
        onResult: (String) -> Unit,
        onError: (String) -> Unit,
        onRmsdB: (Float) -> Unit
    ) {
        runOnUiThread {
            try {
                val cacheFile = java.io.File(cacheDir, "temp_voice_recording.mp4")
                if (cacheFile.exists()) {
                    cacheFile.delete()
                }
                recordingFile = cacheFile

                val recorder = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                    MediaRecorder(this)
                } else {
                    @Suppress("DEPRECATION")
                    MediaRecorder()
                }

                recorder.setAudioSource(MediaRecorder.AudioSource.MIC)
                recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                recorder.setAudioSamplingRate(16000)
                recorder.setAudioEncodingBitRate(32000)
                recorder.setOutputFile(cacheFile.absolutePath)

                recorder.prepare()
                recorder.start()

                mediaRecorder = recorder
                isLocalRecording = true
                viewModel.isLocalRecordingActive = true
                viewModel.isTranscribingActive = false

                // Assign finish action callback
                viewModel.onFinishVoiceRecord = {
                    stopCustomAudioRecording(languageCode, onResult, onError)
                }

                onStart()

                // Poll amplitude for glowing wave lines
                recordingJob?.cancel()
                recordingJob = lifecycleScope.launch {
                    while (isLocalRecording) {
                        delay(100)
                        val amp = try { mediaRecorder?.maxAmplitude ?: 0 } catch (e: Exception) { 0 }
                        val ratio = (amp.toFloat() / 32767f).coerceIn(0f, 1f)
                        val fakeRms = -2f + ratio * 12f
                        onRmsdB(fakeRms)
                    }
                }

                Toast.makeText(this, "本地语音包未就绪，已升级为高精度 AI 同传声纹识别", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                e.printStackTrace()
                viewModel.isLocalRecordingActive = false
                viewModel.isTranscribingActive = false
                onError("无法开启录音设备: ${e.localizedMessage}")
            }
        }
    }

    private fun stopCustomAudioRecording(
        languageCode: String,
        onResult: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        if (!isLocalRecording) return
        isLocalRecording = false
        recordingJob?.cancel()
        recordingJob = null

        try {
            mediaRecorder?.stop()
            mediaRecorder?.release()
            mediaRecorder = null
        } catch (e: Exception) {
            e.printStackTrace()
            mediaRecorder = null
        }

        viewModel.isLocalRecordingActive = false
        viewModel.isTranscribingActive = true

        lifecycleScope.launch {
            try {
                val file = recordingFile
                if (file == null || !file.exists() || file.length() == 0L) {
                    throw Exception("未检测到有效录音")
                }

                val prompt = when (languageCode) {
                    "zh-CN" -> "Please transcribe this Chinese voice record accurately. Return ONLY the transcribed text in Simplified Chinese, with NO translations, NO explanations, and NO trailing characters."
                    "en-US" -> "Please transcribe this English voice record accurately. Return ONLY the transcribed text in English, with NO translations, NO explanations, and NO trailing characters."
                    else -> "Please transcribe this voice record accurately in the spoken language. Return ONLY the transcribed raw text, with NO explanations, NO formatting, and NO translations."
                }

                val text = viewModel.transcribeAudio(file, prompt)
                viewModel.isTranscribingActive = false

                if (text.trim().isNotEmpty()) {
                    onResult(text.trim())
                } else {
                    onError("没有匹配声纹，请重试")
                }
            } catch (e: Exception) {
                viewModel.isTranscribingActive = false
                onError("识别失败: ${e.localizedMessage ?: "未知错误"}")
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        tts?.shutdown()
        speechRecognizer?.destroy()
        try {
            mediaRecorder?.release()
        } catch (e: Exception) {}
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun TranslationAppScreen(
    viewModel: TranslationViewModel,
    onSpeak: (String, String) -> Unit,
    onVoiceSearch: (String, () -> Unit, (String) -> Unit, (String) -> Unit, (Float) -> Unit, () -> Unit) -> Unit,
    onCancelVoiceSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val history by viewModel.historyList.collectAsStateWithLifecycle()

    // Config dropdowns
    var showSourceDropdown by remember { mutableStateOf(false) }
    var showTargetDropdown by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showApiKeyText by remember { mutableStateOf(false) }

    val sourceLanguages = listOf("自动识别", "中文", "英语", "日语", "韩语", "法语", "德语", "西班牙语", "俄语")
    val targetLanguages = listOf("英语", "中文", "日语", "韩语", "法语", "德语", "西班牙语", "俄语")
    val toneModes = listOf("标准", "商务礼貌", "日常口语", "学术润色")

    // Conversational state list
    var dialogueList by remember { mutableStateOf(emptyList<DialogueMessage>()) }
    var isRecordingStandard by remember { mutableStateOf(false) }

    // Dynamic pending callback state to handle results from custom fallback launcher
    var pendingSpeechCallback by remember { mutableStateOf<((String) -> Unit)?>(null) }

    // Fallback SpeechLauncher setup using the dynamic callback approach
    val speechDialogLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
        onResult = { result ->
            if (result.resultCode == Activity.RESULT_OK && result.data != null) {
                val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                val recognized = matches?.firstOrNull() ?: ""
                if (recognized.isNotEmpty()) {
                    pendingSpeechCallback?.invoke(recognized)
                }
            }
            isRecordingStandard = false
            viewModel.isListeningLeftBilingual = false
            viewModel.isListeningRightBilingual = false
            pendingSpeechCallback = null
        }
    )

    // Speech Permissions handling
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            if (!granted) {
                Toast.makeText(context, "需要录音权限才能执行语音输入", Toast.LENGTH_SHORT).show()
            }
        }
    )

    // Trigger standard Voice intent helper with customizable callback
    fun triggerFallbackVoiceCapture(langCode: String, onResult: (String) -> Unit) {
        pendingSpeechCallback = onResult
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, langCode)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "请对着手机说话...")
        }
        try {
            speechDialogLauncher.launch(intent)
        } catch (e: Exception) {
            Toast.makeText(context, "系统语音模块目前不可用: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }

    fun startGeneralVoiceInput(langName: String) {
        val permissionCheck = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)
        if (permissionCheck != PackageManager.PERMISSION_GRANTED) {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            return
        }

        val mappedLangCode = when (langName) {
            "中文" -> "zh-CN"
            "英语" -> "en-US"
            "日语" -> "ja-JP"
            "韩语" -> "ko-KR"
            "法语" -> "fr-FR"
            "德语" -> "de-DE"
            "西班牙语" -> "es-ES"
            "俄语" -> "ru-RU"
            else -> Locale.getDefault().toString()
        }

        isRecordingStandard = true
        onVoiceSearch(
            mappedLangCode,
            { isRecordingStandard = true },
            { recognizedText ->
                viewModel.sourceText = recognizedText
                isRecordingStandard = false
                viewModel.translate()
            },
            { errorMsg ->
                isRecordingStandard = false
                Toast.makeText(context, errorMsg, Toast.LENGTH_SHORT).show()
            },
            { rmsdB ->
                viewModel.currentRmsdB = rmsdB
            },
            {
                triggerFallbackVoiceCapture(mappedLangCode) { text ->
                    viewModel.sourceText = text
                    viewModel.translate()
                }
            }
        )
    }

    // Process dual dialogue voice input results immediately to dialogue list UI, then translate & save
    fun processDialogueVoiceResult(isLeft: Boolean, recognized: String) {
        if (recognized.trim().isEmpty()) return

        val tempMessageId = System.currentTimeMillis() + (0..1000).random()
        val originText = recognized
        val sourceLabel = if (isLeft) "中文(简体)" else "英语"
        val targetLabel = if (isLeft) "英语" else "中文(简体)"

        // Add to dialogue UI first so user can see it right away
        dialogueList = dialogueList + DialogueMessage(
            id = tempMessageId,
            sender = if (isLeft) "Left" else "Right",
            text = originText,
            translation = "正在翻译与深度润色中...",
            voiceLang = targetLabel,
            isInterpreting = true
        )

        // Asynchronously request Gemini API translation
        scope.launch {
            val resolvedKey = viewModel.customApiKey.trim().ifEmpty { viewModel.customApiKey }
            viewModel.isLoading = true
            val repository = TranslationRepository(TranslationDatabase.getDatabase(context).translationDao())
            val result = repository.translateText(
                apiKey = resolvedKey,
                text = originText,
                sourceLang = sourceLabel,
                targetLang = targetLabel,
                toneMode = viewModel.toneMode
            )
            viewModel.isLoading = false

            // Update dialogue state list
            dialogueList = dialogueList.map { msg ->
                if (msg.id == tempMessageId) {
                    msg.copy(
                        translation = result.translation,
                        isInterpreting = false
                    )
                } else msg
            }

            if (!result.translation.startsWith("翻译发生错误")) {
                onSpeak(result.translation, targetLabel)
                // Synchronize to persistent history database
                viewModel.insertHistory(
                    sourceText = originText,
                    translatedText = result.translation,
                    explanation = result.explanation,
                    sourceLang = sourceLabel,
                    targetLang = targetLabel
                )
            } else {
                Toast.makeText(context, "翻译失败: ${result.explanation}", Toast.LENGTH_LONG).show()
            }
        }
    }

    // Conversational Dual translation helpers
    fun startDialogueVoiceInput(isLeft: Boolean) {
        val permissionCheck = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)
        if (permissionCheck != PackageManager.PERMISSION_GRANTED) {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            return
        }

        val targetLangCode = if (isLeft) "zh-CN" else "en-US"
        if (isLeft) viewModel.isListeningLeftBilingual = true else viewModel.isListeningRightBilingual = true

        onVoiceSearch(
            targetLangCode,
            {
                if (isLeft) viewModel.isListeningLeftBilingual = true else viewModel.isListeningRightBilingual = true
            },
            { recognized ->
                if (isLeft) viewModel.isListeningLeftBilingual = false else viewModel.isListeningRightBilingual = false
                if (recognized.isNotEmpty()) {
                    processDialogueVoiceResult(isLeft, recognized)
                }
            },
            { errorMsg ->
                viewModel.isListeningLeftBilingual = false
                viewModel.isListeningRightBilingual = false
                Toast.makeText(context, errorMsg, Toast.LENGTH_SHORT).show()
            },
            { rmsdB ->
                viewModel.currentRmsdB = rmsdB
            },
            {
                viewModel.isListeningLeftBilingual = false
                viewModel.isListeningRightBilingual = false
                triggerFallbackVoiceCapture(targetLangCode) { text ->
                    processDialogueVoiceResult(isLeft, text)
                }
            }
        )
    }

    // Filter historical logs locally
    val filteredHistory = history.filter {
        it.sourceText.contains(viewModel.searchQuery, ignoreCase = true) ||
        it.translatedText.contains(viewModel.searchQuery, ignoreCase = true)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // App Core Brand Header Panel
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Translate,
                    contentDescription = "App logo",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(30.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "AI同声传译",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.5.sp
                        ),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "智能双向语音翻译",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Right Utilities actions cluster (Theme toggle, settings hub)
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Theme Toggle switch
                IconButton(
                    onClick = { viewModel.isDarkTheme = !viewModel.isDarkTheme },
                    modifier = Modifier.testTag("theme_mode_toggle_button")
                ) {
                    Icon(
                        imageVector = if (viewModel.isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                        contentDescription = "Switch light/dark modes",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                // Settings configuration panel
                IconButton(
                    onClick = { showSettingsDialog = true },
                    modifier = Modifier.testTag("app_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Preferences settings drawer button",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Inline functional Mode Selector Toggles: "单句润色" vs "双向会话"
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .background(
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    RoundedCornerShape(14.dp)
                )
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clickable { viewModel.isConversationMode = false }
                    .background(
                        color = if (!viewModel.isConversationMode) MaterialTheme.colorScheme.background else Color.Transparent,
                        shape = RoundedCornerShape(10.dp)
                    )
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "单句深度翻译",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = if (!viewModel.isConversationMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .clickable { viewModel.isConversationMode = true }
                    .background(
                        color = if (viewModel.isConversationMode) MaterialTheme.colorScheme.background else Color.Transparent,
                        shape = RoundedCornerShape(10.dp)
                    )
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.MicNone,
                        contentDescription = "Mic label",
                        tint = if (viewModel.isConversationMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "双向实时会话",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = if (viewModel.isConversationMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Main Scrolling Core Workspace
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (!viewModel.isConversationMode) {
                // TAB 1: Classic Auto translator console
                Card(
                    modifier = Modifier.fillMaxWidth().testTag("translator_container"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, SlateDarkBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        // Dropdown selectors for source and targets
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Box {
                                OutlinedButton(
                                    onClick = { showSourceDropdown = true },
                                    border = BorderStroke(1.dp, SlateDarkBorder),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(
                                        text = viewModel.sourceLang,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Icon(
                                        imageVector = Icons.Default.ArrowDropDown,
                                        contentDescription = "Dropdown expand"
                                    )
                                }
                                DropdownMenu(
                                    expanded = showSourceDropdown,
                                    onDismissRequest = { showSourceDropdown = false }
                                ) {
                                    sourceLanguages.forEach { lang ->
                                        DropdownMenuItem(
                                            text = { Text(lang) },
                                            onClick = {
                                                viewModel.sourceLang = lang
                                                showSourceDropdown = false
                                            }
                                        )
                                    }
                                }
                            }

                            // Swap Languages Button
                            IconButton(
                                onClick = { viewModel.swapLanguages() },
                                modifier = Modifier
                                    .background(
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                                        CircleShape
                                    )
                                    .testTag("swap_languages_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SwapHoriz,
                                    contentDescription = "Reverse language flow directions",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }

                            Box {
                                OutlinedButton(
                                    onClick = { showTargetDropdown = true },
                                    border = BorderStroke(1.dp, SlateDarkBorder),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(
                                        text = viewModel.targetLang,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Icon(
                                        imageVector = Icons.Default.ArrowDropDown,
                                        contentDescription = "Dropdown expand"
                                    )
                                }
                                DropdownMenu(
                                    expanded = showTargetDropdown,
                                    onDismissRequest = { showTargetDropdown = false }
                                ) {
                                    targetLanguages.forEach { lang ->
                                        DropdownMenuItem(
                                            text = { Text(lang) },
                                            onClick = {
                                                viewModel.targetLang = lang
                                                showTargetDropdown = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Text input card with automatic trigger elements
                        TextField(
                            value = viewModel.sourceText,
                            onValueChange = { viewModel.onSourceTextChange(it) },
                            placeholder = {
                                Text(
                                    "在此输入想要翻译的文字，或点击下方麦克风开启语音输入...",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                    fontSize = 15.sp,
                                    lineHeight = 22.sp
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                                .testTag("translation_input_field"),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                disabledContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent
                            ),
                            textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp)
                        )

                        // Action rows under standard inputs
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                // Paste button
                                IconButton(
                                    onClick = {
                                        val clip = clipboardManager.getText()
                                        if (clip != null) {
                                            viewModel.sourceText = clip.text
                                        } else {
                                            Toast.makeText(context, "剪贴板为空", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentPaste,
                                        contentDescription = "Paste text from clipboard",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                // MIC / VOICE recognition button
                                IconButton(
                                    onClick = { startGeneralVoiceInput(viewModel.sourceLang) },
                                    modifier = Modifier
                                        .background(
                                            if (isRecordingStandard) MaterialTheme.colorScheme.error.copy(alpha = 0.15f)
                                            else MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                                            CircleShape
                                        )
                                        .testTag("microphone_record_trigger_button")
                                ) {
                                    Icon(
                                        imageVector = if (isRecordingStandard) Icons.Default.Mic else Icons.Default.MicNone,
                                        contentDescription = "Voice Speech Recognition button",
                                        tint = if (isRecordingStandard) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                // Clear input button
                                if (viewModel.sourceText.isNotEmpty()) {
                                    IconButton(
                                        onClick = { viewModel.sourceText = "" }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Clear,
                                            contentDescription = "Clear inputted source text",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }

                            // Dynamic character length
                            Text(
                                text = "${viewModel.sourceText.length} 字",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // Context Tone & Styling Chip Selector
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, SlateDarkBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "选择语气/场景风格 (Selected Tone & Context)",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            toneModes.forEach { mode ->
                                val isSelected = viewModel.toneMode == mode
                                Surface(
                                    shape = RoundedCornerShape(100.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.05f),
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else SlateDarkBorder
                                    ),
                                    modifier = Modifier
                                        .clickable { viewModel.toneMode = mode }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val icon = when (mode) {
                                            "标准" -> "🚀"
                                            "商务礼貌" -> "💼"
                                            "日常口语" -> "💬"
                                            else -> "📝"
                                        }
                                        Text(
                                            text = "$icon $mode",
                                            fontSize = 13.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Standard Submit Button Trigger
                Button(
                    onClick = { viewModel.translate() },
                    enabled = viewModel.sourceText.trim().isNotEmpty() && !viewModel.isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("translate_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        disabledContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    if (viewModel.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.5.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "AI 正在深度翻译与润色中...",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "Translate Trigger",
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "AI 深度润色翻译",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Output Result panel (Translations, copy, tts speak, share options)
                AnimatedVisibility(
                    visible = viewModel.translatedText.isNotEmpty() || viewModel.isLoading,
                    enter = fadeIn() + slideInVertically(initialOffsetY = { 40 }),
                    exit = fadeOut()
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth().testTag("result_container"),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.40f))
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Translate,
                                        contentDescription = "Translation badge",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "AI 翻译结果 (${viewModel.targetLang})",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                Row {
                                    // TTS audio speaker
                                    IconButton(
                                        onClick = { onSpeak(viewModel.translatedText, viewModel.targetLang) },
                                        modifier = Modifier.testTag("tts_icon_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.VolumeUp,
                                            contentDescription = "Listen to pronunciation audibly",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    // System Sharing Intent
                                    IconButton(
                                        onClick = {
                                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_SUBJECT, "AI同声传译 智能分享")
                                                putExtra(Intent.EXTRA_TEXT, "【原文】\n${viewModel.sourceText}\n\n【译文】\n${viewModel.translatedText}")
                                            }
                                            context.startActivity(Intent.createChooser(shareIntent, "导出/分享翻译结果至:"))
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Share,
                                            contentDescription = "Share translation instantly",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    // Copy translation
                                    IconButton(
                                        onClick = {
                                            clipboardManager.setText(AnnotatedString(viewModel.translatedText))
                                            Toast.makeText(context, "翻译结果已成功复制到剪贴板", Toast.LENGTH_SHORT).show()
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ContentCopy,
                                            contentDescription = "Copy translated text to clipboard",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = viewModel.translatedText,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).testTag("translated_output_text")
                            )

                            // AI Detailed Linguistic Breakdown (Grammar, words lists, pronunciations)
                            if (viewModel.explanation.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(14.dp))
                                Divider(color = SlateDarkBorder)
                                Spacer(modifier = Modifier.height(12.dp))

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Lightbulb,
                                        contentDescription = "AI Breakdown icon",
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "AI 词汇与语法深度解析 (Linguistic breakdown)",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.05f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = viewModel.explanation,
                                        fontSize = 13.sp,
                                        lineHeight = 20.sp,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
                                        modifier = Modifier.padding(12.dp).testTag("translation_explanation_text")
                                    )
                                }
                            }
                        }
                    }
                }

            } else {
                // TAB 2: Conversational Dual Voice Dialog Mode ("中英文实时双向语音翻译")
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, SlateDarkBorder)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Mic,
                                        contentDescription = "Dialogue voice",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "中英文实时会话 (Dialogue Logs)",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                if (dialogueList.isNotEmpty()) {
                                    IconButton(
                                        onClick = { dialogueList = emptyList() },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Clear,
                                            contentDescription = "Clear Conversational log entries",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            if (dialogueList.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(180.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = "💬 对话空空如也",
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "点击下方按钮发言，中英文即时双向朗读翻译",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(horizontal = 24.dp)
                                        )
                                    }
                                }
                            } else {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    dialogueList.forEach { msg ->
                                        val isLeft = msg.sender == "Left"
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = if (isLeft) Arrangement.Start else Arrangement.End
                                        ) {
                                            Card(
                                                modifier = Modifier.fillMaxWidth(0.85f),
                                                colors = CardDefaults.cardColors(
                                                    containerColor = if (isLeft) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                                                    else MaterialTheme.colorScheme.secondary.copy(alpha = 0.08f)
                                                ),
                                                shape = RoundedCornerShape(
                                                    topStart = 16.dp,
                                                    topEnd = 16.dp,
                                                    bottomStart = if (isLeft) 4.dp else 16.dp,
                                                    bottomEnd = if (isLeft) 16.dp else 4.dp
                                                ),
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (isLeft) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                                                    else MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f)
                                                )
                                            ) {
                                                Column(modifier = Modifier.padding(12.dp)) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = if (isLeft) "我方 (中文)" else "外宾 (English)",
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (isLeft) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                                                        )

                                                        Row {
                                                            // Speak voice out
                                                            IconButton(
                                                                onClick = { onSpeak(msg.translation, msg.voiceLang) },
                                                                modifier = Modifier.size(24.dp)
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Default.VolumeUp,
                                                                    contentDescription = "Speak translation results again",
                                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                    modifier = Modifier.size(16.dp)
                                                                )
                                                            }

                                                            // Share dialog bubble
                                                            IconButton(
                                                                onClick = {
                                                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                                        type = "text/plain"
                                                                        putExtra(Intent.EXTRA_TEXT, "【原文】${msg.text}\n【自动翻译】${msg.translation}")
                                                                    }
                                                                    context.startActivity(Intent.createChooser(shareIntent, "分享对话泡至:"))
                                                                },
                                                                modifier = Modifier.size(24.dp)
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Default.Share,
                                                                    contentDescription = "Share item",
                                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                    modifier = Modifier.size(16.dp)
                                                                )
                                                            }
                                                        }
                                                    }

                                                    Spacer(modifier = Modifier.height(4.dp))

                                                    Text(
                                                        text = msg.text,
                                                        fontSize = 14.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )

                                                    Spacer(modifier = Modifier.height(4.dp))

                                                    if (msg.isInterpreting) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                            modifier = Modifier.padding(top = 4.dp)
                                                        ) {
                                                            CircularProgressIndicator(
                                                                modifier = Modifier.size(16.dp),
                                                                strokeWidth = 2.dp,
                                                                color = MaterialTheme.colorScheme.primary
                                                            )
                                                            Text(
                                                                text = msg.translation,
                                                                fontSize = 13.sp,
                                                                color = MaterialTheme.colorScheme.primary,
                                                                fontWeight = FontWeight.Medium
                                                            )
                                                        }
                                                    } else {
                                                        Text(
                                                            text = msg.translation,
                                                            fontSize = 15.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.onSurface
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Interactive Dual colored speaker controllers (CN mic vs EN mic)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // CN Speak mic button
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { startDialogueVoiceInput(isLeft = true) },
                            colors = CardDefaults.cardColors(
                                containerColor = if (viewModel.isListeningLeftBilingual) MaterialTheme.colorScheme.error
                                else MaterialTheme.colorScheme.primary
                            ),
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = if (viewModel.isListeningLeftBilingual) Icons.Default.Mic else Icons.Default.MicNone,
                                    contentDescription = "Chinese mic",
                                    tint = if (viewModel.isListeningLeftBilingual) Color.White else MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = if (viewModel.isListeningLeftBilingual) "正在录音说话中..." else "说中文 (CN)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = if (viewModel.isListeningLeftBilingual) Color.White else MaterialTheme.colorScheme.onPrimary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        // EN Speak mic button
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { startDialogueVoiceInput(isLeft = false) },
                            colors = CardDefaults.cardColors(
                                containerColor = if (viewModel.isListeningRightBilingual) MaterialTheme.colorScheme.error
                                else MaterialTheme.colorScheme.secondary
                            ),
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = if (viewModel.isListeningRightBilingual) Icons.Default.Mic else Icons.Default.MicNone,
                                    contentDescription = "English mic",
                                    tint = if (viewModel.isListeningRightBilingual) Color.White else MaterialTheme.colorScheme.onSecondary,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = if (viewModel.isListeningRightBilingual) "Recording Speech..." else "Speak EN",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = if (viewModel.isListeningRightBilingual) Color.White else MaterialTheme.colorScheme.onSecondary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            // Interactive Memory & Filtered Translation histories
            Card(
                modifier = Modifier.fillMaxWidth().testTag("history_container"),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, SlateDarkBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = "History",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "历史记录 (${filteredHistory.size})",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        if (history.isNotEmpty()) {
                            IconButton(
                                onClick = { viewModel.clearHistory() },
                                modifier = Modifier.size(24.dp).testTag("clear_history_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Clear all archives",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Concise native keyword search field ("简洁的搜索界面")
                    OutlinedTextField(
                        value = viewModel.searchQuery,
                        onValueChange = { viewModel.searchQuery = it },
                        placeholder = { Text("输入关键字快速过滤查找历史信息...", fontSize = 13.sp) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search filter icon",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        trailingIcon = {
                            if (viewModel.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.searchQuery = "" }) {
                                    Icon(
                                        imageVector = Icons.Default.Clear,
                                        contentDescription = "Reset query text",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("translation_search_bar"),
                        maxLines = 1,
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = SlateDarkBorder
                        ),
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp)
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    if (filteredHistory.isEmpty()) {
                        Text(
                            text = if (viewModel.searchQuery.isEmpty()) "暂无翻译历史记录，您的精美翻译会呈现在此。"
                            else "搜遍了数据库，未能找到与关键字相关的结果...",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)
                        )
                    } else {
                        // Display reactive archives list
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            filteredHistory.forEach { item ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.background,
                                    border = BorderStroke(1.dp, SlateDarkBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { viewModel.useHistoryItem(item) }
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                                                ) {
                                                    Text(
                                                        text = "${item.sourceLang} ➔ ${item.targetLang}",
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.1f)
                                                ) {
                                                    Text(
                                                        text = "✦ ${item.toneMode}",
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        color = MaterialTheme.colorScheme.secondary,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }

                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                // Speak button
                                                IconButton(
                                                    onClick = { onSpeak(item.translatedText, item.targetLang) },
                                                    modifier = Modifier.size(24.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.VolumeUp,
                                                        contentDescription = "Repeat speech pronunciation",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }

                                                // Share button
                                                IconButton(
                                                    onClick = {
                                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                            type = "text/plain"
                                                            putExtra(Intent.EXTRA_TEXT, "【原文】${item.sourceText}\n【翻译】${item.translatedText}")
                                                        }
                                                        context.startActivity(Intent.createChooser(shareIntent, "快速分享译文"))
                                                    },
                                                    modifier = Modifier.size(24.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Share,
                                                        contentDescription = "Quick share translation text",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }

                                                // Delete button
                                                IconButton(
                                                    onClick = { viewModel.deleteHistory(item) },
                                                    modifier = Modifier.size(24.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Delete,
                                                        contentDescription = "Delete this translation record",
                                                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(8.dp))

                                        Text(
                                            text = item.sourceText,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )

                                        Spacer(modifier = Modifier.height(2.dp))

                                        Text(
                                            text = item.translatedText,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal Settings Preferences Bottom Sheet Dialog
    if (showSettingsDialog) {
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { showSettingsDialog = false }
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentSize(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
                border = BorderStroke(1.dp, SlateDarkBorder)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Preferences settings icon",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "偏好设置与个性化调节",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(onClick = { showSettingsDialog = false }) {
                            Icon(imageVector = Icons.Default.Clear, contentDescription = "Close settings popup")
                        }
                    }

                    Divider(color = SlateDarkBorder)

                    // 1. TTS speed/pitch controls ("多语言语音合成设置，自定义朗读音色和语速")
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.QueueMusic,
                                contentDescription = "Music properties icon",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(16.dp)
                              )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "多语言语音合成 (TTS Config)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Rate slider (Speed rate)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = "朗读语速: ${String.format("%.1f", viewModel.ttsRate)}x", fontSize = 12.sp)
                            Slider(
                                value = viewModel.ttsRate,
                                onValueChange = { viewModel.ttsRate = it },
                                valueRange = 0.5f..2.0f,
                                modifier = Modifier.width(160.dp),
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }

                        // Pitch slider
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = "朗读音色/音调: ${String.format("%.1f", viewModel.ttsPitch)}", fontSize = 12.sp)
                            Slider(
                                value = viewModel.ttsPitch,
                                onValueChange = { viewModel.ttsPitch = it },
                                valueRange = 0.5f..2.0f,
                                modifier = Modifier.width(160.dp),
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.secondary,
                                    activeTrackColor = MaterialTheme.colorScheme.secondary
                                )
                            )
                        }
                    }

                    Divider(color = SlateDarkBorder)

                    // 2. Mainland Acceleration Custom Keys and Proxies ("优先支持中国大陆用户，不要挂VPN访问服务")
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Link,
                                contentDescription = "Proxy settings icon",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "大陆优化 & 专属服务网关",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Custom base URL Input
                        OutlinedTextField(
                            value = viewModel.customBaseUrl,
                            onValueChange = { viewModel.updateBaseUrl(it) },
                            label = { Text("API 连接网关 (Base URL)", fontSize = 11.sp) },
                            singleLine = true,
                            maxLines = 1,
                            modifier = Modifier.fillMaxWidth(),
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp)
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Custom API Key Input with prefilled default user key
                        OutlinedTextField(
                            value = viewModel.customApiKey,
                            onValueChange = { viewModel.customApiKey = it },
                            label = { Text("授权 API 密钥 (Gemini API Key)", fontSize = 11.sp) },
                            singleLine = true,
                            maxLines = 1,
                            visualTransformation = if (showApiKeyText) VisualTransformation.None else PasswordVisualTransformation(),
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Key,
                                    contentDescription = "Key icon",
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            trailingIcon = {
                                IconButton(onClick = { showApiKeyText = !showApiKeyText }) {
                                    Icon(
                                        imageVector = if (showApiKeyText) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                        contentDescription = if (showApiKeyText) "Hide input text" else "Show input text",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp)
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "💡 设置为直连网关代理 (e.g. cloudflare 代理) 即可完美免 VPN 在中国大陆高速直连并稳定翻译！",
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Button(
                        onClick = { showSettingsDialog = false },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(text = "确认并保存设置", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    SpeechListeningDialog(
        show = isRecordingStandard,
        titleText = if (viewModel.isTranscribingActive) "智能 AI 正在高精度云端识别中..." else "正在倾听您的讲话...",
        subText = if (viewModel.isTranscribingActive) "我们正在提取声学模型，应用双向深度神经网络进行特征转换..." else "正在捕捉声音: ${viewModel.sourceLang}",
        currentRms = if (viewModel.isTranscribingActive) 2.5f else viewModel.currentRmsdB,
        isLocalRecording = viewModel.isLocalRecordingActive,
        isTranscribing = viewModel.isTranscribingActive,
        onDismissRequest = {
            isRecordingStandard = false
            onCancelVoiceSearch()
        },
        onFinishRecording = {
            viewModel.onFinishVoiceRecord?.invoke()
        }
    )

    SpeechListeningDialog(
        show = viewModel.isListeningLeftBilingual,
        titleText = if (viewModel.isTranscribingActive) "中文(CN)云端语音高精识别中..." else "正在倾听 「中文(CN)」 语音...",
        subText = if (viewModel.isTranscribingActive) "正在应用多语种大模型声学网络进行转写与配对..." else "请直接向麦克风说话。完毕后智能引擎开始深度润色与翻译...",
        currentRms = if (viewModel.isTranscribingActive) 2.5f else viewModel.currentRmsdB,
        isLocalRecording = viewModel.isLocalRecordingActive,
        isTranscribing = viewModel.isTranscribingActive,
        onDismissRequest = {
            viewModel.isListeningLeftBilingual = false
            onCancelVoiceSearch()
        },
        onFinishRecording = {
            viewModel.onFinishVoiceRecord?.invoke()
        }
    )

    SpeechListeningDialog(
        show = viewModel.isListeningRightBilingual,
        titleText = if (viewModel.isTranscribingActive) "English(EN) Cloud Transcribing..." else "Listening to 「English(EN)」...",
        subText = if (viewModel.isTranscribingActive) "Detecting vocals, extracting audio semantics via neural models..." else "Speak clearly. We are translating and speaking back in Chinese...",
        currentRms = if (viewModel.isTranscribingActive) 2.5f else viewModel.currentRmsdB,
        isLocalRecording = viewModel.isLocalRecordingActive,
        isTranscribing = viewModel.isTranscribingActive,
        onDismissRequest = {
            viewModel.isListeningRightBilingual = false
            onCancelVoiceSearch()
        },
        onFinishRecording = {
            viewModel.onFinishVoiceRecord?.invoke()
        }
    )
}

@Composable
fun SpeechListeningDialog(
    show: Boolean,
    titleText: String,
    subText: String,
    currentRms: Float,
    isLocalRecording: Boolean = false,
    isTranscribing: Boolean = false,
    onDismissRequest: () -> Unit,
    onFinishRecording: (() -> Unit)? = null
) {
    if (!show) return

    val infiniteTransition = rememberInfiniteTransition(label = "wave_pulsate_infinite")
    
    // Smooth wave offset cycle
    val flowOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * Math.PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "flow_offset"
    )

    // Glowing breathing scale
    val breatheScale by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathe_scale"
    )

    // Standard speech DB range is roughly -2 to 10
    val validatedRms = currentRms.coerceIn(-2f, 10f)
    val rmsRatio = ((validatedRms + 2f) / 12f).coerceIn(0.02f, 1.0f)

    androidx.compose.ui.window.Dialog(
        onDismissRequest = {
            if (!isTranscribing) {
                onDismissRequest()
            }
        }
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .wrapContentHeight(),
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 10.dp,
            border = BorderStroke(1.5.dp, SlateDarkBorder)
        ) {
            Column(
                modifier = Modifier
                    .padding(vertical = 26.dp, horizontal = 20.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top LIVE tag indicator
                Box(
                    modifier = Modifier
                        .background(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                            RoundedCornerShape(50)
                        )
                        .padding(horizontal = 14.dp, vertical = 5.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val blinkAlpha by infiniteTransition.animateFloat(
                            initialValue = 0.3f,
                            targetValue = 1.0f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(800, easing = LinearEasing),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "live_blink"
                        )
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .scale(blinkAlpha)
                                .background(if (isTranscribing) MaterialTheme.colorScheme.primary else Color(0xFFEF4444), CircleShape)
                        )
                        Text(
                            text = if (isTranscribing) "云端深度声纹识别 (TRANSCRIBING)" else "智能语音同传引擎 (LIVE AUDIO)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            letterSpacing = 0.8.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Pulsating speaker center hub
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(130.dp)
                ) {
                    val glowScale = breatheScale * (1f + rmsRatio * 0.45f)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .scale(glowScale)
                            .background(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.05f * (1f - rmsRatio * 0.5f)),
                                CircleShape
                            )
                    )
                    val midScale = breatheScale * (1f + rmsRatio * 0.2f)
                    Box(
                        modifier = Modifier
                            .size(100.dp)
                            .scale(midScale)
                            .background(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                CircleShape
                            )
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(70.dp)
                            .background(
                                brush = androidx.compose.ui.graphics.Brush.linearGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.primary,
                                        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.9f)
                                    )
                                ),
                                shape = CircleShape
                            )
                    ) {
                        if (isTranscribing) {
                            CircularProgressIndicator(
                                color = Color.White,
                                modifier = Modifier.size(26.dp),
                                strokeWidth = 3.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = "Mic dynamic visual icon",
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = titleText,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = subText,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                    textAlign = TextAlign.Center,
                    lineHeight = 18.sp,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )

                Spacer(modifier = Modifier.height(26.dp))

                // Glowing audio frequencies bars
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isTranscribing) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    color = MaterialTheme.colorScheme.primary,
                                    strokeWidth = 2.5.dp
                                )
                                Text(
                                    text = "AI 云端正在进行神经网络语义分析...",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        } else {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val waveHeights = listOf(10.dp, 16.dp, 26.dp, 36.dp, 44.dp, 50.dp, 54.dp, 50.dp, 44.dp, 36.dp, 26.dp, 16.dp, 10.dp)
                                for (i in waveHeights.indices) {
                                    val baseHeight = waveHeights[i]
                                    val periodicValue = Math.sin(flowOffset.toDouble() + i * 0.6).toFloat()
                                    val scaleMultiplier = (0.35f + (periodicValue + 1f) * 0.35f) * (1f + rmsRatio * 2.2f)
                                    val finalHeight = (baseHeight * scaleMultiplier).coerceIn(4.dp, 58.dp)

                                    val gradColor = androidx.compose.ui.graphics.Brush.verticalGradient(
                                        colors = listOf(
                                            MaterialTheme.colorScheme.primary,
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                                        )
                                    )

                                    Box(
                                        modifier = Modifier
                                            .width(5.dp)
                                            .height(finalHeight)
                                            .background(gradColor, RoundedCornerShape(50))
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = if (isTranscribing) "转写效率: 毫秒级云加速 | 安全性: 密态解译" else "声音振幅: ${(validatedRms + 2f).coerceIn(0f, 12f).times(10).toInt()}%  |  频率捕获中",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.5.sp
                    )
                }

                Spacer(modifier = Modifier.height(28.dp))

                if (isTranscribing) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.9f)
                            .height(46.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "正在处理解密，请不要关闭弹窗...",
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                } else if (isLocalRecording) {
                    Row(
                        modifier = Modifier.fillMaxWidth(0.95f),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismissRequest,
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                        ) {
                            Text("取消/重录", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }

                        Button(
                            onClick = { onFinishRecording?.invoke() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(2.5f)
                                .height(46.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Mic,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text("我已说完, 开始识别", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    Button(
                        onClick = onDismissRequest,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.08f),
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.22f)),
                        modifier = Modifier
                            .fillMaxWidth(0.9f)
                            .height(46.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MicOff,
                                contentDescription = "Stop sound indicator input",
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "停止并取消识别",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
