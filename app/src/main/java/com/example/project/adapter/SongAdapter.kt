package com.example.project.adapter

import android.content.Context
import android.content.res.ColorStateList
import android.util.TypedValue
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
    private var primaryColor: Int = android.graphics.Color.parseColor("#7C4DFF"),
    private val onSongClick: (Song) -> Unit,
    private val onMoreClick: ((Song, View) -> Unit)? = null,
    private val onEditClick: ((Song) -> Unit)? = null,
    private val onDeleteClick: ((Song) -> Unit)? = null,
    private val showNumber: Boolean = false,
    private val isPlaylistView: Boolean = false,
    private val isRecentView: Boolean = false,
    private val isManageView: Boolean = false
) : ListAdapter<Song, SongAdapter.SongViewHolder>(SongDiffCallback()) {

    inner class SongViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        // Sử dụng Safe Call (?) để tránh NullPointerException khi layout không có ID tương ứng
        val txtIndex: TextView? = itemView.findViewById(R.id.txtIndex)

        // Hỗ trợ cả ID cũ (imgSong) và ID mới từ layout quản lý sát lề (imgCover)
        val imgSong: ImageView? = itemView.findViewById(R.id.imgSong) ?: itemView.findViewById(R.id.imgCover)

        // Tương tự cho các thông tin chữ
        val txtSongName: TextView? = itemView.findViewById(R.id.txtSongName) ?: itemView.findViewById(R.id.tvTitle)
        val txtArtist: TextView? = itemView.findViewById(R.id.txtArtist) ?: itemView.findViewById(R.id.tvArtistAlbum)
        val txtDuration: TextView? = itemView.findViewById(R.id.txtDuration) ?: itemView.findViewById(R.id.tvDuration)

        // Các nút chức năng
        val btnMore: ImageButton? = itemView.findViewById(R.id.btnMore)
        val btnEdit: ImageButton? = itemView.findViewById(R.id.btnEdit)
        val btnDelete: ImageButton? = itemView.findViewById(R.id.btnDelete)
        val btnItemPlay: ImageButton? = itemView.findViewById(R.id.btnItemPlay)

        // Container để xử lý viền màu theo chủ đề
        val cardContainer: com.google.android.material.card.MaterialCardView? = itemView.findViewById(R.id.cardSongContainer)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SongViewHolder {
        val layoutRes = when {
            isManageView -> R.layout.item_song_admin // Layout quản lý sát lề
            isRecentView -> R.layout.item_recent_song
            isPlaylistView -> R.layout.item_song_playlist
            else -> R.layout.item_song
        }

        val view = LayoutInflater.from(parent.context).inflate(layoutRes, parent, false)
        return SongViewHolder(view)
    }

    fun updateThemeColor(color: Int) {
        this.primaryColor = color
        notifyDataSetChanged()
    }

    fun setPlayingSongId(id: Long) {
        this.playingSongId = id
        notifyDataSetChanged()
    }

    override fun onBindViewHolder(holder: SongViewHolder, position: Int) {
        val song = getItem(position)
        val isPlaying = song.id == playingSongId
        val context = holder.itemView.context

        // 1. Gán dữ liệu văn bản an toàn
        holder.txtSongName?.text = song.title
        holder.txtArtist?.text = if (isManageView) {
            "${song.album ?: "Single"} • ${song.artist}"
        } else {
            song.artist
        }
        holder.txtDuration?.text = song.duration?.formatDuration() ?: "00:00"

        // 2. Xử lý màu sắc và giao diện theo chế độ (Quản lý hoặc Nghe nhạc)
        if (isManageView) {
            // Chế độ Quản lý: Đổi màu nút Sửa và viền Card
            holder.btnEdit?.imageTintList = ColorStateList.valueOf(primaryColor)
            val alphaColor = androidx.core.graphics.ColorUtils.setAlphaComponent(primaryColor, 40)
            holder.cardContainer?.strokeColor = alphaColor

            // ĐÃ SỬA: Xóa bỏ dòng ép màu đen. Nếu đang phát thì nhấn đậm màu lên.
            if (isPlaying) {
                holder.txtSongName?.setTextColor(primaryColor)
            } else {
                // Trả về đúng màu bạn đã set trong XML (ví dụ: #7C4DFF)
                holder.txtSongName?.setTextColor(android.graphics.Color.parseColor("#7C4DFF"))
            }
        } else {
            // Chế độ Nghe nhạc: Đổi màu bài đang phát
            if (isPlaying) {
                holder.txtSongName?.setTextColor(primaryColor)
                holder.txtArtist?.setTextColor(primaryColor)
            } else {
                val dynamicColor = getThemeColor(context, R.attr.songItemTextColor)
                holder.txtSongName?.setTextColor(dynamicColor)
                holder.txtArtist?.setTextColor(ContextCompat.getColor(context, android.R.color.darker_gray))
            }
        }

        // 3. Hiển thị số thứ tự (nếu bật)
        holder.txtIndex?.let { view ->
            if (showNumber) {
                view.visibility = View.VISIBLE
                if (isPlaying) {
                    view.text = "♫"
                    view.setTextColor(primaryColor)
                } else {
                    view.text = (position + 1).toString()
                    view.setTextColor(ContextCompat.getColor(context, android.R.color.darker_gray))
                }
            } else {
                view.visibility = View.GONE
            }
        }

        // 4. Load ảnh bìa dùng Glide
        holder.imgSong?.let {
            Glide.with(context)
                .load(song.coverPath)
                .placeholder(R.drawable.ic_music)
                .error(R.drawable.ic_music)
                .into(it)
        }

        // 5. Sự kiện Click
        holder.itemView.setOnClickListener { onSongClick(song) }
        holder.btnItemPlay?.setOnClickListener { onSongClick(song) }
        holder.btnEdit?.setOnClickListener { onEditClick?.invoke(song) }
        holder.btnDelete?.setOnClickListener { onDeleteClick?.invoke(song) }
        holder.btnMore?.setOnClickListener { onMoreClick?.invoke(song, it) }
    }

    private fun getThemeColor(context: Context, attrRes: Int): Int {
        val typedValue = TypedValue()
        return if (context.theme.resolveAttribute(attrRes, typedValue, true)) {
            typedValue.data
        } else {
            android.graphics.Color.BLACK
        }
    }

    class SongDiffCallback : DiffUtil.ItemCallback<Song>() {
        override fun areItemsTheSame(oldItem: Song, newItem: Song): Boolean = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Song, newItem: Song): Boolean = oldItem == newItem
    }
}