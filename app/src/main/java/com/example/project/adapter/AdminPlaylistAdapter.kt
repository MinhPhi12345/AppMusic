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
import com.example.project.model.Playlist

class AdminPlaylistAdapter(
    private val onManageSongs: (Playlist) -> Unit,
    private val onEdit: (Playlist) -> Unit,
    private val onDelete: (Playlist) -> Unit
) : RecyclerView.Adapter<AdminPlaylistAdapter.ViewHolder>() {

    private var playlists: List<Playlist> = listOf()

    fun submitList(list: List<Playlist>) {
        playlists = list
        notifyDataSetChanged()
    }

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val imgPlaylist: ImageView = view.findViewById(R.id.imgPlaylist)
        val tvName: TextView = view.findViewById(R.id.tvPlaylistName)
        val tvCount: TextView = view.findViewById(R.id.tvSongCount)
        val btnManage: ImageButton = view.findViewById(R.id.btnAddSong)
        val btnEdit: ImageButton = view.findViewById(R.id.btnEditPlaylist)
        val btnDelete: ImageButton = view.findViewById(R.id.btnDeletePlaylist)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_playlist_admin, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val playlist = playlists[position]

        holder.tvName.text = playlist.name

        // Cập nhật mã màu cho Light Theme
        if (playlist.type == 1) {
            holder.tvCount.text = "${playlist.songCount} bài hát • [Lên Banner]"
            holder.tvCount.setTextColor(Color.parseColor("#5E35B1")) // Tím đậm dễ nhìn trên nền trắng
        } else {
            holder.tvCount.text = "${playlist.songCount} bài hát"
            holder.tvCount.setTextColor(Color.parseColor("#757575")) // Xám đậm
        }

        Glide.with(holder.itemView.context)
            .load(playlist.coverPath)
            .placeholder(R.drawable.ic_music)
            .error(R.drawable.ic_music)
            .centerCrop()
            .into(holder.imgPlaylist)

        holder.btnManage.setOnClickListener { onManageSongs(playlist) }
        holder.btnEdit.setOnClickListener { onEdit(playlist) }
        holder.btnDelete.setOnClickListener { onDelete(playlist) }
    }

    override fun getItemCount(): Int = playlists.size
}