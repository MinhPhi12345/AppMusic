package com.example.project.fragment

import android.content.Context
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

class FavoriteFragment : Fragment() {

    private var _binding: FragmentFavoriteBinding? = null
    private val binding get() = _binding!!

    private lateinit var dbHelper: SongDatabaseHelper
    private lateinit var songAdapter: SongAdapter
    private lateinit var playlistAdapter: SuggestedPlaylistAdapter

    // Biến lưu ID người dùng hiện tại để lọc đúng playlist yêu thích của họ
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

        // 1. Lấy User ID từ SharedPreferences (Lưu ý: dùng đúng tên "UserSession" và "user_id" từ LoginActivity)
        val sharedPref = requireActivity().getSharedPreferences("UserSession", Context.MODE_PRIVATE)
        currentUserId = sharedPref.getInt("user_id", -1)

        setupRecyclerViews()
    }

    override fun onResume() {
        super.onResume()
        // Mỗi khi quay lại tab Yêu thích, nạp lại dữ liệu mới nhất
        refreshData()

        // Cập nhật trạng thái bài hát đang phát (để đổi màu chữ/icon nếu cần)
        MainActivity.currentPlayingSong?.let { song ->
            if (::songAdapter.isInitialized) {
                songAdapter.setPlayingSongId(song.id)
            }
        }
    }

    private fun setupRecyclerViews() {
        // Cấu hình Adapter Bài hát yêu thích (Dạng danh sách dọc thu nhỏ)
        songAdapter = SongAdapter(
            isPlaylistView = true,
            onSongClick = { song ->
                (requireActivity() as? MainActivity)?.playSong(song)
            },
            onMoreClick = { song, view ->
                // Nơi xử lý menu xóa khỏi danh sách yêu thích
            }
        )
        binding.recyclerFavoriteSongs.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = songAdapter
        }

        // Cấu hình Adapter Playlist yêu thích (Dạng lưới 2 cột)
        playlistAdapter = SuggestedPlaylistAdapter(
            playlists = emptyList(),
            onClick = { playlist -> openPlaylistDetail(playlist) }
        )
        binding.recyclerFavoritePlaylists.apply {
            layoutManager = GridLayoutManager(requireContext(), 2)
            adapter = playlistAdapter
        }
    }

    /**
     * Cập nhật trạng thái bài hát đang phát từ MainActivity
     */
    fun updatePlayingSong(songId: Long) {
        if (::songAdapter.isInitialized) {
            songAdapter.setPlayingSongId(songId)
            // Ép RecyclerView vẽ lại để đổi màu bài đang phát
            view?.post {
                songAdapter.notifyDataSetChanged()
            }
        }
    }

    private fun refreshData() {
        // Nếu không có User ID (chưa đăng nhập hoặc lỗi Session) thì không nạp playlist
        if (currentUserId == -1) return

        // 1. Load bài hát yêu thích (Hàm này lấy tất cả bài hát có isFavorite = 1)
        val songs = dbHelper.getFavoriteSongs()
        songAdapter.submitList(songs)

        // 2. Load playlist yêu thích (Truyền currentUserId để lọc đúng người dùng)
        val playlists = dbHelper.getFavoritePlaylists(currentUserId)

        // Cập nhật dữ liệu cho adapter thay vì khởi tạo lại
        playlistAdapter.updateData(playlists)

        // 3. Hiển thị thông báo nếu danh sách trống (ID khớp với fragment_favorite.xml)
        binding.txtNoFavoriteSongs.visibility = if (songs.isEmpty()) View.VISIBLE else View.GONE
        binding.txtNoFavoritePlaylists.visibility = if (playlists.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun openPlaylistDetail(playlist: Playlist) {
        val mainActivity = requireActivity() as? MainActivity

        // Phân loại nút chức năng trong Detail:
        // type 0 (User playlist) -> hiện nút thêm bài hát
        // type 1 (Suggested) -> hiện nút yêu thích
        val isUserPlaylist = (playlist.type == 0)

        mainActivity?.openPlaylistDetail(
            playlist.id,
            playlist.name,
            isUserPlaylist,
            playlist.coverPath
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}