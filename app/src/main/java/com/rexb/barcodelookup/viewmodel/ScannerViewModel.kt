package com.rexb.barcodelookup.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rexb.barcodelookup.BarcodeLookupApp
import com.rexb.barcodelookup.data.models.BarcodeProduct
import com.rexb.barcodelookup.data.models.SearchResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ScannerUiState(
    val isScanning: Boolean = true,
    val isLookingUp: Boolean = false,
    val scannedBarcode: String? = null,
    val product: BarcodeProduct? = null,
    val results: List<SearchResult> = emptyList(),
    val error: String? = null,
    val hasData: Boolean = false  // Whether databases have been synced
)

class ScannerViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as BarcodeLookupApp
    private val barcodeRepository = app.barcodeRepository
    private val mediaRepository = app.mediaRepository

    private val _uiState = MutableStateFlow(ScannerUiState())
    val uiState: StateFlow<ScannerUiState> = _uiState.asStateFlow()

    init {
        // Check if we have data on startup
        viewModelScope.launch {
            val hasData = mediaRepository.hasData()
            _uiState.value = _uiState.value.copy(hasData = hasData)
        }
    }

    /**
     * Called when a barcode is detected by the camera scanner.
     */
    fun onBarcodeDetected(barcode: String) {
        // Once scanning is off, ignore all further detections
        if (!_uiState.value.isScanning) return

        _uiState.value = _uiState.value.copy(
            isScanning = false,
            isLookingUp = true,
            scannedBarcode = barcode,
            product = null,
            results = emptyList(),
            error = null
        )

        viewModelScope.launch {
            try {
                // Step 1: Resolve barcode to product info
                val product = barcodeRepository.lookupBarcode(barcode)
                _uiState.value = _uiState.value.copy(product = product)

                // Step 2: Search local database for matches
                val results = mediaRepository.searchForProduct(product)
                _uiState.value = _uiState.value.copy(
                    isLookingUp = false,
                    results = results
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLookingUp = false,
                    error = e.message ?: "Unknown error"
                )
            }
        }
    }

    /**
     * Reset scanner to scan a new barcode.
     */
    fun resetScanner() {
        _uiState.value = ScannerUiState(
            hasData = _uiState.value.hasData
        )
    }

    /**
     * Refresh data availability state.
     */
    fun refreshDataState() {
        viewModelScope.launch {
            val hasData = mediaRepository.hasData()
            _uiState.value = _uiState.value.copy(hasData = hasData)
        }
    }
}
