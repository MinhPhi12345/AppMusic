package com.example.project.activity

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
import com.google.android.material.button.MaterialButton

class LoginActivity : AppCompatActivity() {
    private lateinit var dbHelper: UserDatabaseHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        dbHelper = UserDatabaseHelper(this)

        val edtUser: EditText = findViewById(R.id.edtUserLogin)
        val edtPassword: EditText = findViewById(R.id.edtPasswordLogin)
        val btnLogin: MaterialButton = findViewById(R.id.btnSubmitLogin)

        // Mở trang đăng ký
        val tvGoToRegister: TextView = findViewById(R.id.tvGoToRegister)
        tvGoToRegister.setOnClickListener {
            val intent = Intent(this, RegisterChooseActivity::class.java)
            startActivity(intent)
        }

        btnLogin.setOnClickListener {
            val userInput = edtUser.text.toString().trim()
            val pass = edtPassword.text.toString().trim()

            if (userInput.isEmpty() || pass.isEmpty()) {
                Toast.makeText(this, "Vui lòng nhập đầy đủ thông tin!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val isEmail = Patterns.EMAIL_ADDRESS.matcher(userInput).matches()
            val isPhone = Patterns.PHONE.matcher(userInput).matches()

            // Kiểm tra đăng nhập dựa trên loại input (Email hoặc Phone)
            val isLoginSuccess = when {
                isEmail -> dbHelper.checkUserByEmail(userInput, pass)
                // Đảm bảo bạn đã thêm hàm checkUser vào UserDatabaseHelper như mình hướng dẫn trước đó
                isPhone -> dbHelper.checkUser(userInput, pass)
                else -> false
            }

            if (isLoginSuccess) {
                // 1. Lấy thông tin user hiện tại từ Database để kiểm tra quyền (Role)
                val currentUser = dbHelper.getCurrentUser()

                // 2. Lưu trạng thái đăng nhập vào SharedPreferences
                val sharedPref = getSharedPreferences("UserSession", MODE_PRIVATE)
                val editor = sharedPref.edit()
                editor.putBoolean("isLoggedIn", true)
                editor.putString("userRole", currentUser?.role ?: "user") // Lưu role để dùng lại
                if (isEmail) editor.putString("email", userInput)
                if (isPhone) editor.putString("phone", userInput)
                editor.apply()

                Toast.makeText(this, "Đăng nhập thành công!", Toast.LENGTH_SHORT).show()

                // 3. LOGIC PHÂN QUYỀN: Mở Activity tương ứng
                if (currentUser?.role == "admin") {
                    // Nếu là Admin -> Mở trang Quản Trị (AdminActivity)
                    val intent = Intent(this, AdminActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    startActivity(intent)
                } else {
                    // Nếu là User thường -> Mở trang Chính (MainActivity)
                    val intent = Intent(this, MainActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    startActivity(intent)
                }
                finish() // Đóng trang Login

            } else {
                Toast.makeText(this, "Sai thông tin đăng nhập hoặc mật khẩu!", Toast.LENGTH_SHORT).show()
            }
        }
    }
}