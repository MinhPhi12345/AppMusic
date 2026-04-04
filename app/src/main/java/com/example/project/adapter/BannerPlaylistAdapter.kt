package com.example.project.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.project.R
import com.example.project.model.Playlist
import java.io.File

class BannerPlaylistAdapter(
    private var playlists: List<Playlist>,
    private val onClick: (Playlist) -> Unit = {}
) : RecyclerView.Adapter<BannerPlaylistAdapter.ViewHolder>() {

    fun updateData(newList: List<Playlist>) {
        this.playlists = newList
        notifyDataSetChanged()
    }

    inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        // Ánh xạ View từ file item_banner_playlist.xml
        val imgCover: ImageView = view.findViewById(R.id.imgPlaylist)
        val txtName: TextView = view.findViewById(R.id.txtPlaylistName)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            // GỌI ĐÚNG FILE LAYOUT DÀNH CHO BANNER
            .inflate(R.layout.item_banner_playlist, parent, false)
        return ViewHolder(view)
    }

    override fun getItemCount(): Int = playlists.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val playlist = playlists[position]

        // Gán tên Playlist
        holder.txtName.text = playlist.name

        // Load ảnh bìa bằng Glide
        val file = playlist.coverPath?.let { File(it) }
        Glide.with(holder.itemView.context)
            .load(if (file?.exists() == true) file else R.drawable.ic_music)
            .centerCrop()
            .placeholder(R.drawable.ic_music)
            .into(holder.imgCover)

        // CHẮC ĂN: Gắn sự kiện click cho cả khung nền và cái ảnh
        val clickListener = View.OnClickListener {
            onClick(playlist)
        }
        holder.itemView.setOnClickListener(clickListener)
        holder.imgCover.setOnClickListener(clickListener)
    }
}