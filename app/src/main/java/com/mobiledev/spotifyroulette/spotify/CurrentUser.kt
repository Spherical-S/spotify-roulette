package com.mobiledev.spotifyroulette.spotify

import android.util.Log
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.mobiledev.spotifyroulette.network.GameManager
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

    private var isObserverRegistered = false
    private var isPaused = false

    // Register ProcessLifecycleOwner to pause song collection when app goes to background
    private fun registerLifecycleObserver() {
        if (isObserverRegistered) return
        isObserverRegistered = true

        CoroutineScope(Dispatchers.Main).launch {
            ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
                override fun onStart(owner: LifecycleOwner) {
                    Log.d(TAG, "App in foreground. Resuming song collection...")
                    resumeSongCollection()
                }

                override fun onStop(owner: LifecycleOwner) {
                    Log.d(TAG, "App in background/screen off. Pausing song collection...")
                    pauseSongCollection()
                }
            })
        }
    }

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

                registerLifecycleObserver()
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
        val service = SongCollectionService()
        songCollectionService = service
        isPaused = false
        startCollectionLoop(service, resetSongs = true)
    }

    private fun startCollectionLoop(service: SongCollectionService, resetSongs: Boolean) {
        songCollectionJob?.cancel()

        if (resetSongs) {
            userSongs.clear()
        }

        songCollectionJob = collectionScope.launch {
            if (resetSongs) {
                Log.d(TAG, "Initializing SongCollectionService...")
                service.initialize()
            }

            while (userSongs.size < MAX_SONGS && !isPaused) {
                Log.d(TAG, "Fetching next song batch...")
                val batch = service.fetchNextBatch()

                if (batch == null) {
                    Log.i(TAG, "Song collection methods exhausted. Total collected songs: ${userSongs.size}")
                    break
                }

                userSongs.addAll(batch)
                Log.i(TAG, "Added ${batch.size} songs. Total unique songs: ${userSongs.size}")

                // Synchronize new songs with host / host songMap
                GameManager.syncLocalSongsWithHost()

                delay(10_000L.milliseconds) // Fetch every 10 seconds
            }
            Log.i(TAG, "Song collection loop finished. Total collected songs: ${userSongs.size}")
        }
    }

    fun pauseSongCollection() {
        isPaused = true
        songCollectionJob?.cancel()
        Log.i(TAG, "Song collection paused while in background.")
    }

    fun resumeSongCollection() {
        if (!isPaused) return
        isPaused = false

        val service = songCollectionService ?: return
        if (id != null && userSongs.size < MAX_SONGS) {
            Log.i(TAG, "Resuming song collection in foreground...")
            startCollectionLoop(service, resetSongs = false)
        }
    }

    // Clear user data to log them out
    fun clearLoggedInUserData() {
        id = null
        displayName = null
        profilePicUrl = null
        isPremium = null
        isPaused = false
        songCollectionJob?.cancel()
        songCollectionJob = null
        songCollectionService = null
        userSongs.clear()
    }
}
