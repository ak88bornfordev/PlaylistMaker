package com.practicum.playlistmaker

import android.os.Parcel
import android.os.Parcelable
import java.text.SimpleDateFormat
import java.util.Locale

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
    val previewUrl: String? = null,
) : Parcelable {
    constructor(parcel: Parcel) : this(
        trackName = parcel.readString(),
        artistName = parcel.readString(),
        trackTimeMillis = parcel.readValue(Long::class.java.classLoader) as? Long,
        artworkUrl100 = parcel.readString(),
        trackId = parcel.readLong(),
        collectionName = parcel.readString(),
        releaseDate = parcel.readString(),
        primaryGenreName = parcel.readString(),
        country = parcel.readString(),
        previewUrl = parcel.readString(),
    )

    override fun writeToParcel(parcel: Parcel, flags: Int) {
        parcel.writeString(trackName)
        parcel.writeString(artistName)
        parcel.writeValue(trackTimeMillis)
        parcel.writeString(artworkUrl100)
        parcel.writeLong(trackId)
        parcel.writeString(collectionName)
        parcel.writeString(releaseDate)
        parcel.writeString(primaryGenreName)
        parcel.writeString(country)
        parcel.writeString(previewUrl)
    }

    override fun describeContents(): Int = 0

    val formattedDuration: String
        get() = trackTimeMillis?.let {
            SimpleDateFormat("mm:ss", Locale.getDefault()).format(it)
        }.orEmpty()

    val releaseYear: String?
        get() = releaseDate?.takeIf { it.length >= RELEASE_YEAR_LENGTH }?.take(RELEASE_YEAR_LENGTH)

    val coverArtworkUrl: String?
        get() = artworkUrl100?.replaceAfterLast('/', COVER_ARTWORK_FILE_NAME)

    companion object {
        @JvmField
        val CREATOR = object : Parcelable.Creator<Track> {
            override fun createFromParcel(parcel: Parcel): Track = Track(parcel)

            override fun newArray(size: Int): Array<Track?> = arrayOfNulls(size)
        }

        private const val RELEASE_YEAR_LENGTH = 4
        private const val COVER_ARTWORK_FILE_NAME = "512x512bb.jpg"
    }
}
