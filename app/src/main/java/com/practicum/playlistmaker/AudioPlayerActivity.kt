package com.practicum.playlistmaker

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.bitmap.CenterCrop
import com.bumptech.glide.load.resource.bitmap.RoundedCorners

class AudioPlayerActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_audio_player)
        findViewById<View>(R.id.root).applySystemBarsPadding()

        findViewById<ImageButton>(R.id.back_button).setOnClickListener { finish() }

        val track = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getSerializableExtra(EXTRA_TRACK, Track::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getSerializableExtra(EXTRA_TRACK) as? Track
        }
        if (track == null) {
            finish()
            return
        }
        bindTrack(track)
    }

    private fun bindTrack(track: Track) {
        findViewById<TextView>(R.id.trackNameTextView).text = track.trackName.orEmpty()
        findViewById<TextView>(R.id.artistNameTextView).text = track.artistName.orEmpty()
        findViewById<TextView>(R.id.durationTextView).text = track.formattedDuration
        findViewById<TextView>(R.id.genreTextView).text = track.primaryGenreName.orEmpty()
        findViewById<TextView>(R.id.countryTextView).text = track.country.orEmpty()

        bindOptionalText(
            label = findViewById(R.id.albumLabel),
            value = findViewById(R.id.albumTextView),
            text = track.collectionName,
        )
        bindOptionalText(
            label = findViewById(R.id.yearLabel),
            value = findViewById(R.id.yearTextView),
            text = track.releaseYear,
        )

        val artworkImageView = findViewById<ImageView>(R.id.artworkImageView)
        val cornerRadius = resources.getDimensionPixelSize(R.dimen.player_artwork_corner_radius)
        Glide.with(artworkImageView)
            .load(track.coverArtworkUrl)
            .placeholder(R.drawable.ic_track_placeholder)
            .error(R.drawable.ic_track_placeholder)
            .transform(CenterCrop(), RoundedCorners(cornerRadius))
            .into(artworkImageView)
    }

    private fun bindOptionalText(label: TextView, value: TextView, text: String?) {
        val visibility = if (text.isNullOrBlank()) View.GONE else View.VISIBLE
        label.visibility = visibility
        value.visibility = visibility
        value.text = text.orEmpty()
    }

    companion object {
        private const val EXTRA_TRACK = "com.practicum.playlistmaker.extra.TRACK"

        fun createIntent(context: Context, track: Track): Intent =
            Intent(context, AudioPlayerActivity::class.java).putExtra(EXTRA_TRACK, track)
    }
}
