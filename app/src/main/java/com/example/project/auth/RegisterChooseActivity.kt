package com.example.project.auth

import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.project.R
import com.example.project.activity.LoginActivity
import com.google.android.material.button.MaterialButton // Sử dụng MaterialButton để đồng bộ UI

class RegisterChooseActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register_choose)

        // 1. Ánh xạ các nút bấm và TextView
        val btnRegisterEmail: MaterialButton = findViewById(R.id.btnRegisterEmail)
        val btnRegisterPhone: MaterialButton = findViewById(R.id.btnRegisterPhone)
        val tvBackToLogin: TextView? = findViewById(R.id.tvBackToLogin) // Nút quay lại (nếu bạn có thêm vào XML)

        // 2. Xử lý sự kiện đăng ký bằng Email
        btnRegisterEmail.setOnClickListener {
            val intent = Intent(this, RegisterEmailActivity::class.java)
            startActivity(intent)
        }

        // 3. Xử lý sự kiện đăng ký bằng Số điện thoại
        btnRegisterPhone.setOnClickListener {
            val intent = Intent(this, RegisterPhoneActivity::class.java)
            startActivity(intent)
        }

        // 4. Xử lý quay lại trang Đăng nhập
        tvBackToLogin?.setOnClickListener {
            // Đóng màn hình hiện tại để quay lại LoginActivity
            finish()
        }
    }
}