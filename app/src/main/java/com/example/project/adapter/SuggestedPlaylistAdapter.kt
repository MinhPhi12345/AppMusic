package com.example.project.adapter

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.project.R
import com.example.project.model.Playlist
import java.io.File

class SuggestedPlaylistAdapter(
    private var playlists: List<Playlist>,
    private val onClick: (Playlist) -> Unit
) : RecyclerView.Adapter<SuggestedPlaylistAdapter.ViewHolder>() {

    // Hàm cập nhật dữ liệu khi lọc Admin/User
    fun updateData(newList: List<Playlist>) {
        this.playlists = newList
        notifyDataSetChanged()
    }

    inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val imgCover: ImageView = view.findViewById(R.id.imgPlaylist)
        val txtName: TextView = view.findViewById(R.id.txtPlaylistName)
        val txtCount: TextView = view.findViewById(R.id.txtSubtitle)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_playlist_album, parent, false)
        return ViewHolder(view)
    }

    override fun getItemCount(): Int = playlists.size

    @SuppressLint("ClickableViewAccessibility")
    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val playlist = playlists[position]

        holder.txtName.text = playlist.name
        holder.txtCount.text = "${playlist.songCount} bài hát"

        // Load ảnh
        val file = playlist.coverPath?.let { File(it) }
        Glide.with(holder.itemView.context)
            .load(if (file?.exists() == true) file else R.drawable.ic_music)
            .centerCrop()
            .placeholder(R.drawable.ic_music)
            .into(holder.imgCover)

        // --- XỬ LÝ VUỐT (Chặn ViewPager giành quyền) ---
        holder.imgCover.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    v.parent.requestDisallowInterceptTouchEvent(true)
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.parent.requestDisallowInterceptTouchEvent(false)
                }
            }
            false // Trả về false để click bên dưới vẫn chạy
        }

        // --- CHỈ CLICK VÀO ẢNH ---
        holder.imgCover.setOnClickListener {
            onClick(playlist)
        }
    }
}