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
import com.example.project.database.UserDatabaseHelper // Thêm Import này
import com.google.android.material.button.MaterialButton

class LoginActivity : AppCompatActivity() {
    // Khai báo UserDatabaseHelper để xử lý đăng nhập
    private lateinit var userDbHelper: UserDatabaseHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        // Khởi tạo Helper cho User
        userDbHelper = UserDatabaseHelper(this)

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

            // 1. Kiểm tra đăng nhập và lấy ID người dùng từ UserDatabaseHelper
            // Hàm checkUser và checkUserByEmail giờ trả về Int (ID) thay vì Boolean
            val loggedInUserId = if (isEmail) {
                userDbHelper.checkUserByEmail(userInput, pass)
            } else {
                userDbHelper.checkUser(userInput, pass)
            }

            // Nếu ID khác -1 nghĩa là đăng nhập thành công
            if (loggedInUserId != -1) {

                // 2. Lấy thông tin Role và Name từ User vừa đăng nhập
                val currentUser = userDbHelper.getCurrentUser()

                // 3. Lưu thông tin vào SharedPreferences
                val sharedPref = getSharedPreferences("UserSession", Context.MODE_PRIVATE)
                val editor = sharedPref.edit()

                editor.putBoolean("isLoggedIn", true)

                // QUAN TRỌNG: Lưu user_id để các Fragment (Playlist, Favorite) có thể lọc nhạc
                editor.putInt("user_id", loggedInUserId)

                // Lưu Role và Tên để hiển thị và phân quyền
                editor.putString("userRole", currentUser?.role ?: "user")
                editor.putString("name", currentUser?.name ?: userInput)

                editor.apply()

                Toast.makeText(this, "Đăng nhập thành công!", Toast.LENGTH_SHORT).show()

                // 4. LOGIC PHÂN QUYỀN CHUYỂN TRANG
                if (currentUser?.role == "admin") {
                    val intent = Intent(this, AdminActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    startActivity(intent)
                } else {
                    val intent = Intent(this, MainActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    startActivity(intent)
                }
                finish()

            } else {
                Toast.makeText(this, "Sai thông tin đăng nhập hoặc mật khẩu!", Toast.LENGTH_SHORT).show()
            }
        }
    }
}