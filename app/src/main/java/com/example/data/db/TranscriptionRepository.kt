package com.example.data.db

import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class TranscriptionRepository(private val dao: TranscriptionDao) {

    val allTranscriptions: Flow<List<TranscriptionEntity>> = dao.getAllTranscriptions()

    fun getRecentTranscriptions(limit: Int = 50): Flow<List<TranscriptionEntity>> =
        dao.getRecentTranscriptions(limit)

    fun searchTranscriptions(query: String): Flow<List<TranscriptionEntity>> =
        if (query.isBlank()) dao.getAllTranscriptions() else dao.searchTranscriptions(query.trim())

    suspend fun insert(item: TranscriptionEntity): Long = dao.insert(item)

    suspend fun update(item: TranscriptionEntity) = dao.update(item)

    suspend fun delete(item: TranscriptionEntity) = dao.delete(item)

    suspend fun deleteById(id: Long) = dao.deleteById(id)

    suspend fun clearAll() = dao.clearAll()

    companion object {
        fun formatAsCsv(items: List<TranscriptionEntity>): String {
            val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
            val sb = StringBuilder()
            sb.appendLine("id,timestamp,engine,language,confidence,latency_ms,text")
            for (item in items) {
                val dateStr = sdf.format(Date(item.timestamp))
                val escapedText = "\"" + item.text.replace("\"", "\"\"") + "\""
                val confPct = String.format(Locale.US, "%.2f", item.confidence)
                sb.appendLine("${item.id},\"$dateStr\",\"${item.engineName}\",\"${item.language}\",$confPct,${item.latencyMs},$escapedText")
            }
            return sb.toString()
        }

        fun formatAsText(items: List<TranscriptionEntity>): String {
            val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
            val sb = StringBuilder()
            sb.appendLine("VoiceBoard Transcription History Export")
            sb.appendLine("Total entries: ${items.size}")
            sb.appendLine("==================================================")
            for (item in items) {
                val dateStr = sdf.format(Date(item.timestamp))
                val confPct = (item.confidence * 100).toInt()
                sb.appendLine("[$dateStr] (${item.engineName} | ${item.language} | Confidence: $confPct%)")
                sb.appendLine(item.text)
                sb.appendLine("--------------------------------------------------")
            }
            return sb.toString()
        }
    }
}
