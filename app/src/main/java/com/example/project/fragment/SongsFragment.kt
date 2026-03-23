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

        // Trong SongsFragment.kt
        songAdapter = SongAdapter(
            showNumber = false, // Tab bài hát thì KHÔNG hiện số
            onSongClick = { song ->
                (activity as? MainActivity)?.playSong(song)
            },
            onMoreClick = { song, view ->
                // Logic menu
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
            // Dòng này cực kỳ quan trọng: Ép RecyclerView vẽ lại ngay lập tức
            view?.post {
                songAdapter.notifyDataSetChanged()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        loadSongs() // Load danh sách từ DB lên trước

        // CẬP NHẬT MÀU NGAY LÚC NÀY
        MainActivity.currentPlayingSong?.let { song ->
            songAdapter.setPlayingSongId(song.id)
        }
    }
    private fun loadSongs() {
        // Đổi lại cho đúng tên hàm trong DatabaseHelper của bạn
        val songs = dbHelper.getAllSongs()
        songAdapter.submitList(songs)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}