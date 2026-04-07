package com.example.project.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.project.R
import com.example.project.adapter.AdminUserAdapter
import com.example.project.database.SongDatabaseHelper
import com.example.project.database.UserDatabaseHelper
import com.example.project.model.User
import com.example.project.utils.SessionManager
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class AdminUsersFragment : Fragment(R.layout.fragment_admin_users) {

    private lateinit var db: UserDatabaseHelper
    private lateinit var songDb: SongDatabaseHelper
    private lateinit var sessionManager: SessionManager // Thêm SessionManager
    private var currentAdminId: Int = -1 // ID của admin đang đăng nhập

    private var adapter: AdminUserAdapter? = null
    private var rvUsers: RecyclerView? = null
    private var layoutEmpty: View? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        db = UserDatabaseHelper(requireContext())
        songDb = SongDatabaseHelper(requireContext())
        sessionManager = SessionManager(requireContext())
        currentAdminId = sessionManager.getUserId() // Lấy ID đang dùng

        rvUsers = view.findViewById(R.id.rvAdminUsers)
        layoutEmpty = view.findViewById(R.id.layoutEmptyUser)

        setupRecyclerView()
        loadUsers()
    }

    private fun setupRecyclerView() {
        adapter = AdminUserAdapter(listOf(),
            onRoleClick = { user -> showChangeRoleDialog(user) },
            onDeleteClick = { user -> showDeleteConfirm(user) }
        )

        rvUsers?.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = this@AdminUsersFragment.adapter
        }
    }

    fun loadUsers() {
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

    // --- HIỆN HỘP THOẠI ĐỔI QUYỀN CUSTOM ---
    private fun showChangeRoleDialog(user: User) {
        // NGĂN ADMIN TỰ ĐỔI QUYỀN CỦA CHÍNH MÌNH (Được phép đổi admin khác)
        if (user.id == currentAdminId) {
            Toast.makeText(requireContext(), "Bạn không thể tự hạ quyền của chính mình!", Toast.LENGTH_SHORT).show()
            return
        }

        // Tải Custom View
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_change_role, null)
        val tvTitle = dialogView.findViewById<TextView>(R.id.tvDialogTitle)
        val rgRoles = dialogView.findViewById<RadioGroup>(R.id.rgRoles)
        val rbUser = dialogView.findViewById<RadioButton>(R.id.rbUser)
        val rbArtist = dialogView.findViewById<RadioButton>(R.id.rbArtist)
        val rbAdmin = dialogView.findViewById<RadioButton>(R.id.rbAdmin)
        val btnCancel = dialogView.findViewById<MaterialButton>(R.id.btnCancelRole)
        val btnSave = dialogView.findViewById<MaterialButton>(R.id.btnSaveRole)

        tvTitle.text = "Đổi quyền: ${user.username}"

        // Check sẵn mục hiện tại
        when (user.role.lowercase()) {
            "artist" -> rbArtist.isChecked = true
            "admin" -> rbAdmin.isChecked = true
            else -> rbUser.isChecked = true
        }

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setView(dialogView)
            .create()

        btnCancel.setOnClickListener { dialog.dismiss() }

        btnSave.setOnClickListener {
            val newRole = when (rgRoles.checkedRadioButtonId) {
                R.id.rbArtist -> "artist"
                R.id.rbAdmin -> "admin"
                else -> "user"
            }

            if (user.role != newRole) {
                if (db.updateUserRole(user.id, newRole)) {
                    Toast.makeText(requireContext(), "Đã cấp quyền: ${newRole.uppercase()}", Toast.LENGTH_SHORT).show()

                    // --- XỬ LÝ ĐỒNG BỘ ---
                    if (newRole == "artist") {
                        val currentArtists = songDb.getAllArtists()
                        if (currentArtists.none { it.userId == user.id }) {
                            // Dùng hàm insertArtist truyền thẳng chuỗi String
                            songDb.insertArtist(user.id, user.username, user.avatarPath)
                        }
                    } else if (user.role.lowercase() == "artist") {
                        // NẾU VỪA BỊ TƯỚC QUYỀN ARTIST -> Xóa ngay khỏi danh sách Nghệ Sĩ
                        songDb.deleteArtistByUserId(user.id)
                    }

                    loadUsers()
                } else {
                    Toast.makeText(requireContext(), "Lỗi cập nhật quyền!", Toast.LENGTH_SHORT).show()
                }
            }
            dialog.dismiss()
        }

        // Để background của dialog tự bo tròn theo thẻ Card bên trong
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        dialog.show()
    }

    // --- HIỆN HỘP THOẠI THÊM NGƯỜI DÙNG ---
    fun openAddUserDialog() {
        val edtName = EditText(requireContext()).apply { hint = "Tên đăng nhập (Bắt buộc)" }
        val edtEmail = EditText(requireContext()).apply { hint = "Email (Bắt buộc)" }
        val edtPass = EditText(requireContext()).apply { hint = "Mật khẩu (Bắt buộc)" }

        val layout = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(50, 40, 50, 10)
            addView(edtName)
            addView(edtEmail)
            addView(edtPass)
        }

        AlertDialog.Builder(requireContext())
            .setTitle("Thêm tài khoản mới")
            .setView(layout)
            .setPositiveButton("Thêm") { _, _ ->
                val name = edtName.text.toString().trim()
                val email = edtEmail.text.toString().trim()
                val pass = edtPass.text.toString().trim()

                if (name.isNotEmpty() && email.isNotEmpty() && pass.isNotEmpty()) {
                    if (db.insertUserByEmail(name, email, pass) != -1L) {
                        Toast.makeText(requireContext(), "Tạo tài khoản thành công!", Toast.LENGTH_SHORT).show()
                        loadUsers()
                    } else {
                        Toast.makeText(requireContext(), "Lỗi: Email hoặc Tên đã tồn tại!", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(requireContext(), "Vui lòng nhập đủ thông tin!", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Hủy", null)
            .show()
    }

    private fun showDeleteConfirm(user: User) {
        // NGĂN ADMIN TỰ XÓA CHÍNH MÌNH
        if (user.id == currentAdminId) {
            Toast.makeText(requireContext(), "Bạn không thể tự xóa tài khoản của chính mình!", Toast.LENGTH_SHORT).show()
            return
        }

        AlertDialog.Builder(requireContext())
            .setTitle("Xác nhận xóa")
            .setMessage("Bạn có chắc muốn xóa tài khoản '${user.username}'? Thao tác này sẽ xóa mọi dữ liệu liên quan và không thể hoàn tác.")
            .setPositiveButton("Xóa vĩnh viễn") { _, _ ->

                // 1. Xóa bên UserDB
                if (db.deleteUser(user.id)) {

                    // 2. ĐỒNG BỘ: Xóa luôn bên danh sách Nghệ sĩ (SongDB) nếu người này là Artist
                    songDb.deleteArtistByUserId(user.id)

                    Toast.makeText(requireContext(), "Đã xóa tài khoản thành công", Toast.LENGTH_SHORT).show()
                    loadUsers() // Tải lại danh sách Tài khoản
                } else {
                    Toast.makeText(requireContext(), "Lỗi: Không thể thực hiện xóa", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Hủy", null)
            .show()
    }

    fun filterUsers(query: String) { adapter?.filter(query) }

    override fun onResume() { super.onResume(); loadUsers() }

    override fun onDestroyView() {
        super.onDestroyView()
        rvUsers = null
        layoutEmpty = null
        adapter = null
    }
}