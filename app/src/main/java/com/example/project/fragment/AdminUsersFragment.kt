package com.example.project.fragment

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.project.R
import com.example.project.adapter.AdminUserAdapter
import com.example.project.database.UserDatabaseHelper
import com.example.project.model.User

/**
 * Fragment quản lý danh sách tài khoản người dùng dành cho Admin
 */
class AdminUsersFragment : Fragment(R.layout.fragment_admin_users) {

    private lateinit var db: UserDatabaseHelper
    private var adapter: AdminUserAdapter? = null // Dùng nullable để an toàn hơn khi Fragment bị hủy
    private var rvUsers: RecyclerView? = null
    private var layoutEmpty: View? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        db = UserDatabaseHelper(requireContext())

        // Ánh xạ View an toàn
        rvUsers = view.findViewById(R.id.rvAdminUsers)
        layoutEmpty = view.findViewById(R.id.layoutEmptyUser)

        setupRecyclerView()
        loadUsers()
    }

    private fun setupRecyclerView() {
        adapter = AdminUserAdapter(listOf()) { user ->
            showDeleteConfirm(user)
        }

        rvUsers?.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = this@AdminUsersFragment.adapter
        }
    }

    fun loadUsers() {
        // Kiểm tra xem view còn tồn tại không trước khi load (tránh crash khi nhảy tab nhanh)
        if (view == null) return

        val userList = db.getAllUsers()

        if (userList.isEmpty()) {
            rvUsers?.visibility = View.GONE
            layoutEmpty?.visibility = View.VISIBLE
        } else {
            rvUsers?.visibility = View.VISIBLE
            layoutEmpty?.visibility = View.GONE
            adapter?.updateData(userList)
        }
    }

    private fun showDeleteConfirm(user: User) {
        // Chặn Admin "tự hủy" hoặc xóa đồng nghiệp
        if (user.role.lowercase() == "admin") {
            Toast.makeText(requireContext(), "Quyền hạn: Không thể xóa tài khoản Quản trị viên!", Toast.LENGTH_SHORT).show()
            return
        }

        AlertDialog.Builder(requireContext())
            .setTitle("Xác nhận xóa")
            .setMessage("Bạn có chắc muốn xóa tài khoản '${user.username}'? Thao tác này sẽ xóa mọi dữ liệu liên quan và không thể hoàn tác.")
            .setPositiveButton("Xóa vĩnh viễn") { _, _ ->
                if (db.deleteUser(user.id)) {
                    Toast.makeText(requireContext(), "Đã xóa người dùng thành công", Toast.LENGTH_SHORT).show()
                    loadUsers()
                } else {
                    Toast.makeText(requireContext(), "Lỗi: Không thể thực hiện xóa", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Hủy", null)
            .show()
    }

    /**
     * Hàm Search được gọi từ AdminActivity
     */
    fun filterUsers(query: String) {
        adapter?.filter(query)
    }

    override fun onResume() {
        super.onResume()
        // Tự động làm mới danh sách mỗi khi Admin quay lại tab này
        loadUsers()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        // Giải phóng view để tránh rò rỉ bộ nhớ
        rvUsers = null
        layoutEmpty = null
        adapter = null
    }
}