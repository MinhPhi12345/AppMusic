package com.example.project.fragment

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.project.R
import com.example.project.activity.ProfileActivity
import com.example.project.adapter.AdminArtistAdapter
import com.example.project.database.SongDatabaseHelper
import com.example.project.database.UserDatabaseHelper

class AdminArtistFragment : Fragment(R.layout.fragment_admin_artist) {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: AdminArtistAdapter
    private lateinit var dbHelper: SongDatabaseHelper
    private lateinit var userDb: UserDatabaseHelper

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        dbHelper = SongDatabaseHelper(requireContext())
        userDb = UserDatabaseHelper(requireContext())
        recyclerView = view.findViewById(R.id.rcvAdminArtist)

        setupRecyclerView()
    }

    private fun setupRecyclerView() {
        adapter = AdminArtistAdapter(
            list = mutableListOf(),
            onItemClick = { artist ->
                // Kiểm tra xem nghệ sĩ này có ID tài khoản liên kết không
                if (artist.userId != null && artist.userId > 0) {
                    val intent = Intent(requireContext(), ProfileActivity::class.java)
                    // Gửi ID của nghệ sĩ sang màn hình Profile
                    intent.putExtra("TARGET_USER_ID", artist.userId)
                    startActivity(intent)
                } else {
                    Toast.makeText(requireContext(), "Lỗi: Nghệ sĩ này không có tài khoản liên kết!", Toast.LENGTH_SHORT).show()
                }
            }
        )

        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        recyclerView.adapter = adapter

        syncArtistsWithUsers()
        displayArtists()
    }

    // ĐỒNG BỘ 2 CHIỀU THÔNG MINH
    private fun syncArtistsWithUsers() {
        val allUsers = userDb.getAllUsers()
        val artistsFromUsers = allUsers.filter { it.role.lowercase() == "artist" }
        val currentArtists = dbHelper.getAllArtists()

        // 1. Thêm mới những người vừa lên chức Artist
        for (user in artistsFromUsers) {
            if (currentArtists.none { it.userId == user.id }) {
                dbHelper.insertArtist(user.id, user.username, user.avatarPath)
            }
        }

        // 2. Xóa đi những người bị giáng chức (Không còn role Artist bên UserDB nữa)
        for (artist in currentArtists) {
            // Kiểm tra xem User ID tương ứng có còn tồn tại và còn là Artist không
            val user = allUsers.find { it.id == artist.userId }
            if (user == null || user.role.lowercase() != "artist") {
                dbHelper.deleteArtist(artist.id) // Xóa khỏi danh sách Nghệ sĩ
            }
        }
    }

    fun displayArtists() {
        val artistList = dbHelper.getAllArtists()
        val rcv = view?.findViewById<RecyclerView>(R.id.rcvAdminArtist)
        val layoutEmpty = view?.findViewById<View>(R.id.layoutEmptyArtist)

        if (artistList.isNotEmpty()) {
            rcv?.visibility = View.VISIBLE
            layoutEmpty?.visibility = View.GONE
            adapter.updateData(artistList)
        } else {
            rcv?.visibility = View.GONE
            layoutEmpty?.visibility = View.VISIBLE
        }
    }

    override fun onResume() {
        super.onResume()
        syncArtistsWithUsers()
        displayArtists()
    }

    fun filterArtists(query: String) {
        if (!::adapter.isInitialized) return
        adapter.filter(query)
    }
}