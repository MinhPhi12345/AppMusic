package com.example.project.activity

import android.os.Bundle
import android.widget.ImageButton
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import com.example.project.R
import com.example.project.dialog.AddArtistDialog
import com.example.project.fragment.AdminArtistFragment
import com.example.project.fragment.AdminPlaylistsFragment
import com.example.project.fragment.AdminSongsFragment
import com.example.project.database.SongDatabaseHelper
import com.google.android.material.button.MaterialButton
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator
import com.google.android.material.textfield.TextInputEditText

class AdminActivity : AppCompatActivity() {
    private lateinit var viewPager: ViewPager2

    // Khởi tạo các biến Fragment theo cách an toàn hơn
    private val songsFragment by lazy { AdminSongsFragment() }
    private val playlistsFragment by lazy { AdminPlaylistsFragment() }
    private val artistFragment by lazy { AdminArtistFragment() }

    private lateinit var dbHelper: SongDatabaseHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin)

        dbHelper = SongDatabaseHelper(this)

        // Nút quay lại
        findViewById<ImageButton>(R.id.btnBack)?.setOnClickListener { finish() }

        val tabLayout = findViewById<TabLayout>(R.id.tabLayout)
        viewPager = findViewById(R.id.viewPager)

        // Adapter ViewPager2 điều khiển 3 Tab
        viewPager.adapter = object : FragmentStateAdapter(this) {
            override fun getItemCount() = 3

            override fun createFragment(position: Int): Fragment {
                return when (position) {
                    0 -> songsFragment
                    1 -> playlistsFragment
                    2 -> artistFragment
                    else -> songsFragment
                }
            }
        }

        // Ngăn ViewPager2 load lại Fragment (giữ lại trạng thái 3 Tab)
        viewPager.offscreenPageLimit = 2

        // Kết nối TabLayout với ViewPager2
        TabLayoutMediator(tabLayout, viewPager) { tab, position ->
            tab.text = when (position) {
                0 -> "Bài Hát"
                1 -> "Playlist"
                2 -> "Nghệ Sĩ"
                else -> ""
            }
        }.attach()

        setupAddButton()
        setupSearch()
    }

    private fun setupAddButton() {
        findViewById<MaterialButton>(R.id.btnAdd)?.setOnClickListener {
            // Lấy Fragment đang hiển thị thực tế
            when (val fragment = getCurrentFragment()) {
                is AdminSongsFragment -> fragment.openAddSongDialog()
                is AdminPlaylistsFragment -> fragment.openAddPlaylistDialog()

                is AdminArtistFragment -> {
                    // MỞ DIALOG THÊM NGHỆ SĨ
                    val dialog = AddArtistDialog { name, uri ->
                        // Lưu vào database
                        val result = dbHelper.insertArtist(name, uri)

                        if (result != -1L) {
                            Toast.makeText(this, "Đã thêm nghệ sĩ: $name", Toast.LENGTH_SHORT).show()
                            // Ép kiểu fragment hiện tại để làm mới danh sách
                            fragment.displayArtists()
                        } else {
                            Toast.makeText(this, "Lỗi: Không thể lưu vào Database", Toast.LENGTH_SHORT).show()
                        }
                    }
                    dialog.show(supportFragmentManager, "AddArtistDialog")
                }
            }
        }
    }

    private fun setupSearch() {
        findViewById<TextInputEditText>(R.id.etSearch)?.addTextChangedListener { editable ->
            val query = editable?.toString()?.trim() ?: ""
            // Truyền query tìm kiếm xuống fragment tương ứng
            when (val fragment = getCurrentFragment()) {
                is AdminSongsFragment -> fragment.filterSongs(query)
                is AdminPlaylistsFragment -> fragment.filterPlaylists(query)
                is AdminArtistFragment -> fragment.filterArtists(query)
            }
        }
    }

    // Hàm lấy Fragment đang hiển thị chuẩn xác nhất trong ViewPager2
    private fun getCurrentFragment(): Fragment {
        return when (viewPager.currentItem) {
            0 -> songsFragment
            1 -> playlistsFragment
            2 -> artistFragment
            else -> songsFragment
        }
    }
}