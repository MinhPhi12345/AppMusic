package com.example.project.database

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.project.model.User

class UserDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, "UserDB", null, 7) {

    override fun onCreate(db: SQLiteDatabase) {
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

        // Tài khoản Admin mặc định
        db.execSQL(
            "INSERT INTO users (username, email, password, role) VALUES ('Admin','admin@gmail.com','123456','admin')"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS users")
        onCreate(db)
    }

    // --- CÁC HÀM ĐĂNG KÝ ---
    fun insertUser(username: String, phone: String, password: String): Long {
        val db = this.writableDatabase
        val values = ContentValues().apply {
            put("username", username.trim())
            put("phone", phone.trim())
            put("password", password.trim())
            put("role", "user")
            put("createdAt", System.currentTimeMillis().toString())
        }
        return db.insert("users", null, values)
    }

    fun insertUserByEmail(username: String, email: String, password: String): Long {
        val db = this.writableDatabase
        val values = ContentValues().apply {
            put("username", username.trim())
            put("email", email.trim())
            put("password", password.trim())
            put("role", "user")
            put("createdAt", System.currentTimeMillis().toString())
        }
        return db.insert("users", null, values)
    }

    // --- CÁC HÀM ĐĂNG NHẬP (Trả về ID người dùng) ---
    fun checkUserByEmail(email: String, password: String): Int {
        val db = writableDatabase
        // Sử dụng TRIM để loại bỏ dấu cách thừa, tránh lỗi sai mật khẩu vô lý
        val cursor = db.rawQuery(
            "SELECT id FROM users WHERE (email=? OR username=?) AND password=?",
            arrayOf(email.trim(), email.trim(), password.trim())
        )

        var userId = -1
        if (cursor.moveToFirst()) {
            userId = cursor.getInt(0)
            // Cập nhật trạng thái Login
            db.execSQL("UPDATE users SET isLoggedIn = 0")
            db.execSQL("UPDATE users SET isLoggedIn = 1 WHERE id = ?", arrayOf(userId))
        }
        cursor.close()
        return userId
    }

    fun checkUser(phone: String, password: String): Int {
        val db = writableDatabase
        val cursor = db.rawQuery(
            "SELECT id FROM users WHERE (phone=? OR username=?) AND password=?",
            arrayOf(phone.trim(), phone.trim(), password.trim())
        )

        var userId = -1
        if (cursor.moveToFirst()) {
            userId = cursor.getInt(0)
            db.execSQL("UPDATE users SET isLoggedIn = 0")
            db.execSQL("UPDATE users SET isLoggedIn = 1 WHERE id = ?", arrayOf(userId))
        }
        cursor.close()
        return userId
    }

    // Lấy thông tin User hiện tại
    fun getCurrentUser(): User? {
        val db = readableDatabase
        val cursor = db.rawQuery(
            "SELECT id, role, username FROM users WHERE isLoggedIn = 1 LIMIT 1",
            null
        )
        var user: User? = null
        if (cursor.moveToFirst()) {
            // Đảm bảo Model User(id, role, name) khớp thứ tự này
            user = User(cursor.getInt(0), cursor.getString(1), cursor.getString(2))
        }
        cursor.close()
        return user
    }

    fun logout() {
        val db = writableDatabase
        db.execSQL("UPDATE users SET isLoggedIn = 0")
    }
}