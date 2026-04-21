package com.rexb.barcodelookup.data.models

import com.google.gson.annotations.SerializedName

/**
 * Represents a single movie/DVD entry from the movie JSON database.
 * Maps directly to the JSON structure in movie.json on S3.
 * Fields are nullable because Gson bypasses Kotlin's default values.
 */
data class DvdMovie(
    @SerializedName("barcode") val barcode: String? = "",
    @SerializedName("title") val title: String? = "",
    @SerializedName("director") val director: String? = "",
    @SerializedName("releaseYear") val releaseYear: String? = "",
    @SerializedName("runningTime") val runningTime: String? = "",
    @SerializedName("boxSet") val boxSet: String? = "",
    @SerializedName("edition") val edition: String? = "",
    @SerializedName("type") val type: String? = "movie"
)
