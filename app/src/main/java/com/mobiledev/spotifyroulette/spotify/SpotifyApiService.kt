package com.mobiledev.spotifyroulette.spotify

import com.mobiledev.spotifyroulette.spotify.model.CurrentProfileResponse
import retrofit2.http.GET

// Define all endpoints and match them to their corresponding response data model
interface SpotifyApiService {
    @GET("v1/me")
    suspend fun getCurrentUserProfile(): CurrentProfileResponse
}