package com.example.project.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.project.R
import com.example.project.model.Song
import com.example.project.shared.formatDuration

class AdminSongAdapter(
    private val onEditClick: (Song) -> Unit,
    private val onDeleteClick: (Song) -> Unit
) : ListAdapter<Song, AdminSongAdapter.ViewHolder>(SongDiffCallback()) {

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val imgCover: ImageView = itemView.findViewById(R.id.imgCover)
        val tvTitle: TextView = itemView.findViewById(R.id.tvTitle)
        val tvArtistAlbum: TextView = itemView.findViewById(R.id.tvArtistAlbum)
        val tvDuration: TextView = itemView.findViewById(R.id.tvDuration)
        val btnEdit: ImageButton = itemView.findViewById(R.id.btnEdit)
        val btnDelete: ImageButton = itemView.findViewById(R.id.btnDelete)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_song_admin, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val song = getItem(position)

        // Bind dữ liệu từ database
        holder.tvTitle.text = song.title
        holder.tvArtistAlbum.text = "${song.artist} • ${song.album ?: "Không có album"}"

        holder.tvDuration.text = song.duration.formatDuration()

        // Load ảnh bìa
        Glide.with(holder.itemView.context)
            .load(song.coverPath)
            .placeholder(R.drawable.ic_music)
            .error(R.drawable.ic_music)
            .centerCrop()
            .into(holder.imgCover)

        // Sự kiện click
        holder.btnEdit.setOnClickListener { onEditClick(song) }
        holder.btnDelete.setOnClickListener { onDeleteClick(song) }
    }

    class SongDiffCallback : DiffUtil.ItemCallback<Song>() {
        override fun areItemsTheSame(oldItem: Song, newItem: Song): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: Song, newItem: Song): Boolean {
            return oldItem == newItem
        }
    }
}