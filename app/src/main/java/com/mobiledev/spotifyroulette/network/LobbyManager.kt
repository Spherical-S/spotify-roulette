package com.mobiledev.spotifyroulette.network

import android.content.Context
import android.util.Log
import com.google.android.gms.nearby.Nearby
import com.google.android.gms.nearby.connection.*
import java.lang.Exception

class LobbyManager(private val context: Context) {
    private val STRATEGY = Strategy.P2P_STAR
    private val SERVICE_ID = "com.google.spotifyroulette"
    private fun getLocalUserName(): String = android.os.Build.MODEL

    fun startAdvertising(connectionLifecycleCallback: ConnectionLifecycleCallback){
        val advertisingOptions = AdvertisingOptions.Builder().setStrategy(STRATEGY).build()
        Log.i("hey", "blah blah blah")
        Nearby.getConnectionsClient(context)
            .startAdvertising(getLocalUserName(), SERVICE_ID,
                connectionLifecycleCallback, advertisingOptions).addOnSuccessListener {
                Log.e("here1", "PASS")
            }.addOnFailureListener { e: Exception -> e.printStackTrace()
                Log.e("here", "failed")
            }

    }

    fun startDiscovery(endpointDiscoveryCallback: EndpointDiscoveryCallback){
        val discoveryOptions = DiscoveryOptions.Builder().setStrategy(STRATEGY).build()

        Nearby.getConnectionsClient(context).startDiscovery(SERVICE_ID,
            endpointDiscoveryCallback,
            discoveryOptions
        ).addOnSuccessListener {
            Log.d("Successfully discovered", "hey2")
        }.addOnFailureListener { e ->
            val code = (e as? com.google.android.gms.common.api.ApiException)?.statusCode
            Log.e("LobbyManager", "startDiscovering failed: code=$code (${code?.let { ConnectionsStatusCodes.getStatusCodeString(it) }})", e)
        }
    }

    fun stopAdvertising(){
        Nearby.getConnectionsClient(context).stopAdvertising()
    }

    fun stopDiscovery(){
        Nearby.getConnectionsClient(context).stopDiscovery()
    }
}