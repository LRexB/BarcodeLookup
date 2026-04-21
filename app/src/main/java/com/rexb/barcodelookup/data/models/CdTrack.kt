package com.rexb.barcodelookup.data.models

import com.google.gson.annotations.SerializedName

/**
 * Represents a single track from the CD JSON database.
 * Maps directly to the JSON structure in cd.json on S3.
 * Fields are nullable because Gson bypasses Kotlin's default values.
 */
data class CdTrack(
    @SerializedName("albumName") val albumName: String? = "",
    @SerializedName("artist") val artist: String? = "",
    @SerializedName("barcode") val barcode: String? = "",
    @SerializedName("contribArtist") val contribArtist: String? = "",
    @SerializedName("position") val position: String? = "",
    @SerializedName("songLength") val songLength: String? = "",
    @SerializedName("songTitle") val songTitle: String? = "",
    @SerializedName("type") val type: String? = "CD"
)
