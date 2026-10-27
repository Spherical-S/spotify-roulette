package com.mobiledev.spotifyroulette.spotify

import android.app.Activity
import android.content.Intent
import android.util.Log
import com.mobiledev.spotifyroulette.activityPages.MainActivity

// Information about the currently logged-in user
object CurrentUser {
    private const val TAG = "CurrentUser"

    var id: String? = null
        private set

    var displayName: String? = null
        private set

    var profilePicUrl: String? = null
        private set

    var isPremium: Boolean? = null
        private set

    suspend fun populateData() {
        Log.d(TAG, "Starting data population")
        try {
            val profileData = SpotifyWebClient.apiService.getCurrentUserProfile()

            id = profileData.id
            displayName = profileData.displayName
            profilePicUrl = profileData.images.firstOrNull()?.url
            isPremium = profileData.product == "premium"

            Log.i(TAG, "Logged in as $displayName")

        } catch (e: Exception) {
            Log.e(TAG, "Error fetching profile data")
            Log.e(TAG, e.message.toString())
            throw IllegalStateException("Failed to fetch user profile data via web API call.")
        }
    }

    fun clearLoggedInUserData() {
        id = null
        displayName = null
        profilePicUrl = null
        isPremium = null
    }
}