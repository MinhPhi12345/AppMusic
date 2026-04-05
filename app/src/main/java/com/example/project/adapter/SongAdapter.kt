package com.example.project.adapter

import android.content.Context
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
    private val onSongClick: (Song) -> Unit,
    private val onMoreClick: ((Song, View) -> Unit)? = null,
    private val showNumber: Boolean = false,
    private val isPlaylistView: Boolean = false,
    private val isRecentView: Boolean = false // THÊM: Biến này để nhận diện danh sách dọc "Gần đây"
) : ListAdapter<Song, SongAdapter.SongViewHolder>(SongDiffCallback()) {

    inner class SongViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val txtIndex: TextView? = itemView.findViewById(R.id.txtIndex)
        val imgSong: ImageView = itemView.findViewById(R.id.imgSong)
        val txtSongName: TextView = itemView.findViewById(R.id.txtSongName)
        val txtArtist: TextView = itemView.findViewById(R.id.txtArtist)
        val txtDuration: TextView? = itemView.findViewById(R.id.txtDuration)
        val btnMore: ImageButton = itemView.findViewById(R.id.btnMore)
        val btnItemPlay: ImageButton? = itemView.findViewById(R.id.btnItemPlay)
    }

    private fun getThemeColor(context: Context, attrRes: Int): Int {
        val typedValue = TypedValue()
        context.theme.resolveAttribute(attrRes, typedValue, true)
        return typedValue.data
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SongViewHolder {
        // SỬA LOGIC CHỌN LAYOUT:
        val layoutRes = when {
            isRecentView -> R.layout.item_recent_song // Layout dòng ngang (Ảnh nhỏ bên trái)
            isPlaylistView -> R.layout.item_song_playlist
            else -> R.layout.item_song // Layout ô vuông (Trending)
        }

        val view = LayoutInflater.from(parent.context).inflate(layoutRes, parent, false)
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

        // 1. Xử lý STT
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

        // 2. Nội dung chữ
        holder.txtSongName.text = song.title
        holder.txtArtist.text = song.artist
        holder.txtDuration?.text = song.duration?.formatDuration() ?: "00:00"

        // 3. Màu sắc theo trạng thái phát
        if (isPlaying) {
            holder.txtSongName.setTextColor(colorActive)
            holder.txtArtist.setTextColor(colorActive)
        } else {
            val dynamicColor = getThemeColor(context, R.attr.songItemTextColor)
            holder.txtSongName.setTextColor(dynamicColor)
            holder.txtArtist.setTextColor(dynamicColor)
        }

        // 4. Load ảnh
        Glide.with(context)
            .load(song.coverPath)
            .placeholder(R.drawable.ic_music)
            .error(R.drawable.ic_music)
            .into(holder.imgSong)

        // 5. Click Events
        holder.itemView.setOnClickListener { onSongClick(song) }
        holder.btnItemPlay?.setOnClickListener { onSongClick(song) }
        holder.btnMore.setOnClickListener { onMoreClick?.invoke(song, it) }
    }

    class SongDiffCallback : DiffUtil.ItemCallback<Song>() {
        override fun areItemsTheSame(oldItem: Song, newItem: Song): Boolean = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Song, newItem: Song): Boolean = oldItem == newItem
    }
}