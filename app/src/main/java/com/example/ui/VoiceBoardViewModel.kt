package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.AppDatabase
import com.example.data.db.TranscriptionEntity
import com.example.data.db.TranscriptionRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class VoiceBoardViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: TranscriptionRepository by lazy {
        val dao = AppDatabase.getInstance(application).transcriptionDao()
        TranscriptionRepository(dao)
    }

    val transcriptions: StateFlow<List<TranscriptionEntity>> =
        repository.allTranscriptions.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedEngineFilter = MutableStateFlow<String?>(null)
    val selectedEngineFilter: StateFlow<String?> = _selectedEngineFilter.asStateFlow()

    val filteredTranscriptions: StateFlow<List<TranscriptionEntity>> =
        combine(
            _searchQuery.flatMapLatest { query -> repository.searchTranscriptions(query) },
            _selectedEngineFilter
        ) { items, engineFilter ->
            if (engineFilter.isNullOrBlank()) {
                items
            } else {
                items.filter { it.engineName.equals(engineFilter, ignoreCase = true) }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setEngineFilter(engine: String?) {
        _selectedEngineFilter.value = engine
    }

    fun updateTranscriptionText(item: TranscriptionEntity, newText: String) {
        val trimmed = newText.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            repository.update(item.copy(text = trimmed))
        }
    }

    fun restoreTranscription(item: TranscriptionEntity) {
        viewModelScope.launch {
            repository.insert(item)
        }
    }

    fun deleteTranscription(item: TranscriptionEntity) {
        viewModelScope.launch {
            repository.delete(item)
        }
    }

    fun deleteTranscriptionById(id: Long) {
        viewModelScope.launch {
            repository.deleteById(id)
        }
    }

    fun clearTranscriptions() {
        viewModelScope.launch {
            repository.clearAll()
        }
    }

    fun exportCsvContent(): String =
        TranscriptionRepository.formatAsCsv(transcriptions.value)

    fun exportTextContent(): String =
        TranscriptionRepository.formatAsText(transcriptions.value)
}
