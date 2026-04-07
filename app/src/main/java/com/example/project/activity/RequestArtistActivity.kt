package com.example.project.activity

import android.os.Bundle
import android.view.View
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.project.R
import com.example.project.database.UserDatabaseHelper
import com.example.project.utils.SessionManager
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText

class RequestArtistActivity : AppCompatActivity() {

    private lateinit var userDbHelper: UserDatabaseHelper
    private lateinit var sessionManager: SessionManager

    // 3 trạng thái giao diện
    private lateinit var layoutForm: LinearLayout
    private lateinit var layoutPending: LinearLayout
    private lateinit var layoutRejected: LinearLayout

    private lateinit var edtSocialLink: TextInputEditText
    private lateinit var btnSubmitRequest: MaterialButton
    private lateinit var btnRetry: MaterialButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_request_artist)

        userDbHelper = UserDatabaseHelper(this)
        sessionManager = SessionManager(this)

        // Ánh xạ UI
        layoutForm = findViewById(R.id.layoutForm)
        layoutPending = findViewById(R.id.layoutPending)
        layoutRejected = findViewById(R.id.layoutRejected)

        edtSocialLink = findViewById(R.id.edtSocialLink)
        btnSubmitRequest = findViewById(R.id.btnSubmitRequest)
        btnRetry = findViewById(R.id.btnRetry)

        // Nút quay lại
        findViewById<ImageButton>(R.id.btnBack).setOnClickListener { finish() }

        // Kiểm tra xem User có đơn nào đang chờ duyệt không
        checkRequestStatus()

        // Xử lý khi User bấm Gửi Yêu Cầu
        btnSubmitRequest.setOnClickListener {
            submitRequest()
        }

        // Xử lý khi User bấm Thử lại (từ chối rồi làm lại)
        btnRetry.setOnClickListener {
            layoutRejected.visibility = View.GONE
            layoutForm.visibility = View.VISIBLE
            edtSocialLink.setText("") // Xóa nội dung cũ để nhập lại
        }
    }

    private fun checkRequestStatus() {
        val userId = sessionManager.getUserId()

        if (sessionManager.getUserRole() == "artist") {
            Toast.makeText(this, "Bạn đã là Nghệ sĩ rồi!", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        // Lấy trạng thái của lá đơn mới nhất
        val latestStatus = userDbHelper.getLatestRequestStatus(userId)

        when (latestStatus) {
            "PENDING" -> {
                layoutForm.visibility = View.GONE
                layoutPending.visibility = View.VISIBLE
                layoutRejected.visibility = View.GONE
            }
            "REJECTED" -> {
                layoutForm.visibility = View.GONE
                layoutPending.visibility = View.GONE
                layoutRejected.visibility = View.VISIBLE
            }
            else -> {
                // Chưa gửi bao giờ hoặc các trường hợp khác -> Hiện form
                layoutForm.visibility = View.VISIBLE
                layoutPending.visibility = View.GONE
                layoutRejected.visibility = View.GONE
            }
        }
    }

    private fun submitRequest() {
        val link = edtSocialLink.text.toString().trim()

        // Bắt lỗi không nhập
        if (link.isEmpty()) {
            edtSocialLink.error = "Vui lòng cung cấp link Demo hoặc Mạng xã hội"
            return
        }

        val userId = sessionManager.getUserId()

        if (userId == -1) {
            Toast.makeText(this, "Lỗi phiên đăng nhập!", Toast.LENGTH_SHORT).show()
            return
        }

        // Đẩy đơn vào Database
        val result = userDbHelper.insertArtistRequest(userId, link)

        if (result != -1L) {
            Toast.makeText(this, "Đã gửi yêu cầu thành công!", Toast.LENGTH_SHORT).show()
            // Đổi giao diện sang trạng thái Pending ngay lập tức
            checkRequestStatus()
        } else {
            Toast.makeText(this, "Có lỗi xảy ra, vui lòng thử lại!", Toast.LENGTH_SHORT).show()
        }
    }
}