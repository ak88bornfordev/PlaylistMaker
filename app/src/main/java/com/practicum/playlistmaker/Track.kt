package com.practicum.playlistmaker

import android.os.Parcelable
import kotlinx.parcelize.Parcelize
import java.text.SimpleDateFormat
import java.util.Locale

@Parcelize
data class Track(
    val trackName: String?,
    val artistName: String?,
    val trackTimeMillis: Long?,
    val artworkUrl100: String?,
    val trackId: Long,
    val collectionName: String? = null,
    val releaseDate: String? = null,
    val primaryGenreName: String? = null,
    val country: String? = null,
) : Parcelable {
    val formattedDuration: String
        get() = trackTimeMillis?.let {
            SimpleDateFormat("mm:ss", Locale.getDefault()).format(it)
        }.orEmpty()

    val releaseYear: String?
        get() = releaseDate?.takeIf { it.length >= RELEASE_YEAR_LENGTH }?.take(RELEASE_YEAR_LENGTH)

    val coverArtworkUrl: String?
        get() = artworkUrl100?.replaceAfterLast('/', COVER_ARTWORK_FILE_NAME)

    private companion object {
        const val RELEASE_YEAR_LENGTH = 4
        const val COVER_ARTWORK_FILE_NAME = "512x512bb.jpg"
    }
}
