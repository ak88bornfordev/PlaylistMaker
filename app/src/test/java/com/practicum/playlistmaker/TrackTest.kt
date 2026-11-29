package com.practicum.playlistmaker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TrackTest {

    @Test
    fun coverArtworkUrlUsesHighResolutionImage() {
        val track = track(
            artworkUrl100 = "https://example.com/artwork/100x100bb.jpg",
        )

        assertEquals("https://example.com/artwork/512x512bb.jpg", track.coverArtworkUrl)
    }

    @Test
    fun coverArtworkUrlIsNullWhenArtworkIsMissing() {
        assertNull(track(artworkUrl100 = null).coverArtworkUrl)
    }

    @Test
    fun releaseYearIsTakenFromReleaseDate() {
        assertEquals("1965", track(releaseDate = "1965-09-13T07:00:00Z").releaseYear)
    }

    @Test
    fun releaseYearIsNullWhenReleaseDateIsMissing() {
        assertNull(track(releaseDate = null).releaseYear)
    }

    @Test
    fun durationIsFormattedAsMinutesAndSeconds() {
        assertEquals("05:35", track(trackTimeMillis = 335_000).formattedDuration)
    }

    private fun track(
        artworkUrl100: String? = null,
        releaseDate: String? = null,
        trackTimeMillis: Long? = null,
    ) = Track(
        trackName = "Yesterday",
        artistName = "The Beatles",
        trackTimeMillis = trackTimeMillis,
        artworkUrl100 = artworkUrl100,
        trackId = 1,
        releaseDate = releaseDate,
    )
}
