package com.mobiledev.spotifyroulette.spotify

import android.util.Log
import com.mobiledev.spotifyroulette.spotify.model.Song
import com.mobiledev.spotifyroulette.spotify.model.TrackObject

class SongCollectionService {

    // Helper data class to track progress per playlist
    data class PlaylistTracker(
        val id: String,
        val totalSongs: Int,
        var songsReceivedSoFar: Int = 0,
    ) {
        val remainingSongs: Int
            get() = totalSongs - songsReceivedSoFar
    }

    private val activeCategories = mutableListOf("SAVED_TRACKS", "PLAYLIST", "TOP_TRACKS")

    // Progress trackers for Saved Tracks
    private var savedTracksTotal = -1
    private var savedTracksReceived = 0

    // Progress trackers for Top Tracks
    private var topTracksTotal = -1
    private var topTracksReceived = 0

    // List of eligible user playlists
    private val playlists = mutableListOf<PlaylistTracker>()

    // Fetches the users playlists to populate the pool
    suspend fun initialize() {
        try {
            val response = SpotifyWebClient.apiService.getUserPlaylists()
            val body = response.body()
            if (response.isSuccessful && (body != null)) {
                body.items.forEach { playlist ->
                    val total = playlist.tracks?.total ?: 0
                    if (total >= 10) {
                        playlists.add(PlaylistTracker(id = playlist.id, totalSongs = total))
                    }
                }
            } else {
                Log.d(TAG, "Failed to fetch user playlists")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error initializing playlists: ${e.message}")
        }

        // If no playlists with >= 10 tracks exist, or call failed, remove PLAYLIST category
        if (playlists.isEmpty()) {
            activeCategories.remove("PLAYLIST")
        }
    }

    // Fetches the next batch of up to 50 songs using a randomly selected active method.
    // Returns null if all collection methods are exhausted.
    suspend fun fetchNextBatch(): List<Song>? {
        if (activeCategories.isEmpty()) {
            Log.i(TAG, "All song collection methods are exhausted.")
            return null
        }

        return when (activeCategories.random()) {
            "SAVED_TRACKS" -> fetchSavedTracksBatch()
            "TOP_TRACKS" -> fetchTopTracksBatch()
            "PLAYLIST" -> fetchPlaylistBatch()
            else -> null
        }
    }

    private suspend fun fetchSavedTracksBatch(): List<Song>? {
        Log.d(TAG, "Fetching saved tracks batch...")
        try {
            val response = SpotifyWebClient.apiService.getSavedTracks(offset = savedTracksReceived)
            val body = response.body()
            if (response.isSuccessful && (body != null)) {
                if (savedTracksTotal == -1) {
                    savedTracksTotal = body.total
                }

                val validSongs = body.items.mapNotNull { item ->
                    val track = item.track
                    if (isPlayableSong(track)) {
                        trackToSong(track!!)
                    } else {
                        null
                    }
                }

                savedTracksReceived += 50

                if ((savedTracksReceived >= savedTracksTotal) || body.items.isEmpty()) {
                    activeCategories.remove("SAVED_TRACKS")
                }

                return validSongs
            } else {
                Log.d(TAG, "Unsuccessful response fetching saved tracks: ${response.code()}")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching saved tracks batch: ${e.message}")
            // Return empty list on transient network error without removing category permanently
            return emptyList()
        }

        activeCategories.remove("SAVED_TRACKS")
        return fetchNextBatch() // Retry with another category
    }

    private suspend fun fetchTopTracksBatch(): List<Song>? {
        Log.d(TAG, "Fetching top tracks batch...")
        try {
            val response = SpotifyWebClient.apiService.getTopTracks(offset = topTracksReceived)
            val body = response.body()
            if (response.isSuccessful && (body != null)) {
                if (topTracksTotal == -1) {
                    topTracksTotal = body.total
                }

                val validSongs = body.items.mapNotNull { track ->
                    if (isPlayableSong(track)) {
                        trackToSong(track)
                    } else {
                        null
                    }
                }

                topTracksReceived += 50

                if ((topTracksReceived >= topTracksTotal) || body.items.isEmpty()) {
                    activeCategories.remove("TOP_TRACKS")
                }

                return validSongs
            } else {
                Log.d(TAG, "Unsuccessful response fetching top tracks: ${response.code()}")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching top tracks batch: ${e.message}")
            // Return empty list on transient network error without removing category permanently
            return emptyList()
        }

        activeCategories.remove("TOP_TRACKS")
        return fetchNextBatch() // Retry with another category
    }

    private suspend fun fetchPlaylistBatch(): List<Song>? {
        Log.d(TAG, "Fetching playlist batch...")

        // Find playlists with at least 10 remaining songs
        val eligiblePlaylists = playlists.filter { it.remainingSongs >= 10 }

        if (eligiblePlaylists.isEmpty()) {
            activeCategories.remove("PLAYLIST")
            return fetchNextBatch() // Retry with another category
        }

        // Select the playlist with the maximum remaining songs
        val targetPlaylist = eligiblePlaylists.maxByOrNull { it.remainingSongs }!!

        try {
            val response = SpotifyWebClient.apiService.getPlaylistTracks(
                playlistId = targetPlaylist.id,
                offset = targetPlaylist.songsReceivedSoFar,
            )
            val body = response.body()

            if (response.isSuccessful && (body != null)) {
                val validSongs = body.items.mapNotNull { item ->
                    val track = item.item
                    if (isPlayableSong(track)) {
                        trackToSong(track!!)
                    } else {
                        null
                    }
                }

                targetPlaylist.songsReceivedSoFar += 50

                return validSongs
            } else {
                Log.d(TAG, "Unsuccessful response for playlist ${targetPlaylist.id}. Removing from eligible playlists.")
                playlists.remove(targetPlaylist)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching playlist tracks batch: ${e.message}")
            // Return empty list on transient network error without removing playlist permanently
            return emptyList()
        }

        // On error or removal, check if any playlists remain eligible
        if (playlists.none { it.remainingSongs >= 10 }) {
            activeCategories.remove("PLAYLIST")
        }
        return fetchNextBatch() // Retry with another category
    }

    private fun isPlayableSong(track: TrackObject?): Boolean {
        if (track == null) return false
        if (track.id.isNullOrEmpty() || track.name.isNullOrEmpty()) return false
        if ((track.type != null) && (track.type != "track")) return false
        if (track.isLocal == true) return false
        return track.isPlayable != false
    }

    private fun trackToSong(track: TrackObject): Song {
        return Song(
            spotifyId = track.id!!,
            name = track.name!!,
            artist = track.artists?.firstOrNull()?.name ?: "Unknown Artist",
            imageUrl = track.album?.images?.firstOrNull()?.url ?: "",
        )
    }

    companion object {
        private const val TAG = "SongCollectionService"
    }
}
