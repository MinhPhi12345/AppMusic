package com.example.project.fragment

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatDelegate
import androidx.appcompat.widget.SwitchCompat
import androidx.fragment.app.Fragment
import com.example.project.R
import com.example.project.activity.AdminActivity
import com.example.project.activity.LoginActivity
import com.example.project.activity.MainActivity
import com.example.project.utils.SessionManager // Đã thêm import SessionManager

class SettingsFragment : Fragment(R.layout.fragment_settings) {

    // Khai báo SessionManager
    private lateinit var sessionManager: SessionManager

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Khởi tạo SessionManager
        sessionManager = SessionManager(requireContext())

        // 1. Ánh xạ các View từ layout
        val adminPanel = view.findViewById<View>(R.id.adminPanel)
        val adminTitle = view.findViewById<View>(R.id.tvAdminTitle)
        val btnLogout = view.findViewById<View>(R.id.btnLogout)
        val switchDarkMode = view.findViewById<SwitchCompat>(R.id.switchDarkMode)

        // 2. Kiểm tra quyền Admin cực kỳ ngắn gọn bằng SessionManager
        if (sessionManager.getUserRole() != "admin") {
            adminPanel.visibility = View.GONE
            adminTitle.visibility = View.GONE
        }

        // 3. Xử lý sự kiện click vào Admin Panel
        adminPanel.setOnClickListener {
            val intent = Intent(requireContext(), AdminActivity::class.java)
            startActivity(intent)
        }

        // --- BẮT ĐẦU PHẦN THÊM LOGIC DARK MODE ---
        val sharedPreferences = requireActivity().getSharedPreferences("AppPrefs", Context.MODE_PRIVATE)
        val isDarkMode = sharedPreferences.getBoolean("isDarkMode", false)
        switchDarkMode.isChecked = isDarkMode

        switchDarkMode.setOnCheckedChangeListener { _, isChecked ->
            sharedPreferences.edit().putBoolean("isDarkMode", isChecked).apply()
            if (isChecked) {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
            } else {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
            }
        }
        // --- KẾT THÚC PHẦN THÊM LOGIC DARK MODE ---

        // 4. Xử lý sự kiện Đăng xuất (Không cần truyền userDb vào nữa)
        btnLogout.setOnClickListener {
            performLogout()
        }
    }

    private fun performLogout() {
        // A. Xóa sạch phiên đăng nhập bằng 1 dòng code
        sessionManager.logout()

        // B. Dừng trình phát nhạc
        MainActivity.mediaPlayer?.let {
            if (it.isPlaying) {
                it.stop()
            }
            it.release()
            MainActivity.mediaPlayer = null
        }
        MainActivity.currentPlayingSong = null

        // C. Thông báo cho người dùng
        Toast.makeText(requireContext(), "Đã đăng xuất thành công", Toast.LENGTH_SHORT).show()

        // D. Chuyển hướng về LoginActivity và xóa sạch lịch sử trang
        val intent = Intent(requireContext(), LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)

        // Kết thúc Activity hiện tại (MainActivity)
        requireActivity().finish()
    }
}