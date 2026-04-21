package com.rexb.barcodelookup.data.repository

import android.content.Context
import android.util.Log
import com.rexb.barcodelookup.data.local.CdAlbumEntity
import com.rexb.barcodelookup.data.local.CdDao
import com.rexb.barcodelookup.data.local.MovieDao
import com.rexb.barcodelookup.data.local.MovieEntity
import com.rexb.barcodelookup.data.models.BarcodeProduct
import com.rexb.barcodelookup.data.models.CdAlbum
import com.rexb.barcodelookup.data.models.DvdMovie
import com.rexb.barcodelookup.data.models.MatchType
import com.rexb.barcodelookup.data.models.MediaType
import com.rexb.barcodelookup.data.models.SearchResult
import com.rexb.barcodelookup.data.remote.S3DataSource
import com.rexb.barcodelookup.search.FuzzyMatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Main repository for media data. Handles S3 sync and local database searches.
 */
class MediaRepository(
    private val cdDao: CdDao,
    private val movieDao: MovieDao,
    private val s3DataSource: S3DataSource,
    private val context: Context
) {
    companion object {
        private const val TAG = "MediaRepository"
        private const val PREFS_NAME = "media_lookup_prefs"
        private const val KEY_LAST_SYNC = "last_sync_timestamp"
    }

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /**
     * Sync databases from S3. Downloads, parses, and caches locally.
     */
    suspend fun syncFromS3(): Result<SyncResult> = withContext(Dispatchers.IO) {
        try {
            var cdCount = 0
            var movieCount = 0

            // Download and process CD database
            Log.d(TAG, "Syncing CD database...")
            val cdResult = s3DataSource.downloadCdDatabase()
            if (cdResult.isSuccess) {
                val tracks = cdResult.getOrThrow()

                // Aggregate tracks into albums, filtering out tracks with null/blank album names
                val validTracks = tracks.filter { !it.albumName.isNullOrBlank() }
                val albumGroups = validTracks.groupBy { it.albumName!! }
                val albumEntities = albumGroups.map { (albumName, tracks) ->
                    val firstTrack = tracks.first()
                    val artist = firstTrack.contribArtist?.ifBlank { null }
                        ?: firstTrack.artist?.ifBlank { null }
                        ?: "Unknown Artist"
                    val cleanAlbum = CdAlbum(
                        albumName = albumName,
                        artist = artist,
                        contribArtist = firstTrack.contribArtist ?: "",
                        trackCount = tracks.size
                    )
                    // Use the barcode from the first track (all tracks in an album share the same barcode)
                    val albumBarcode = firstTrack.barcode?.takeIf { it.isNotBlank() } ?: ""
                    CdAlbumEntity(
                        albumName = albumName,
                        artist = artist,
                        contribArtist = firstTrack.contribArtist ?: "",
                        trackCount = tracks.size,
                        barcode = albumBarcode,
                        albumNameNormalized = FuzzyMatcher.normalize(albumName),
                        artistNormalized = FuzzyMatcher.normalize(artist),
                        cleanTitle = cleanAlbum.cleanAlbumTitle()
                    )
                }

                cdDao.deleteAll()
                cdDao.insertAll(albumEntities)
                cdCount = albumEntities.size
                Log.d(TAG, "Cached $cdCount CD albums")
            } else {
                Log.e(TAG, "Failed to download CD database", cdResult.exceptionOrNull())
                return@withContext Result.failure(
                    cdResult.exceptionOrNull() ?: Exception("CD download failed")
                )
            }

            // Download and process movie database
            Log.d(TAG, "Syncing movie database...")
            val movieResult = s3DataSource.downloadMovieDatabase()
            if (movieResult.isSuccess) {
                val movies = movieResult.getOrThrow()
                val validMovies = movies.filter { !it.title.isNullOrBlank() }
                val movieEntities = validMovies.map { movie ->
                    MovieEntity(
                        title = movie.title ?: "",
                        director = movie.director ?: "",
                        releaseYear = movie.releaseYear ?: "",
                        runningTime = movie.runningTime ?: "",
                        boxSet = movie.boxSet ?: "",
                        edition = movie.edition ?: "",
                        barcode = movie.barcode?.takeIf { it.isNotBlank() } ?: "",
                        titleNormalized = FuzzyMatcher.normalize(movie.title ?: ""),
                        directorNormalized = FuzzyMatcher.normalize(movie.director ?: "")
                    )
                }

                movieDao.deleteAll()
                movieDao.insertAll(movieEntities)
                movieCount = movieEntities.size
                Log.d(TAG, "Cached $movieCount movies")
            } else {
                Log.e(TAG, "Failed to download movie database", movieResult.exceptionOrNull())
                return@withContext Result.failure(
                    movieResult.exceptionOrNull() ?: Exception("Movie download failed")
                )
            }

            // Save sync timestamp
            prefs.edit()
                .putLong(KEY_LAST_SYNC, System.currentTimeMillis())
                .apply()

            Result.success(SyncResult(cdAlbumCount = cdCount, movieCount = movieCount))
        } catch (e: Exception) {
            Log.e(TAG, "Sync failed", e)
            Result.failure(e)
        }
    }

    /**
     * Direct barcode lookup against the local database.
     * Returns matches instantly without any API calls.
     */
    suspend fun directBarcodeLookup(barcode: String): List<SearchResult> =
        withContext(Dispatchers.IO) {
            val results = mutableListOf<SearchResult>()

            // Also try with/without leading zero (UPC-A ↔ EAN-13 conversion)
            val barcodesToTry = mutableSetOf(barcode)
            if (barcode.length == 12) barcodesToTry.add("0$barcode")
            if (barcode.length == 13 && barcode.startsWith("0")) barcodesToTry.add(barcode.substring(1))

            for (bc in barcodesToTry) {
                // Check CDs
                val cdMatches = cdDao.findByBarcode(bc)
                for (album in cdMatches) {
                    results.add(
                        SearchResult(
                            matchType = MatchType.EXACT,
                            confidence = 1.0f,
                            cdAlbum = CdAlbum(
                                albumName = album.albumName,
                                artist = album.artist,
                                contribArtist = album.contribArtist,
                                trackCount = album.trackCount
                            ),
                            matchedField = "barcode"
                        )
                    )
                }

                // Check movies
                val movieMatches = movieDao.findByBarcode(bc)
                for (movie in movieMatches) {
                    results.add(
                        SearchResult(
                            matchType = MatchType.EXACT,
                            confidence = 1.0f,
                            dvdMovie = DvdMovie(
                                title = movie.title,
                                director = movie.director,
                                releaseYear = movie.releaseYear,
                                runningTime = movie.runningTime,
                                boxSet = movie.boxSet,
                                edition = movie.edition
                            ),
                            matchedField = "barcode"
                        )
                    )
                }
            }

            results
        }

    /**
     * Search local database for matches against a barcode product.
     */
    suspend fun searchForProduct(product: BarcodeProduct): List<SearchResult> =
        withContext(Dispatchers.IO) {
            val allAlbums = cdDao.getAllAlbums()
            val allMovies = movieDao.getAllMovies()

            when (product.mediaType) {
                MediaType.CD -> {
                    // Search CDs first, then movies as fallback
                    val cdResults = FuzzyMatcher.searchCdAlbums(product, allAlbums)
                    if (cdResults.isNotEmpty()) {
                        cdResults
                    } else {
                        // Maybe it's actually a DVD? Try movies too
                        FuzzyMatcher.searchMovies(product, allMovies)
                    }
                }

                MediaType.DVD -> {
                    // Search movies first, then CDs as fallback
                    val movieResults = FuzzyMatcher.searchMovies(product, allMovies)
                    if (movieResults.isNotEmpty()) {
                        movieResults
                    } else {
                        FuzzyMatcher.searchCdAlbums(product, allAlbums)
                    }
                }

                MediaType.UNKNOWN -> {
                    // Search both databases
                    val cdResults = FuzzyMatcher.searchCdAlbums(product, allAlbums)
                    val movieResults = FuzzyMatcher.searchMovies(product, allMovies)
                    (cdResults + movieResults).sortedByDescending { it.confidence }
                }
            }
        }

    /**
     * Free-text search across both databases.
     */
    suspend fun textSearch(query: String): List<SearchResult> = withContext(Dispatchers.IO) {
        val allAlbums = cdDao.getAllAlbums()
        val allMovies = movieDao.getAllMovies()
        FuzzyMatcher.searchAll(query, allAlbums, allMovies)
    }

    /**
     * Get database counts.
     */
    suspend fun getCounts(): Pair<Int, Int> {
        return Pair(cdDao.getCount(), movieDao.getCount())
    }

    /**
     * Get last sync timestamp formatted as a readable string.
     */
    fun getLastSyncTime(): String? {
        val timestamp = prefs.getLong(KEY_LAST_SYNC, 0)
        if (timestamp == 0L) return null
        val formatter = SimpleDateFormat("MMM d, yyyy h:mm a", Locale.getDefault())
        return formatter.format(Date(timestamp))
    }

    /**
     * Check if database has been synced at least once.
     */
    suspend fun hasData(): Boolean {
        return cdDao.getCount() > 0 || movieDao.getCount() > 0
    }
}

data class SyncResult(
    val cdAlbumCount: Int,
    val movieCount: Int
)
