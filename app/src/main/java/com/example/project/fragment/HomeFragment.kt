package com.example.project.fragment

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.project.R
import com.example.project.activity.MainActivity
import com.example.project.adapter.SongAdapter
import com.example.project.adapter.ArtistAdapter
import com.example.project.database.SongDatabaseHelper
import com.google.android.material.switchmaterial.SwitchMaterial

class HomeFragment : Fragment(R.layout.fragment_home) {

    lateinit var songAdapter: SongAdapter
    private lateinit var artistAdapter: ArtistAdapter
    private lateinit var dbHelper: SongDatabaseHelper

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        dbHelper = SongDatabaseHelper(requireContext())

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

        // SỬA ĐỔI: Khai báo ArtistAdapter với sự kiện Click để mở ArtistDetail
        artistAdapter = ArtistAdapter(listArtists) { artist ->
            // Khi nhấn vào nghệ sĩ, gọi hàm mở trang chi tiết trong MainActivity
            (activity as? MainActivity)?.openArtistDetail(artist.name, artist.imagePath)
        }
        recyclerArtists.adapter = artistAdapter

        // --- 3. ĐỒNG BỘ TRẠNG THÁI ---
        MainActivity.currentPlayingSong?.let {
            songAdapter.setPlayingSongId(it.id)
        }

        setupDarkMode(view)
    }

    fun updatePlayingSong(songId: Long) {
        if (::songAdapter.isInitialized) {
            songAdapter.setPlayingSongId(songId)
            view?.post {
                songAdapter.notifyDataSetChanged()
            }
        }
    }

    private fun setupDarkMode(view: View) {
        val sharedPref = requireContext().getSharedPreferences("AppSettings", AppCompatActivity.MODE_PRIVATE)
        val switchTheme: SwitchMaterial = view.findViewById(R.id.switchTheme)
        switchTheme.isChecked = sharedPref.getBoolean("darkMode", false)

        switchTheme.setOnCheckedChangeListener { _, isChecked ->
            AppCompatDelegate.setDefaultNightMode(
                if (isChecked) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
            )
            sharedPref.edit().putBoolean("darkMode", isChecked).apply()
        }
    }
}