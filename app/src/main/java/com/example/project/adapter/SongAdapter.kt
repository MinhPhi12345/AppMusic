package com.example.project.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.project.R
import com.example.project.model.Song
import com.example.project.shared.formatDuration

class SongAdapter(
    private var playingSongId: Long = -1,
    private val onSongClick: (Song) -> Unit,
    private val onMoreClick: ((Song, View) -> Unit)? = null,
    private val showNumber: Boolean = false,
    // --- THÊM BIẾN PHÂN BIỆT GIAO DIỆN ---
    private val isPlaylistView: Boolean = false
) : ListAdapter<Song, SongAdapter.SongViewHolder>(SongDiffCallback()) {

    inner class SongViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        // Một số TextView có thể null nếu layout Home không có (ví dụ txtIndex)
        val txtIndex: TextView? = itemView.findViewById(R.id.txtIndex)
        val imgSong: ImageView = itemView.findViewById(R.id.imgSong)
        val txtSongName: TextView = itemView.findViewById(R.id.txtSongName)
        val txtArtist: TextView = itemView.findViewById(R.id.txtArtist)

        // Duration và btnItemPlay có thể không có trong layout Playlist mới
        val txtDuration: TextView? = itemView.findViewById(R.id.txtDuration)
        val btnMore: ImageButton = itemView.findViewById(R.id.btnMore)
        val btnItemPlay: ImageButton? = itemView.findViewById(R.id.btnItemPlay)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SongViewHolder {
        // --- LOGIC CHỌN LAYOUT THÔNG MINH ---
        val layoutRes = if (isPlaylistView) {
            R.layout.item_song_playlist // Layout ảnh nhỏ bên trái
        } else {
            R.layout.item_song          // Layout ảnh to ở Home
        }

        val view = LayoutInflater.from(parent.context)
            .inflate(layoutRes, parent, false)
        return SongViewHolder(view)
    }

    fun setPlayingSongId(id: Long) {
        this.playingSongId = id
        notifyDataSetChanged()
    }

    override fun onBindViewHolder(holder: SongViewHolder, position: Int) {
        val song = getItem(position)
        val isPlaying = song.id == playingSongId
        val context = holder.itemView.context

        val colorActive = android.graphics.Color.parseColor("#7C4DFF")

        // 1. Xử lý phần STT (Chỉ hiện nếu có txtIndex trong layout)
        holder.txtIndex?.let { view ->
            if (showNumber) {
                view.visibility = View.VISIBLE
                if (isPlaying) {
                    view.text = "♫"
                    view.setTextColor(colorActive)
                } else {
                    view.text = (position + 1).toString()
                    view.setTextColor(ContextCompat.getColor(context, android.R.color.darker_gray))
                }
            } else {
                view.visibility = View.GONE
            }
        }

        // 2. Xử lý nội dung văn bản
        holder.txtSongName.text = song.title
        holder.txtArtist.text = song.artist
        holder.txtDuration?.text = song.duration?.formatDuration() ?: "00:00"

        // 3. Xử lý màu sắc linh hoạt
        if (isPlaying) {
            holder.txtSongName.setTextColor(colorActive)
            holder.txtArtist.setTextColor(colorActive)
        } else {
            // Sửa màu mặc định cho rõ nét trên nền tím
            holder.txtSongName.setTextColor(ContextCompat.getColor(context, R.color.text_primary))
            holder.txtArtist.setTextColor(ContextCompat.getColor(context, R.color.gray_light))
        }

        // 4. Load ảnh bằng Glide
        Glide.with(context)
            .load(song.coverPath)
            .placeholder(R.drawable.ic_music)
            .error(R.drawable.ic_music)
            .into(holder.imgSong)

        // --- XỬ LÝ CLICK ---
        holder.itemView.setOnClickListener { onSongClick(song) }

        // Click vào nút Play (Nếu layout có nút này)
        holder.btnItemPlay?.setOnClickListener { onSongClick(song) }

        holder.btnMore.setOnClickListener { onMoreClick?.invoke(song, it) }
    }

    class SongDiffCallback : DiffUtil.ItemCallback<Song>() {
        override fun areItemsTheSame(oldItem: Song, newItem: Song): Boolean = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Song, newItem: Song): Boolean = oldItem == newItem
    }
}