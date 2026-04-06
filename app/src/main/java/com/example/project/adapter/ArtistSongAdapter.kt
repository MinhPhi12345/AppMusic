package com.example.project.adapter

import android.content.res.ColorStateList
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

class ArtistSongAdapter(
    private var primaryColor: Int, // Nhận màu chủ đạo để đổi màu nút Edit
    private val onEditClick: (Song) -> Unit,
    private val onDeleteClick: (Song) -> Unit
) : ListAdapter<Song, ArtistSongAdapter.ViewHolder>(SongDiffCallback()) {

    // Hàm cập nhật màu sắc khi nghệ sĩ đổi theme
    fun updateThemeColor(newColor: Int) {
        this.primaryColor = newColor
        notifyDataSetChanged()
    }

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val imgCover: ImageView = itemView.findViewById(R.id.imgCover)
        val tvTitle: TextView = itemView.findViewById(R.id.tvTitle)
        val tvArtistAlbum: TextView = itemView.findViewById(R.id.tvArtistAlbum)
        val tvDuration: TextView = itemView.findViewById(R.id.tvDuration)
        val btnEdit: ImageButton = itemView.findViewById(R.id.btnEdit)
        val btnDelete: ImageButton = itemView.findViewById(R.id.btnDelete)
        val card: com.google.android.material.card.MaterialCardView? = itemView.findViewById(R.id.cardSongContainer)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        // Dùng đúng layout item_song_admin đã được fix sát lề của bạn
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_song_admin, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val song = getItem(position)

        holder.tvTitle.text = song.title
        holder.tvArtistAlbum.text = "${song.artist} • ${song.album ?: "Single"}"
        holder.tvDuration.text = song.duration?.formatDuration() ?: "00:00"

        // ĐỔI MÀU THEO CHỦ ĐỀ
        holder.btnEdit.imageTintList = ColorStateList.valueOf(primaryColor)

        // Đổi màu viền card nhẹ theo màu chủ đạo (nếu có cardContainer)
        val alphaColor = androidx.core.graphics.ColorUtils.setAlphaComponent(primaryColor, 40)
        holder.card?.strokeColor = alphaColor

        Glide.with(holder.itemView.context)
            .load(song.coverPath)
            .placeholder(R.drawable.ic_music)
            .error(R.drawable.ic_music)
            .centerCrop()
            .into(holder.imgCover)

        holder.btnEdit.setOnClickListener { onEditClick(song) }
        holder.btnDelete.setOnClickListener { onDeleteClick(song) }
    }

    class SongDiffCallback : DiffUtil.ItemCallback<Song>() {
        override fun areItemsTheSame(oldItem: Song, newItem: Song): Boolean = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Song, newItem: Song): Boolean = oldItem == newItem
    }
}