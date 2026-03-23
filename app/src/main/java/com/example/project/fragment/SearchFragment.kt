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

        // Load lịch sử lần đầu khi mở trang
        refreshHistoryUI()
    }

    private fun setupSearchAdapter() {
        // FIX: Gọi playSong từ MainActivity để phát nhạc khi nhấn vào kết quả
        searchAdapter = SongAdapter(onSongClick = { song ->
            (activity as? MainActivity)?.playSong(song)

            // TÙY CHỌN: Nhấn vào bài hát cũng lưu tên bài đó vào lịch sử
            dbHelper.insertSearchHistory(song.title)
            refreshHistoryUI()
        })

        binding.rvSearchResults.apply {
            adapter = searchAdapter
            layoutManager = GridLayoutManager(requireContext(), 2)
        }
    }

    private fun setupHistoryAdapter() {
        // Khởi tạo adapter cho phần "Tìm kiếm gần đây"
        historyAdapter = HistoryAdapter(
            historyList = mutableListOf(),
            onItemClick = { keyword ->
                // Khi nhấn vào từ khóa cũ: Tự điền vào ô Search và thực hiện tìm kiếm
                binding.searchView.setQuery(keyword, true)
            },
            onDeleteClick = { keyword ->
                // Khi nhấn nút X: Xóa trong DB và load lại UI
                dbHelper.deleteHistoryItem(keyword)
                refreshHistoryUI()
            }
        )

        binding.rvHistory.apply {
            adapter = historyAdapter
            layoutManager = LinearLayoutManager(requireContext())
        }

        // Nút Xóa tất cả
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
            // Chỉ hiện lịch sử khi Search đang trống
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
                    // LƯU VÀO DATABASE KHI NHẤN NÚT SEARCH TRÊN BÀN PHÍM
                    dbHelper.insertSearchHistory(text)
                    refreshHistoryUI()

                    binding.searchView.clearFocus()
                }
                return true
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                val query = newText?.trim() ?: ""

                if (query.isNotEmpty()) {
                    // ĐANG GÕ: Ẩn Gợi ý & Lịch sử, Hiện Kết quả
                    binding.llMainContent.visibility = View.GONE
                    binding.llRecentSearch.visibility = View.GONE
                    binding.rvSearchResults.visibility = View.VISIBLE

                    val results = dbHelper.searchSongs(query)
                    searchAdapter.submitList(ArrayList(results))
                } else {
                    // TRỐNG: Hiện lại nội dung chính & Lịch sử
                    binding.llMainContent.visibility = View.VISIBLE
                    binding.rvSearchResults.visibility = View.GONE
                    searchAdapter.submitList(null)
                    refreshHistoryUI()
                }
                return true
            }
        })
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}