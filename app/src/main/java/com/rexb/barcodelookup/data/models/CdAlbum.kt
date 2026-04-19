package com.rexb.barcodelookup.data.models

/**
 * Aggregated album view derived from grouping CdTrack records by albumName.
 * Used for matching against barcode lookup results.
 */
data class CdAlbum(
    val albumName: String,
    val artist: String,
    val contribArtist: String,
    val trackCount: Int,
    val totalLength: String = ""
) {
    /**
     * Extract just the album title, removing artist prefix and year suffix.
     * e.g., "Weird Al Yankovic - Alapalooza (1993)" → "Alapalooza"
     */
    fun cleanAlbumTitle(): String {
        var title = albumName
        // Remove "Artist - " prefix
        val dashIndex = title.indexOf(" - ")
        if (dashIndex >= 0) {
            title = title.substring(dashIndex + 3)
        }
        // Remove trailing year "(YYYY)"
        title = title.replace(Regex("\\s*\\(\\d{4}\\)\\s*$"), "")
        // Remove trailing disc info "(Disc N)"
        title = title.replace(Regex("\\s*\\(Disc \\d+\\)\\s*$"), "")
        return title.trim()
    }

    /**
     * Extract the year from albumName if present.
     * e.g., "Weird Al Yankovic - Alapalooza (1993)" → "1993"
     */
    fun extractYear(): String? {
        val match = Regex("\\((\\d{4})\\)").find(albumName)
        return match?.groupValues?.get(1)
    }
}
