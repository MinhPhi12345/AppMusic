package com.example.project.fragment

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.viewpager2.widget.ViewPager2
import com.example.project.R
import com.example.project.adapter.LibraryPagerAdapter
import com.example.project.utils.SessionManager
import com.example.project.activity.ArtistStudioActivity // ĐÃ BỎ COMMENT IMPORT
import com.google.android.material.button.MaterialButton
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator

class LibraryFragment : Fragment() {

    private lateinit var tabLayout: TabLayout
    private lateinit var viewPager: ViewPager2
    private lateinit var sessionManager: SessionManager

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_library, container, false)

        tabLayout = view.findViewById(R.id.tabLayout)
        viewPager = view.findViewById(R.id.viewPager)

        val btnArtistStudio = view.findViewById<MaterialButton>(R.id.btnArtistStudio)
        sessionManager = SessionManager(requireContext())

        // Logic check quyền Nghệ sĩ
        if (sessionManager.getUserRole() == "artist") {
            btnArtistStudio.visibility = View.VISIBLE

            btnArtistStudio.setOnClickListener {
                // ĐÃ BỎ COMMENT: Chuyển hướng sang trang Quản lý dành riêng cho Nghệ sĩ
                val intent = Intent(requireContext(), ArtistStudioActivity::class.java)
                startActivity(intent)
            }
        } else {
            btnArtistStudio.visibility = View.GONE
        }

        setupViewPager()

        return view
    }

    private fun setupViewPager() {
        val adapter = LibraryPagerAdapter(this)
        viewPager.adapter = adapter

        viewPager.isUserInputEnabled = false

        TabLayoutMediator(tabLayout, viewPager) { tab, position ->
            tab.text = when (position) {
                0 -> "Playlist"
                1 -> "Bài hát"
                else -> "Yêu thích"
            }
        }.attach()

        tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                viewPager.setCurrentItem(tab.position, false)
            }
            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })
    }
}