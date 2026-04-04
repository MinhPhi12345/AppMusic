package com.example.project.fragment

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

        // 4. Lấy bài hát từ DB trước để chuẩn bị danh sách phát
        val listSongs = dbHelper.getSongsByArtist(artistName)

        // 5. Thiết lập RecyclerView hiển thị danh sách bài hát
        songAdapter = SongAdapter(
            isPlaylistView = true, // Thêm cái này nếu bạn muốn giao diện danh sách dọc gọn gàng
            onSongClick = { song ->
                // ĐÃ SỬA: Truyền thêm 'listSongs' (danh sách bài của nghệ sĩ này) vào playSong
                (activity as? MainActivity)?.playSong(song, listSongs)
            }
        )

        rcvSongs.layoutManager = LinearLayoutManager(requireContext())
        rcvSongs.adapter = songAdapter

        // Đổ dữ liệu vào adapter
        songAdapter.submitList(ArrayList(listSongs))

        // Cập nhật trạng thái màu sắc nếu bài hát đang phát
        MainActivity.currentPlayingSong?.let {
            songAdapter.setPlayingSongId(it.id)
        }
    }

    // Hàm cập nhật màu sắc bài hát khi đang phát (giống HomeFragment)
    fun updatePlayingSong(songId: Long) {
        if (::songAdapter.isInitialized) {
            songAdapter.setPlayingSongId(songId)
        }
    }
}