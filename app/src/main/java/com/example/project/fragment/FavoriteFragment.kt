package com.example.project.fragment

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.project.activity.MainActivity
import com.example.project.adapter.SongAdapter
import com.example.project.adapter.SuggestedPlaylistAdapter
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

        // Lấy ID từ SessionManager để đảm bảo đồng bộ với MainActivity
        currentUserId = sessionManager.getUserId()

        setupRecyclerViews()
    }

    override fun onResume() {
        super.onResume()
        refreshData()

        // Đồng bộ màu tím cho bài đang phát
        MainActivity.currentPlayingSong?.let { song ->
            if (::songAdapter.isInitialized) {
                songAdapter.setPlayingSongId(song.id)
            }
        }
    }

    private fun setupRecyclerViews() {
        songAdapter = SongAdapter(
            isPlaylistView = true,
            onSongClick = { song ->
                val currentSongs = songAdapter.currentList
                MainActivity.instance?.playSong(song, currentSongs)
            }
        )
        binding.recyclerFavoriteSongs.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = songAdapter
        }

        playlistAdapter = SuggestedPlaylistAdapter(
            playlists = emptyList(),
            onClick = { playlist -> openPlaylistDetail(playlist) }
        )
        binding.recyclerFavoritePlaylists.apply {
            layoutManager = GridLayoutManager(requireContext(), 2)
            adapter = playlistAdapter
        }
    }

    // Hàm đổi màu chữ khi MainActivity phát nhạc
    fun updatePlayingSong(songId: Long) {
        if (::songAdapter.isInitialized) {
            songAdapter.setPlayingSongId(songId)
            // Ép RecyclerView cập nhật lại ngay lập tức
            binding.recyclerFavoriteSongs.post { songAdapter.notifyDataSetChanged() }
        }
    }

    private fun refreshData() {
        // 1. Load bài hát yêu thích (Hàm này bạn đã viết chuẩn nên nó vẫn hiện)
        val songs = dbHelper.getFavoriteSongs()
        songAdapter.submitList(songs)

        // 2. Load playlist yêu thích (Hàm SQL đã được nới lỏng ở trên)
        val playlists = dbHelper.getFavoritePlaylists(currentUserId)

        // Cập nhật adapter và ép vẽ lại giao diện
        playlistAdapter.updateData(playlists)

        // Xử lý hiển thị thông báo khi không có dữ liệu
        binding.txtNoFavoriteSongs.visibility = if (songs.isEmpty()) View.VISIBLE else View.GONE
        binding.txtNoFavoritePlaylists.visibility = if (playlists.isEmpty()) View.VISIBLE else View.GONE

        Log.d("FAVORITE_CHECK", "Số lượng playlist tìm thấy: ${playlists.size}")
    }

    private fun openPlaylistDetail(playlist: Playlist) {
        // Dùng luôn instance của MainActivity cho đồng bộ
        MainActivity.instance?.openPlaylistDetail(
            playlist.id,
            playlist.name,
            (playlist.type == 0),
            playlist.coverPath
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}