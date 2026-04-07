package com.example.project.adapter

import android.graphics.Color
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
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.signature.ObjectKey
import com.example.project.R
import com.example.project.model.Song
import com.example.project.shared.formatDuration
import java.io.File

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

        holder.tvTitle.text = song.title

        val statusStr = if (song.isPublic == 1) "Công khai" else "Bản nháp"
        val albumStr = song.album ?: "Single"
        holder.tvArtistAlbum.text = "${song.artist} • $albumStr • [$statusStr]"

        if (song.isPublic == 0) {
            holder.tvArtistAlbum.setTextColor(Color.parseColor("#F57C00"))
        } else {
            holder.tvArtistAlbum.setTextColor(Color.parseColor("#757575"))
        }

        holder.tvDuration.text = song.duration.formatDuration()

        // Tối ưu Glide để nạp ảnh mới nhất từ bộ nhớ trong
        val requestOptions = Glide.with(holder.itemView.context)
            .load(song.coverPath)
            .placeholder(R.drawable.ic_music)
            .error(R.drawable.ic_music)
            .centerCrop()
            .diskCacheStrategy(DiskCacheStrategy.NONE) // Không lưu cache ổ đĩa
            .skipMemoryCache(true) // Không lưu cache RAM

        // Thêm ObjectKey dựa trên thời gian sửa file để Glide tự động nhận biết ảnh mới
        if (!song.coverPath.isNullOrEmpty()) {
            val file = File(song.coverPath)
            if (file.exists()) {
                requestOptions.signature(ObjectKey(file.lastModified()))
            }
        }

        requestOptions.into(holder.imgCover)

        holder.btnEdit.setOnClickListener { onEditClick(song) }
        holder.btnDelete.setOnClickListener { onDeleteClick(song) }
    }

    class SongDiffCallback : DiffUtil.ItemCallback<Song>() {
        override fun areItemsTheSame(oldItem: Song, newItem: Song): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: Song, newItem: Song): Boolean {
            // Kiểm tra kỹ các trường quan trọng để ListAdapter biết khi nào cần vẽ lại dòng đó
            return oldItem.title == newItem.title &&
                    oldItem.coverPath == newItem.coverPath &&
                    oldItem.artist == newItem.artist &&
                    oldItem.album == newItem.album &&
                    oldItem.isPublic == newItem.isPublic &&
                    oldItem.duration == newItem.duration
        }
    }
}