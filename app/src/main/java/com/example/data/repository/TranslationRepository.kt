package com.example.data.repository

import com.example.data.database.TranslationDao
import com.example.data.model.TranslationHistory
import com.example.data.network.Content
import com.example.data.network.GeminiRequest
import com.example.data.network.GenerationConfig
import com.example.data.network.Part
import com.example.data.network.InlineData
import com.example.data.network.RetrofitClient
import com.example.data.network.TranslationResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import android.util.Base64

class TranslationRepository(private val translationDao: TranslationDao) {

    val allHistory: Flow<List<TranslationHistory>> = translationDao.getAllHistory()

    suspend fun insertHistory(history: TranslationHistory) = withContext(Dispatchers.IO) {
        translationDao.insertHistory(history)
    }

    suspend fun deleteHistory(history: TranslationHistory) = withContext(Dispatchers.IO) {
        translationDao.deleteHistory(history)
    }

    suspend fun clearHistory() = withContext(Dispatchers.IO) {
        translationDao.clearAllHistory()
    }

    suspend fun translateText(
        apiKey: String,
        text: String,
        sourceLang: String,
        targetLang: String,
        toneMode: String
    ): TranslationResult = withContext(Dispatchers.IO) {
        val systemInstruction = """
            You are a state-of-the-art AI polyglot translation system ("AIfanyi").
            Translate the user's input text accurately and naturally, aligning strictly with the user's choices:
            Source language: $sourceLang
            Target language: $targetLang
            Tone / Style / Context: $toneMode

            You must output your translation in a valid, structured JSON object with exactly the following two keys:
            1. "translation" (String): The precise translated text.
            2. "explanation" (String): A highly professional breakdown in Simplified Chinese. Explain the grammar of the translated text, highlight key vocabulary/words with their pronunciations (if applicable) and definitions, or detail cultural adjustments made for the selected tone. Format this section elegantly using markdown lists or spacing.

            Output ONLY the raw JSON object. Do not wrap it in other characters or write extra text, other than the JSON itself.
        """.trimIndent()

        val prompt = """
            Input Text to translate:
            $text
        """.trimIndent()

        val gRequest = GeminiRequest(
            contents = listOf(
                Content(parts = listOf(Part(text = prompt)))
            ),
            generationConfig = GenerationConfig(
                temperature = 0.3f,
                responseMimeType = "application/json"
            ),
            systemInstruction = Content(
                parts = listOf(Part(text = systemInstruction))
            )
        )

        try {
            val response = RetrofitClient.service.translateText(apiKey, gRequest)
            val responseText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                ?: throw Exception("No response text from AI translator.")

            parseResponse(responseText)
        } catch (e: Exception) {
            TranslationResult(
                translation = "翻译发生错误 (Translation error)",
                explanation = "原因: ${e.localizedMessage ?: "未知错误"}\n请检查您的 API Key 并重试。"
            )
        }
    }

    private fun parseResponse(responseText: String): TranslationResult {
        val trimmed = responseText.trim()
        val adapter = RetrofitClient.moshiInstance.adapter(TranslationResult::class.java)

        // Try direct parse
        try {
            val result = adapter.fromJson(trimmed)
            if (result != null) return result
        } catch (e: Exception) {
            // Try cleaning markdown surrounding
            try {
                val cleaned = trimmed
                    .removePrefix("```json")
                    .removeSuffix("```")
                    .trim()
                val result = adapter.fromJson(cleaned)
                if (result != null) return result
            } catch (e2: Exception) {
                // Return basic parse attempts using regex
                val translationRegex = "\"translation\"\\s*:\\s*\"([^\"]+)\"".toRegex()
                val explanationRegex = "\"explanation\"\\s*:\\s*\"([^\"]+)\"".toRegex()

                val transVal = translationRegex.find(trimmed)?.groupValues?.getOrNull(1) ?: trimmed
                val expVal = explanationRegex.find(trimmed)?.groupValues?.getOrNull(1)
                    ?: "无法解析详细解释，格式为：\n$trimmed"

                return TranslationResult(
                    translation = transVal.replace("\\n", "\n").replace("\\\"", "\""),
                    explanation = expVal.replace("\\n", "\n").replace("\\\"", "\"")
                )
            }
        }
        return TranslationResult(
            translation = responseText,
            explanation = ""
        )
    }

    suspend fun transcribeAudio(
        apiKey: String,
        audioFile: File,
        prompt: String
    ): String = withContext(Dispatchers.IO) {
        if (!audioFile.exists() || audioFile.length() == 0L) {
            throw Exception("音频录制文件不存在或大小为")
        }
        val bytes = audioFile.readBytes()
        val base64String = Base64.encodeToString(bytes, Base64.NO_WRAP)

        val gRequest = GeminiRequest(
            contents = listOf(
                Content(
                    parts = listOf(
                        Part(
                            inlineData = InlineData(
                                mimeType = "audio/mp4",
                                data = base64String
                            )
                        ),
                        Part(text = prompt)
                    )
                )
            )
        )

        val response = RetrofitClient.service.translateText(apiKey, gRequest)
        val text = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            ?: throw Exception("未能获得识别结果")
        text.trim()
    }
}
