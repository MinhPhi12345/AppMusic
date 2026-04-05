package com.example.project.activity

import android.os.Bundle
import android.util.Log
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.project.adapter.SongAdapter
import com.example.project.database.SongDatabaseHelper
import com.example.project.databinding.ActivitySearchBinding

class SearchActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySearchBinding
    private lateinit var dbHelper: SongDatabaseHelper
    private lateinit var searchAdapter: SongAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySearchBinding.inflate(layoutInflater)
        setContentView(binding.root)

        dbHelper = SongDatabaseHelper(this)

        setupRecyclerView()
        setupSearchLogic()
    }

    private fun setupRecyclerView() {
        searchAdapter = SongAdapter(
            onSongClick = { song ->
                Log.d("SEARCH_ACT", "Đang chọn bài: ${song.title}")
                // Nếu SearchActivity là màn hình độc lập, bạn cần gọi logic phát nhạc ở đây
                // Ví dụ: (application as? YourAppClass)?.playMusic(song)
            }
        )

        binding.rvSearchResults.apply {
            adapter = searchAdapter
            layoutManager = LinearLayoutManager(this@SearchActivity)
            setHasFixedSize(true)
        }
    }

    private fun setupSearchLogic() {
        // Sử dụng OnQueryTextListener của SearchView thay cho TextWatcher của EditText
        binding.searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                performSearch(query ?: "")
                binding.searchView.clearFocus() // Ẩn bàn phím khi nhấn Enter
                return true
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                performSearch(newText ?: "")
                return true
            }
        })
    }

    private fun performSearch(text: String) {
        val query = text.trim()
        if (query.isNotEmpty()) {
            // Hiện danh sách kết quả
            binding.rvSearchResults.visibility = View.VISIBLE

            // Tìm kiếm từ DB
            val results = dbHelper.searchSongs(query)
            
            // Cập nhật lên giao diện
            searchAdapter.submitList(ArrayList(results))
        } else {
            // Khi ô trống: Ẩn danh sách
            binding.rvSearchResults.visibility = View.GONE
            searchAdapter.submitList(null)
        }
    }
}