package com.example.project.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.widget.SearchView
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.project.R
import com.example.project.activity.MainActivity
import com.example.project.adapter.SongAdapter
import com.example.project.adapter.HistoryAdapter
import com.example.project.adapter.GenreAdapter
import com.example.project.database.SongDatabaseHelper
import com.example.project.databinding.FragmentSearchBinding
import com.example.project.model.Song

class SearchFragment : Fragment() {

    private var _binding: FragmentSearchBinding? = null
    private val binding get() = _binding!!

    private lateinit var dbHelper: SongDatabaseHelper
    private lateinit var searchAdapter: SongAdapter
    private lateinit var trendingAdapter: SongAdapter
    private lateinit var historyAdapter: HistoryAdapter
    private lateinit var genreAdapter: GenreAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSearchBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        dbHelper = SongDatabaseHelper(requireContext())

        setupAdapters()
        setupSearchLogic()
        loadInitialData()
    }

    private fun setupAdapters() {
        // 1. Adapter kết quả tìm kiếm - Trượt ngang
        searchAdapter = SongAdapter(onSongClick = { song ->
            (activity as? MainActivity)?.playSong(song, searchAdapter.currentList)
            dbHelper.insertSearchHistory(song.title)
            refreshHistoryUI()
        })
        binding.rvSearchResults.apply {
            adapter = searchAdapter
            layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        }

        // 2. Adapter Lịch sử
        historyAdapter = HistoryAdapter(
            historyList = mutableListOf(),
            onItemClick = { keyword ->
                binding.searchView.setQuery(keyword, true)
            },
            onDeleteClick = { keyword ->
                dbHelper.deleteHistoryItem(keyword)
                refreshHistoryUI()
            }
        )
        binding.rvHistory.apply {
            adapter = historyAdapter
            layoutManager = LinearLayoutManager(requireContext())
        }

        // 3. Adapter Thể loại - Giữ nguyên Grid 2 cột
        val genreList = listOf(
            "Nhạc Trẻ", "Bolero", "Pop", "Rock", 
            "EDM", "Hip Hop", "R&B", "Jazz", 
            "Indie", "Acoustic", "Nhạc Phim", "Lofi"
        )
        genreAdapter = GenreAdapter(genreList) { genre ->
            binding.searchView.setQuery(genre, true)
        }
        binding.rvGenres.apply {
            adapter = genreAdapter
            layoutManager = GridLayoutManager(requireContext(), 2)
        }

        // 4. Adapter Thịnh hành - Trượt ngang
        trendingAdapter = SongAdapter(onSongClick = { song ->
            (activity as? MainActivity)?.playSong(song, trendingAdapter.currentList)
        })
        binding.rvTrending.apply {
            adapter = trendingAdapter
            layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        }

        binding.tvClearAll.setOnClickListener {
            dbHelper.clearSearchHistory()
            refreshHistoryUI()
        }
    }

    private fun loadInitialData() {
        val allSongs = dbHelper.getAllSongs()
        val trendingSongs = if (allSongs.size > 10) allSongs.take(10) else allSongs
        trendingAdapter.submitList(ArrayList(trendingSongs))
        
        refreshHistoryUI()
    }

    private fun refreshHistoryUI() {
        val historyList = dbHelper.getSearchHistory()
        if (historyList.isEmpty()) {
            binding.llRecentSearch.visibility = View.GONE
        } else {
            if (binding.searchView.query.isNullOrEmpty()) {
                binding.llRecentSearch.visibility = View.VISIBLE
            }
            historyAdapter.updateData(historyList)
        }
    }

    private fun setupSearchLogic() {
        binding.searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                val text = query?.trim() ?: ""
                if (text.isNotEmpty()) {
                    dbHelper.insertSearchHistory(text)
                    refreshHistoryUI()
                    binding.searchView.clearFocus()
                }
                return true
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                val query = newText?.trim() ?: ""

                if (query.isNotEmpty()) {
                    binding.llMainContent.visibility = View.GONE
                    binding.llRecentSearch.visibility = View.GONE
                    binding.rvSearchResults.visibility = View.VISIBLE

                    val results = dbHelper.searchSongs(query)
                    searchAdapter.submitList(ArrayList(results))
                } else {
                    binding.llMainContent.visibility = View.VISIBLE
                    binding.rvSearchResults.visibility = View.GONE
                    searchAdapter.submitList(null)
                    refreshHistoryUI()
                }
                return true
            }
        })
    }

    fun updatePlayingSong(songId: Long) {
        if (::searchAdapter.isInitialized) searchAdapter.setPlayingSongId(songId)
        if (::trendingAdapter.isInitialized) trendingAdapter.setPlayingSongId(songId)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}