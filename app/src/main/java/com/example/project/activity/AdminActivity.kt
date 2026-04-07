package com.example.project.activity

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.ImageButton
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import com.example.project.R
import com.example.project.fragment.AdminArtistFragment
import com.example.project.fragment.AdminPlaylistsFragment
import com.example.project.fragment.AdminSongsFragment
import com.example.project.fragment.AdminArtistRequestsFragment
import com.example.project.fragment.AdminUsersFragment
import com.example.project.database.SongDatabaseHelper
import com.google.android.material.button.MaterialButton
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator

class AdminActivity : AppCompatActivity() {

    private lateinit var viewPager: ViewPager2
    private var btnAdd: MaterialButton? = null
    private var edtSearch: EditText? = null

    // Khởi tạo các biến Fragment (5 Tab)
    private val songsFragment by lazy { AdminSongsFragment() }
    private val playlistsFragment by lazy { AdminPlaylistsFragment() }
    private val artistFragment by lazy { AdminArtistFragment() }
    private val requestsFragment by lazy { AdminArtistRequestsFragment() }
    private val usersFragment by lazy { AdminUsersFragment() }

    private lateinit var dbHelper: SongDatabaseHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin)

        dbHelper = SongDatabaseHelper(this)

        findViewById<ImageButton>(R.id.btnBackFromAdmin)?.setOnClickListener { finish() }
        btnAdd = findViewById(R.id.btnAdd)
        edtSearch = findViewById(R.id.edtSearchAdmin)

        val tabLayout = findViewById<TabLayout>(R.id.tabLayout)
        viewPager = findViewById(R.id.viewPagerAdmin)

        // Adapter ViewPager2 điều khiển 5 Tab
        viewPager.adapter = object : FragmentStateAdapter(this) {
            override fun getItemCount() = 5

            override fun createFragment(position: Int): Fragment {
                return when (position) {
                    0 -> songsFragment
                    1 -> playlistsFragment
                    2 -> usersFragment
                    3 -> artistFragment
                    4 -> requestsFragment
                    else -> songsFragment
                }
            }
        }

        viewPager.offscreenPageLimit = 4

        // Kết nối TabLayout với ViewPager2
        TabLayoutMediator(tabLayout, viewPager) { tab, position ->
            tab.text = when (position) {
                0 -> "Bài Hát"
                1 -> "Playlist"
                2 -> "Tài Khoản"
                3 -> "Nghệ Sĩ"
                4 -> "Duyệt Đơn"
                else -> ""
            }
        }.attach()

        // Lắng nghe sự kiện chuyển Tab
        viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)
                // CHỈ ẨN NÚT THÊM Ở TAB NGHỆ SĨ (3) VÀ DUYỆT ĐƠN (4)
                if (position == 3 || position == 4) {
                    btnAdd?.visibility = View.GONE
                } else {
                    btnAdd?.visibility = View.VISIBLE
                }
                edtSearch?.setText("")
            }
        })

        setupAddButton()
        setupSearch()
    }

    // ĐÃ GỘP LẠI THÀNH 1 HÀM DUY NHẤT VÀ ĐẶT NGOÀI ONCREATE
    private fun setupAddButton() {
        btnAdd?.setOnClickListener {
            when (val fragment = getCurrentFragment()) {
                is AdminSongsFragment -> fragment.openAddSongDialog()
                is AdminPlaylistsFragment -> fragment.openAddPlaylistDialog()
                is AdminUsersFragment -> fragment.openAddUserDialog() // Kích hoạt hộp thoại tạo User
            }
        }
    }

    private fun setupSearch() {
        edtSearch?.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}

            override fun afterTextChanged(s: Editable?) {
                val query = s.toString().trim()
                when (val fragment = getCurrentFragment()) {
                    is AdminSongsFragment -> fragment.filterSongs(query)
                    is AdminPlaylistsFragment -> fragment.filterPlaylists(query)
                    is AdminArtistFragment -> fragment.filterArtists(query)
                    is AdminArtistRequestsFragment -> fragment.filterRequests(query)
                    is AdminUsersFragment -> fragment.filterUsers(query)
                }
            }
        })
    }

    private fun getCurrentFragment(): Fragment {
        return when (viewPager.currentItem) {
            0 -> songsFragment
            1 -> playlistsFragment
            2 -> usersFragment
            3 -> artistFragment
            4 -> requestsFragment
            else -> songsFragment
        }
    }
}