package com.example.project.adapter

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.project.R
import com.example.project.model.Song

class PlaylistSongAdapter(
    private val onRemoveClick: (Song) -> Unit
) : RecyclerView.Adapter<PlaylistSongAdapter.ViewHolder>() {

    private var songs: List<Song> = listOf()

    fun submitList(list: List<Song>) {
        songs = list
        notifyDataSetChanged()
    }

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val imgCover: ImageView = view.findViewById(R.id.imgCover)
        val tvTitle: TextView = view.findViewById(R.id.tvSongTitle)
        val tvArtist: TextView = view.findViewById(R.id.tvSongArtist)
        val tvDuration: TextView = view.findViewById(R.id.tvDuration)
        val btnRemove: ImageButton = view.findViewById(R.id.btnRemove)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_playlist_song, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val song = songs[position]

        holder.tvTitle.text = song.title
        holder.tvArtist.text = song.artist
        holder.tvDuration.text = song.duration ?: "--:--"

        // --- ĐÃ SỬA: CHUYỂN SANG MÀU XÁM ĐẬM ĐỂ ĐỒNG BỘ VỚI XML ---
        val grayDark = Color.parseColor("#808080")
        holder.tvTitle.setTextColor(grayDark)
        holder.tvArtist.setTextColor(grayDark)
        holder.tvDuration.setTextColor(grayDark)

        Glide.with(holder.itemView.context)
            .load(song.coverPath)
            .placeholder(R.drawable.ic_music)
            .into(holder.imgCover)

        holder.btnRemove.setOnClickListener { onRemoveClick(song) }
    }

    override fun getItemCount(): Int = songs.size
}