package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transcriptions")
data class TranscriptionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val engineName: String,
    val language: String,
    val confidence: Float,
    val latencyMs: Long,
    val timestamp: Long = System.currentTimeMillis()
)
