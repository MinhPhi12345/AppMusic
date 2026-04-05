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
    private lateinit var recentAdapter: SongAdapter // Adapter cho nhạc gần đây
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
        currentUserId = sharedPref.getInt("user_id", -1)

        val userName = sharedPref.getString("name", sharedPref.getString("username", ""))
        val tvWelcomeUser = view.findViewById<TextView>(R.id.tvWelcomeUser)

        tvWelcomeUser.text = if (!userName.isNullOrEmpty()) "Xin chào $userName!" else "Xin chào!"

        // --- 1. SETUP RECYCLERVIEWS ---
        setupRecyclerViews(view)

        // --- 2. SETUP BANNER SLIDER ---
        viewPagerBanner = view.findViewById(R.id.viewPagerBanner)
        tabLayoutIndicator = view.findViewById(R.id.tabLayoutIndicator)
        setupBanner()

        // --- 3. LOAD DỮ LIỆU BAN ĐẦU ---
        loadData()
    }

    private fun setupRecyclerViews(view: View) {
        // 1. Trending (Ngang - Dạng Grid hoặc ô vuông)
        val recyclerTrending = view.findViewById<RecyclerView>(R.id.recyclerTrending)
        recyclerTrending.layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        songAdapter = SongAdapter(onSongClick = { song ->
            (activity as? MainActivity)?.playSong(song, dbHelper.getAllSongs())
        })
        recyclerTrending.adapter = songAdapter

        // 2. Artists (Ngang)
        val recyclerArtists = view.findViewById<RecyclerView>(R.id.recyclerArtists)
        recyclerArtists.layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        artistAdapter = ArtistAdapter(mutableListOf()) { artist ->
            (activity as? MainActivity)?.openArtistDetail(artist.name, artist.imagePath)
        }
        recyclerArtists.adapter = artistAdapter

        // 3. Favorites (Ngang)
        val recyclerFavorites = view.findViewById<RecyclerView>(R.id.recyclerFavorites)
        recyclerFavorites.layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        favoriteSongAdapter = SongAdapter(onSongClick = { song ->
            (activity as? MainActivity)?.playSong(song, dbHelper.getFavoriteSongs())
        })
        recyclerFavorites.adapter = favoriteSongAdapter

        // 4. NGHE GẦN ĐÂY (DỌC - ĐÃ SỬA: TRUYỀN isRecentView = true)
        val recyclerRecent = view.findViewById<RecyclerView>(R.id.recyclerRecentlyPlayed)
        recyclerRecent.layoutManager = LinearLayoutManager(requireContext())

        recentAdapter = SongAdapter(
            isRecentView = true, // QUAN TRỌNG: Để Adapter dùng layout item_recent_song
            onSongClick = { song ->
                (activity as? MainActivity)?.playSong(song, dbHelper.getRecentlyPlayedSongs(currentUserId))
            }
        )
        recyclerRecent.adapter = recentAdapter
    }

    private fun loadData() {
        songAdapter.submitList(dbHelper.getAllSongs())
        artistAdapter.updateList(dbHelper.getAllArtists())

        updateFavoriteSongsUI()
        updateRecentSongsUI()

        // Đồng bộ bài đang phát
        MainActivity.currentPlayingSong?.let { updatePlayingSong(it.id) }
    }

    private fun updateFavoriteSongsUI() {
        val favoriteSongs = dbHelper.getFavoriteSongs()
        val hasData = favoriteSongs.isNotEmpty()

        view?.findViewById<TextView>(R.id.tvFavoritesTitle)?.visibility = if (hasData) View.VISIBLE else View.GONE
        view?.findViewById<RecyclerView>(R.id.recyclerFavorites)?.visibility = if (hasData) View.VISIBLE else View.GONE

        if (hasData) {
            favoriteSongAdapter.submitList(favoriteSongs)
        }
    }

    private fun updateRecentSongsUI() {
        val recentSongs = dbHelper.getRecentlyPlayedSongs(currentUserId)
        val hasData = recentSongs.isNotEmpty()

        view?.findViewById<TextView>(R.id.tvRecentTitle)?.visibility = if (hasData) View.VISIBLE else View.GONE
        view?.findViewById<RecyclerView>(R.id.recyclerRecentlyPlayed)?.visibility = if (hasData) View.VISIBLE else View.GONE

        if (hasData) {
            recentAdapter.submitList(recentSongs)
        }
    }

    private fun setupBanner() {
        val listPlaylists = dbHelper.getSuggestedPlaylists(currentUserId)
        bannerAdapter = BannerPlaylistAdapter(listPlaylists) { playlist ->
            (activity as? MainActivity)?.openPlaylistDetail(
                playlist.id, playlist.name, playlist.type == 0, playlist.coverPath
            )
        }
        viewPagerBanner.adapter = bannerAdapter
        TabLayoutMediator(tabLayoutIndicator, viewPagerBanner) { _, _ -> }.attach()

        sliderRunnable = Runnable {
            if (bannerAdapter.itemCount > 0) {
                val nextItem = (viewPagerBanner.currentItem + 1) % bannerAdapter.itemCount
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

    override fun onResume() {
        super.onResume()
        if (::sliderRunnable.isInitialized) {
            sliderHandler.postDelayed(sliderRunnable, 3000)
        }
        updateFavoriteSongsUI()
        updateRecentSongsUI()
    }

    override fun onPause() {
        super.onPause()
        if (::sliderRunnable.isInitialized) {
            sliderHandler.removeCallbacks(sliderRunnable)
        }
    }

    fun updatePlayingSong(songId: Long) {
        if (::songAdapter.isInitialized) songAdapter.setPlayingSongId(songId)
        if (::favoriteSongAdapter.isInitialized) favoriteSongAdapter.setPlayingSongId(songId)
        if (::recentAdapter.isInitialized) recentAdapter.setPlayingSongId(songId)
    }
}