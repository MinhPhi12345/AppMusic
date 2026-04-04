package com.example.project.fragment

import android.os.Bundle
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
import com.example.project.ui.PlaylistDetailFragment

class FavoriteFragment : Fragment() {

    private var _binding: FragmentFavoriteBinding? = null
    private val binding get() = _binding!!

    private lateinit var dbHelper: SongDatabaseHelper
    private lateinit var songAdapter: SongAdapter
    private lateinit var playlistAdapter: SuggestedPlaylistAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentFavoriteBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        dbHelper = SongDatabaseHelper(requireContext())

        setupRecyclerViews()
    }

    // Cập nhật dữ liệu mỗi khi người dùng quay lại tab này
    override fun onResume() {
        super.onResume()
        // 1. Load lại danh sách bài hát và playlist từ database
        refreshData()

        // 2. Kiểm tra xem có nhạc đang phát không để đổi màu ngay lập tức
        MainActivity.currentPlayingSong?.let { song ->
            if (::songAdapter.isInitialized) {
                songAdapter.setPlayingSongId(song.id)
            }
        }
    }

    private fun setupRecyclerViews() {
        // 1. Khởi tạo Song Adapter với logic phát nhạc
        songAdapter = SongAdapter(
            isPlaylistView = true, // <--- THÊM DÒNG NÀY ĐỂ HIỂN THỊ DẠNG DANH SÁCH DỌC NHỎ GỌN NHƯ TRONG PLAYLIST
            onSongClick = { song ->
                // Gọi hàm phát nhạc từ MainActivity
                (requireActivity() as? com.example.project.activity.MainActivity)?.playSong(song)

                // Log để kiểm tra xem nó có nhận lệnh không
                android.util.Log.d("FAVORITE_CLICK", "Đang phát bài: ${song.title}")
            },
            onMoreClick = { song, view -> /* Menu xóa favorite */ }
        )
        binding.recyclerFavoriteSongs.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = songAdapter
        }

        // Khởi tạo Playlist Adapter (Ban đầu cho list rỗng)
        playlistAdapter = SuggestedPlaylistAdapter(
            playlists = emptyList(),
            onClick = { playlist -> openPlaylistDetail(playlist) }
        )
        binding.recyclerFavoritePlaylists.apply {
            layoutManager = GridLayoutManager(requireContext(), 2) // Nên để 2 cho dễ nhìn hơn 4
            adapter = playlistAdapter
        }
    }

    fun updatePlayingSong(songId: Long) {
        if (::songAdapter.isInitialized) {
            songAdapter.setPlayingSongId(songId)
            // Dòng này cực kỳ quan trọng: Ép RecyclerView vẽ lại ngay lập tức
            view?.post {
                songAdapter.notifyDataSetChanged()
            }
        }
    }

    private fun refreshData() {
        // Load bài hát
        val songs = dbHelper.getFavoriteSongs()
        songAdapter.submitList(songs)

        // Hiển thị/Ẩn text báo trống nếu cần (tùy layout của bạn)
        // binding.txtNoSongs.visibility = if (songs.isEmpty()) View.VISIBLE else View.GONE

        // Load playlist
        val playlists = dbHelper.getFavoritePlaylists()

        // Cập nhật lại list cho adapter thay vì khởi tạo lại adapter mới
        playlistAdapter.updateData(playlists)
        // Lưu ý: Bạn cần thêm hàm updateData vào SuggestedPlaylistAdapter
    }

    private fun openPlaylistDetail(playlist: Playlist) {
        // 1. Ép kiểu về MainActivity để dùng hàm tập trung
        val mainActivity = requireActivity() as? com.example.project.activity.MainActivity

        // Nếu playlist.type == 0 -> true (Hiện nút Add)
        // Nếu playlist.type == 1 -> false (Hiện nút Tim)
        val isUser = (playlist.type == 1)

        mainActivity?.openPlaylistDetail(
            playlist.id,
            playlist.name,
            isUser,
            playlist.coverPath
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}