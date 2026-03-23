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

class RegisterPhoneActivity : AppCompatActivity() {
    private lateinit var dbHelper: UserDatabaseHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register_phone)

        dbHelper = UserDatabaseHelper(this)

        // 1. Ánh xạ View
        val edtUsername: EditText = findViewById(R.id.edtUsernamePhone)
        val edtPhone: EditText = findViewById(R.id.edtPhoneRegister)
        val edtPass: EditText = findViewById(R.id.edtPasswordPhone)
        val edtConfirm: EditText = findViewById(R.id.edtConfirmPasswordPhone)
        val btnSubmit: MaterialButton = findViewById(R.id.btnSubmitPhone)
        val tvBack: TextView = findViewById(R.id.tvBackFromPhone)

        // 2. Nút quay lại
        tvBack.setOnClickListener { finish() }

        // 3. Logic Đăng ký
        btnSubmit.setOnClickListener {
            val user = edtUsername.text.toString().trim()
            val phone = edtPhone.text.toString().trim()
            val pass = edtPass.text.toString().trim()
            val confirm = edtConfirm.text.toString().trim()

            // --- KIỂM TRA DỮ LIỆU ĐẦU VÀO ---

            // A. Kiểm tra trống
            if (user.isEmpty() || phone.isEmpty() || pass.isEmpty() || confirm.isEmpty()) {
                Toast.makeText(this, "Vui lòng nhập đầy đủ thông tin!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // B. Kiểm tra SĐT phải đúng 10 số
            if (phone.length != 10 || !phone.all { it.isDigit() }) {
                edtPhone.error = "Số điện thoại phải bao gồm đúng 10 chữ số"
                return@setOnClickListener
            }

            // C. Kiểm tra mật khẩu khớp
            if (pass != confirm) {
                edtConfirm.error = "Mật khẩu xác nhận không khớp"
                return@setOnClickListener
            }

            // D. Gọi hàm Database (Đã khớp 3 tham số: username, phone, password)
            val result = dbHelper.insertUser(user, phone, pass)

            if (result != -1L) {
                Toast.makeText(this, "Đăng ký SĐT thành công!", Toast.LENGTH_SHORT).show()

                // Chuyển về Login và xóa lịch sử các trang trước
                val intent = Intent(this, LoginActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
                finish()
            } else {
                // Lỗi này xảy ra nếu UNIQUE (SĐT/Email) bị trùng trong DB
                Toast.makeText(this, "Số điện thoại hoặc Tên người dùng đã tồn tại!", Toast.LENGTH_LONG).show()
            }
        }
    }
}