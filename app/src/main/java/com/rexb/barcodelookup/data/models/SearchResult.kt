package com.rexb.barcodelookup.data.models

/**
 * Represents a search result with match confidence scoring.
 */
data class SearchResult(
    val matchType: MatchType,
    val confidence: Float,         // 0.0 to 1.0
    val cdAlbum: CdAlbum? = null,  // Non-null if CD match
    val dvdMovie: DvdMovie? = null, // Non-null if DVD match
    val matchedField: String = ""  // Which field triggered the match
) {
    val isExact: Boolean get() = matchType == MatchType.EXACT
    val isSimilar: Boolean get() = matchType == MatchType.SIMILAR

    val displayTitle: String
        get() = when {
            cdAlbum != null -> cdAlbum.albumName
            dvdMovie != null -> dvdMovie.title.orEmpty()
            else -> "Unknown"
        }

    val displaySubtitle: String
        get() = when {
            cdAlbum != null -> cdAlbum.artist
            dvdMovie != null -> buildString {
                append(dvdMovie.director.orEmpty())
                if (!dvdMovie.releaseYear.isNullOrBlank()) {
                    append(" (${dvdMovie.releaseYear})")
                }
            }
            else -> ""
        }
}

enum class MatchType {
    EXACT,       // Very high confidence direct match
    SIMILAR,     // Partial match (same artist different album, etc.)
    NOT_FOUND    // No match
}
