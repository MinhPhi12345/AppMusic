package com.example.project.database

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.project.model.User

class UserDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, "UserDB", null, 8) { // Tăng version lên 8

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE users (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "username TEXT UNIQUE," +
                    "phone TEXT UNIQUE," +
                    "email TEXT UNIQUE," +
                    "password TEXT," +
                    "role TEXT DEFAULT 'user'," +
                    "createdAt TEXT)"
        )

        // Tài khoản Admin mặc định
        db.execSQL(
            "INSERT INTO users (username, email, password, role) VALUES ('Admin','admin@gmail.com','123456','admin')"
        )

        // Tài khoản Artist mặc định
        db.execSQL(
            "INSERT INTO users (username, email, password, role) VALUES ('Artist','artist@gmail.com','123456','artist')"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS users")
        onCreate(db)
    }

    // --- CÁC HÀM ĐĂNG KÝ  ---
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

    // --- CÁC HÀM ĐĂNG NHẬP  ---
    fun checkUserByEmail(email: String, password: String): Int {
        val db = readableDatabase // Dùng readableDatabase khi chỉ đọc (SELECT)
        val cursor = db.rawQuery(
            "SELECT id FROM users WHERE (email=? OR username=?) AND password=?",
            arrayOf(email.trim(), email.trim(), password.trim())
        )

        var userId = -1
        if (cursor.moveToFirst()) {
            userId = cursor.getInt(0)
        }
        cursor.close()
        return userId
    }

    fun checkUser(phone: String, password: String): Int {
        val db = readableDatabase
        val cursor = db.rawQuery(
            "SELECT id FROM users WHERE (phone=? OR username=?) AND password=?",
            arrayOf(phone.trim(), phone.trim(), password.trim())
        )

        var userId = -1
        if (cursor.moveToFirst()) {
            userId = cursor.getInt(0)
        }
        cursor.close()
        return userId
    }

    // --- LẤY THÔNG TIN USER THEO ID ---
    fun getUserById(userId: Int): User? {
        val db = readableDatabase
        val cursor = db.rawQuery(
            "SELECT id, role, username FROM users WHERE id = ?",
            arrayOf(userId.toString())
        )
        var user: User? = null
        if (cursor.moveToFirst()) {
            user = User(cursor.getInt(0), cursor.getString(1), cursor.getString(2))
        }
        cursor.close()
        return user
    }
}