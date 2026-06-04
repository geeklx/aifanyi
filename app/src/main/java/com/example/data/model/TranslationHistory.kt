package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "translation_history")
data class TranslationHistory(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val sourceText: String,
    val translatedText: String,
    val explanation: String,
    val sourceLang: String,
    val targetLang: String,
    val toneMode: String,
    val timestamp: Long = System.currentTimeMillis()
)
