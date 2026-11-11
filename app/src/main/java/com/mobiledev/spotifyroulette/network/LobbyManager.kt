package com.mobiledev.spotifyroulette.network

import android.content.Context
import android.util.Log
import com.google.android.gms.nearby.Nearby
import com.google.android.gms.nearby.connection.*
import com.mobiledev.spotifyroulette.spotify.SpotifyAuthManager
import java.lang.Exception

class LobbyManager(private val context: Context) {
    private val STRATEGY = Strategy.P2P_STAR
    private val SERVICE_ID = "com.google.spotifyroulette"
    private fun getLocalUserName(): String = android.os.Build.MODEL

    fun startAdvertising(connectionLifecycleCallback: ConnectionLifecycleCallback){
        val advertisingOptions = AdvertisingOptions.Builder().setStrategy(STRATEGY).build()
        Log.i(TAG, "Started advertising")
        Nearby.getConnectionsClient(context)
            .startAdvertising(getLocalUserName(), SERVICE_ID,
                connectionLifecycleCallback, advertisingOptions).addOnSuccessListener {
                Log.i(TAG, "Advertising success")
            }.addOnFailureListener { e: Exception -> e.printStackTrace()
                Log.e(TAG, "Advertising error")
            }

    }

    fun startDiscovery(endpointDiscoveryCallback: EndpointDiscoveryCallback){
        val discoveryOptions = DiscoveryOptions.Builder().setStrategy(STRATEGY).build()

        Nearby.getConnectionsClient(context).startDiscovery(SERVICE_ID,
            endpointDiscoveryCallback,
            discoveryOptions
        ).addOnSuccessListener {
            Log.d(TAG, "Successfully discovered")
        }.addOnFailureListener { e ->
            val code = (e as? com.google.android.gms.common.api.ApiException)?.statusCode
            Log.e(TAG, "startDiscovering failed: code=$code (${code?.let { ConnectionsStatusCodes.getStatusCodeString(it) }})", e)
        }
    }

    fun stopAdvertising(){
        Nearby.getConnectionsClient(context).stopAdvertising()
    }

    fun stopDiscovery(){
        Nearby.getConnectionsClient(context).stopDiscovery()
    }

    companion object {
        private const val TAG = "LobbyManager"
    }
}