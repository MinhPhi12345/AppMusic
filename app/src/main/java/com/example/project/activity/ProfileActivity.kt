package com.example.project.activity

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.View
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.signature.ObjectKey
import com.example.project.R
import com.example.project.database.UserDatabaseHelper
import com.yalantis.ucrop.UCrop
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

class ProfileActivity : AppCompatActivity() {

    private lateinit var imgAvatar: ImageView
    private lateinit var tvName: TextView
    private lateinit var tvRole: TextView
    private lateinit var tvJoinedDate: TextView
    private lateinit var tvProfileContact: TextView

    private lateinit var userDb: UserDatabaseHelper
    private var userId: Int = -1
    private var isOwnProfile: Boolean = true // Biến kiểm tra xem có phải hồ sơ của mình không

    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val sourceUri: Uri? = result.data?.data
            sourceUri?.let { startCrop(it) }
        }
    }

    private val cropImageLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val resultUri = result.data?.let { UCrop.getOutput(it) }
            resultUri?.let { saveAvatar(it) }
        } else if (result.resultCode == UCrop.RESULT_ERROR) {
            val cropError = result.data?.let { UCrop.getError(it) }
            Toast.makeText(this, "Lỗi cắt ảnh: ${cropError?.message}", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        userDb = UserDatabaseHelper(this)

        // 1. Lấy ID của người đang đăng nhập
        val sharedPref = getSharedPreferences("UserSession", Context.MODE_PRIVATE)
        val currentLoggedInId = sharedPref.getInt("user_id", -1)

        // 2. Lấy ID truyền vào từ Intent (Nếu có)
        val targetUserId = intent.getIntExtra("TARGET_USER_ID", -1)

        // 3. Xác định User ID cần hiển thị
        if (targetUserId != -1 && targetUserId != currentLoggedInId) {
            userId = targetUserId
            isOwnProfile = false // Đang xem hồ sơ người khác
        } else {
            userId = currentLoggedInId
            isOwnProfile = true // Đang xem hồ sơ của mình
        }

        initViews()
        loadUserData()
    }

    private fun initViews() {
        imgAvatar = findViewById(R.id.imgProfileAvatar)
        tvName = findViewById(R.id.tvProfileName)
        tvRole = findViewById(R.id.tvProfileRole)
        tvJoinedDate = findViewById(R.id.tvProfileJoinedDate)
        tvProfileContact = findViewById(R.id.tvProfileContact)

        val btnBack = findViewById<ImageButton>(R.id.btnBack)
        val cardAvatar = findViewById<View>(R.id.cardAvatar)
        val btnEditName = findViewById<ImageButton>(R.id.btnEditName)
        val btnChangePassword = findViewById<View>(R.id.btnChangePassword)

        btnBack.setOnClickListener { finish() }

        // --- XỬ LÝ ẨN/HIỆN NÚT THEO QUYỀN SỞ HỮU ---
        if (isOwnProfile) {
            // Cho phép sửa nếu là hồ sơ của mình
            cardAvatar.visibility = View.VISIBLE
            btnEditName.visibility = View.VISIBLE
            btnChangePassword.visibility = View.VISIBLE

            cardAvatar.setOnClickListener {
                val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
                pickImageLauncher.launch(intent)
            }
            btnEditName.setOnClickListener { showEditNameDialog() }
            btnChangePassword.setOnClickListener { showChangePasswordDialog() }
        } else {
            // Ẩn toàn bộ nút sửa nếu đang xem hồ sơ người khác (Admin xem Artist)
            cardAvatar.visibility = View.GONE
            btnEditName.visibility = View.GONE
            btnChangePassword.visibility = View.GONE
        }
    }

    private fun loadUserData() {
        if (userId == -1) return

        val user = userDb.getUserById(userId)
        user?.let {
            tvName.text = it.username
            tvRole.text = when(it.role?.lowercase()) {
                "admin" -> "QUẢN TRỊ VIÊN"
                "artist" -> "NGHỆ SĨ"
                else -> "THÀNH VIÊN"
            }

            val contactInfo = when {
                !it.email.isNullOrEmpty() -> it.email
                !it.phone.isNullOrEmpty() -> it.phone
                else -> "Chưa cập nhật"
            }
            tvProfileContact.text = contactInfo

            it.avatarPath?.let { path ->
                val file = File(path)
                if (file.exists()) {
                    Glide.with(this)
                        .load(file)
                        .signature(ObjectKey(file.lastModified().toString()))
                        .diskCacheStrategy(DiskCacheStrategy.NONE)
                        .skipMemoryCache(true)
                        .placeholder(R.drawable.ic_default_avatar)
                        .centerCrop()
                        .into(imgAvatar)
                }
            }

            it.createdAt?.let { timestamp ->
                try {
                    val date = Date(timestamp.toLong())
                    val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                    tvJoinedDate.text = sdf.format(date)
                } catch (e: Exception) {
                    tvJoinedDate.text = "Chưa rõ"
                }
            }
        }
    }

    private fun showEditNameDialog() {
        val input = EditText(this).apply {
            setText(tvName.text)
            setPadding(50, 40, 50, 40)
            hint = "Nhập tên mới"
        }

        AlertDialog.Builder(this)
            .setTitle("Đổi tên hiển thị")
            .setView(input)
            .setPositiveButton("Lưu") { _, _ ->
                val newName = input.text.toString().trim()
                if (newName.isNotEmpty()) {
                    if (userDb.updateUsername(userId, newName)) {
                        tvName.text = newName
                        Toast.makeText(this, "Đổi tên thành công!", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(this, "Tên này đã tồn tại hoặc có lỗi!", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("Hủy", null)
            .show()
    }

    private fun showChangePasswordDialog() {
        val edtOldPass = EditText(this).apply { hint = "Mật khẩu hiện tại" }
        val edtNewPass = EditText(this).apply { hint = "Mật khẩu mới" }

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(50, 40, 50, 10)
            addView(edtOldPass)
            addView(edtNewPass)
        }

        AlertDialog.Builder(this)
            .setTitle("Đổi mật khẩu")
            .setView(layout)
            .setPositiveButton("Cập nhật") { _, _ ->
                val oldP = edtOldPass.text.toString().trim()
                val newP = edtNewPass.text.toString().trim()

                if (oldP.isEmpty() || newP.isEmpty()) {
                    Toast.makeText(this, "Vui lòng nhập đầy đủ!", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                if (userDb.updatePassword(userId, oldP, newP)) {
                    Toast.makeText(this, "Đổi mật khẩu thành công!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "Mật khẩu hiện tại không đúng!", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Hủy", null)
            .show()
    }

    private fun startCrop(uri: Uri) {
        val destinationUri = Uri.fromFile(File(cacheDir, "avatar_crop_${System.currentTimeMillis()}.jpg"))

        val options = UCrop.Options().apply {
            setCircleDimmedLayer(true)
            setShowCropFrame(false)
            setShowCropGrid(false)
            setCompressionFormat(Bitmap.CompressFormat.JPEG)
            setCompressionQuality(90)
            setToolbarTitle("Căn chỉnh ảnh")
        }

        val uCropIntent = UCrop.of(uri, destinationUri)
            .withAspectRatio(1f, 1f)
            .withMaxResultSize(800, 800)
            .withOptions(options)
            .getIntent(this)

        cropImageLauncher.launch(uCropIntent)
    }

    private fun saveAvatar(uri: Uri) {
        try {
            contentResolver.openInputStream(uri)?.use { input ->
                val dir = File(filesDir, "avatars")
                if (!dir.exists()) dir.mkdirs()

                val file = File(dir, "avatar_$userId.jpg")
                FileOutputStream(file).use { output ->
                    input.copyTo(output)
                }

                val path = file.absolutePath

                // 1. Cập nhật bảng Users (Database người dùng)
                if (userDb.updateAvatar(userId, path)) {

                    // 2. ĐỒNG BỘ SANG BẢNG ARTISTS (Database âm nhạc)
                    val songDb = com.example.project.database.SongDatabaseHelper(this)
                    songDb.updateArtistAvatar(userId, path)

                    loadUserData() // Refresh giao diện Profile
                    Toast.makeText(this, "Đã lưu ảnh đại diện!", Toast.LENGTH_SHORT).show()
                }
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Lỗi khi lưu ảnh", Toast.LENGTH_SHORT).show()
        }
    }
}