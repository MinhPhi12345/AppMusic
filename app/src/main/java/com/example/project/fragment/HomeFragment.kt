package com.example.project.fragment

import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.example.project.R
import com.example.project.activity.MainActivity
import com.example.project.adapter.SongAdapter
import com.example.project.adapter.ArtistAdapter
import com.example.project.adapter.BannerPlaylistAdapter
import com.example.project.database.SongDatabaseHelper
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator

// ĐÃ SỬA: Import đúng thư mục UI theo như file PlaylistDetailFragment của bạn
import com.example.project.ui.PlaylistDetailFragment

class HomeFragment : Fragment(R.layout.fragment_home) {

    lateinit var songAdapter: SongAdapter
    private lateinit var artistAdapter: ArtistAdapter
    private lateinit var dbHelper: SongDatabaseHelper

    // --- CÁC BIẾN CHO BANNER SLIDER ---
    private lateinit var viewPagerBanner: ViewPager2
    private lateinit var tabLayoutIndicator: TabLayout
    private lateinit var bannerAdapter: BannerPlaylistAdapter
    private val sliderHandler = Handler(Looper.getMainLooper())
    private lateinit var sliderRunnable: Runnable

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        dbHelper = SongDatabaseHelper(requireContext())

        // --- 0. LOGIC HIỂN THỊ LỜI CHÀO NGƯỜI DÙNG ---
        val tvWelcomeUser = view.findViewById<TextView>(R.id.tvWelcomeUser)

        val sharedPref = requireContext().getSharedPreferences("UserSession", Context.MODE_PRIVATE)
        val userName = sharedPref.getString("name", sharedPref.getString("username", ""))

        if (!userName.isNullOrEmpty()) {
            tvWelcomeUser.text = "Xin chào $userName!"
        } else {
            tvWelcomeUser.text = "Xin chào!"
        }

        // --- KHU VỰC THÊM MỚI: SETUP BANNER SLIDER ---
        viewPagerBanner = view.findViewById(R.id.viewPagerBanner)
        tabLayoutIndicator = view.findViewById(R.id.tabLayoutIndicator)
        setupBanner()
        // --- KẾT THÚC THÊM MỚI BANNER SLIDER ---

        // --- 1. LOGIC CHO BÀI HÁT THỊNH HÀNH (TRƯỢT NGANG) ---
        val recyclerTrending = view.findViewById<RecyclerView>(R.id.recyclerTrending)

        recyclerTrending.layoutManager = LinearLayoutManager(
            requireContext(),
            LinearLayoutManager.HORIZONTAL,
            false
        )

        if (recyclerTrending.onFlingListener == null) {
            val snapHelper = androidx.recyclerview.widget.LinearSnapHelper()
            snapHelper.attachToRecyclerView(recyclerTrending)
        }

        // Lấy danh sách bài hát từ Database
        val listTrending = dbHelper.getAllSongs()

        songAdapter = SongAdapter(
            onSongClick = { song ->
                // SỬA: Truyền thêm listTrending vào playSong để MainActivity biết danh sách chờ để Next/Prev
                (activity as? MainActivity)?.playSong(song, listTrending)
            }
        )
        recyclerTrending.adapter = songAdapter
        songAdapter.submitList(ArrayList(listTrending))

        // --- 2. LOGIC CHO NGHỆ SĨ (LẤY TỪ DATABASE + CLICK) ---
        val recyclerArtists = view.findViewById<RecyclerView>(R.id.recyclerArtists)
        recyclerArtists.layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)

        val listArtists = dbHelper.getAllArtists()

        artistAdapter = ArtistAdapter(listArtists) { artist ->
            (activity as? MainActivity)?.openArtistDetail(artist.name, artist.imagePath)
        }
        recyclerArtists.adapter = artistAdapter

        // --- 3. ĐỒNG BỘ TRẠNG THÁI ---
        MainActivity.currentPlayingSong?.let {
            songAdapter.setPlayingSongId(it.id)
        }
    }

    // Hàm thiết lập Banner Slider
    private fun setupBanner() {
        // Lấy đúng danh sách Playlist do Admin đề xuất (type = 1)
        val listPlaylists = dbHelper.getSuggestedPlaylists()

        // Khởi tạo Adapter mới dành riêng cho Banner
        bannerAdapter = BannerPlaylistAdapter(listPlaylists) { playlist ->
            // --- CHUYỂN TRANG SANG CHI TIẾT PLAYLIST ---
            val fragment = PlaylistDetailFragment()
            val bundle = Bundle()

            // ĐÃ SỬA: Dùng đúng các từ khóa (keys) mà bên PlaylistDetailFragment đang chờ nhận
            bundle.putLong("playlist_id", playlist.id)
            bundle.putString("playlist_name", playlist.name)
            bundle.putBoolean("is_user_playlist", playlist.type == 0) // type 0 là user, 1 là hệ thống/banner
            bundle.putString("playlist_cover_path", playlist.coverPath)

            fragment.arguments = bundle

            // Gọi FragmentManager để thay thế màn hình Home bằng màn hình PlaylistDetail
            requireActivity().supportFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .addToBackStack(null)
                .commit()
        }
        viewPagerBanner.adapter = bannerAdapter

        // Liên kết ViewPager2 và TabLayout để hiển thị dấu chấm
        TabLayoutMediator(tabLayoutIndicator, viewPagerBanner) { _, _ -> }.attach()

        // Runnable thực hiện việc trượt tới trang tiếp theo
        sliderRunnable = Runnable {
            val currentItem = viewPagerBanner.currentItem
            val itemCount = bannerAdapter.itemCount
            if (itemCount > 0) {
                if (currentItem == itemCount - 1) {
                    viewPagerBanner.setCurrentItem(0, true) // Về lại đầu
                } else {
                    viewPagerBanner.setCurrentItem(currentItem + 1, true) // Qua trang kế tiếp
                }
            }
        }

        // Lắng nghe sự kiện chuyển trang để thiết lập vòng lặp lại Handler
        viewPagerBanner.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)
                sliderHandler.removeCallbacks(sliderRunnable)
                sliderHandler.postDelayed(sliderRunnable, 3000) // Chờ 3 giây thì trượt
            }
        })
    }

    // --- QUẢN LÝ VÒNG ĐỜI ĐỂ NGỪNG TRƯỢT KHI ẨN FRAGMENT ---
    override fun onPause() {
        super.onPause()
        if (::sliderRunnable.isInitialized) {
            sliderHandler.removeCallbacks(sliderRunnable)
        }
    }

    override fun onResume() {
        super.onResume()
        if (::sliderRunnable.isInitialized) {
            sliderHandler.postDelayed(sliderRunnable, 3000)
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