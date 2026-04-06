package com.example.project.adapter

import android.annotation.SuppressLint
import android.content.res.ColorStateList
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.project.R
import com.example.project.model.Playlist
import com.google.android.material.card.MaterialCardView
import java.io.File

class PlaylistAdapter(
    private var playlists: List<Playlist>,
    private var primaryColor: Int, // 1. Thêm biến màu chủ đạo vào đây
    private val onCreateClick: () -> Unit,
    private val onPlaylistClick: (Playlist) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    companion object {
        private const val VIEW_TYPE_CREATE = 0
        private const val VIEW_TYPE_PLAYLIST = 1
    }

    @SuppressLint("NotifyDataSetChanged")
    fun updateData(newList: List<Playlist>) {
        this.playlists = newList
        notifyDataSetChanged()
    }

    // Hàm tiện ích để cập nhật màu chủ đạo nếu người dùng đổi Theme live trong app
    fun updateThemeColor(newColor: Int) {
        this.primaryColor = newColor
        notifyItemChanged(0) // Chỉ cần refresh lại item đầu tiên (Tạo mới)
    }

    inner class CreateViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val cardCreate: MaterialCardView? = view.findViewById(R.id.cardItemContainer)
        // 2. Map thêm Header và ImageView để đổi màu
        val layoutHeader: FrameLayout? = view.findViewById(R.id.layoutHeaderCreate)
        val imgIcon: ImageView? = view.findViewById(R.id.imgPlaylist)
        val txtTitle: TextView? = view.findViewById(R.id.txtPlaylistName)
        val txtSub: TextView? = view.findViewById(R.id.txtSubtitle)
    }

    inner class PlaylistViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val cardPlaylist: MaterialCardView? = view.findViewById(R.id.cardItemContainer)
        val imgCover: ImageView = view.findViewById(R.id.imgPlaylist)
        val txtName: TextView = view.findViewById(R.id.txtPlaylistName)
        val txtCount: TextView = view.findViewById(R.id.txtSubtitle)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return if (viewType == VIEW_TYPE_CREATE) {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_create_playlist, parent, false)
            CreateViewHolder(view)
        } else {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_playlist_album, parent, false)
            PlaylistViewHolder(view)
        }
    }

    override fun getItemViewType(position: Int): Int {
        return if (position == 0) VIEW_TYPE_CREATE else VIEW_TYPE_PLAYLIST
    }

    override fun getItemCount(): Int = playlists.size + 1

    @SuppressLint("ClickableViewAccessibility", "SetTextI18n")
    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {

        // 1. XỬ LÝ NÚT TẠO (Vị trí 0)
        if (holder is CreateViewHolder) {
            // Tự động tạo màu nền nhạt từ primaryColor (Opacity khoảng 15% ~ Alpha 38/255)
            val lightBgColor = ColorUtils.setAlphaComponent(primaryColor, 38)

            // Đổi màu viền thẻ
            holder.cardCreate?.strokeColor = primaryColor

            // Đổi màu nền (dựa theo XML, màu nhạt nằm ở Header)
            holder.layoutHeader?.setBackgroundColor(lightBgColor)

            // Đổi màu Icon (+ tint)
            holder.imgIcon?.imageTintList = ColorStateList.valueOf(primaryColor)

            // Đổi màu Text
            holder.txtTitle?.setTextColor(primaryColor)
            holder.txtSub?.setTextColor(Color.parseColor("#9E9E9E")) // Giữ nguyên xám cho Subtitle

            holder.itemView.setOnClickListener { onCreateClick() }
        }

        // 2. XỬ LÝ PLAYLIST THƯỜNG (Vị trí 1+)
        else if (holder is PlaylistViewHolder) {
            val playlist = playlists[position - 1]

            holder.txtName.text = playlist.name
            holder.txtCount.text = "${playlist.songCount} bài hát"

            val coverSource: Any = if (!playlist.coverPath.isNullOrEmpty()) {
                val file = File(playlist.coverPath)
                if (file.exists()) file else R.drawable.ic_music
            } else {
                R.drawable.ic_music
            }

            Glide.with(holder.itemView.context)
                .load(coverSource)
                .centerCrop()
                .placeholder(R.drawable.ic_music)
                .into(holder.imgCover)

            holder.itemView.setOnClickListener {
                onPlaylistClick(playlist)
            }
        }
    }
}