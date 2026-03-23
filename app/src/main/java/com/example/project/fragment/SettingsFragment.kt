package com.example.project.fragment

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatDelegate // Đã thêm import cho Dark Mode
import androidx.appcompat.widget.SwitchCompat // Đã thêm import cho nút gạt Switch
import androidx.fragment.app.Fragment
import com.example.project.R
import com.example.project.activity.AdminActivity
import com.example.project.activity.MainActivity
import com.example.project.activity.LoginActivity
import com.example.project.database.UserDatabaseHelper

class SettingsFragment : Fragment(R.layout.fragment_settings) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // 1. Ánh xạ các View từ layout
        val adminPanel = view.findViewById<View>(R.id.adminPanel)
        val adminTitle = view.findViewById<View>(R.id.tvAdminTitle)
        val btnLogout = view.findViewById<View>(R.id.btnLogout)

        // Ánh xạ nút gạt Dark Mode (Lưu ý: kiểm tra ID trong file XML có đúng là switchDarkMode không nhé)
        val switchDarkMode = view.findViewById<SwitchCompat>(R.id.switchDarkMode)

        val userDb = UserDatabaseHelper(requireContext())
        val currentUser = userDb.getCurrentUser()

        // 2. Kiểm tra quyền Admin để ẩn/hiện bảng điều khiển
        if (currentUser?.role != "admin") {
            adminPanel.visibility = View.GONE
            adminTitle.visibility = View.GONE
        }

        // 3. Xử lý sự kiện click vào Admin Panel
        adminPanel.setOnClickListener {
            val intent = Intent(requireContext(), AdminActivity::class.java)
            startActivity(intent)
        }

        // --- BẮT ĐẦU PHẦN THÊM LOGIC DARK MODE ---
        // Mở file lưu trữ trạng thái App (AppPrefs)
        val sharedPreferences = requireActivity().getSharedPreferences("AppPrefs", Context.MODE_PRIVATE)

        // Lấy trạng thái đã lưu (mặc định là false - Light Mode)
        val isDarkMode = sharedPreferences.getBoolean("isDarkMode", false)
        switchDarkMode.isChecked = isDarkMode // Set trạng thái bật/tắt cho nút gạt khi vừa vào trang

        // Bắt sự kiện khi người dùng gạt nút
        switchDarkMode.setOnCheckedChangeListener { _, isChecked ->
            // Lưu trạng thái mới vào SharedPreferences
            sharedPreferences.edit().putBoolean("isDarkMode", isChecked).apply()

            // Lập tức đổi Theme của app
            if (isChecked) {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
            } else {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
            }
        }
        // --- KẾT THÚC PHẦN THÊM LOGIC DARK MODE ---

        // 4. Xử lý sự kiện Đăng xuất
        btnLogout.setOnClickListener {
            performLogout(userDb)
        }
    }

    private fun performLogout(userDb: UserDatabaseHelper) {
        // A. Cập nhật trạng thái trong SQLite (isLoggedIn = 0)
        userDb.logout()

        // B. Xóa dữ liệu phiên đăng nhập trong SharedPreferences
        val sharedPref = requireActivity().getSharedPreferences("UserSession", Context.MODE_PRIVATE)
        sharedPref.edit().clear().apply()

        // C. Dừng trình phát nhạc
        MainActivity.mediaPlayer?.let {
            if (it.isPlaying) {
                it.stop()
            }
            it.release()
            MainActivity.mediaPlayer = null
        }
        MainActivity.currentPlayingSong = null

        // D. Thông báo cho người dùng
        Toast.makeText(requireContext(), "Đã đăng xuất thành công", Toast.LENGTH_SHORT).show()

        // E. CHUYỂN HƯỚNG: Sửa từ ChooseRegisterActivity sang LoginActivity
        val intent = Intent(requireContext(), LoginActivity::class.java)

        // Flags giúp xóa sạch bộ nhớ các màn hình cũ, không cho quay lại bằng nút Back
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK

        startActivity(intent)

        // Kết thúc Activity hiện tại (MainActivity)
        requireActivity().finish()
    }
}