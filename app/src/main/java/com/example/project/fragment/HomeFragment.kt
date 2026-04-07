package com.example.project.fragment

import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.TextView
import android.widget.Toast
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

class HomeFragment : Fragment(R.layout.fragment_home) {

    private lateinit var songAdapter: SongAdapter
    private lateinit var artistAdapter: ArtistAdapter
    private lateinit var favoriteSongAdapter: SongAdapter
    private lateinit var recentAdapter: SongAdapter
    private lateinit var homeGenreAdapter: HomeGenreAdapter
    private lateinit var dbHelper: SongDatabaseHelper

    private lateinit var viewPagerBanner: ViewPager2
    private lateinit var tabLayoutIndicator: TabLayout
    private lateinit var bannerAdapter: BannerPlaylistAdapter
    private val sliderHandler = Handler(Looper.getMainLooper())
    private lateinit var sliderRunnable: Runnable

    private var currentUserId: Int = -1

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        dbHelper = SongDatabaseHelper(requireContext())

        val sharedPref = requireContext().getSharedPreferences("UserSession", Context.MODE_PRIVATE)
        currentUserId = sharedPref.getInt("user_id", -1)

        val userName = sharedPref.getString("name", sharedPref.getString("username", ""))
        val tvWelcomeUser = view.findViewById<TextView>(R.id.tvWelcomeUser)

        tvWelcomeUser.text = if (!userName.isNullOrEmpty()) "Xin chào $userName!" else "Xin chào!"

        setupRecyclerViews(view)

        viewPagerBanner = view.findViewById(R.id.viewPagerBanner)
        tabLayoutIndicator = view.findViewById(R.id.tabLayoutIndicator)
        setupBanner()

        loadData()
    }

    private fun setupRecyclerViews(view: View) {
        val recyclerHomeTopic = view.findViewById<RecyclerView>(R.id.recyclerHomeTopic)
        recyclerHomeTopic.layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        homeGenreAdapter = HomeGenreAdapter { genre ->
            Toast.makeText(requireContext(), "Chủ đề: ${genre.name}", Toast.LENGTH_SHORT).show()
        }
        recyclerHomeTopic.adapter = homeGenreAdapter

        val recyclerTrending = view.findViewById<RecyclerView>(R.id.recyclerTrending)
        recyclerTrending.layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        songAdapter = SongAdapter(onSongClick = { song ->
            (activity as? MainActivity)?.playSong(song, dbHelper.getAllSongs())
        })
        recyclerTrending.adapter = songAdapter

        val recyclerArtists = view.findViewById<RecyclerView>(R.id.recyclerArtists)
        recyclerArtists.layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        artistAdapter = ArtistAdapter(mutableListOf()) { artist ->
            (activity as? MainActivity)?.openArtistDetail(artist.name, artist.imagePath)
        }
        recyclerArtists.adapter = artistAdapter

        val recyclerFavorites = view.findViewById<RecyclerView>(R.id.recyclerFavorites)
        recyclerFavorites.layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        favoriteSongAdapter = SongAdapter(onSongClick = { song ->
            (activity as? MainActivity)?.playSong(song, dbHelper.getFavoriteSongs())
        })
        recyclerFavorites.adapter = favoriteSongAdapter

        val recyclerRecent = view.findViewById<RecyclerView>(R.id.recyclerRecentlyPlayed)
        recyclerRecent.layoutManager = LinearLayoutManager(requireContext())

        recentAdapter = SongAdapter(
            isRecentView = true,
            onSongClick = { song ->
                (activity as? MainActivity)?.playSong(song, dbHelper.getRecentlyPlayedSongs(currentUserId))
            }
        )
        recyclerRecent.adapter = recentAdapter
    }

    private fun loadData() {
        songAdapter.submitList(dbHelper.getAllSongs())
        artistAdapter.updateList(dbHelper.getAllArtists())

        // --- CẬP NHẬT DANH SÁCH THỂ LOẠI TỪ TRANG SEARCH ---
        val genreNames = listOf(
            "Nhạc Trẻ", "Bolero", "Pop", "Rock",
            "EDM", "Hip Hop", "R&B", "Jazz",
            "Indie", "Acoustic", "Nhạc Phim", "Lofi"
        )

        val genreList = genreNames.mapIndexed { index, name ->
            mapGenreToData(index, name)
        }
        homeGenreAdapter.submitList(genreList)

        updateFavoriteSongsUI()
        updateRecentSongsUI()

        MainActivity.currentPlayingSong?.let { updatePlayingSong(it.id) }
    }

    private fun mapGenreToData(id: Int, name: String): Genre {
        // Gán ảnh tương ứng cho từng thể loại.
        // Hãy đảm bảo bạn đã thêm các file ảnh này vào thư mục drawable
        val imageRes = when (name) {
            "Nhạc Trẻ" -> R.drawable.bg_nhac_tre
            "Bolero"   -> R.drawable.bg_bolero
            "Pop"      -> R.drawable.bg_pop
            "Rock"     -> R.drawable.bg_rock
            "EDM"      -> R.drawable.bg_edm
            "Hip Hop"  -> R.drawable.bg_hiphop
            "R&B"      -> R.drawable.bg_rnb
            "Jazz"     -> R.drawable.bg_jazz
            "Indie"    -> R.drawable.bg_indie
            "Acoustic" -> R.drawable.bg_acoustic
            "Nhạc Phim"-> R.drawable.bg_nhac_phim
            "Lofi"     -> R.drawable.bg_lofi
            else       -> R.drawable.ic_music
        }

        return Genre(id, name, "#5E35B1", imageRes)
    }

    private fun updateFavoriteSongsUI() {
        val favoriteSongs = dbHelper.getFavoriteSongs()
        val hasData = favoriteSongs.isNotEmpty()
        view?.findViewById<TextView>(R.id.tvFavoritesTitle)?.visibility = if (hasData) View.VISIBLE else View.GONE
        view?.findViewById<RecyclerView>(R.id.recyclerFavorites)?.visibility = if (hasData) View.VISIBLE else View.GONE
        if (hasData) favoriteSongAdapter.submitList(favoriteSongs)
    }

    private fun updateRecentSongsUI() {
        val recentSongs = dbHelper.getRecentlyPlayedSongs(currentUserId)
        val hasData = recentSongs.isNotEmpty()
        view?.findViewById<TextView>(R.id.tvRecentTitle)?.visibility = if (hasData) View.VISIBLE else View.GONE
        view?.findViewById<RecyclerView>(R.id.recyclerRecentlyPlayed)?.visibility = if (hasData) View.VISIBLE else View.GONE
        if (hasData) recentAdapter.submitList(recentSongs)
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