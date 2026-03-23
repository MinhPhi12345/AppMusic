package com.example.project.fragment

import android.content.Context
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.project.R
import com.example.project.activity.MainActivity
import com.example.project.adapter.SongAdapter
import com.example.project.adapter.ArtistAdapter
import com.example.project.database.SongDatabaseHelper
import com.example.project.database.UserDatabaseHelper

class HomeFragment : Fragment(R.layout.fragment_home) {

    lateinit var songAdapter: SongAdapter
    private lateinit var artistAdapter: ArtistAdapter
    private lateinit var dbHelper: SongDatabaseHelper

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        dbHelper = SongDatabaseHelper(requireContext())

        // --- 0. LOGIC HIỂN THỊ LỜI CHÀO NGƯỜI DÙNG ---
        val tvWelcomeUser = view.findViewById<TextView>(R.id.tvWelcomeUser)

        // Lấy thông tin phiên đăng nhập hiện tại
        val sharedPref = requireContext().getSharedPreferences("UserSession", Context.MODE_PRIVATE)

        // Chỉ lấy Tên người dùng. Mình check cả 2 từ khóa "name" và "username" phòng trường hợp bạn đặt tên biến khác lúc lưu
        val userName = sharedPref.getString("name", sharedPref.getString("username", ""))

        // Nếu lấy được tên thì hiện Xin chào + Tên, nếu rỗng thì chỉ hiện Xin chào!
        if (!userName.isNullOrEmpty()) {
            tvWelcomeUser.text = "Xin chào $userName!"
        } else {
            tvWelcomeUser.text = "Xin chào!"
        }

        // --- 1. LOGIC CHO BÀI HÁT THỊNH HÀNH (TRƯỢT NGANG) ---
        val recyclerTrending = view.findViewById<RecyclerView>(R.id.recyclerTrending)

        // Thiết lập trượt ngang cho bài hát
        recyclerTrending.layoutManager = LinearLayoutManager(
            requireContext(),
            LinearLayoutManager.HORIZONTAL,
            false
        )

        // SnapHelper giúp các bài hát "hút" vào đúng vị trí khi trượt
        if (recyclerTrending.onFlingListener == null) {
            val snapHelper = androidx.recyclerview.widget.LinearSnapHelper()
            snapHelper.attachToRecyclerView(recyclerTrending)
        }

        val listTrending = dbHelper.getAllSongs()

        // Khởi tạo adapter bài hát (Lưu ý: Bỏ tham số showNumber nếu bạn đã xóa nó trong SongAdapter)
        songAdapter = SongAdapter(
            onSongClick = { song ->
                (activity as? MainActivity)?.playSong(song)
            }
        )
        recyclerTrending.adapter = songAdapter
        songAdapter.submitList(ArrayList(listTrending))

        // --- 2. LOGIC CHO NGHỆ SĨ (LẤY TỪ DATABASE + CLICK) ---
        val recyclerArtists = view.findViewById<RecyclerView>(R.id.recyclerArtists)
        recyclerArtists.layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)

        val listArtists = dbHelper.getAllArtists()

        // Khai báo ArtistAdapter với sự kiện Click để mở ArtistDetail
        artistAdapter = ArtistAdapter(listArtists) { artist ->
            // Khi nhấn vào nghệ sĩ, gọi hàm mở trang chi tiết trong MainActivity
            (activity as? MainActivity)?.openArtistDetail(artist.name, artist.imagePath)
        }
        recyclerArtists.adapter = artistAdapter

        // --- 3. ĐỒNG BỘ TRẠNG THÁI ---
        MainActivity.currentPlayingSong?.let {
            songAdapter.setPlayingSongId(it.id)
        }
    }

    fun updatePlayingSong(songId: Long) {
        if (::songAdapter.isInitialized) {
            songAdapter.setPlayingSongId(songId)
            view?.post {
                songAdapter.notifyDataSetChanged()
            }
        }
    }
}