package com.example.project.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.project.R
import com.example.project.database.SongDatabaseHelper
import com.example.project.model.Playlist
import java.io.File

class HomeAlbumAdapter(
    private var list: List<Playlist>,
    private val dbHelper: SongDatabaseHelper,
    private val onClick: (Playlist) -> Unit
) : RecyclerView.Adapter<HomeAlbumAdapter.AlbumViewHolder>() {

    class AlbumViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val imgCover: ImageView = view.findViewById(R.id.imgAlbumCover)
        val tvTitle: TextView = view.findViewById(R.id.tvAlbumTitleOverlay)
        val tvArtists: TextView = view.findViewById(R.id.tvArtistNamesUnder)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AlbumViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_featured_album, parent, false)
        return AlbumViewHolder(view)
    }

    override fun onBindViewHolder(holder: AlbumViewHolder, position: Int) {
        val album = list[position]

        // 1. Gán tên Album
        holder.tvTitle.text = album.name

        // Truy vấn nghệ sĩ dựa trên ID người tạo album được lưu trong biến type
        val artist = dbHelper.getArtistById(album.type)

        // Nếu vẫn không ra, ta thử lấy tên trực tiếp từ bài hát đầu tiên trong album (Dự phòng)
        if (artist != null) {
            holder.tvArtists.text = artist.name
        } else {
            // Kiểm tra xem ID này có phải là ID của User bình thường không
            holder.tvArtists.text = "Nghệ sĩ"
        }

        // 3. Load ảnh
        if (!album.coverPath.isNullOrEmpty()) {
            val file = File(album.coverPath)
            if (file.exists()) {
                Glide.with(holder.itemView.context)
                    .load(file)
                    .placeholder(R.drawable.ic_music)
                    .into(holder.imgCover)
            } else {
                holder.imgCover.setImageResource(R.drawable.ic_music)
            }
        } else {
            holder.imgCover.setImageResource(R.drawable.ic_music)
        }

        holder.itemView.setOnClickListener { onClick(album) }
    }

    override fun getItemCount() = list.size

    fun updateData(newList: List<Playlist>) {
        list = newList
        notifyDataSetChanged()
    }
}