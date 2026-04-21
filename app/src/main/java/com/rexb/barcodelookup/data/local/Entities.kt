package com.rexb.barcodelookup.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room entity for cached CD album data.
 * Aggregated from track-level cd.json records.
 */
@Entity(tableName = "cd_albums")
data class CdAlbumEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val albumName: String,
    val artist: String,
    val contribArtist: String,
    val trackCount: Int,
    val barcode: String = "",        // UPC/EAN barcode from the JSON
    // Normalized fields for faster searching
    val albumNameNormalized: String,
    val artistNormalized: String,
    val cleanTitle: String    // Album title without artist prefix and year
)

/**
 * Room entity for cached DVD/movie data.
 */
@Entity(tableName = "movies")
data class MovieEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val director: String,
    val releaseYear: String,
    val runningTime: String,
    val boxSet: String,
    val edition: String,
    val barcode: String = "",        // UPC/EAN barcode from the JSON
    // Normalized fields for faster searching
    val titleNormalized: String,
    val directorNormalized: String
)
