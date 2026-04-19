package com.rexb.barcodelookup.search

import com.rexb.barcodelookup.data.local.CdAlbumEntity
import com.rexb.barcodelookup.data.local.MovieEntity
import com.rexb.barcodelookup.data.models.BarcodeProduct
import com.rexb.barcodelookup.data.models.CdAlbum
import com.rexb.barcodelookup.data.models.DvdMovie
import com.rexb.barcodelookup.data.models.MatchType
import com.rexb.barcodelookup.data.models.MediaType
import com.rexb.barcodelookup.data.models.SearchResult
import kotlin.math.min

/**
 * Fuzzy string matching engine for finding CDs and DVDs in the local database.
 * Uses a combination of Levenshtein distance and token-based Jaccard similarity.
 */
object FuzzyMatcher {

    private const val EXACT_THRESHOLD = 0.85f
    private const val SIMILAR_THRESHOLD = 0.45f

    /**
     * Normalize a string for comparison: lowercase, remove punctuation, collapse whitespace.
     */
    fun normalize(input: String): String {
        return input.lowercase()
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    /**
     * Calculate Levenshtein distance between two strings.
     */
    fun levenshteinDistance(a: String, b: String): Int {
        val m = a.length
        val n = b.length
        val dp = Array(m + 1) { IntArray(n + 1) }

        for (i in 0..m) dp[i][0] = i
        for (j in 0..n) dp[0][j] = j

        for (i in 1..m) {
            for (j in 1..n) {
                dp[i][j] = if (a[i - 1] == b[j - 1]) {
                    dp[i - 1][j - 1]
                } else {
                    min(dp[i - 1][j - 1], min(dp[i - 1][j], dp[i][j - 1])) + 1
                }
            }
        }
        return dp[m][n]
    }

    /**
     * Calculate normalized Levenshtein similarity (0.0 to 1.0).
     */
    fun levenshteinSimilarity(a: String, b: String): Float {
        if (a.isEmpty() && b.isEmpty()) return 1.0f
        if (a.isEmpty() || b.isEmpty()) return 0.0f
        val maxLen = maxOf(a.length, b.length)
        return 1.0f - (levenshteinDistance(a, b).toFloat() / maxLen)
    }

    /**
     * Token-based Jaccard similarity: treats each string as a set of words.
     */
    fun jaccardSimilarity(a: String, b: String): Float {
        val tokensA = a.split(" ").filter { it.isNotBlank() }.toSet()
        val tokensB = b.split(" ").filter { it.isNotBlank() }.toSet()
        if (tokensA.isEmpty() && tokensB.isEmpty()) return 1.0f
        if (tokensA.isEmpty() || tokensB.isEmpty()) return 0.0f

        val intersection = tokensA.intersect(tokensB).size
        val union = tokensA.union(tokensB).size
        return intersection.toFloat() / union.toFloat()
    }

    /**
     * Combined similarity score using both Levenshtein and Jaccard.
     */
    fun combinedSimilarity(a: String, b: String): Float {
        val normA = normalize(a)
        val normB = normalize(b)

        // Check for exact substring containment (high confidence)
        // Only apply bonus if the shorter string is meaningful (3+ chars),
        // otherwise single-letter titles like "M" or "O" match everything
        val shorter = minOf(normA.length, normB.length)
        val longer = maxOf(normA.length, normB.length)
        if (shorter >= 3 && (normA.contains(normB) || normB.contains(normA))) {
            val ratio = shorter.toFloat() / longer.toFloat()
            return 0.7f + (0.3f * ratio)  // At least 0.7 for substring matches
        }

        val levSim = levenshteinSimilarity(normA, normB)
        val jacSim = jaccardSimilarity(normA, normB)

        // Weighted combination: Jaccard handles word reordering better,
        // Levenshtein handles typos/minor differences better
        return (0.4f * levSim) + (0.6f * jacSim)
    }

    /**
     * Search CD albums for matches against a barcode product.
     */
    fun searchCdAlbums(
        product: BarcodeProduct,
        albums: List<CdAlbumEntity>
    ): List<SearchResult> {
        val results = mutableListOf<SearchResult>()

        for (album in albums) {
            val cdAlbum = CdAlbum(
                albumName = album.albumName,
                artist = album.artist,
                contribArtist = album.contribArtist,
                trackCount = album.trackCount
            )

            var bestScore = 0f
            var matchedField = ""

            // Score by artist + album title combination
            if (!product.artist.isNullOrBlank() && !product.albumTitle.isNullOrBlank()) {
                val artistScore = combinedSimilarity(product.artist, album.artist)
                val titleScore = combinedSimilarity(product.albumTitle, album.cleanTitle)

                // Combined: artist match is important, title match is critical
                val combinedScore = (0.35f * artistScore) + (0.65f * titleScore)
                if (combinedScore > bestScore) {
                    bestScore = combinedScore
                    matchedField = "artist + album"
                }

                // Boost if both artist and title are strong matches
                if (artistScore > 0.7f && titleScore > 0.7f) {
                    bestScore = maxOf(bestScore, (artistScore + titleScore) / 2f)
                }
            }

            // Score by album name (full string including "Artist - Album (Year)")
            if (product.title.isNotBlank()) {
                val fullNameScore = combinedSimilarity(product.title, album.albumName)
                if (fullNameScore > bestScore) {
                    bestScore = fullNameScore
                    matchedField = "album name"
                }
            }

            // Score by artist name alone (for "similar" results)
            if (!product.artist.isNullOrBlank()) {
                val artistOnlyScore = combinedSimilarity(product.artist, album.artist)
                if (artistOnlyScore > 0.8f && bestScore < SIMILAR_THRESHOLD) {
                    bestScore = maxOf(bestScore, artistOnlyScore * 0.5f) // Reduce weight for artist-only
                    matchedField = "artist"
                }
            }

            if (bestScore >= SIMILAR_THRESHOLD) {
                val matchType = if (bestScore >= EXACT_THRESHOLD) MatchType.EXACT else MatchType.SIMILAR
                results.add(
                    SearchResult(
                        matchType = matchType,
                        confidence = bestScore,
                        cdAlbum = cdAlbum,
                        matchedField = matchedField
                    )
                )
            }
        }

        return results.sortedByDescending { it.confidence }
    }

    /**
     * Search movies for matches against a barcode product.
     */
    fun searchMovies(
        product: BarcodeProduct,
        movies: List<MovieEntity>
    ): List<SearchResult> {
        val results = mutableListOf<SearchResult>()

        for (movie in movies) {
            val dvdMovie = DvdMovie(
                title = movie.title,
                director = movie.director,
                releaseYear = movie.releaseYear,
                runningTime = movie.runningTime,
                boxSet = movie.boxSet,
                edition = movie.edition
            )

            var bestScore = 0f
            var matchedField = ""

            // Score by title
            val titleScore = combinedSimilarity(product.title, movie.title)
            if (titleScore > bestScore) {
                bestScore = titleScore
                matchedField = "title"
            }

            // Also try album title (in case MusicBrainz returned it)
            if (!product.albumTitle.isNullOrBlank()) {
                val albumTitleScore = combinedSimilarity(product.albumTitle, movie.title)
                if (albumTitleScore > bestScore) {
                    bestScore = albumTitleScore
                    matchedField = "title"
                }
            }

            if (bestScore >= SIMILAR_THRESHOLD) {
                val matchType = if (bestScore >= EXACT_THRESHOLD) MatchType.EXACT else MatchType.SIMILAR
                results.add(
                    SearchResult(
                        matchType = matchType,
                        confidence = bestScore,
                        dvdMovie = dvdMovie,
                        matchedField = matchedField
                    )
                )
            }
        }

        // Deduplicate: if same title appears multiple times (different editions/box sets),
        // group them but show the highest confidence
        return results
            .sortedByDescending { it.confidence }
            .take(20)  // Limit results
    }

    /**
     * Free-text search across both databases.
     */
    fun searchAll(
        query: String,
        albums: List<CdAlbumEntity>,
        movies: List<MovieEntity>
    ): List<SearchResult> {
        val product = BarcodeProduct(
            barcode = "",
            title = query,
            artist = query,
            albumTitle = query,
            mediaType = MediaType.UNKNOWN
        )

        val cdResults = searchCdAlbums(product, albums)
        val dvdResults = searchMovies(product, movies)

        return (cdResults + dvdResults)
            .sortedByDescending { it.confidence }
            .take(30)
    }
}
