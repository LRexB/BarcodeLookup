package com.rexb.barcodelookup.data.repository

import com.rexb.barcodelookup.data.models.BarcodeProduct
import com.rexb.barcodelookup.data.models.MediaType
import com.rexb.barcodelookup.data.remote.MusicBrainzApi
import com.rexb.barcodelookup.data.remote.UpcLookupApi
import kotlinx.coroutines.delay

/**
 * Resolves a scanned barcode to product information using external APIs.
 *
 * Strategy:
 * 1. Try MusicBrainz first (best for CDs, free, detailed results)
 * 2. If not found, try UPCitemdb (general product lookup, works for DVDs)
 * 3. If still not found, return a minimal result with just the barcode
 */
class BarcodeRepository(
    private val musicBrainzApi: MusicBrainzApi,
    private val upcLookupApi: UpcLookupApi
) {

    /**
     * Look up a barcode and return product information.
     */
    suspend fun lookupBarcode(barcode: String): BarcodeProduct {
        // Step 1: Try MusicBrainz (best for CDs)
        val mbResult = musicBrainzApi.lookupByBarcode(barcode)
        if (mbResult != null) {
            return mbResult
        }

        // Respect MusicBrainz rate limit before trying next API
        delay(200)

        // Step 2: Try general UPC lookup (good for DVDs and other media)
        val upcResult = upcLookupApi.lookupByBarcode(barcode)
        if (upcResult != null) {
            return upcResult
        }

        // Step 3: Return unknown product with just the barcode
        return BarcodeProduct(
            barcode = barcode,
            title = "Unknown Product",
            mediaType = MediaType.UNKNOWN,
            source = "none"
        )
    }
}
