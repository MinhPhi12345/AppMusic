package com.example.project.adapter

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
import com.example.project.shared.formatDuration // Cần import thêm hàm format

class AddSongToPlaylistAdapter(
    private val onAddClick: (Song) -> Unit
) : RecyclerView.Adapter<AddSongToPlaylistAdapter.ViewHolder>() {

    private var songs: List<Song> = emptyList()

    fun submitList(newList: List<Song>) {
        songs = newList
        notifyDataSetChanged()
    }

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val imgCover: ImageView = view.findViewById(R.id.imgCover)
        val tvTitle: TextView = view.findViewById(R.id.tvSongTitle)
        val tvArtist: TextView = view.findViewById(R.id.tvSongArtist)
        val tvDuration: TextView = view.findViewById(R.id.tvDuration)
        val btnAdd: ImageButton = view.findViewById(R.id.btnAdd)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_add_song, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val song = songs[position]

        holder.tvTitle.text = song.title
        holder.tvArtist.text = song.artist

        // Đồng bộ hiển thị format thời gian thay vì chuỗi thô
        holder.tvDuration.text = song.duration.formatDuration()

        Glide.with(holder.itemView.context)
            .load(song.coverPath)
            .placeholder(R.drawable.ic_music)
            .error(R.drawable.ic_music)
            .centerCrop()
            .into(holder.imgCover)

        holder.btnAdd.setOnClickListener {
            onAddClick(song)
        }
    }

    override fun getItemCount(): Int = songs.size
}