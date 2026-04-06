package com.example.project.fragment

import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.project.R
import com.example.project.activity.MainActivity
import com.example.project.adapter.SongAdapter
import com.example.project.database.SongDatabaseHelper

class ArtistDetailFragment : Fragment(R.layout.fragment_artist_detail) {

    private lateinit var songAdapter: SongAdapter
    private lateinit var dbHelper: SongDatabaseHelper

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        dbHelper = SongDatabaseHelper(requireContext())

        // 1. Lấy dữ liệu truyền từ MainActivity
        val artistName = arguments?.getString("artist_name") ?: "Nghệ sĩ"
        val artistImage = arguments?.getString("artist_image")

        // 2. Ánh xạ View
        val imgHeader: ImageView = view.findViewById(R.id.imgArtistHeader)
        val tvName: TextView = view.findViewById(R.id.tvArtistDetailName)
        val btnBack: ImageView = view.findViewById(R.id.btnBackArtist)
        val rcvSongs: RecyclerView = view.findViewById(R.id.rcvArtistSongs)

        // 3. Hiển thị thông tin Header
        tvName.text = artistName
        Glide.with(this)
            .load(artistImage)
            .placeholder(R.drawable.ic_music)
            .error(R.drawable.ic_music)
            .centerCrop()
            .into(imgHeader)

        btnBack.setOnClickListener {
            parentFragmentManager.popBackStack()
        }

        // 4. Lấy bài hát từ DB
        val listSongs = dbHelper.getSongsByArtist(artistName)

        // 5. CẬP NHẬT: Thiết lập SongAdapter khớp với constructor mới
        songAdapter = SongAdapter(
            playingSongId = MainActivity.currentPlayingSong?.id ?: -1L,
            primaryColor = Color.parseColor("#7C4DFF"), // Màu chủ đạo của app
            onSongClick = { song ->
                // Phát nhạc và truyền theo danh sách bài hát của nghệ sĩ này
                (activity as? MainActivity)?.playSong(song, listSongs)
            },
            onMoreClick = { song, view ->
                // Xử lý khi nhấn nút 3 chấm (nếu layout item_song_playlist có btnMore)
            },
            onEditClick = null,   // Fragment này để xem, không cần sửa
            onDeleteClick = null, // Fragment này để xem, không cần xóa
            showNumber = false,
            isPlaylistView = true,
            isRecentView = false,
            isManageView = false  // Tắt chế độ quản lý vì đây là giao diện người dùng
        )

        rcvSongs.layoutManager = LinearLayoutManager(requireContext())
        rcvSongs.adapter = songAdapter

        // Đổ dữ liệu vào adapter
        songAdapter.submitList(listSongs)
    }

    // Hàm cập nhật màu sắc bài hát khi đang phát (gọi từ MainActivity)
    fun updatePlayingSong(songId: Long) {
        if (::songAdapter.isInitialized) {
            songAdapter.setPlayingSongId(songId)
        }
    }
}