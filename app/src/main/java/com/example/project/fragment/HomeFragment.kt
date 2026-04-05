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
import com.example.project.ui.PlaylistDetailFragment

class HomeFragment : Fragment(R.layout.fragment_home) {

    private lateinit var songAdapter: SongAdapter
    private lateinit var artistAdapter: ArtistAdapter
    private lateinit var favoriteSongAdapter: SongAdapter
    private lateinit var dbHelper: SongDatabaseHelper

    // --- CÁC BIẾN CHO BANNER SLIDER ---
    private lateinit var viewPagerBanner: ViewPager2
    private lateinit var tabLayoutIndicator: TabLayout
    private lateinit var bannerAdapter: BannerPlaylistAdapter
    private val sliderHandler = Handler(Looper.getMainLooper())
    private lateinit var sliderRunnable: Runnable

    // Biến lưu User ID hiện tại
    private var currentUserId: Int = -1

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        dbHelper = SongDatabaseHelper(requireContext())

        // --- 0. LOGIC LẤY THÔNG TIN NGƯỜI DÙNG ---
        val sharedPref = requireContext().getSharedPreferences("UserSession", Context.MODE_PRIVATE)
        currentUserId = sharedPref.getInt("user_id", -1) // Lấy ID để fix lỗi gọi hàm DB

        val userName = sharedPref.getString("name", sharedPref.getString("username", ""))
        val tvWelcomeUser = view.findViewById<TextView>(R.id.tvWelcomeUser)

        if (!userName.isNullOrEmpty()) {
            tvWelcomeUser.text = "Xin chào $userName!"
        } else {
            tvWelcomeUser.text = "Xin chào!"
        }

        // --- KHU VỰC BANNER SLIDER ---
        viewPagerBanner = view.findViewById(R.id.viewPagerBanner)
        tabLayoutIndicator = view.findViewById(R.id.tabLayoutIndicator)
        setupBanner()

        // --- 1. SETUP RECYCLERVIEWS ---
        setupRecyclerViews(view)

        // --- 2. LOAD DỮ LIỆU BAN ĐẦU ---
        loadData()
    }

    private fun setupRecyclerViews(view: View) {
        // Trending
        val recyclerTrending = view.findViewById<RecyclerView>(R.id.recyclerTrending)
        recyclerTrending.layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        if (recyclerTrending.onFlingListener == null) {
            val snapHelper = androidx.recyclerview.widget.LinearSnapHelper()
            snapHelper.attachToRecyclerView(recyclerTrending)
        }
        songAdapter = SongAdapter(onSongClick = { song ->
            (activity as? MainActivity)?.playSong(song, dbHelper.getAllSongs())
        })
        recyclerTrending.adapter = songAdapter

        // Artists
        val recyclerArtists = view.findViewById<RecyclerView>(R.id.recyclerArtists)
        recyclerArtists.layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        artistAdapter = ArtistAdapter(mutableListOf()) { artist ->
            (activity as? MainActivity)?.openArtistDetail(artist.name, artist.imagePath)
        }
        recyclerArtists.adapter = artistAdapter

        // Favorites
        val recyclerFavorites = view.findViewById<RecyclerView>(R.id.recyclerFavorites)
        recyclerFavorites.layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        favoriteSongAdapter = SongAdapter(onSongClick = { song ->
            (activity as? MainActivity)?.playSong(song, dbHelper.getFavoriteSongs())
        })
        recyclerFavorites.adapter = favoriteSongAdapter
    }

    private fun loadData() {
        // Load Trending
        val listTrending = dbHelper.getAllSongs()
        songAdapter.submitList(ArrayList(listTrending))

        // Load Artists
        val listArtists = dbHelper.getAllArtists()
        artistAdapter.updateList(listArtists)

        // Load Favorites
        updateFavoriteSongsUI()

        // Đồng bộ bài đang phát
        MainActivity.currentPlayingSong?.let {
            songAdapter.setPlayingSongId(it.id)
            favoriteSongAdapter.setPlayingSongId(it.id)
        }
    }

    private fun updateFavoriteSongsUI() {
        val view = view ?: return
        val tvFavoritesTitle = view.findViewById<TextView>(R.id.tvFavoritesTitle)
        val recyclerFavorites = view.findViewById<RecyclerView>(R.id.recyclerFavorites)

        val favoriteSongs = dbHelper.getFavoriteSongs()

        if (favoriteSongs.isNotEmpty()) {
            favoriteSongAdapter.submitList(ArrayList(favoriteSongs))
            tvFavoritesTitle.visibility = View.VISIBLE
            recyclerFavorites.visibility = View.VISIBLE
        } else {
            tvFavoritesTitle.visibility = View.GONE
            recyclerFavorites.visibility = View.GONE
        }
    }

    private fun setupBanner() {
        // ĐÃ SỬA: Truyền currentUserId vào hàm để fix lỗi biên dịch
        val listPlaylists = dbHelper.getSuggestedPlaylists(currentUserId)

        bannerAdapter = BannerPlaylistAdapter(listPlaylists) { playlist ->
            val fragment = PlaylistDetailFragment()
            val bundle = Bundle()
            bundle.putLong("playlist_id", playlist.id)
            bundle.putString("playlist_name", playlist.name)
            bundle.putBoolean("is_user_playlist", playlist.type == 0)
            bundle.putString("playlist_cover_path", playlist.coverPath)
            fragment.arguments = bundle

            requireActivity().supportFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .addToBackStack(null)
                .commit()
        }
        viewPagerBanner.adapter = bannerAdapter
        TabLayoutMediator(tabLayoutIndicator, viewPagerBanner) { _, _ -> }.attach()

        sliderRunnable = Runnable {
            val itemCount = bannerAdapter.itemCount
            if (itemCount > 0) {
                val nextItem = (viewPagerBanner.currentItem + 1) % itemCount
                viewPagerBanner.setCurrentItem(nextItem, true)
            }
        }

        viewPagerBanner.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)
                sliderHandler.removeCallbacks(sliderRunnable)
                sliderHandler.postDelayed(sliderRunnable, 3000)
            }
        })
    }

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
        updateFavoriteSongsUI()
    }

    fun updatePlayingSong(songId: Long) {
        if (::songAdapter.isInitialized) {
            songAdapter.setPlayingSongId(songId)
        }
        if (::favoriteSongAdapter.isInitialized) {
            favoriteSongAdapter.setPlayingSongId(songId)
        }
    }
}