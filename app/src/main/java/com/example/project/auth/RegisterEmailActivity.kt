package com.example.project.auth

import android.content.Intent
import android.os.Bundle
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.project.R
import com.example.project.activity.LoginActivity
import com.example.project.database.UserDatabaseHelper
import com.google.android.material.button.MaterialButton

class RegisterEmailActivity : AppCompatActivity() {
    private lateinit var dbHelper: UserDatabaseHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register_email)

        dbHelper = UserDatabaseHelper(this)

        // 1. ÁNH XẠ CÁC VIEW (Đã thêm lại edtUsername)
        val edtUsername: EditText = findViewById(R.id.edtUsername)
        val edtEmail: EditText = findViewById(R.id.edtEmail)
        val edtPassword: EditText = findViewById(R.id.edtPassword)
        val edtConfirmPassword: EditText = findViewById(R.id.edtConfirmPassword)
        val btnSubmit: MaterialButton = findViewById(R.id.btnSubmitEmail)
        val tvBack: TextView = findViewById(R.id.tvBackToChoose)

        // 2. Xử lý nút Quay lại
        tvBack.setOnClickListener {
            finish()
        }

        // 3. Xử lý nút Đăng ký
        btnSubmit.setOnClickListener {
            // Lấy dữ liệu từ các ô nhập
            val user = edtUsername.text.toString().trim()
            val email = edtEmail.text.toString().trim()
            val pass = edtPassword.text.toString().trim()
            val confirm = edtConfirmPassword.text.toString().trim()

            // --- KIỂM TRA LOGIC ---

            // A. Kiểm tra trống (Bao gồm cả tên người dùng)
            if (user.isEmpty() || email.isEmpty() || pass.isEmpty() || confirm.isEmpty()) {
                Toast.makeText(this, "Vui lòng nhập đầy đủ thông tin!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // B. Kiểm tra định dạng Gmail (Bắt buộc đuôi @gmail.com)
            if (!email.endsWith("@gmail.com")) {
                edtEmail.error = "Email phải có đuôi @gmail.com"
                Toast.makeText(this, "Chỉ chấp nhận đăng ký bằng Gmail!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // C. Kiểm tra mật khẩu khớp nhau
            if (pass != confirm) {
                edtConfirmPassword.error = "Mật khẩu xác nhận không khớp!"
                return@setOnClickListener
            }

            // D. THỰC HIỆN LƯU VÀO DATABASE
            // Truyền đủ 3 tham số: Tên người dùng, Email, Mật khẩu
            val result = dbHelper.insertUserByEmail(user, email, pass)

            if (result != -1L) {
                Toast.makeText(this, "Đăng ký thành công!", Toast.LENGTH_SHORT).show()

                // Chuyển về màn hình đăng nhập sau khi đăng ký thành công
                val intent = Intent(this, LoginActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
                finish()
            } else {
                Toast.makeText(this, "Email hoặc Tên người dùng đã tồn tại!", Toast.LENGTH_SHORT).show()
            }
        }
    }
}