package com.example.project.adapter

import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.example.project.fragment.PlaylistFragment
import com.example.project.fragment.SongsFragment
import com.example.project.fragment.FavoriteFragment

class LibraryPagerAdapter(fragment: Fragment) : FragmentStateAdapter(fragment) {

    override fun getItemCount(): Int = 3

    override fun createFragment(position: Int): Fragment {
        return when (position) {
            0 -> PlaylistFragment()
            1 -> SongsFragment()
            else -> FavoriteFragment()
        }

    }
}