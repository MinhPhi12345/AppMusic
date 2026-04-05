package com.example.project.adapter

import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.example.project.fragment.SongCoverFragment
import com.example.project.fragment.SongLyricsFragment

class SongDetailPagerAdapter(activity: AppCompatActivity) : FragmentStateAdapter(activity) {
    // Khởi tạo sẵn 2 Fragment
    val coverFragment = SongCoverFragment()
    val lyricsFragment = SongLyricsFragment()

    override fun getItemCount(): Int = 2

    override fun createFragment(position: Int): Fragment {
        return if (position == 0) coverFragment else lyricsFragment
    }
}