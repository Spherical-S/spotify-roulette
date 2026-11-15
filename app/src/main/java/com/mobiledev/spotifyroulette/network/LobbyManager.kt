package com.mobiledev.spotifyroulette.network

import android.content.Context
import android.util.Log
import android.widget.Toast
import com.google.android.gms.nearby.Nearby
import com.google.android.gms.nearby.connection.*

class LobbyManager(context: Context) {

    private val appcontext: Context = context.applicationContext
    private val STRATEGY = Strategy.P2P_STAR

    private val connectionsClient = Nearby.getConnectionsClient(appcontext)
    val connectedEndpoints = mutableSetOf<String>()

    // starts broadcasting the lobby so players can find it
    fun startAdvertising(connectionLifecycleCallback: ConnectionLifecycleCallback) {

        val advertisingOptions = AdvertisingOptions.Builder().setStrategy(STRATEGY).build()

        val hostName = "SpotifyRouletteHost"
        connectionsClient.startAdvertising(
            hostName,
            SERVICE_ID,
            connectionLifecycleCallback,
            advertisingOptions
        ).addOnSuccessListener {
            Log.i(TAG, "Advertising success")
        }.addOnFailureListener { e ->
            val code = (e as? com.google.android.gms.common.api.ApiException)?.statusCode
            Log.e(TAG, "startAdvertising failed: code=$code (${code?.let { ConnectionsStatusCodes.getStatusCodeString(it) }})", e)

            Toast.makeText(appcontext, "Failed to start a lobby. Please check Bluetooth, Location, and WI-FI permissions", Toast.LENGTH_LONG).show()")
        }
    }


    // starts searching for a lobby
    fun startDiscovery(endpointDiscoveryCallback: EndpointDiscoveryCallback){
        val discoveryOptions = DiscoveryOptions.Builder().setStrategy(STRATEGY).build()

        connectionsClient.startDiscovery(
            SERVICE_ID,
            endpointDiscoveryCallback,
            discoveryOptions
        ).addOnSuccessListener {
            Log.d(TAG, "Successfully discovered")
        }.addOnFailureListener { e ->
            val code = (e as? com.google.android.gms.common.api.ApiException)?.statusCode
            Log.e(TAG, "startDiscovering failed: code=$code (${code?.let { ConnectionsStatusCodes.getStatusCodeString(it) }})", e)

            Toast.makeText(appcontext, "Failed to find a lobby. Please check Bluetooth, Location, and WI-FI permissions", Toast.LENGTH_LONG).show()
        }
    }

    fun stopAdvertising(){
       connectionsClient.stopAdvertising()
    }

    fun stopDiscovery(){
        connectionsClient.stopDiscovery()
    }

    fun acceptConnection(endpointId: String, payloadCallback: PayloadCallback){
        connectionsClient.acceptConnection(endpointId, payloadCallback)
    }

    fun requestConnection(myName: String, endpointId: String, callback: ConnectionLifecycleCallback){
        connectionsClient.requestConnection(myName, endpointId, callback)
    }

    fun sendPayload(endpointId: String, bytes: ByteArray){
        connectionsClient.sendPayload(endpointId, Payload.fromBytes(bytes))
    }

    fun broadcastPayload(bytes: ByteArray){
        for(endpointId in connectedEndpoints){
            connectionsClient.sendPayload(endpointId, Payload.fromBytes(bytes))
        }
    }

    fun stopAll(){
        stopAdvertising()
        stopDiscovery()
        connectionsClient.stopAllEndpoints()
        connectedEndpoints.clear()
    }

    companion object {
        private const val TAG = "LobbyManager"
        private const val SERVICE_ID = "com.mobiledev.spotifyroulette"
    }
}