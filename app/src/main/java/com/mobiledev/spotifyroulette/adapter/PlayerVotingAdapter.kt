package com.mobiledev.spotifyroulette.adapter

import android.annotation.SuppressLint
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import coil.load
import coil.transform.CircleCropTransformation
import com.google.android.material.card.MaterialCardView
import com.mobiledev.spotifyroulette.R
import com.mobiledev.spotifyroulette.network.model.Player

class PlayerVotingAdapter(
    private var players: List<Player> = emptyList(),
    private val onSelectionChanged: (selectedPlayers: List<Player>) -> Unit = {}
) : RecyclerView.Adapter<PlayerVotingAdapter.PlayerViewHolder>() {

    private val selectedPlayerIds = mutableSetOf<String>()
    private var isVotingEnabled: Boolean = true

    @SuppressLint("NotifyDataSetChanged")
    fun updatePlayers(newPlayers: List<Player>) {
        players = newPlayers
        notifyDataSetChanged()
    }

    @SuppressLint("NotifyDataSetChanged")
    fun setVotingEnabled(enabled: Boolean) {
        isVotingEnabled = enabled
        notifyDataSetChanged()
    }

    @SuppressLint("NotifyDataSetChanged")
    fun resetSelection() {
        selectedPlayerIds.clear()
        isVotingEnabled = true
        notifyDataSetChanged()
    }

    fun getSelectedPlayers(): List<Player> {
        return players.filter { selectedPlayerIds.contains(it.endpointID) }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PlayerViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_player_vote, parent, false)
        return PlayerViewHolder(view)
    }

    override fun onBindViewHolder(holder: PlayerViewHolder, position: Int) {
        val player = players[position]
        holder.bind(player, position)
    }

    override fun getItemCount(): Int = players.size

    inner class PlayerViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val card: MaterialCardView = itemView.findViewById(R.id.playerVoteCard)
        private val nameText: TextView = itemView.findViewById(R.id.playerVoteNameText)
        private val profilePicImage: ImageView = itemView.findViewById(R.id.playerVoteProfilePic)

        fun bind(player: Player, position: Int) {
            nameText.text = player.displayName

            profilePicImage.load(player.profilePicUrl) {
                crossfade(true)
                placeholder(R.drawable.ic_default_profile)
                error(R.drawable.ic_default_profile)
                fallback(R.drawable.ic_default_profile)
                transformations(CircleCropTransformation())
            }

            // Assign matching unique color to each player from PlayerColors
            val accentColor = PlayerColors.getColorForPlayer(player, position)
            val isSelected = selectedPlayerIds.contains(player.endpointID)

            if (isSelected) {
                // Selected: Semi-transparent highlight in player's color + solid accent border
                val transparentColor = Color.argb(45, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
                card.setCardBackgroundColor(transparentColor)
                card.strokeColor = accentColor
                card.strokeWidth = (2.5f * itemView.context.resources.displayMetrics.density).toInt()
                nameText.setTextColor(accentColor)
            } else {
                // Unselected: Dark background + player's color border
                card.setCardBackgroundColor(ContextCompat.getColor(itemView.context, R.color.spotify_card_background))
                card.strokeColor = accentColor
                card.strokeWidth = (1.5f * itemView.context.resources.displayMetrics.density).toInt()
                nameText.setTextColor(ContextCompat.getColor(itemView.context, R.color.white))
            }

            card.isEnabled = isVotingEnabled
            card.setOnClickListener {
                if (!isVotingEnabled) return@setOnClickListener

                if (selectedPlayerIds.contains(player.endpointID)) {
                    selectedPlayerIds.remove(player.endpointID)
                } else {
                    selectedPlayerIds.add(player.endpointID)
                }
                notifyItemChanged(bindingAdapterPosition)
                onSelectionChanged(getSelectedPlayers())
            }
        }
    }
}