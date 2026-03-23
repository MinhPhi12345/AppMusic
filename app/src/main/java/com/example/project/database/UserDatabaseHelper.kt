package com.example.project.database

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.project.model.User

// Lưu ý: Mình tăng version lên 5 để ép Database cập nhật lại từ đầu
class UserDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, "UserDB", null, 7) {

    override fun onCreate(db: SQLiteDatabase) {
        // 1. Tạo bảng users
        db.execSQL(
            "CREATE TABLE users (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "username TEXT," +
                    "phone TEXT," +
                    "email TEXT," +
                    "password TEXT," +
                    "role TEXT DEFAULT 'user'," +
                    "isLoggedIn INTEGER DEFAULT 0," +
                    "createdAt TEXT)"
        )

        // 2. CÁCH CHỮA CHÁY: Tự động chèn tài khoản Admin ngay khi tạo bảng
        // Tài khoản: admin@gmail.com | Mật khẩu: 123456
        db.execSQL(
            "INSERT INTO users (username, email, password, role) VALUES ('Admin','admin@gmail.com','123456','admin')"
        )

        android.util.Log.d("USER_DB", "Đã tạo bảng users và tài khoản Admin mặc định")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Xóa bảng cũ và tạo lại nếu nâng cấp version
        db.execSQL("DROP TABLE IF EXISTS users")
        onCreate(db)
    }

    // --- CÁC HÀM ĐĂNG KÝ ---
    fun insertUser(username: String, phone: String, password: String): Long {
        val db = this.writableDatabase
        val values = ContentValues().apply {
            put("username", username)
            put("phone", phone)
            put("password", password)
            put("role", "user") // Mặc định là user thường
            put("createdAt", System.currentTimeMillis().toString())
        }
        return db.insert("users", null, values)
    }

    fun insertUserByEmail(username: String, email: String, password: String): Long {
        val db = this.writableDatabase
        val values = ContentValues().apply {
            put("username", username)
            put("email", email)
            put("password", password)
            put("role", "user")
            put("createdAt", System.currentTimeMillis().toString())
        }
        return db.insert("users", null, values)
    }

    // --- CÁC HÀM ĐĂNG NHẬP (QUAN TRỌNG: Cập nhật isLoggedIn) ---
    fun checkUserByEmail(email: String, password: String): Boolean {
        val db = writableDatabase
        val cursor = db.rawQuery(
            "SELECT id FROM users WHERE email=? AND password=?",
            arrayOf(email, password)
        )
        val exists = cursor.moveToFirst()
        if (exists) {
            val userId = cursor.getInt(0)
            db.execSQL("UPDATE users SET isLoggedIn = 0") // Logout tất cả
            db.execSQL("UPDATE users SET isLoggedIn = 1 WHERE id = ?", arrayOf(userId)) // Login user này
        }
        cursor.close()
        return exists
    }

    // Lấy thông tin User hiện tại để LoginActivity biết có phải Admin không
    fun getCurrentUser(): User? {
        val db = readableDatabase
        // SỬA Ở ĐÂY: Thêm cột 'username' vào câu lệnh SELECT
        val cursor = db.rawQuery(
            "SELECT id, role, username FROM users WHERE isLoggedIn = 1 LIMIT 1",
            null
        )
        var user: User? = null
        if (cursor.moveToFirst()) {
            val id = cursor.getInt(0)
            val role = cursor.getString(1)
            val name = cursor.getString(2) // SỬA Ở ĐÂY: Lấy giá trị của cột username

            // SỬA Ở ĐÂY: Nhét thêm name vào mô hình User
            user = User(id, role, name)
        }
        cursor.close()
        return user
    }

    fun logout() {
        val db = writableDatabase
        db.execSQL("UPDATE users SET isLoggedIn = 0")
    }

    // Thêm hàm này vào UserDatabaseHelper.kt để Login không bị báo đỏ
    fun checkUser(phone: String, password: String): Boolean {
        val db = writableDatabase
        val cursor = db.rawQuery(
            "SELECT id FROM users WHERE phone=? AND password=?",
            arrayOf(phone, password)
        )
        val exists = cursor.moveToFirst()
        if (exists) {
            val userId = cursor.getInt(0)
            db.execSQL("UPDATE users SET isLoggedIn = 0")
            db.execSQL("UPDATE users SET isLoggedIn = 1 WHERE id = ?", arrayOf(userId))
        }
        cursor.close()
        return exists
    }
}