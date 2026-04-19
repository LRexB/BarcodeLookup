package com.rexb.barcodelookup.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rexb.barcodelookup.BarcodeLookupApp
import com.rexb.barcodelookup.data.models.SearchResult
import com.rexb.barcodelookup.data.repository.SyncResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SettingsUiState(
    val isSyncing: Boolean = false,
    val lastSyncTime: String? = null,
    val cdAlbumCount: Int = 0,
    val movieCount: Int = 0,
    val syncError: String? = null,
    val syncSuccess: Boolean = false
)

data class SearchUiState(
    val query: String = "",
    val isSearching: Boolean = false,
    val results: List<SearchResult> = emptyList()
)

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as BarcodeLookupApp
    private val mediaRepository = app.mediaRepository

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        refreshCounts()
    }

    fun syncDatabases() {
        _uiState.value = _uiState.value.copy(
            isSyncing = true,
            syncError = null,
            syncSuccess = false
        )

        viewModelScope.launch {
            val result = mediaRepository.syncFromS3()
            if (result.isSuccess) {
                val syncResult = result.getOrThrow()
                _uiState.value = _uiState.value.copy(
                    isSyncing = false,
                    lastSyncTime = mediaRepository.getLastSyncTime(),
                    cdAlbumCount = syncResult.cdAlbumCount,
                    movieCount = syncResult.movieCount,
                    syncSuccess = true
                )
            } else {
                _uiState.value = _uiState.value.copy(
                    isSyncing = false,
                    syncError = result.exceptionOrNull()?.message ?: "Sync failed"
                )
            }
        }
    }

    private fun refreshCounts() {
        viewModelScope.launch {
            val (cdCount, movieCount) = mediaRepository.getCounts()
            _uiState.value = _uiState.value.copy(
                lastSyncTime = mediaRepository.getLastSyncTime(),
                cdAlbumCount = cdCount,
                movieCount = movieCount
            )
        }
    }
}

class SearchViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as BarcodeLookupApp
    private val mediaRepository = app.mediaRepository

    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    fun onQueryChanged(query: String) {
        _uiState.value = _uiState.value.copy(query = query)
    }

    fun search() {
        val query = _uiState.value.query.trim()
        if (query.isBlank()) return

        _uiState.value = _uiState.value.copy(isSearching = true)

        viewModelScope.launch {
            val results = mediaRepository.textSearch(query)
            _uiState.value = _uiState.value.copy(
                isSearching = false,
                results = results
            )
        }
    }
}
