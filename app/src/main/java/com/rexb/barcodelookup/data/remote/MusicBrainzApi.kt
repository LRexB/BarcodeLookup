package com.rexb.barcodelookup.data.remote

import android.util.Log
import com.rexb.barcodelookup.data.models.BarcodeProduct
import com.rexb.barcodelookup.data.models.MediaType
import com.google.gson.Gson
import com.google.gson.JsonObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * MusicBrainz API client for looking up CD releases by barcode (UPC/EAN).
 *
 * API docs: https://musicbrainz.org/doc/MusicBrainz_API
 * Rate limit: 1 request per second, requires User-Agent header.
 */
class MusicBrainzApi private constructor(private val client: OkHttpClient) {

    companion object {
        private const val TAG = "MusicBrainzApi"
        private const val BASE_URL = "https://musicbrainz.org/ws/2"
        private const val USER_AGENT = "MediaLookup/1.0.0 (barcode-scanner-app)"

        fun create(): MusicBrainzApi {
            val client = OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .build()
            return MusicBrainzApi(client)
        }
    }

    /**
     * Look up a release by barcode (UPC-A 12-digit or EAN-13).
     * Returns product info if found, null otherwise.
     */
    suspend fun lookupByBarcode(barcode: String): BarcodeProduct? = withContext(Dispatchers.IO) {
        try {
            // Try original barcode first
            var product = queryBarcode(barcode)
            if (product != null) return@withContext product

            // If 12-digit UPC, try as 13-digit EAN (prepend 0)
            if (barcode.length == 12) {
                product = queryBarcode("0$barcode")
                if (product != null) return@withContext product
            }

            // If 13-digit EAN starting with 0, try as 12-digit UPC (strip leading 0)
            if (barcode.length == 13 && barcode.startsWith("0")) {
                product = queryBarcode(barcode.substring(1))
                if (product != null) return@withContext product
            }

            null
        } catch (e: Exception) {
            Log.e(TAG, "Error looking up barcode: $barcode", e)
            null
        }
    }

    private fun queryBarcode(barcode: String): BarcodeProduct? {
        val url = "$BASE_URL/release/?query=barcode:$barcode&fmt=json&limit=1"
        Log.d(TAG, "Querying MusicBrainz: $url")

        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Accept", "application/json")
            .build()

        return client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                Log.w(TAG, "MusicBrainz returned HTTP ${response.code}")
                return null
            }

            val json = response.body?.string() ?: return null
            val result = Gson().fromJson(json, JsonObject::class.java)

            val releases = result.getAsJsonArray("releases")
            if (releases == null || releases.size() == 0) {
                Log.d(TAG, "No releases found for barcode: $barcode")
                return null
            }

            val release = releases[0].asJsonObject
            val title = release.get("title")?.asString ?: return null

            val artistCredit = release.getAsJsonArray("artist-credit")
            val artist = if (artistCredit != null && artistCredit.size() > 0) {
                val artistObj = artistCredit[0].asJsonObject
                artistObj.get("name")?.asString ?: ""
            } else ""

            val date = release.get("date")?.asString ?: ""
            val year = if (date.length >= 4) date.substring(0, 4) else ""

            Log.d(TAG, "Found: $artist - $title ($year)")

            BarcodeProduct(
                barcode = barcode,
                title = "$artist - $title",
                artist = artist,
                albumTitle = title,
                year = year,
                mediaType = MediaType.CD,
                source = "MusicBrainz"
            )
        }
    }
}
