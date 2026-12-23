package com.practicum.playlistmaker

import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.RecyclerView
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class SearchActivity : AppCompatActivity() {

    private var searchText: String = SEARCH_TEXT_DEF
    private var lastQuery: String = SEARCH_TEXT_DEF
    private var currentCall: Call<TracksResponse>? = null
    private var isClickAllowed = true

    private val handler = Handler(Looper.getMainLooper())
    private val searchRunnable = Runnable { searchTracks(searchText) }
    private val clickDebounceRunnable = Runnable { isClickAllowed = true }

    private lateinit var searchEditText: EditText
    private lateinit var tracksRecyclerView: RecyclerView
    private lateinit var placeholderLayout: LinearLayout
    private lateinit var placeholderImage: ImageView
    private lateinit var placeholderText: TextView
    private lateinit var retryButton: Button
    private lateinit var historyLayout: View
    private lateinit var progressBar: ProgressBar
    private lateinit var searchHistory: SearchHistory

    private val trackAdapter = TrackAdapter { track ->
        if (clickDebounce()) openAudioPlayer(track)
    }
    private val historyAdapter = TrackAdapter { track ->
        if (clickDebounce()) openAudioPlayer(track)
    }
    private val iTunesApi: ITunesApi by lazy {
        Retrofit.Builder()
            .baseUrl(ITUNES_BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ITunesApi::class.java)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_search)
        findViewById<View>(R.id.root).applySystemBarsPadding()

        searchEditText = findViewById(R.id.searchEditText)
        tracksRecyclerView = findViewById(R.id.tracksRecyclerView)
        placeholderLayout = findViewById(R.id.placeholderLayout)
        placeholderImage = findViewById(R.id.placeholderImage)
        placeholderText = findViewById(R.id.placeholderText)
        retryButton = findViewById(R.id.retryButton)
        historyLayout = findViewById(R.id.historyLayout)
        progressBar = findViewById(R.id.progressBar)
        val historyRecyclerView = findViewById<RecyclerView>(R.id.historyRecyclerView)
        val clearHistoryButton = findViewById<Button>(R.id.clearHistoryButton)
        val clearButton = findViewById<ImageView>(R.id.clearButton)

        searchHistory = SearchHistory(
            getSharedPreferences(SEARCH_HISTORY_PREFERENCES, MODE_PRIVATE)
        )
        tracksRecyclerView.adapter = trackAdapter
        historyRecyclerView.adapter = historyAdapter

        findViewById<ImageButton>(R.id.back_button).setOnClickListener { finish() }

        clearHistoryButton.setOnClickListener {
            searchHistory.clear()
            historyAdapter.updateTracks(emptyList())
            historyLayout.visibility = View.GONE
        }

        clearButton.setOnClickListener {
            searchEditText.setText("")
            hideKeyboard(searchEditText)
            searchEditText.clearFocus()
        }

        retryButton.setOnClickListener {
            searchTracks(lastQuery)
        }

        searchEditText.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                hideKeyboard(searchEditText)
                searchTracks(searchEditText.text.toString())
                true
            } else {
                false
            }
        }

        searchEditText.setOnFocusChangeListener { _, _ ->
            updateSearchHistoryVisibility()
        }

        val searchTextWatcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                clearButton.visibility = clearButtonVisibility(s)
                searchText = s?.toString() ?: SEARCH_TEXT_DEF
                handler.removeCallbacks(searchRunnable)
                if (s.isNullOrEmpty()) {
                    clearSearchResults()
                } else {
                    handler.postDelayed(searchRunnable, SEARCH_DEBOUNCE_DELAY)
                }
                updateSearchHistoryVisibility()
            }

            override fun afterTextChanged(s: Editable?) = Unit
        }
        searchEditText.addTextChangedListener(searchTextWatcher)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(SEARCH_TEXT_KEY, searchText)
    }

    override fun onRestoreInstanceState(savedInstanceState: Bundle) {
        super.onRestoreInstanceState(savedInstanceState)
        searchText = savedInstanceState.getString(SEARCH_TEXT_KEY, SEARCH_TEXT_DEF)
        searchEditText.setText(searchText)
        searchEditText.setSelection(searchText.length)
    }

    override fun onDestroy() {
        handler.removeCallbacks(searchRunnable)
        handler.removeCallbacks(clickDebounceRunnable)
        cancelCurrentCall()
        super.onDestroy()
    }

    private fun searchTracks(query: String) {
        handler.removeCallbacks(searchRunnable)
        val normalizedQuery = query.trim()
        if (normalizedQuery.isEmpty()) {
            clearSearchResults()
            return
        }

        lastQuery = normalizedQuery
        cancelCurrentCall()
        trackAdapter.updateTracks(emptyList())
        tracksRecyclerView.visibility = View.GONE
        placeholderLayout.visibility = View.GONE
        historyLayout.visibility = View.GONE
        progressBar.visibility = View.VISIBLE

        val call = iTunesApi.search(normalizedQuery)
        currentCall = call
        call.enqueue(object : Callback<TracksResponse> {
            override fun onResponse(
                call: Call<TracksResponse>,
                response: Response<TracksResponse>,
            ) {
                if (call !== currentCall) return
                currentCall = null

                if (response.isSuccessful) {
                    val tracks = response.body()?.results.orEmpty()
                    if (tracks.isEmpty()) {
                        showNoResults()
                    } else {
                        showTracks(tracks)
                    }
                } else {
                    showError()
                }
            }

            override fun onFailure(call: Call<TracksResponse>, t: Throwable) {
                if (call !== currentCall) return
                currentCall = null
                showError()
            }
        })
    }

    private fun showTracks(tracks: List<Track>) {
        trackAdapter.updateTracks(tracks)
        progressBar.visibility = View.GONE
        placeholderLayout.visibility = View.GONE
        tracksRecyclerView.visibility = View.VISIBLE
    }

    private fun showNoResults() {
        showPlaceholder(
            imageRes = R.drawable.ic_no_results,
            messageRes = R.string.nothing_found,
            showRetry = false,
        )
    }

    private fun showError() {
        showPlaceholder(
            imageRes = R.drawable.ic_search_error,
            messageRes = R.string.connection_error,
            showRetry = true,
        )
    }

    private fun showPlaceholder(imageRes: Int, messageRes: Int, showRetry: Boolean) {
        trackAdapter.updateTracks(emptyList())
        progressBar.visibility = View.GONE
        tracksRecyclerView.visibility = View.GONE
        placeholderImage.setImageResource(imageRes)
        placeholderText.setText(messageRes)
        retryButton.visibility = if (showRetry) View.VISIBLE else View.GONE
        placeholderLayout.visibility = View.VISIBLE
    }

    private fun clearSearchResults() {
        handler.removeCallbacks(searchRunnable)
        cancelCurrentCall()
        trackAdapter.updateTracks(emptyList())
        progressBar.visibility = View.GONE
        tracksRecyclerView.visibility = View.GONE
        placeholderLayout.visibility = View.GONE
    }

    private fun updateSearchHistoryVisibility() {
        if (!searchEditText.hasFocus() || searchEditText.text.isNotEmpty()) {
            historyLayout.visibility = View.GONE
            return
        }

        val historyTracks = searchHistory.getTracks()
        historyAdapter.updateTracks(historyTracks)
        historyLayout.visibility = if (historyTracks.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun clickDebounce(): Boolean {
        if (!isClickAllowed) return false

        isClickAllowed = false
        handler.removeCallbacks(clickDebounceRunnable)
        handler.postDelayed(clickDebounceRunnable, CLICK_DEBOUNCE_DELAY)
        return true
    }

    private fun openAudioPlayer(track: Track) {
        searchHistory.addTrack(track)
        updateSearchHistoryVisibility()
        startActivity(AudioPlayerActivity.createIntent(this, track))
    }

    private fun cancelCurrentCall() {
        val call = currentCall
        currentCall = null
        call?.cancel()
    }

    private fun clearButtonVisibility(s: CharSequence?): Int =
        if (s.isNullOrEmpty()) View.GONE else View.VISIBLE

    private fun hideKeyboard(view: View) {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.hideSoftInputFromWindow(view.windowToken, 0)
    }

    companion object {
        private const val SEARCH_TEXT_KEY = "SEARCH_TEXT"
        private const val SEARCH_TEXT_DEF = ""
        private const val SEARCH_HISTORY_PREFERENCES = "search_history_preferences"
        private const val ITUNES_BASE_URL = "https://itunes.apple.com"
        private const val SEARCH_DEBOUNCE_DELAY = 2_000L
        private const val CLICK_DEBOUNCE_DELAY = 1_000L
    }
}
