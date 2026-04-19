package com.rexb.barcodelookup.scanner

import android.util.Log
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage

/**
 * CameraX ImageAnalysis.Analyzer that uses ML Kit to detect barcodes.
 * Requires the same barcode to be detected in REQUIRED_CONFIRMATIONS
 * consecutive frames before reporting it, reducing false positives.
 */
class BarcodeAnalyzer(
    private val onBarcodeDetected: (String) -> Unit
) : ImageAnalysis.Analyzer {

    companion object {
        private const val TAG = "BarcodeAnalyzer"
        private const val REQUIRED_CONFIRMATIONS = 3
    }

    private val options = BarcodeScannerOptions.Builder()
        .setBarcodeFormats(
            Barcode.FORMAT_UPC_A,
            Barcode.FORMAT_EAN_13,
            Barcode.FORMAT_EAN_8,
            Barcode.FORMAT_UPC_E
        )
        .build()

    private val scanner = BarcodeScanning.getClient(options)

    @Volatile
    private var isProcessing = false

    @Volatile
    private var isLocked = false  // Once a barcode is confirmed, stop all processing

    // Confirmation tracking
    private var candidateBarcode: String? = null
    private var confirmationCount = 0

    /**
     * Stop the analyzer from processing any more frames.
     * Call this after a barcode has been accepted.
     */
    fun lock() {
        isLocked = true
    }

    /**
     * Resume the analyzer for a new scan.
     */
    fun unlock() {
        isLocked = false
        candidateBarcode = null
        confirmationCount = 0
    }

    @androidx.annotation.OptIn(ExperimentalGetImage::class)
    override fun analyze(imageProxy: ImageProxy) {
        // Skip if locked or already processing a frame
        if (isLocked || isProcessing) {
            imageProxy.close()
            return
        }

        val mediaImage = imageProxy.image
        if (mediaImage == null) {
            imageProxy.close()
            return
        }

        isProcessing = true

        val inputImage = InputImage.fromMediaImage(
            mediaImage,
            imageProxy.imageInfo.rotationDegrees
        )

        scanner.process(inputImage)
            .addOnSuccessListener { barcodes ->
                if (isLocked) return@addOnSuccessListener

                val detectedBarcode = barcodes.firstOrNull()?.rawValue
                if (detectedBarcode != null) {
                    if (detectedBarcode == candidateBarcode) {
                        confirmationCount++
                        Log.d(TAG, "Barcode confirmed ${confirmationCount}/$REQUIRED_CONFIRMATIONS: $detectedBarcode")
                    } else {
                        // New barcode detected, reset counter
                        candidateBarcode = detectedBarcode
                        confirmationCount = 1
                        Log.d(TAG, "New candidate barcode: $detectedBarcode")
                    }

                    if (confirmationCount >= REQUIRED_CONFIRMATIONS) {
                        Log.d(TAG, "Barcode accepted: $detectedBarcode")
                        isLocked = true  // Stop processing immediately
                        onBarcodeDetected(detectedBarcode)
                    }
                } else {
                    // No barcode in frame — reset candidate
                    candidateBarcode = null
                    confirmationCount = 0
                }
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Barcode scanning failed", e)
            }
            .addOnCompleteListener {
                isProcessing = false
                imageProxy.close()
            }
    }
}
