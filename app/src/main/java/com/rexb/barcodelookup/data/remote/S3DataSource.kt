package com.rexb.barcodelookup.data.remote

import android.util.Log
import com.rexb.barcodelookup.BuildConfig
import com.rexb.barcodelookup.data.models.CdTrack
import com.rexb.barcodelookup.data.models.DvdMovie
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * Downloads and parses the CD and DVD JSON databases from S3.
 *
 * CONFIGURATION: Update the S3_BUCKET_URL in app/build.gradle.kts
 * with your actual S3 bucket URL.
 */
class S3DataSource {

    companion object {
        private const val TAG = "S3DataSource"
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)  // Large file, generous timeout
        .build()

    private val gson = Gson()

    /**
     * Download and parse cd.json from S3.
     * Returns a list of CdTrack objects (track-level records).
     */
    suspend fun downloadCdDatabase(): Result<List<CdTrack>> = withContext(Dispatchers.IO) {
        try {
            val url = "${BuildConfig.S3_BUCKET_URL}/${BuildConfig.S3_CD_JSON_PATH}"
            Log.d(TAG, "Downloading CD database from: $url")

            val request = Request.Builder()
                .url(url)
                .build()

            val response = client.newCall(request).execute()

            if (!response.isSuccessful) {
                return@withContext Result.failure(
                    Exception("Failed to download CD database: HTTP ${response.code}")
                )
            }

            val json = response.body?.string()
                ?: return@withContext Result.failure(Exception("Empty response body"))

            val type = object : TypeToken<List<CdTrack>>() {}.type
            val tracks: List<CdTrack> = gson.fromJson(json, type)
            Log.d(TAG, "Parsed ${tracks.size} CD tracks")

            Result.success(tracks)
        } catch (e: Exception) {
            Log.e(TAG, "Error downloading CD database", e)
            Result.failure(e)
        }
    }

    /**
     * Download and parse movie.json from S3.
     * Returns a list of DvdMovie objects.
     */
    suspend fun downloadMovieDatabase(): Result<List<DvdMovie>> = withContext(Dispatchers.IO) {
        try {
            val url = "${BuildConfig.S3_BUCKET_URL}/${BuildConfig.S3_MOVIE_JSON_PATH}"
            Log.d(TAG, "Downloading movie database from: $url")

            val request = Request.Builder()
                .url(url)
                .build()

            val response = client.newCall(request).execute()

            if (!response.isSuccessful) {
                return@withContext Result.failure(
                    Exception("Failed to download movie database: HTTP ${response.code}")
                )
            }

            val json = response.body?.string()
                ?: return@withContext Result.failure(Exception("Empty response body"))

            val type = object : TypeToken<List<DvdMovie>>() {}.type
            val movies: List<DvdMovie> = gson.fromJson(json, type)
            Log.d(TAG, "Parsed ${movies.size} movies")

            Result.success(movies)
        } catch (e: Exception) {
            Log.e(TAG, "Error downloading movie database", e)
            Result.failure(e)
        }
    }
}
