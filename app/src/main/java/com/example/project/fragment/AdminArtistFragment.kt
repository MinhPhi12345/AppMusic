package com.example.project.fragment

import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.project.R
import com.example.project.adapter.AdminArtistAdapter
import com.example.project.database.SongDatabaseHelper
import com.example.project.model.Artist

class AdminArtistFragment : Fragment(R.layout.fragment_admin_artist) {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: AdminArtistAdapter
    private lateinit var dbHelper: SongDatabaseHelper

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        dbHelper = SongDatabaseHelper(requireContext())

        // KIỂM TRA: ID rcvAdminArtist phải trùng khớp 100% với ID trong fragment_admin_artist.xml
        recyclerView = view.findViewById(R.id.rcvAdminArtist)

        setupRecyclerView()
    }

    private fun setupRecyclerView() {
        adapter = AdminArtistAdapter(
            list = mutableListOf(),
            onEditClick = { artist ->
                openEditArtistDialog(artist)
            },
            onDeleteClick = { artist ->
                showConfirmDeleteDialog(artist)
            }
        )

        // Cấu hình LayoutManager (Thiếu cái này là danh sách bị tàng hình)
        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        recyclerView.adapter = adapter

        displayArtists()
    }

    fun displayArtists() {
        // 1. Lấy danh sách từ Database
        val artistList = dbHelper.getAllArtists()

        // 2. Ánh xạ 2 vùng hiển thị từ XML
        val rcv = view?.findViewById<RecyclerView>(R.id.rcvAdminArtist)
        val layoutEmpty = view?.findViewById<View>(R.id.layoutEmptyArtist)

        // 3. Logic tráo đổi hiển thị
        if (artistList.isNotEmpty()) {
            // Nếu CÓ dữ liệu: Hiện danh sách, Ẩn thông báo trống
            rcv?.visibility = View.VISIBLE
            layoutEmpty?.visibility = View.GONE

            // Cập nhật dữ liệu cho adapter
            adapter.updateData(artistList)
        } else {
            // Nếu KHÔNG có dữ liệu: Ẩn danh sách, Hiện thông báo trống
            rcv?.visibility = View.GONE
            layoutEmpty?.visibility = View.VISIBLE
        }
    }

    private fun showConfirmDeleteDialog(artist: Artist) {
        AlertDialog.Builder(requireContext(), android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle("Xóa nghệ sĩ")
            .setMessage("Bạn có chắc chắn muốn xóa nghệ sĩ '${artist.name}'?")
            .setPositiveButton("Xóa") { _, _ ->
                if (dbHelper.deleteArtist(artist.name)) {
                    Toast.makeText(requireContext(), "Đã xóa thành công", Toast.LENGTH_SHORT).show()
                    displayArtists()
                }
            }
            .setNegativeButton("Hủy", null)
            .show()
    }

    private fun openEditArtistDialog(artist: Artist) {
        Toast.makeText(requireContext(), "Đang mở sửa cho: ${artist.name}", Toast.LENGTH_SHORT).show()
        // Tại đây bạn có thể gọi dialog sửa sau này
    }

    override fun onResume() {
        super.onResume()
        // Mỗi lần tab này hiện lên, nó sẽ tự làm mới danh sách
        displayArtists()
    }

    fun filterArtists(query: String) {
        if (!::adapter.isInitialized) return

        val fullList = dbHelper.getAllArtists()
        val filteredList = if (query.isEmpty()) {
            fullList
        } else {
            fullList.filter {
                it.name.contains(query, ignoreCase = true)
            }
        }
        adapter.updateData(filteredList)
    }
}