package com.example.project.fragment

import android.graphics.Color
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

        val currentThemeColor = Color.parseColor("#5E35B1")

        songAdapter = SongAdapter(
            primaryColor = currentThemeColor,
            showNumber = false,
            isPlaylistView = true,
            onSongClick = { song ->
                // ĐÃ SỬA: Gọi qua instance cho đồng bộ
                val allSongs = songAdapter.currentList
                MainActivity.instance?.playSong(song, allSongs)
            },
            onMoreClick = { song, anchorView ->
                // Mở Menu (Xóa, thêm vào playlist...)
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

        MainActivity.currentPlayingSong?.let { song ->
            if (::songAdapter.isInitialized) {
                songAdapter.setPlayingSongId(song.id)
                songAdapter.notifyDataSetChanged()
            }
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