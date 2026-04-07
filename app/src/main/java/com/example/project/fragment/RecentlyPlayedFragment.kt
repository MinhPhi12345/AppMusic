package com.example.project.fragment

import android.content.Context
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.widget.PopupMenu
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.project.R
import com.example.project.activity.MainActivity
import com.example.project.adapter.SongAdapter
import com.example.project.database.SongDatabaseHelper
import com.example.project.databinding.FragmentRecentlyPlayedBinding
import com.example.project.model.Song

class RecentlyPlayedFragment : Fragment() {

    private var _binding: FragmentRecentlyPlayedBinding? = null
    private val binding get() = _binding!!

    private lateinit var dbHelper: SongDatabaseHelper
    private lateinit var songAdapter: SongAdapter
    private var userId: Int = -1

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRecentlyPlayedBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        dbHelper = SongDatabaseHelper(requireContext())
        val sharedPref = requireContext().getSharedPreferences("UserSession", Context.MODE_PRIVATE)
        userId = sharedPref.getInt("user_id", -1)

        // Logic nút quay lại
        binding.btnBack.setOnClickListener {
            if (parentFragmentManager.backStackEntryCount > 0) {
                parentFragmentManager.popBackStack()
            } else {
                // Nếu không có trong backstack thì mặc định về Home
                (activity as? MainActivity)?.supportFragmentManager?.beginTransaction()
                    ?.replace(R.id.fragment_container, HomeFragment())
                    ?.commit()
            }
        }

        songAdapter = SongAdapter(
            primaryColor = Color.parseColor("#7C4DFF"),
            showNumber = false,
            isPlaylistView = true,
            onSongClick = { song ->
                val list = songAdapter.currentList
                (activity as? MainActivity)?.playSong(song, list)
            },
            onMoreClick = { song, anchor ->
                showSongMenu(song, anchor)
            }
        )

        binding.recyclerSongs.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = songAdapter
        }

        loadData()
    }

    private fun showSongMenu(song: Song, anchor: View) {
        val popup = PopupMenu(requireContext(), anchor)
        popup.menu.add("Thêm vào danh sách phát")
        popup.menu.add(if (song.isFavorite) "Xóa khỏi yêu thích" else "Thêm vào yêu thích")
        
        popup.setOnMenuItemClickListener { item ->
            when (item.title) {
                "Thêm vào danh sách phát" -> {
                    // Bạn có thể mở BottomSheet chọn Playlist ở đây
                    true
                }
                "Thêm vào yêu thích", "Xóa khỏi yêu thích" -> {
                    dbHelper.toggleFavorite(song.id, !song.isFavorite)
                    loadData() // Load lại để cập nhật trạng thái trái tim nếu cần
                    true
                }
                else -> false
            }
        }
        popup.show()
    }

    private fun loadData() {
        if (userId != -1) {
            val songs = dbHelper.getRecentlyPlayedSongs(userId)
            songAdapter.submitList(songs)
        }
    }

    fun updatePlayingSong(songId: Long) {
        if (::songAdapter.isInitialized) {
            songAdapter.setPlayingSongId(songId)
            songAdapter.notifyDataSetChanged()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
