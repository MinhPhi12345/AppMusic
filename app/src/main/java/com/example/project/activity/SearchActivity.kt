package com.example.project.activity

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.View
import androidx.appcompat.app.AppCompatActivity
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
                // Thêm logic phát nhạc của bạn ở đây
            }
        )

        binding.rvSearchResults.apply {
            adapter = searchAdapter
            layoutManager = LinearLayoutManager(this@SearchActivity)
            setHasFixedSize(true)
        }
    }

    private fun setupSearchLogic() {
        // Tìm kiếm ngay khi gõ (Real-time)
        binding.edtSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                performSearch(s.toString())
            }

            override fun afterTextChanged(s: Editable?) {}
        })

        // Nút Tìm kiếm (Bổ trợ thêm)
        binding.btnSearch.setOnClickListener {
            performSearch(binding.edtSearch.text.toString())
        }
    }

    private fun performSearch(text: String) {
        val query = text.trim()
        if (query.isNotEmpty()) {
            // 1. UI: Ẩn gợi ý, hiện danh sách
            binding.llMainContent.visibility = View.GONE
            binding.rvSearchResults.visibility = View.VISIBLE

            // 2. Tìm kiếm từ DB
            val results = dbHelper.searchSongs(query)

            // Log Debug: Nếu Found = 0, bạn cần kiểm tra lại dữ liệu trong máy
            Log.d("SEARCH_DEBUG", "Từ khóa: '$query' -> Found: ${results.size}")

            // 3. Cập nhật Adapter (Bọc vào ArrayList mới để ListAdapter render lại)
            searchAdapter.submitList(ArrayList(results))
        } else {
            // Khi ô trống: Hiện lại gợi ý, ẩn kết quả
            binding.llMainContent.visibility = View.VISIBLE
            binding.rvSearchResults.visibility = View.GONE
            searchAdapter.submitList(null)
        }
    }
}