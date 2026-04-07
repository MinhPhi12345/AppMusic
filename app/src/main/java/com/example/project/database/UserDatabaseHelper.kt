package com.example.project.database

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.project.model.User

class UserDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, "UserDB", null, 10) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE users (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "username TEXT UNIQUE," +
                    "phone TEXT UNIQUE," +
                    "email TEXT UNIQUE," +
                    "password TEXT," +
                    "role TEXT DEFAULT 'user'," +
                    "createdAt TEXT," +
                    "avatarPath TEXT)"
        )

        // Tài khoản Admin mặc định với thời gian thực
        val now = System.currentTimeMillis().toString()
        db.execSQL("INSERT INTO users (username, email, password, role, createdAt) VALUES ('Admin','admin@gmail.com','123456','admin', '$now')")
        db.execSQL("INSERT INTO users (username, email, password, role, createdAt) VALUES ('Artist','artist@gmail.com','123456','artist', '$now')")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 10) {
            try {
                db.execSQL("ALTER TABLE users ADD COLUMN avatarPath TEXT")
            } catch (e: Exception) {}
        }
    }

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

    fun checkUserByEmail(email: String, pass: String): Int {
        val db = this.readableDatabase
        val cursor = db.rawQuery(
            "SELECT id FROM users WHERE email = ? AND password = ?",
            arrayOf(email.trim(), pass.trim())
        )
        var id = -1
        if (cursor.moveToFirst()) {
            id = cursor.getInt(0)
        }
        cursor.close()
        return id
    }

    fun checkUser(userInput: String, pass: String): Int {
        val db = this.readableDatabase
        val cursor = db.rawQuery(
            "SELECT id FROM users WHERE (username = ? OR phone = ?) AND password = ?",
            arrayOf(userInput.trim(), userInput.trim(), pass.trim())
        )
        var id = -1
        if (cursor.moveToFirst()) {
            id = cursor.getInt(0)
        }
        cursor.close()
        return id
    }

    fun getUserById(userId: Int): User? {
        val db = readableDatabase
        val cursor = db.rawQuery(
            "SELECT id, role, username, phone, email, createdAt, avatarPath FROM users WHERE id = ?",
            arrayOf(userId.toString())
        )
        var user: User? = null
        if (cursor.moveToFirst()) {
            user = User(
                id = cursor.getInt(0),
                role = cursor.getString(1),
                name = cursor.getString(2),
                phone = cursor.getString(3),
                email = cursor.getString(4),
                createdAt = cursor.getString(5),
                avatarPath = cursor.getString(6)
            )
        }
        cursor.close()
        return user
    }

    fun updateAvatar(userId: Int, path: String): Boolean {
        val db = writableDatabase
        val values = ContentValues().apply {
            put("avatarPath", path)
        }
        return db.update("users", values, "id = ?", arrayOf(userId.toString())) > 0
    }
}