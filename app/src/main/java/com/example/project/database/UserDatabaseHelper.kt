package com.example.project.database

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.project.model.User
import com.example.project.model.ArtistRequest

class UserDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, "UserDB", null, 11) {

    override fun onCreate(db: SQLiteDatabase) {
        // 1. Tạo bảng users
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

        // 2. Tạo bảng artist_requests
        db.execSQL(
            "CREATE TABLE artist_requests (" +
                    "requestId INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "userId INTEGER," +
                    "socialLink TEXT," +
                    "status TEXT DEFAULT 'PENDING'," + // Trạng thái: PENDING, APPROVED, REJECTED
                    "requestDate TEXT)"
        )

        // Tài khoản mặc định với thời gian thực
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
        
        if (oldVersion < 11) {
            try {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS artist_requests (" +
                            "requestId INTEGER PRIMARY KEY AUTOINCREMENT," +
                            "userId INTEGER," +
                            "socialLink TEXT," +
                            "status TEXT DEFAULT 'PENDING'," +
                            "requestDate TEXT)"
                )
            } catch (e: Exception) {}
        }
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

    fun checkUserByEmail(email: String, pass: String): Int {
        val db = this.readableDatabase
        val cursor = db.rawQuery(
            "SELECT id FROM users WHERE (email=? OR username=?) AND password=?",
            arrayOf(email.trim(), email.trim(), pass.trim())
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

    // --- LẤY THÔNG TIN USER THEO ID ---
    fun getUserById(userId: Int): User? {
        val db = readableDatabase
        val cursor = db.rawQuery(
            "SELECT id, username, role, phone, email, createdAt, avatarPath FROM users WHERE id = ?",
            arrayOf(userId.toString())
        )
        var user: User? = null
        if (cursor.moveToFirst()) {
            val username = cursor.getString(1) ?: ""
            user = User(
                id = cursor.getInt(0),
                username = username,
                role = cursor.getString(2) ?: "user",
                name = username,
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

    // CÁC HÀM XỬ LÝ YÊU CẦU ARTIST

    fun insertArtistRequest(userId: Int, socialLink: String): Long {
        val db = this.writableDatabase
        val values = ContentValues().apply {
            put("userId", userId)
            put("socialLink", socialLink.trim())
            put("status", "PENDING")
            put("requestDate", System.currentTimeMillis().toString())
        }
        return db.insert("artist_requests", null, values)
    }

    fun hasPendingRequest(userId: Int): Boolean {
        val db = this.readableDatabase
        val cursor = db.rawQuery(
            "SELECT requestId FROM artist_requests WHERE userId = ? AND status = 'PENDING'",
            arrayOf(userId.toString())
        )
        val hasRequest = cursor.count > 0
        cursor.close()
        return hasRequest
    }

    fun getPendingRequests(): List<ArtistRequest> {
        val requestList = mutableListOf<ArtistRequest>()
        val db = this.readableDatabase

        val query = """
            SELECT r.requestId, r.userId, u.username, r.socialLink, r.status, r.requestDate 
            FROM artist_requests r 
            INNER JOIN users u ON r.userId = u.id 
            WHERE r.status = 'PENDING'
        """.trimIndent()

        val cursor = db.rawQuery(query, null)
        if (cursor.moveToFirst()) {
            do {
                val request = ArtistRequest(
                    requestId = cursor.getInt(0),
                    userId = cursor.getInt(1),
                    username = cursor.getString(2),
                    socialLink = cursor.getString(3),
                    status = cursor.getString(4),
                    requestDate = cursor.getString(5)
                )
                requestList.add(request)
            } while (cursor.moveToNext())
        }
        cursor.close()
        return requestList
    }

    fun rejectRequest(requestId: Int): Boolean {
        val db = this.writableDatabase
        val values = ContentValues().apply { put("status", "REJECTED") }
        val result = db.update("artist_requests", values, "requestId = ?", arrayOf(requestId.toString()))
        return result > 0
    }

    fun approveRequest(requestId: Int, userId: Int): Boolean {
        val db = this.writableDatabase
        var isSuccess = false

        db.beginTransaction()
        try {
            val requestValues = ContentValues().apply { put("status", "APPROVED") }
            db.update("artist_requests", requestValues, "requestId = ?", arrayOf(requestId.toString()))

            val userValues = ContentValues().apply { put("role", "artist") }
            db.update("users", userValues, "id = ?", arrayOf(userId.toString()))

            db.setTransactionSuccessful()
            isSuccess = true
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            db.endTransaction()
        }

        return isSuccess
    }
}
