package com.example.project.fragment

import android.os.Bundle
import android.util.Log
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
import com.example.project.database.SongDatabaseHelper
import com.example.project.databinding.FragmentSearchBinding
import com.example.project.model.Song

class SearchFragment : Fragment() {

    private var _binding: FragmentSearchBinding? = null
    private val binding get() = _binding!!

    private lateinit var dbHelper: SongDatabaseHelper
    private lateinit var searchAdapter: SongAdapter
    private lateinit var historyAdapter: HistoryAdapter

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

        setupSearchAdapter()
        setupHistoryAdapter()
        setupSearchLogic()

        refreshHistoryUI()
    }

    private fun setupSearchAdapter() {
        // ĐÃ SỬA: Cập nhật logic phát nhạc để nhận diện danh sách kết quả tìm kiếm
        searchAdapter = SongAdapter(
            isPlaylistView = true, // Gợi ý: Dạng list dọc thường đẹp hơn trong trang Search
            onSongClick = { song ->
                // Lấy danh sách kết quả đang hiển thị trên màn hình
                val searchResults = searchAdapter.currentList

                // Gửi bài hát kèm theo danh sách kết quả sang MainActivity
                (activity as? MainActivity)?.playSong(song, searchResults)

                // Lưu vào lịch sử tìm kiếm
                dbHelper.insertSearchHistory(song.title)
                refreshHistoryUI()
            }
        )

        binding.rvSearchResults.apply {
            adapter = searchAdapter
            // Nếu bạn muốn 2 cột thì giữ GridLayout, nếu muốn 1 hàng 1 bài thì đổi sang LinearLayoutManager
            layoutManager = LinearLayoutManager(requireContext())
        }
    }

    private fun setupHistoryAdapter() {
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

        binding.tvClearAll.setOnClickListener {
            dbHelper.clearSearchHistory()
            refreshHistoryUI()
        }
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

    // ĐÃ THÊM: Đồng bộ màu sắc bài đang phát khi tìm kiếm
    fun updatePlayingSong(songId: Long) {
        if (::searchAdapter.isInitialized) {
            searchAdapter.setPlayingSongId(songId)
            view?.post {
                searchAdapter.notifyDataSetChanged()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}