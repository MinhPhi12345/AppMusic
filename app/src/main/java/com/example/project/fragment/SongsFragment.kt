package com.example.project.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.project.activity.MainActivity
import com.example.project.adapter.SongAdapter
import com.example.project.database.SongDatabaseHelper
import com.example.project.databinding.FragmentSongsBinding

class SongsFragment : Fragment() {

    private var _binding: FragmentSongsBinding? = null
    private val binding get() = _binding!!

    private lateinit var dbHelper: SongDatabaseHelper
    private lateinit var songAdapter: SongAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSongsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        dbHelper = SongDatabaseHelper(requireContext())

        // 1. Khởi tạo adapter
        songAdapter = SongAdapter(
            showNumber = false,
            isPlaylistView = true, // THÊM: Hiện dạng danh sách ngang cho đẹp và đồng bộ
            onSongClick = { song ->
                // ĐÃ SỬA: Lấy toàn bộ danh sách hiện tại từ Adapter để gửi cho MainActivity
                val allSongs = songAdapter.currentList
                (activity as? MainActivity)?.playSong(song, allSongs)
            },
            onMoreClick = { song, view ->
                // Logic menu (Xóa, thêm vào playlist...)
            }
        )

        binding.recyclerSongs.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = songAdapter
            setHasFixedSize(true)
        }

        loadSongs()
    }

    fun updatePlayingSong(songId: Long) {
        if (::songAdapter.isInitialized) {
            songAdapter.setPlayingSongId(songId)
            view?.post {
                songAdapter.notifyDataSetChanged()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        loadSongs()

        // Cập nhật màu tím cho bài đang phát ngay khi quay lại tab
        MainActivity.currentPlayingSong?.let { song ->
            songAdapter.setPlayingSongId(song.id)
            songAdapter.notifyDataSetChanged()
        }
    }

    private fun loadSongs() {
        val songs = dbHelper.getAllSongs()
        songAdapter.submitList(songs)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}