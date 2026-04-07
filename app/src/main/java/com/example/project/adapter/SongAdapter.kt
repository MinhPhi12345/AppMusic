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

    // Hàm mở rộng nhỏ để tìm View an toàn, tránh văng app do sai kiểu (ClassCastException)
    private inline fun <reified T : View> View.findViewSafe(id: Int): T? {
        val view = findViewById<View>(id)
        return if (view is T) view else null
    }

    inner class SongViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        // Sử dụng findViewSafe để đảm bảo nó lấy đúng TextView, nếu nó là LinearLayout thì trả về null thay vì crash
        val txtIndex: TextView? = itemView.findViewSafe(R.id.txtIndex)

        // Hỗ trợ cả ID cũ (imgSong) và ID mới từ layout quản lý (imgCover)
        val imgSong: ImageView? = itemView.findViewSafe(R.id.imgSong) ?: itemView.findViewSafe(R.id.imgCover)

        // Tương tự cho các thông tin chữ
        val txtSongName: TextView? = itemView.findViewSafe(R.id.txtSongName) ?: itemView.findViewSafe(R.id.tvTitle)
        val txtArtist: TextView? = itemView.findViewSafe(R.id.txtArtist) ?: itemView.findViewSafe(R.id.tvArtistAlbum)
        val txtDuration: TextView? = itemView.findViewSafe(R.id.txtDuration) ?: itemView.findViewSafe(R.id.tvDuration)

        // Các nút chức năng
        val btnMore: ImageButton? = itemView.findViewSafe(R.id.btnMore)
        val btnEdit: ImageButton? = itemView.findViewSafe(R.id.btnEdit)
        val btnDelete: ImageButton? = itemView.findViewSafe(R.id.btnDelete)
        val btnItemPlay: ImageButton? = itemView.findViewSafe(R.id.btnItemPlay)

        // Container
        val cardContainer: com.google.android.material.card.MaterialCardView? = itemView.findViewSafe(R.id.cardSongContainer)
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

        // 1. Gán dữ liệu văn bản
        holder.txtSongName?.text = song.title
        holder.txtArtist?.text = if (isManageView) {
            "${song.album ?: "Single"} • ${song.artist}"
        } else {
            song.artist
        }
        holder.txtDuration?.text = song.duration?.formatDuration() ?: "00:00"

        // 2. Xử lý màu sắc
        if (isManageView) {
            holder.btnEdit?.imageTintList = ColorStateList.valueOf(primaryColor)
            val alphaColor = androidx.core.graphics.ColorUtils.setAlphaComponent(primaryColor, 40)
            holder.cardContainer?.strokeColor = alphaColor

            if (isPlaying) {
                holder.txtSongName?.setTextColor(primaryColor)
            } else {
                holder.txtSongName?.setTextColor(android.graphics.Color.parseColor("#7C4DFF"))
            }
        } else {
            if (isPlaying) {
                holder.txtSongName?.setTextColor(primaryColor)
                holder.txtArtist?.setTextColor(primaryColor)
            } else {
                val dynamicColor = getThemeColor(context, R.attr.songItemTextColor)
                holder.txtSongName?.setTextColor(dynamicColor)
                holder.txtArtist?.setTextColor(ContextCompat.getColor(context, android.R.color.darker_gray))
            }
        }

        // 3. Hiển thị số thứ tự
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

        // 4. Load ảnh bìa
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