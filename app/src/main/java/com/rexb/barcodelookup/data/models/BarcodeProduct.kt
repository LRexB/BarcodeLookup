package com.rexb.barcodelookup.data.models

/**
 * Product information resolved from a barcode via external APIs.
 */
data class BarcodeProduct(
    val barcode: String,
    val title: String,
    val artist: String? = null,      // For CDs - from MusicBrainz
    val albumTitle: String? = null,   // For CDs - from MusicBrainz
    val year: String? = null,
    val mediaType: MediaType = MediaType.UNKNOWN,
    val source: String = ""           // Which API provided this result
)

enum class MediaType {
    CD,
    DVD,
    UNKNOWN
}
