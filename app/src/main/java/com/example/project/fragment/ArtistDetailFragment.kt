package com.example.project.fragment

import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.widget.PopupMenu
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.project.R
import com.example.project.activity.MainActivity
import com.example.project.adapter.SongAdapter
import com.example.project.database.SongDatabaseHelper
import com.example.project.model.Song
import com.google.android.material.floatingactionbutton.FloatingActionButton

class ArtistDetailFragment : Fragment(R.layout.fragment_artist_detail) {

    private lateinit var songAdapter: SongAdapter
    private lateinit var dbHelper: SongDatabaseHelper
    private var currentArtistName: String = "Nghệ sĩ"

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        dbHelper = SongDatabaseHelper(requireContext())

        // 1. Lấy dữ liệu truyền từ MainActivity
        currentArtistName = arguments?.getString("artist_name") ?: "Nghệ sĩ"
        val artistImage = arguments?.getString("artist_image")

        // 2. Ánh xạ View
        val imgHeader: ImageView = view.findViewById(R.id.imgArtistHeader)
        val tvName: TextView = view.findViewById(R.id.tvArtistDetailName)

        // CẬP NHẬT: Sửa ID nút Back cho khớp với XML của bạn
        val btnBack: ImageView = view.findViewById(R.id.btnBackArtist)
        val rcvSongs: RecyclerView = view.findViewById(R.id.rcvArtistSongs)

        // ĐÃ SỬA: Lấy đúng ID fabPlayArtist từ file XML
        val fabPlayArtist = view.findViewById<FloatingActionButton>(R.id.fabPlayArtist)

        // 3. Hiển thị thông tin Header
        tvName.text = currentArtistName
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
        val listSongs = dbHelper.getSongsByArtist(currentArtistName)

        // BẮT SỰ KIỆN PHÁT TẤT CẢ (Đã dùng đúng biến fabPlayArtist)
        fabPlayArtist.setOnClickListener {
            if (listSongs.isNotEmpty()) {
                // Mở bài hát đầu tiên và truyền toàn bộ danh sách để app biết bài tiếp theo
                (activity as? MainActivity)?.playSong(listSongs[0], listSongs)
                Toast.makeText(requireContext(), "Đang phát nhạc của $currentArtistName", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(requireContext(), "Nghệ sĩ này chưa có bài hát nào!", Toast.LENGTH_SHORT).show()
            }
        }

        // 5. Thiết lập SongAdapter
        songAdapter = SongAdapter(
            playingSongId = MainActivity.currentPlayingSong?.id ?: -1L,
            primaryColor = Color.parseColor("#7C4DFF"), // Màu chủ đạo của app
            onSongClick = { song ->
                // Phát nhạc và truyền theo danh sách bài hát của nghệ sĩ này
                (activity as? MainActivity)?.playSong(song, listSongs)
            },
            onMoreClick = { song, anchorView ->
                // HIỂN THỊ MENU KHI BẤM DẤU 3 CHẤM
                showSongMenu(song, anchorView)
            },
            onEditClick = null,
            onDeleteClick = null,
            showNumber = false,
            isPlaylistView = true,
            isRecentView = false,
            isManageView = false
        )

        rcvSongs.layoutManager = LinearLayoutManager(requireContext())
        rcvSongs.adapter = songAdapter

        // Đổ dữ liệu vào adapter
        songAdapter.submitList(listSongs)
    }

    // HÀM TẠO MENU DẤU 3 CHẤM CHO TỪNG BÀI HÁT
    private fun showSongMenu(song: Song, anchor: View) {
        val popup = PopupMenu(requireContext(), anchor)
        popup.menu.add("Thêm vào danh sách phát")
        popup.menu.add(if (song.isFavorite) "Xóa khỏi yêu thích" else "Thêm vào yêu thích")

        popup.setOnMenuItemClickListener { item ->
            when (item.title) {
                "Thêm vào danh sách phát" -> {
                    Toast.makeText(requireContext(), "Chức năng đang phát triển", Toast.LENGTH_SHORT).show()
                    true
                }
                "Thêm vào yêu thích", "Xóa khỏi yêu thích" -> {
                    dbHelper.toggleFavorite(song.id, !song.isFavorite)
                    // Cập nhật lại UI ngay lập tức
                    val updatedList = dbHelper.getSongsByArtist(currentArtistName)
                    songAdapter.submitList(updatedList)
                    true
                }
                else -> false
            }
        }
        popup.show()
    }

    // Hàm cập nhật màu sắc bài hát khi đang phát (gọi từ MainActivity)
    fun updatePlayingSong(songId: Long) {
        if (::songAdapter.isInitialized) {
            songAdapter.setPlayingSongId(songId)
        }
    }
}