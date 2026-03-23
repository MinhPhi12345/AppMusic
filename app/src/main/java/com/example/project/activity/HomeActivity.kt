package com.example.project.activity

import android.content.Intent
import android.os.Bundle
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import com.example.project.R
import com.example.project.database.UserDatabaseHelper
import com.google.android.material.bottomnavigation.BottomNavigationView

// Đã xóa import SwitchMaterial gây lỗi

class HomeActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // --- BƯỚC 1: KIỂM TRA CHẾ ĐỘ TỐI ---
        // Đã sửa "ThemePrefs" thành "AppPrefs" để đồng bộ với toàn bộ app
        val themePref = getSharedPreferences("AppPrefs", MODE_PRIVATE)
        val isDarkModeSaved = themePref.getBoolean("isDarkMode", false)

        if (isDarkModeSaved) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        }

        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        // Ánh xạ View
        val txtWelcome: TextView = findViewById(R.id.txtWelcome)
        val btnLogout: ImageButton = findViewById(R.id.btnLogout)
        val bottomNav: BottomNavigationView = findViewById(R.id.bottom_navigation)
        // Đã xóa dòng ánh xạ switchTheme

        // --- BƯỚC 2: XỬ LÝ LOGIC NÚT SWITCH (ĐÃ XÓA) ---
        // Toàn bộ logic lắng nghe sự kiện của switchTheme đã được gỡ bỏ để trị dứt điểm lỗi crash

        // Khởi tạo Database và thông tin User
        val userDb = UserDatabaseHelper(this)
        val sharedPref = getSharedPreferences("UserSession", MODE_PRIVATE)
        val phone = sharedPref.getString("phone", null)
        val email = sharedPref.getString("email", null)

        txtWelcome.text = when {
            email != null -> "Xin chào $email!"
            phone != null -> "Xin chào $phone!"
            else -> "Xin chào Người dùng!"
        }

        // Xử lý đăng xuất
        btnLogout.setOnClickListener {
            userDb.logout()
            sharedPref.edit().clear().apply()
            Toast.makeText(this, "Đã đăng xuất", Toast.LENGTH_SHORT).show()
            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }

        // --- BƯỚC 3: ĐIỀU HƯỚNG BOTTOM NAV (ĐÃ XÓA PHẦN TẠO) ---
        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> true // Đang ở Home rồi không làm gì cả
                R.id.nav_search -> {
                    startActivity(Intent(this, SearchActivity::class.java))
                    true
                }
                R.id.nav_library -> {
                    // Nếu bạn có LibraryActivity thì mở ở đây, hoặc chuyển sang MainActivity để dùng Fragment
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