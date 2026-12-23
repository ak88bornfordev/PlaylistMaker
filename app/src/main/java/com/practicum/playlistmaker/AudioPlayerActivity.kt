package com.practicum.playlistmaker

import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.IntentCompat
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.bitmap.CenterCrop
import com.bumptech.glide.load.resource.bitmap.RoundedCorners
import java.text.SimpleDateFormat
import java.util.Locale

class AudioPlayerActivity : AppCompatActivity() {

    private val mediaPlayer = MediaPlayer()
    private val handler = Handler(Looper.getMainLooper())
    private val progressFormatter = SimpleDateFormat("mm:ss", Locale.getDefault())
    private var playerState = STATE_DEFAULT

    private lateinit var playButton: ImageButton
    private lateinit var playbackProgressTextView: TextView

    private val updateProgressRunnable = object : Runnable {
        override fun run() {
            if (playerState != STATE_PLAYING) return

            playbackProgressTextView.text = progressFormatter.format(mediaPlayer.currentPosition)
            handler.postDelayed(this, PLAYBACK_PROGRESS_UPDATE_DELAY)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_audio_player)
        findViewById<View>(R.id.root).applySystemBarsPadding()

        playButton = findViewById(R.id.playButton)
        playbackProgressTextView = findViewById(R.id.playbackProgressTextView)
        findViewById<ImageButton>(R.id.back_button).setOnClickListener { finish() }

        val track = IntentCompat.getParcelableExtra(intent, EXTRA_TRACK, Track::class.java)
        if (track == null) {
            finish()
            return
        }
        bindTrack(track)
        preparePlayer(track.previewUrl)
        playButton.setOnClickListener { playbackControl() }
    }

    override fun onPause() {
        super.onPause()
        pausePlayer()
    }

    override fun onDestroy() {
        handler.removeCallbacks(updateProgressRunnable)
        mediaPlayer.release()
        super.onDestroy()
    }

    private fun preparePlayer(previewUrl: String?) {
        if (previewUrl.isNullOrBlank()) {
            playButton.isEnabled = false
            return
        }

        mediaPlayer.setOnPreparedListener {
            playButton.isEnabled = true
            playerState = STATE_PREPARED
        }
        mediaPlayer.setOnCompletionListener {
            playerState = STATE_PREPARED
            showPlayButton()
            stopProgressUpdates()
            playbackProgressTextView.setText(R.string.playback_progress_placeholder)
        }
        mediaPlayer.setOnErrorListener { _, _, _ ->
            playerState = STATE_DEFAULT
            playButton.isEnabled = false
            showPlayButton()
            stopProgressUpdates()
            playbackProgressTextView.setText(R.string.playback_progress_placeholder)
            true
        }
        mediaPlayer.setDataSource(previewUrl)
        mediaPlayer.prepareAsync()
    }

    private fun playbackControl() {
        when (playerState) {
            STATE_PLAYING -> pausePlayer()
            STATE_PREPARED, STATE_PAUSED -> startPlayer()
        }
    }

    private fun startPlayer() {
        mediaPlayer.start()
        playerState = STATE_PLAYING
        playButton.setImageResource(R.drawable.ic_pause)
        playButton.contentDescription = getString(R.string.pause)
        handler.removeCallbacks(updateProgressRunnable)
        handler.post(updateProgressRunnable)
    }

    private fun pausePlayer() {
        if (playerState != STATE_PLAYING) return

        mediaPlayer.pause()
        playerState = STATE_PAUSED
        showPlayButton()
        stopProgressUpdates()
    }

    private fun showPlayButton() {
        playButton.setImageResource(R.drawable.ic_play)
        playButton.contentDescription = getString(R.string.play)
    }

    private fun stopProgressUpdates() {
        handler.removeCallbacks(updateProgressRunnable)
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
        private const val STATE_DEFAULT = 0
        private const val STATE_PREPARED = 1
        private const val STATE_PLAYING = 2
        private const val STATE_PAUSED = 3
        private const val PLAYBACK_PROGRESS_UPDATE_DELAY = 300L

        fun createIntent(context: Context, track: Track): Intent =
            Intent(context, AudioPlayerActivity::class.java).putExtra(EXTRA_TRACK, track)
    }
}
