package com.example.project.activity

import android.os.Bundle
import android.view.View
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
import com.example.project.fragment.AdminArtistRequestsFragment
import com.example.project.database.SongDatabaseHelper
import com.google.android.material.button.MaterialButton
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator
import com.google.android.material.textfield.TextInputEditText

class AdminActivity : AppCompatActivity() {
    private lateinit var viewPager: ViewPager2
    private var btnAdd: MaterialButton? = null

    // Khởi tạo các biến Fragment
    private val songsFragment by lazy { AdminSongsFragment() }
    private val playlistsFragment by lazy { AdminPlaylistsFragment() }
    private val artistFragment by lazy { AdminArtistFragment() }
    // Thêm Fragment Yêu cầu duyệt Artist
    private val requestsFragment by lazy { AdminArtistRequestsFragment() }

    private lateinit var dbHelper: SongDatabaseHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin)

        dbHelper = SongDatabaseHelper(this)

        // Nút quay lại
        findViewById<ImageButton>(R.id.btnBack)?.setOnClickListener { finish() }
        btnAdd = findViewById(R.id.btnAdd)

        val tabLayout = findViewById<TabLayout>(R.id.tabLayout)
        viewPager = findViewById(R.id.viewPager)

        // Adapter ViewPager2 điều khiển 4 Tab
        viewPager.adapter = object : FragmentStateAdapter(this) {
            override fun getItemCount() = 4

            override fun createFragment(position: Int): Fragment {
                return when (position) {
                    0 -> songsFragment
                    1 -> playlistsFragment
                    2 -> artistFragment
                    3 -> requestsFragment
                    else -> songsFragment
                }
            }
        }

        viewPager.offscreenPageLimit = 3

        // Kết nối TabLayout với ViewPager2
        TabLayoutMediator(tabLayout, viewPager) { tab, position ->
            tab.text = when (position) {
                0 -> "Bài Hát"
                1 -> "Playlist"
                2 -> "Nghệ Sĩ"
                3 -> "Duyệt Đơn"
                else -> ""
            }
        }.attach()

        // Lắng nghe sự kiện chuyển Tab để ẩn/hiện nút Thêm
        viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)
                if (position == 3) {
                    btnAdd?.visibility = View.GONE
                } else {
                    btnAdd?.visibility = View.VISIBLE
                }
            }
        })

        setupAddButton()
        setupSearch()
    }

    private fun setupAddButton() {
        btnAdd?.setOnClickListener {
            when (val fragment = getCurrentFragment()) {
                is AdminSongsFragment -> fragment.openAddSongDialog()
                is AdminPlaylistsFragment -> fragment.openAddPlaylistDialog()
                is AdminArtistFragment -> {
                    val dialog = AddArtistDialog { name, uri ->
                        val result = dbHelper.insertArtist(-1, name, uri)
                        if (result != -1L) {
                            Toast.makeText(this, "Đã thêm nghệ sĩ: $name", Toast.LENGTH_SHORT).show()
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
            when (val fragment = getCurrentFragment()) {
                is AdminSongsFragment -> fragment.filterSongs(query)
                is AdminPlaylistsFragment -> fragment.filterPlaylists(query)
                is AdminArtistFragment -> fragment.filterArtists(query)
                is AdminArtistRequestsFragment -> fragment.filterRequests(query)
            }
        }
    }

    private fun getCurrentFragment(): Fragment {
        return when (viewPager.currentItem) {
            0 -> songsFragment
            1 -> playlistsFragment
            2 -> artistFragment
            3 -> requestsFragment
            else -> songsFragment
        }
    }
}