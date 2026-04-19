package com.rexb.barcodelookup

import android.app.Application
import com.rexb.barcodelookup.data.local.AppDatabase
import com.rexb.barcodelookup.data.remote.MusicBrainzApi
import com.rexb.barcodelookup.data.remote.S3DataSource
import com.rexb.barcodelookup.data.remote.UpcLookupApi
import com.rexb.barcodelookup.data.repository.BarcodeRepository
import com.rexb.barcodelookup.data.repository.MediaRepository

/**
 * Application class providing manual dependency injection.
 * Keeps things simple without Hilt/Dagger for a focused single-purpose app.
 */
class BarcodeLookupApp : Application() {

    // Database
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }

    // Remote sources
    val musicBrainzApi: MusicBrainzApi by lazy { MusicBrainzApi.create() }
    val upcLookupApi: UpcLookupApi by lazy { UpcLookupApi.create() }
    val s3DataSource: S3DataSource by lazy { S3DataSource() }

    // Repositories
    val mediaRepository: MediaRepository by lazy {
        MediaRepository(
            cdDao = database.cdDao(),
            movieDao = database.movieDao(),
            s3DataSource = s3DataSource,
            context = this
        )
    }

    val barcodeRepository: BarcodeRepository by lazy {
        BarcodeRepository(
            musicBrainzApi = musicBrainzApi,
            upcLookupApi = upcLookupApi
        )
    }
}
