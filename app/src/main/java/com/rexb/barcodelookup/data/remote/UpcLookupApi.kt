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
 * General UPC/EAN product lookup API for identifying DVDs and other media.
 *
 * Uses UPCitemdb.com free tier (1,500 lookups/month).
 * Docs: https://www.upcitemdb.com/wp/docs/main/development/
 */
class UpcLookupApi private constructor(private val client: OkHttpClient) {

    companion object {
        private const val TAG = "UpcLookupApi"
        private const val BASE_URL = "https://api.upcitemdb.com/prod/trial/lookup"

        fun create(): UpcLookupApi {
            val client = OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .build()
            return UpcLookupApi(client)
        }
    }

    suspend fun lookupByBarcode(barcode: String): BarcodeProduct? = withContext(Dispatchers.IO) {
        try {
            val url = "$BASE_URL?upc=$barcode"
            Log.d(TAG, "Querying UPCitemdb: $url")

            val request = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .header("Content-Type", "application/json")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    Log.w(TAG, "UPCitemdb returned HTTP ${response.code}")
                    return@withContext null
                }

                val json = response.body?.string() ?: return@withContext null
                val result = Gson().fromJson(json, JsonObject::class.java)

                val items = result.getAsJsonArray("items")
                if (items == null || items.size() == 0) {
                    Log.d(TAG, "No items found for barcode: $barcode")
                    return@withContext null
                }

                val item = items[0].asJsonObject
                val title = item.get("title")?.asString ?: return@withContext null
                val brand = item.get("brand")?.asString ?: ""
                val category = item.get("category")?.asString ?: ""

                val isDvd = category.lowercase().let {
                    it.contains("dvd") || it.contains("blu-ray") || it.contains("movie") ||
                            it.contains("video") || it.contains("film")
                } || title.lowercase().let {
                    it.contains("dvd") || it.contains("blu-ray")
                }

                val isCd = category.lowercase().let {
                    it.contains("music") || it.contains("cd") || it.contains("audio") ||
                            it.contains("album")
                }

                val mediaType = when {
                    isCd -> MediaType.CD
                    isDvd -> MediaType.DVD
                    else -> MediaType.UNKNOWN
                }

                val cleanTitle = title
                    .replace(Regex("\\s*\\[?(DVD|Blu-ray|Blu-Ray|BD|CD|Audio)\\]?\\s*$", RegexOption.IGNORE_CASE), "")
                    .replace(Regex("\\s*\\(?(DVD|Blu-ray|Blu-Ray|BD|CD|Audio)\\)?\\s*$", RegexOption.IGNORE_CASE), "")
                    .trim()

                Log.d(TAG, "Found: $cleanTitle (brand: $brand, category: $category, type: $mediaType)")

                BarcodeProduct(
                    barcode = barcode,
                    title = cleanTitle,
                    artist = if (isCd) brand else null,
                    albumTitle = if (isCd) cleanTitle else null,
                    year = null,
                    mediaType = mediaType,
                    source = "UPCitemdb"
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error looking up barcode: $barcode", e)
            null
        }
    }
}
