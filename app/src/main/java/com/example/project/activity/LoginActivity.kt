package com.example.project.activity

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.project.R
import com.example.project.auth.RegisterChooseActivity
import com.example.project.database.UserDatabaseHelper
import com.example.project.utils.SessionManager
import com.google.android.material.button.MaterialButton

class LoginActivity : AppCompatActivity() {
    private lateinit var userDbHelper: UserDatabaseHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        userDbHelper = UserDatabaseHelper(this)

        val edtUser: EditText = findViewById(R.id.edtUserLogin)
        val edtPassword: EditText = findViewById(R.id.edtPasswordLogin)
        val btnLogin: MaterialButton = findViewById(R.id.btnSubmitLogin)
        val tvGoToRegister: TextView = findViewById(R.id.tvGoToRegister)

        // Mở trang đăng ký
        tvGoToRegister.setOnClickListener {
            val intent = Intent(this, RegisterChooseActivity::class.java)
            startActivity(intent)
        }

        // Sự kiện Đăng nhập
        btnLogin.setOnClickListener {
            val userInput = edtUser.text.toString().trim()
            val pass = edtPassword.text.toString().trim()

            if (userInput.isEmpty() || pass.isEmpty()) {
                Toast.makeText(this, "Vui lòng nhập đầy đủ thông tin!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val isEmail = Patterns.EMAIL_ADDRESS.matcher(userInput).matches()

            // 1. Kiểm tra đăng nhập và lấy ID người dùng
            val loggedInUserId = if (isEmail) {
                userDbHelper.checkUserByEmail(userInput, pass)
            } else {
                userDbHelper.checkUser(userInput, pass)
            }

            // Nếu ID khác -1 nghĩa là đăng nhập thành công
            if (loggedInUserId != -1) {

                // 2. Lấy thông পুরা User bằng ID
                val currentUser = userDbHelper.getUserById(loggedInUserId)

                // 3. Cập nhật SessionManager (Đã sửa .name thành .username)
                val sessionManager = SessionManager(this)
                sessionManager.createLoginSession(
                    userId = loggedInUserId,
                    role = currentUser?.role ?: "user",
                    username = currentUser?.username ?: userInput // SỬA Ở ĐÂY
                )

                Toast.makeText(this, "Đăng nhập thành công!", Toast.LENGTH_SHORT).show()

                // 4. Phân quyền chuyển trang
                /*when (currentUser?.role) {
                    "admin" -> {
                        val intent = Intent(this, AdminActivity::class.java)
                        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        startActivity(intent)
                    }
                    "artist" -> {
                        // Tạm thời cho vào Main, sau này có trang riêng thì đổi MainActivity
                        val intent = Intent(this, MainActivity::class.java)
                        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        startActivity(intent)
                    }
                    else -> {
                        // Role 'user' bình thường
                        val intent = Intent(this, MainActivity::class.java)
                        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        startActivity(intent)
                    }
                }*/
                val role = currentUser?.role ?: "user"

                // Luôn tạo MainActivity làm gốc để tránh lỗi thoát ứng dụng khi nhấn quay lại
                val mainIntent = Intent(this, MainActivity::class.java)
                mainIntent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(mainIntent)

                if (role == "admin") {
                    // Nếu là admin, mở tiếp AdminActivity đè lên MainActivity
                    val adminIntent = Intent(this, AdminActivity::class.java)
                    startActivity(adminIntent)
                }
                finish()

            } else {
                Toast.makeText(this, "Sai thông tin đăng nhập hoặc mật khẩu!", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
