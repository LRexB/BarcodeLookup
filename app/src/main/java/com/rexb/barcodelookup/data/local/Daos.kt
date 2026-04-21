package com.rexb.barcodelookup.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface CdDao {
    @Query("SELECT * FROM cd_albums")
    suspend fun getAllAlbums(): List<CdAlbumEntity>

    @Query("SELECT * FROM cd_albums WHERE barcode = :barcode AND barcode != ''")
    suspend fun findByBarcode(barcode: String): List<CdAlbumEntity>

    @Query("SELECT * FROM cd_albums WHERE artistNormalized LIKE '%' || :query || '%' OR albumNameNormalized LIKE '%' || :query || '%' OR cleanTitle LIKE '%' || :query || '%'")
    suspend fun searchAlbums(query: String): List<CdAlbumEntity>

    @Query("SELECT * FROM cd_albums WHERE artistNormalized LIKE '%' || :artist || '%'")
    suspend fun searchByArtist(artist: String): List<CdAlbumEntity>

    @Query("SELECT * FROM cd_albums WHERE cleanTitle LIKE '%' || :title || '%' OR albumNameNormalized LIKE '%' || :title || '%'")
    suspend fun searchByAlbumTitle(title: String): List<CdAlbumEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(albums: List<CdAlbumEntity>)

    @Query("DELETE FROM cd_albums")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM cd_albums")
    suspend fun getCount(): Int
}

@Dao
interface MovieDao {
    @Query("SELECT * FROM movies")
    suspend fun getAllMovies(): List<MovieEntity>

    @Query("SELECT * FROM movies WHERE barcode = :barcode AND barcode != ''")
    suspend fun findByBarcode(barcode: String): List<MovieEntity>

    @Query("SELECT * FROM movies WHERE titleNormalized LIKE '%' || :query || '%' OR directorNormalized LIKE '%' || :query || '%'")
    suspend fun searchMovies(query: String): List<MovieEntity>

    @Query("SELECT * FROM movies WHERE titleNormalized LIKE '%' || :title || '%'")
    suspend fun searchByTitle(title: String): List<MovieEntity>

    @Query("SELECT * FROM movies WHERE directorNormalized LIKE '%' || :director || '%'")
    suspend fun searchByDirector(director: String): List<MovieEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(movies: List<MovieEntity>)

    @Query("DELETE FROM movies")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM movies")
    suspend fun getCount(): Int
}
