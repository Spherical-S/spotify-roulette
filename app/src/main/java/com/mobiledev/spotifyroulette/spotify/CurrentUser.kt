package com.mobiledev.spotifyroulette.spotify

import android.util.Log
import com.mobiledev.spotifyroulette.spotify.model.Song
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Collections
import kotlin.time.Duration.Companion.milliseconds

// Information about the currently logged-in user
object CurrentUser {
    private const val TAG = "CurrentUser"

    private const val MAX_SONGS = 1000

    var id: String? = null
        private set

    var displayName: String? = null
        private set

    var profilePicUrl: String? = null
        private set

    var isPremium: Boolean? = null
        private set

    // Thread-safe set of unique song objects collected for this user
    val userSongs: MutableSet<Song> = Collections.synchronizedSet(LinkedHashSet<Song>())

    private var songCollectionService: SongCollectionService? = null
    private var songCollectionJob: Job? = null
    private val collectionScope = CoroutineScope(Dispatchers.IO)

    // Call web API to get the user's profile data
    suspend fun populateData(): Boolean {
        Log.d(TAG, "Starting data population")
        try {
            val response = SpotifyWebClient.apiService.getCurrentUserProfile()

            if (response.isSuccessful) {
                val profileData = response.body()
                id = profileData?.id
                displayName = profileData?.displayName
                profilePicUrl = profileData?.images?.firstOrNull()?.url
                isPremium = profileData?.product == "premium"

                Log.i(TAG, "Logged in as $displayName")

                // Initialize SongCollectionService and start background fetching
                startSongCollection()
                return true
            } else {
                Log.d(TAG, "Received unsuccessful response when fetching profile data")
                return false
            }

        } catch (e: Exception) {
            Log.e(TAG, "Error fetching profile data: ${e.message}")
            return false
        }
    }

    private fun startSongCollection() {
        // Cancel any existing collection job and reset song set
        songCollectionJob?.cancel()
        userSongs.clear()

        val songCollectionService = SongCollectionService()

        songCollectionJob = collectionScope.launch {
            Log.d(TAG, "Initializing SongCollectionService...")
            songCollectionService.initialize()

            while (userSongs.size < MAX_SONGS) {
                Log.d(TAG, "Fetching next song batch...")
                val batch = songCollectionService.fetchNextBatch()

                if (batch == null) {
                    Log.i(TAG, "Song collection methods exhausted. Total collected songs: ${userSongs.size}")
                    break
                }

                for (song in batch) {
                    Log.d(TAG, "Adding song: ${song.name}")
                }

                userSongs.addAll(batch)
                Log.i(TAG, "Added ${batch.size} songs. Total unique songs: ${userSongs.size}")

                delay(10_000L.milliseconds) // Fetch every 10 seconds
            }
            Log.i(TAG, "Song collection complete. Total collected songs: ${userSongs.size}")
        }
    }

    // Clear user data to log them out
    fun clearLoggedInUserData() {
        id = null
        displayName = null
        profilePicUrl = null
        isPremium = null
        songCollectionJob?.cancel()
        songCollectionJob = null
        songCollectionService = null
        userSongs.clear()
    }
}
