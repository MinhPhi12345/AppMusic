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
                    "status TEXT DEFAULT 'PENDING'," +
                    "requestDate TEXT," +
                    "FOREIGN KEY(userId) REFERENCES users(id) ON DELETE CASCADE)"
        )

        // Tài khoản mặc định với thời gian thực
        val now = System.currentTimeMillis().toString()
        db.execSQL("INSERT INTO users (username, email, password, role, createdAt) VALUES ('Admin','admin@gmail.com','123456','admin', '$now')")
        db.execSQL("INSERT INTO users (username, email, password, role, createdAt) VALUES ('Artist','artist@gmail.com','123456','artist', '$now')")
        db.execSQL("INSERT INTO users (username, email, password, role, createdAt) VALUES ('User','user@gmail.com','123456','user', '$now')")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS artist_requests")
        db.execSQL("DROP TABLE IF EXISTS users")
        onCreate(db)
    }

    // ==========================================
    // CÁC HÀM QUẢN LÝ TÀI KHOẢN (CHO ADMIN & PROFILE)
    // ==========================================

    fun getAllUsers(): List<User> {
        val userList = mutableListOf<User>()
        val db = this.readableDatabase
        // Lấy thêm avatarPath và createdAt để hiển thị đầy đủ
        val cursor = db.rawQuery("SELECT id, username, role, email, phone, avatarPath, createdAt FROM users ORDER BY id DESC", null)
        if (cursor.moveToFirst()) {
            do {
                userList.add(User(
                    id = cursor.getInt(0),
                    username = cursor.getString(1),
                    role = cursor.getString(2),
                    email = cursor.getString(3),
                    phone = cursor.getString(4),
                    avatarPath = cursor.getString(5),
                    createdAt = cursor.getString(6)
                ))
            } while (cursor.moveToNext())
        }
        cursor.close()
        return userList
    }

    fun getUserById(userId: Int): User? {
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT id, username, role, email, phone, avatarPath, createdAt FROM users WHERE id = ?", arrayOf(userId.toString()))
        var user: User? = null
        if (cursor.moveToFirst()) {
            user = User(
                id = cursor.getInt(0),
                username = cursor.getString(1),
                role = cursor.getString(2),
                email = cursor.getString(3),
                phone = cursor.getString(4),
                avatarPath = cursor.getString(5),
                createdAt = cursor.getString(6)
            )
        }
        cursor.close()
        return user
    }

    // Hàm cập nhật ảnh đại diện (Dùng cho ProfileActivity)
    fun updateAvatar(userId: Int, path: String): Boolean {
        val db = this.writableDatabase
        val values = ContentValues().apply {
            put("avatarPath", path)
        }
        return db.update("users", values, "id = ?", arrayOf(userId.toString())) > 0
    }

    fun deleteUser(userId: Int): Boolean {
        val db = this.writableDatabase
        return db.delete("users", "id = ?", arrayOf(userId.toString())) > 0
    }

    // ==========================================
    // CÁC HÀM ĐĂNG KÝ / ĐĂNG NHẬP
    // ==========================================

    fun checkUser(userInput: String, password: String): Int {
        val db = readableDatabase
        val cursor = db.rawQuery(
            "SELECT id FROM users WHERE (phone=? OR username=?) AND password=?",
            arrayOf(userInput.trim(), userInput.trim(), password.trim())
        )
        var userId = -1
        if (cursor.moveToFirst()) userId = cursor.getInt(0)
        cursor.close()
        return userId
    }

    fun checkUserByEmail(email: String, password: String): Int {
        val db = readableDatabase
        val cursor = db.rawQuery(
            "SELECT id FROM users WHERE email=? AND password=?",
            arrayOf(email.trim(), password.trim())
        )
        var userId = -1
        if (cursor.moveToFirst()) userId = cursor.getInt(0)
        cursor.close()
        return userId
    }

    fun insertUserByEmail(username: String, email: String, password: String, phone: String? = null): Long {
        val db = this.writableDatabase
        val values = ContentValues().apply {
            put("username", username.trim())
            put("email", email.trim())
            put("phone", phone?.trim())
            put("password", password.trim())
            put("role", "user")
            put("createdAt", System.currentTimeMillis().toString())
        }
        return db.insert("users", null, values)
    }
    fun insertUser(username: String, phone: String, password: String): Long {
        val db = this.writableDatabase
        val values = ContentValues().apply {
            put("username", username.trim())
            put("phone", phone.trim())
            put("password", password.trim())
            put("role", "user")
            put("avatarPath", null as String?) // Mặc định chưa có ảnh
            put("createdAt", System.currentTimeMillis().toString())
        }
        // Trả về ID của user mới hoặc -1 nếu thất bại (trùng username/SĐT)
        return db.insert("users", null, values)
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

    fun getLatestRequestStatus(userId: Int): String? {
        val db = this.readableDatabase
        var status: String? = null
        val cursor = db.rawQuery(
            "SELECT status FROM artist_requests WHERE userId = ? ORDER BY requestId DESC LIMIT 1",
            arrayOf(userId.toString())
        )
        if (cursor.moveToFirst()) status = cursor.getString(0)
        cursor.close()
        return status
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

    // --- CÁC HÀM CẬP NHẬT CHO PROFILE CÁ NHÂN ---

    fun updateUsername(userId: Int, newName: String): Boolean {
        val db = this.writableDatabase
        val values = ContentValues().apply { put("username", newName) }
        return try {
            db.update("users", values, "id = ?", arrayOf(userId.toString())) > 0
        } catch (e: Exception) { false } // Bắt lỗi nếu tên bị trùng (UNIQUE)
    }

    fun updateContact(userId: Int, newEmail: String, newPhone: String): Boolean {
        val db = this.writableDatabase
        val values = ContentValues().apply {
            put("email", newEmail)
            put("phone", newPhone)
        }
        return try {
            db.update("users", values, "id = ?", arrayOf(userId.toString())) > 0
        } catch (e: Exception) { false } // Bắt lỗi nếu SĐT/Email bị trùng
    }

    fun updatePassword(userId: Int, oldPass: String, newPass: String): Boolean {
        val db = this.writableDatabase
        // 1. Kiểm tra mật khẩu cũ có đúng không
        val cursor = db.rawQuery("SELECT id FROM users WHERE id = ? AND password = ?", arrayOf(userId.toString(), oldPass))
        if (cursor.count > 0) {
            cursor.close()
            // 2. Cập nhật mật khẩu mới
            val values = ContentValues().apply { put("password", newPass) }
            return db.update("users", values, "id = ?", arrayOf(userId.toString())) > 0
        }
        cursor.close()
        return false // Sai mật khẩu cũ
    }

    // Đổi Role (Quyền) của người dùng
    fun updateUserRole(userId: Int, newRole: String): Boolean {
        val db = this.writableDatabase
        val values = android.content.ContentValues().apply {
            put("role", newRole)
        }
        return db.update("users", values, "id = ?", arrayOf(userId.toString())) > 0
    }
}
