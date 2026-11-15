package com.mobiledev.spotifyroulette.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.mobiledev.spotifyroulette.R
import com.mobiledev.spotifyroulette.network.model.Player

class PlayerAdapter (

    private var players: List<Player> = emptyList()
) : RecyclerView.Adapter<PlayerAdapter.PlayerViewHolder>() {

    class PlayerViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        val playerName: TextView = itemView.findViewById(R.id.playerName)
        val hostBadge: TextView = itemView.findViewById(R.id.hostBadge)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PlayerViewHolder {

        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_player, parent, false)
        return PlayerViewHolder(view)

    }

    override fun onBindViewHolder(holder: PlayerViewHolder, position: Int) {

        val player = players[position]
        holder.playerName.text = player.displayName
        holder.hostBadge.visibility = if (player.isHost) View.VISIBLE else View.GONE
    }

    override fun getItemCount(): Int {
        return players.size
    }

    fun updatePlayers(newPlayers: List<Player>) {
        players = newPlayers
        notifyDataSetChanged()
    }
}