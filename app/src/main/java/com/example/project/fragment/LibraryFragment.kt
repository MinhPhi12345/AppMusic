package com.example.project.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.viewpager2.widget.ViewPager2
import com.example.project.R
import com.example.project.adapter.LibraryPagerAdapter
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator

class LibraryFragment : Fragment() {

    private lateinit var tabLayout: TabLayout
    private lateinit var viewPager: ViewPager2

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        // Sử dụng đúng file XML có màu sắc bạn đã thiết kế
        val view = inflater.inflate(R.layout.fragment_library, container, false)

        tabLayout = view.findViewById(R.id.tabLayout)
        viewPager = view.findViewById(R.id.viewPager)

        setupViewPager()

        return view
    }

    private fun setupViewPager() {
        // Thiết lập Adapter
        val adapter = LibraryPagerAdapter(this)
        viewPager.adapter = adapter

        // --- CẤU HÌNH QUAN TRỌNG ---

        // 1. Khóa vuốt tay (Swipe): Ngăn việc vô tình chuyển tab khi kéo playlist
        viewPager.isUserInputEnabled = false

        // 2. Kết nối Tab với ViewPager
        TabLayoutMediator(tabLayout, viewPager) { tab, position ->
            tab.text = when (position) {
                0 -> "Playlist"
                1 -> "Bài hát"
                else -> "Yêu thích"
            }
        }.attach()

        // 3. Tắt hiệu ứng cuộn (Animation) khi click chọn tab
        tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                // Tham số 'false' giúp chuyển trang tức thì, không chạy hiệu ứng lướt
                viewPager.setCurrentItem(tab.position, false)
            }
            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })
    }
}