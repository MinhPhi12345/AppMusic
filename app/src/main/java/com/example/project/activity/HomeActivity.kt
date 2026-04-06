package com.example.project.activity

import android.content.Intent
import android.os.Bundle
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import com.example.project.R
import com.example.project.utils.SessionManager
import com.google.android.material.bottomnavigation.BottomNavigationView

class HomeActivity : AppCompatActivity() {

    // Khai báo SessionManager
    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        // --- BƯỚC 1: KIỂM TRA CHẾ ĐỘ TỐI ---
        val themePref = getSharedPreferences("AppPrefs", MODE_PRIVATE)
        val isDarkModeSaved = themePref.getBoolean("isDarkMode", false)

        if (isDarkModeSaved) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        }

        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        // Khởi tạo SessionManager
        sessionManager = SessionManager(this)

        // Ánh xạ View
        val txtWelcome: TextView = findViewById(R.id.txtWelcome)
        val btnLogout: ImageButton = findViewById(R.id.btnLogout)
        val bottomNav: BottomNavigationView = findViewById(R.id.bottom_navigation)

        // --- BƯỚC 2: HIỂN THỊ LỜI CHÀO ---
        // Lấy Tên người dùng trực tiếp từ SessionManager (Cực kỳ ngắn gọn)
        val username = sessionManager.getUsername()

        txtWelcome.text = if (!username.isNullOrEmpty()) {
            "Xin chào $username!"
        } else {
            "Xin chào Người dùng!"
        }

        // --- BƯỚC 3: XỬ LÝ ĐĂNG XUẤT CHUẨN ---
        btnLogout.setOnClickListener {
            // Gọi 1 dòng duy nhất để xóa sạch toàn bộ phiên đăng nhập
            sessionManager.logout()

            Toast.makeText(this, "Đã đăng xuất", Toast.LENGTH_SHORT).show()

            // Chuyển về màn hình Login và xóa lịch sử trang
            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }

        // --- BƯỚC 4: ĐIỀU HƯỚNG BOTTOM NAV ---
        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> true // Đang ở Home rồi không làm gì cả
                R.id.nav_search -> {
                    startActivity(Intent(this, SearchActivity::class.java))
                    true
                }
                R.id.nav_library -> {
                    startActivity(Intent(this, MainActivity::class.java))
                    true
                }
                R.id.nav_setting -> {
                    // Logic mở Setting
                    true
                }
                else -> false
            }
        }
    }
}