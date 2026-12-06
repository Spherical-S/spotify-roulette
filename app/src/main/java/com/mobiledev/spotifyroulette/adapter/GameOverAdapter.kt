package com.mobiledev.spotifyroulette.adapter

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import coil.load
import coil.transform.CircleCropTransformation
import com.mobiledev.spotifyroulette.R
import com.mobiledev.spotifyroulette.network.model.Player

class GameOverAdapter(
    private var standings: List<Player> = emptyList()
) : RecyclerView.Adapter<GameOverAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val textRank: TextView = view.findViewById(R.id.textRank)
        val imgGameOverProfilePic: ImageView = view.findViewById(R.id.imgGameOverProfilePic)
        val textPlayerName: TextView = view.findViewById(R.id.textPlayerName)
        val textFinalScore: TextView = view.findViewById(R.id.textFinalScore)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_game_over_standing, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val context = holder.itemView.context
        val player = standings[position]

        val rankText = when (position) {
            0 -> context.getString(R.string.rank_1st)
            1 -> context.getString(R.string.rank_2nd)
            2 -> context.getString(R.string.rank_3rd)
            else -> context.getString(R.string.rank_nth, position + 1)
        }
        holder.textRank.text = rankText
        holder.imgGameOverProfilePic.load(player.profilePicUrl) {
            crossfade(true)
            placeholder(R.drawable.ic_default_profile)
            error(R.drawable.ic_default_profile)
            fallback(R.drawable.ic_default_profile)
            transformations(CircleCropTransformation())
        }
        holder.textPlayerName.text = player.displayName
        holder.textFinalScore.text = context.getString(R.string.final_pts, player.score)
    }

    override fun getItemCount(): Int = standings.size

    @SuppressLint("NotifyDataSetChanged")
    fun updateStandings(newStandings: List<Player>) {
        standings = newStandings
        notifyDataSetChanged()
    }
}