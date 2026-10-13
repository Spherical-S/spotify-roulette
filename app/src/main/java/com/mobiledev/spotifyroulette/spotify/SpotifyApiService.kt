package com.mobiledev.spotifyroulette.spotify

import com.mobiledev.spotifyroulette.spotify.model.CurrentProfileResponse
import com.mobiledev.spotifyroulette.spotify.model.Token
import retrofit2.http.GET
import retrofit2.http.POST

// Define all endpoints and match them to their corresponding response data model
interface SpotifyApiService {
    @POST("api/token")
    suspend fun getAccessTokenFromCode(): Token
    @GET("v1/me")
    suspend fun getCurrentUserProfile(): CurrentProfileResponse
}