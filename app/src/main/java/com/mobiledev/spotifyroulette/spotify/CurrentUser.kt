package com.mobiledev.spotifyroulette.spotify

import android.util.Log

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

    // Call web API to get the user's profile data
    suspend fun populateData(): Boolean {
        Log.d(TAG, "Starting data population")
        try {
            val response = SpotifyWebClient.apiService.getCurrentUserProfile()

            if (response.isSuccessful){
                val profileData = response.body()
                id = profileData?.id
                displayName = profileData?.displayName
                profilePicUrl = profileData?.images?.firstOrNull()?.url
                isPremium = profileData?.product == "premium"

                Log.i(TAG, "Logged in as $displayName")
                return true
            } else {
                Log.d(TAG, "Received unsuccessful response when fetching profile data")
                return false
            }

        } catch (e: Exception) {
            Log.e(TAG, "Error fetching profile data")
            Log.e(TAG, e.message.toString())
            return false
        }
    }

    // Clear user data to log them out
    fun clearLoggedInUserData() {
        id = null
        displayName = null
        profilePicUrl = null
        isPremium = null
    }
}