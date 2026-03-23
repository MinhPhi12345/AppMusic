package com.example.project.adapter

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.project.R
import com.example.project.model.Playlist
import java.io.File

class PlaylistAdapter(
    private var playlists: List<Playlist>,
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

    override fun getItemViewType(position: Int): Int {
        // Vị trí đầu tiên (0) luôn là nút "Tạo playlist"
        return if (position == 0) VIEW_TYPE_CREATE else VIEW_TYPE_PLAYLIST
    }

    override fun getItemCount(): Int = playlists.size + 1

    // ViewHolder cho nút Tạo
    inner class CreateViewHolder(view: View) : RecyclerView.ViewHolder(view)

    // ViewHolder cho Playlist thường
    inner class PlaylistViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val imgCover: ImageView = view.findViewById(R.id.imgPlaylist)
        val txtName: TextView = view.findViewById(R.id.txtPlaylistName)
        val txtCount: TextView = view.findViewById(R.id.txtSubtitle)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return if (viewType == VIEW_TYPE_CREATE) {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_create_playlist, parent, false)
            CreateViewHolder(view)
        } else {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_playlist, parent, false)
            PlaylistViewHolder(view)
        }
    }

    @SuppressLint("ClickableViewAccessibility", "SetTextI18n")
    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {

        // 1. XỬ LÝ NÚT TẠO (Vị trí 0)
        if (holder is CreateViewHolder) {
            holder.itemView.setOnClickListener {
                android.util.Log.d("ADAPTER_CLICK", "Đã click vào nút Tạo Playlist")
                onCreateClick()
            }
        }

        // 2. XỬ LÝ PLAYLIST THƯỜNG (Vị trí 1+)
        else if (holder is PlaylistViewHolder) {
            val playlist = playlists[position - 1]

            holder.txtName.text = playlist.name
            holder.txtCount.text = "${playlist.songCount} bài hát"

            // Load ảnh với Glide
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
                .error(R.drawable.ic_music)
                .into(holder.imgCover)

            holder.imgCover.setOnTouchListener { v, event ->
                if (event.action == MotionEvent.ACTION_DOWN) {
                    v.parent.requestDisallowInterceptTouchEvent(true)
                }
                false
            }

            // --- CẬP NHẬT: Xử lý Touch an toàn hơn ---
            holder.itemView.setOnTouchListener { v, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        // Chỉ chặn ViewPager khi người dùng thực sự chạm xuống
                        v.parent.requestDisallowInterceptTouchEvent(true)
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        // Trả lại quyền khi nhấc tay để tránh kẹt sự kiện
                        v.parent.requestDisallowInterceptTouchEvent(false)
                    }
                }
                // PHẢI trả về false để hệ thống tiếp tục tính toán sự kiện Click
                false
            }

            // --- GÁN CLICK VÀO TOÀN BỘ Ô ---
            holder.imgCover.setOnClickListener {
                android.util.Log.d("CHECK", "Click vào ảnh: Mở detail")
                onPlaylistClick(playlist)
            }
        }
    }
}