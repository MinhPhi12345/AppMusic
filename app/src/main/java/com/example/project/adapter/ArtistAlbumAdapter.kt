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
import com.example.project.model.Playlist

class ArtistAlbumAdapter(
    private var albums: List<Playlist>,
    private val onAlbumClick: (Playlist) -> Unit, // Đổi tên từ onManageSongs cho rõ nghĩa
    private val onEdit: (Playlist) -> Unit,
    private val onDelete: (Playlist) -> Unit
) : RecyclerView.Adapter<ArtistAlbumAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val imgAlbum: ImageView = view.findViewById(R.id.imgPlaylist)
        val tvName: TextView = view.findViewById(R.id.tvPlaylistName)
        val tvCount: TextView = view.findViewById(R.id.tvSongCount)

        // CHỈ GIỮ LẠI 2 NÀY, ĐÃ XÓA btnManage
        val btnEdit: ImageButton = view.findViewById(R.id.btnEditPlaylist)
        val btnDelete: ImageButton = view.findViewById(R.id.btnDeletePlaylist)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_artist_album, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val album = albums[position]

        holder.tvName.text = album.name
        holder.tvCount.text = if (album.songCount > 0) "${album.songCount} bài hát" else "Chưa có bài hát"

        Glide.with(holder.itemView.context)
            .load(album.coverPath)
            .placeholder(R.drawable.ic_music)
            .error(R.drawable.ic_music)
            .centerCrop()
            .into(holder.imgAlbum)

        // Sự kiện cho 2 nút chức năng
        holder.btnEdit.setOnClickListener { onEdit(album) }
        holder.btnDelete.setOnClickListener { onDelete(album) }

        // QUAN TRỌNG: Click vào bất kỳ đâu trên Card đều mở màn hình Chi tiết Album
        holder.itemView.setOnClickListener { onAlbumClick(album) }
    }

    override fun getItemCount() = albums.size

    fun updateData(newItems: List<Playlist>) {
        this.albums = newItems
        notifyDataSetChanged()
    }
}