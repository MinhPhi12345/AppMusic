package com.example.project.utils

import android.content.Context
import android.content.SharedPreferences

class SessionManager(context: Context) {
    // Đã đổi tên file lưu trữ thành "UserSession" cho khớp với ý định của bạn
    private val prefs: SharedPreferences = context.getSharedPreferences("UserSession", Context.MODE_PRIVATE)

    // Hàm gọi 1 lần khi đăng nhập thành công
    fun createLoginSession(userId: Int, role: String, username: String) {
        val editor = prefs.edit()
        editor.putBoolean("isLoggedIn", true)
        editor.putInt("user_id", userId)
        editor.putString("userRole", role)
        editor.putString("name", username)
        editor.apply()
    }

    // Các hàm để gọi ra dùng ở các màn hình khác (Home, Playlist, Profile...)
    fun isLoggedIn(): Boolean = prefs.getBoolean("isLoggedIn", false)
    fun getUserId(): Int = prefs.getInt("user_id", -1)
    fun getUserRole(): String? = prefs.getString("userRole", "user")
    fun getUsername(): String? = prefs.getString("name", "")

    // Hàm gọi khi bấm Đăng xuất
    fun logout() {
        prefs.edit().clear().apply()
    }
}