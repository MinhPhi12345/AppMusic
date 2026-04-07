package com.example.project.fragment

import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.TextView
import androidx.appcompat.widget.PopupMenu
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.example.project.R
import com.example.project.activity.MainActivity
import com.example.project.adapter.SongAdapter
import com.example.project.adapter.ArtistAdapter
import com.example.project.adapter.BannerPlaylistAdapter
import com.example.project.adapter.HomeAlbumAdapter // Import Adapter mới
import com.example.project.database.SongDatabaseHelper
import com.example.project.model.Song
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator

class HomeFragment : Fragment(R.layout.fragment_home) {

    private lateinit var songAdapter: SongAdapter
    private lateinit var artistAdapter: ArtistAdapter
    private lateinit var favoriteSongAdapter: SongAdapter
    private lateinit var recentAdapter: SongAdapter
    private lateinit var homeAlbumAdapter: HomeAlbumAdapter // Cập nhật class adapter ở đây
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
        // 1. Trending
        val recyclerTrending = view.findViewById<RecyclerView>(R.id.recyclerTrending)
        recyclerTrending.layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        songAdapter = SongAdapter(
            onSongClick = { song ->
                saveToRecent(song.id)
                (activity as? MainActivity)?.playSong(song, dbHelper.getAllSongs())
            },
            onMoreClick = { song, anchor -> showSongMenu(song, anchor) }
        )
        recyclerTrending.adapter = songAdapter

        // 2. Artists
        val recyclerArtists = view.findViewById<RecyclerView>(R.id.recyclerArtists)
        recyclerArtists.layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        artistAdapter = ArtistAdapter(mutableListOf()) { artist ->
            (activity as? MainActivity)?.openArtistDetail(artist.name, artist.imagePath)
        }
        recyclerArtists.adapter = artistAdapter

        // --- CẬP NHẬT: 2.5 Albums với Giao diện Hiện đại ---
        val recyclerAlbums = view.findViewById<RecyclerView>(R.id.recyclerAlbums)
        recyclerAlbums.layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)

        homeAlbumAdapter = HomeAlbumAdapter(mutableListOf(), dbHelper) { album ->

            // THAY VÌ GỌI MainActivity.openPlaylistDetail, CHÚNG TA TỰ MỞ KÈM CỜ IS_ALBUM
            val fragment = PlaylistDetailFragment().apply {
                arguments = Bundle().apply {
                    putLong("playlist_id", album.id)
                    putString("playlist_name", album.name)
                    putString("playlist_cover_path", album.coverPath)
                    // QUAN TRỌNG NHẤT LÀ DÒNG DƯỚI ĐÂY: Báo cho màn hình biết đây là Album!
                    putBoolean("is_album", true)
                }
            }

            // Mở màn hình (Thay R.id.fragment_container bằng ID container chứa fragment trong MainActivity của bạn nếu khác)
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .addToBackStack(null)
                .commit()
        }
        recyclerAlbums.adapter = homeAlbumAdapter
        recyclerAlbums.adapter = homeAlbumAdapter
        // --- KẾT THÚC CẬP NHẬT ---

        // 3. Favorites
        val recyclerFavorites = view.findViewById<RecyclerView>(R.id.recyclerFavorites)
        recyclerFavorites.layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        favoriteSongAdapter = SongAdapter(
            onSongClick = { song ->
                saveToRecent(song.id)
                (activity as? MainActivity)?.playSong(song, dbHelper.getFavoriteSongs())
            },
            onMoreClick = { song, anchor -> showSongMenu(song, anchor) }
        )
        recyclerFavorites.adapter = favoriteSongAdapter

        // 4. NGHE GẦN ĐÂY
        val recyclerRecent = view.findViewById<RecyclerView>(R.id.recyclerRecentlyPlayed)
        recyclerRecent.layoutManager = LinearLayoutManager(requireContext())

        recentAdapter = SongAdapter(
            isRecentView = true,
            onSongClick = { song ->
                saveToRecent(song.id)
                (activity as? MainActivity)?.playSong(song, dbHelper.getRecentlyPlayedSongs(currentUserId))
            },
            onMoreClick = { song, anchor -> showSongMenu(song, anchor) }
        )
        recyclerRecent.adapter = recentAdapter
    }

    private fun showSongMenu(song: Song, anchor: View) {
        val popup = PopupMenu(requireContext(), anchor)
        popup.menu.add("Thêm vào danh sách phát")
        popup.menu.add(if (song.isFavorite) "Xóa khỏi yêu thích" else "Thêm vào yêu thích")

        popup.setOnMenuItemClickListener { item ->
            when (item.title) {
                "Thêm vào danh sách phát" -> {
                    // Logic thêm vào playlist
                    true
                }
                "Thêm vào yêu thích", "Xóa khỏi yêu thích" -> {
                    dbHelper.toggleFavorite(song.id, !song.isFavorite)
                    loadData()
                    true
                }
                else -> false
            }
        }
        popup.show()
    }

    private fun saveToRecent(songId: Long) {
        if (currentUserId != -1) {
            dbHelper.insertRecentlyPlayed(songId, currentUserId)
            updateRecentSongsUI()
        }
    }

    private fun loadData() {
        songAdapter.submitList(dbHelper.getAllSongs())
        artistAdapter.updateList(dbHelper.getAllArtists())

        // Load Album nổi bật (Lọc các album được công khai)
        val publicAlbums = dbHelper.getAllAlbums().filter { it.type == 1 }
        homeAlbumAdapter.updateData(publicAlbums)

        updateFavoriteSongsUI()
        updateRecentSongsUI()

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

        // Cập nhật lại danh sách album khi quay lại
        val publicAlbums = dbHelper.getAllAlbums().filter { it.type == 1 }
        if (::homeAlbumAdapter.isInitialized) homeAlbumAdapter.updateData(publicAlbums)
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