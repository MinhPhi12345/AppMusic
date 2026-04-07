package com.example.project.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.widget.PopupMenu
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.project.R
import com.example.project.activity.MainActivity
import com.example.project.adapter.SongAdapter
import com.example.project.adapter.SuggestedPlaylistAdapter
import com.example.project.adapter.HomeAlbumAdapter
import com.example.project.database.SongDatabaseHelper
import com.example.project.databinding.FragmentFavoriteBinding
import com.example.project.model.Playlist
import com.example.project.utils.SessionManager

class FavoriteFragment : Fragment() {

    private var _binding: FragmentFavoriteBinding? = null
    private val binding get() = _binding!!

    private lateinit var dbHelper: SongDatabaseHelper
    private lateinit var sessionManager: SessionManager
    private lateinit var songAdapter: SongAdapter
    private lateinit var playlistAdapter: SuggestedPlaylistAdapter
    private lateinit var albumAdapter: HomeAlbumAdapter

    private var currentUserId: Int = -1

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentFavoriteBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        dbHelper = SongDatabaseHelper(requireContext())
        sessionManager = SessionManager(requireContext())

        currentUserId = sessionManager.getUserId()

        setupRecyclerViews()
    }

    override fun onResume() {
        super.onResume()
        refreshData()

        MainActivity.currentPlayingSong?.let { song ->
            if (::songAdapter.isInitialized) {
                songAdapter.setPlayingSongId(song.id)
            }
        }
    }

    private fun setupRecyclerViews() {
        // 1. Bài hát
        songAdapter = SongAdapter(
            isPlaylistView = true,
            onSongClick = { song ->
                val currentSongs = songAdapter.currentList
                MainActivity.instance?.playSong(song, currentSongs)
            },
            // ĐÃ THÊM: Gọi menu khi bấm nút 3 chấm
            onMoreClick = { song, anchorView ->
                showSongMenu(song, anchorView)
            }
        )
        binding.recyclerFavoriteSongs.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = songAdapter
        }

        // 2. Playlist
        playlistAdapter = SuggestedPlaylistAdapter(
            playlists = emptyList(),
            onClick = { playlist -> openPlaylistDetail(playlist) }
        )
        binding.recyclerFavoritePlaylists.apply {
            layoutManager = GridLayoutManager(requireContext(), 2)
            adapter = playlistAdapter
        }

        // 3. Album
        albumAdapter = HomeAlbumAdapter(
            list = emptyList(),
            dbHelper = dbHelper,
            onClick = { album -> openAlbumDetail(album) }
        )
        binding.recyclerFavoriteAlbums.apply {
            layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
            adapter = albumAdapter
        }
    }

    // --- HÀM TẠO MENU 3 CHẤM CHO BÀI HÁT YÊU THÍCH ---
    private fun showSongMenu(song: com.example.project.model.Song, anchor: View) {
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
                    // Cập nhật Database
                    dbHelper.toggleFavorite(song.id, !song.isFavorite)

                    // Gọi hàm refreshData để load lại danh sách (Bài hát sẽ biến mất khỏi tab này)
                    refreshData()

                    val msg = if (!song.isFavorite) "Đã thêm vào yêu thích" else "Đã xóa khỏi yêu thích"
                    Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()
                    true
                }
                else -> false
            }
        }
        popup.show()
    }

    fun updatePlayingSong(songId: Long) {
        if (::songAdapter.isInitialized) {
            songAdapter.setPlayingSongId(songId)
            binding.recyclerFavoriteSongs.post { songAdapter.notifyDataSetChanged() }
        }
    }

    private fun refreshData() {
        val songs = dbHelper.getFavoriteSongs()
        songAdapter.submitList(songs)

        val playlists = dbHelper.getFavoritePlaylists(currentUserId)
        playlistAdapter.updateData(playlists)

        val albums = dbHelper.getFavoriteAlbums()
        albumAdapter.updateData(albums)

        binding.txtNoFavoriteSongs.visibility = if (songs.isEmpty()) View.VISIBLE else View.GONE
        binding.txtNoFavoritePlaylists.visibility = if (playlists.isEmpty()) View.VISIBLE else View.GONE
        binding.txtNoFavoriteAlbums.visibility = if (albums.isEmpty()) View.VISIBLE else View.GONE
    }

    // Mở Playlist (Bình thường)
    private fun openPlaylistDetail(playlist: Playlist) {
        MainActivity.instance?.openPlaylistDetail(
            playlist.id,
            playlist.name,
            (playlist.type == 0),
            playlist.coverPath
        )
    }

    // Mở Album (Bắt buộc phải gán is_album = true)
    private fun openAlbumDetail(album: Playlist) {
        val fragment = PlaylistDetailFragment().apply {
            arguments = Bundle().apply {
                putLong("playlist_id", album.id)
                putString("playlist_name", album.name)
                putString("playlist_cover_path", album.coverPath)
                putBoolean("is_album", true) // Báo cho màn hình biết đây là Album
            }
        }

        // Dùng supportFragmentManager của Activity tổng để tránh lỗi No View Found
        requireActivity().supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .addToBackStack(null)
            .commit()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}