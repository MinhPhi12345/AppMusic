package com.example.project.activity

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.View
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.signature.ObjectKey
import com.example.project.R
import com.example.project.database.SongDatabaseHelper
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
    private lateinit var tvCountSongs: TextView
    private lateinit var tvCountPlaylists: TextView
    private lateinit var tvCountRecent: TextView

    private lateinit var tvLabelSongs: TextView
    private lateinit var tvLabelPlaylists: TextView
    private lateinit var imgHeartSongs: ImageView
    private lateinit var imgHeartPlaylists: ImageView

    private lateinit var layoutFavoriteSongs: LinearLayout
    private lateinit var layoutFavoritePlaylists: LinearLayout
    private lateinit var layoutRecent: LinearLayout

    private lateinit var userDb: UserDatabaseHelper
    private lateinit var songDb: SongDatabaseHelper
    private var userId: Int = -1
    private var userRole: String = "user"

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
        songDb = SongDatabaseHelper(this)

        val sharedPref = getSharedPreferences("UserSession", Context.MODE_PRIVATE)
        userId = sharedPref.getInt("user_id", -1)

        initViews()
        loadUserData()
    }

    private fun initViews() {
        findViewById<ImageButton>(R.id.btnBack).setOnClickListener { finish() }

        imgAvatar = findViewById(R.id.imgProfileAvatar)
        tvName = findViewById(R.id.tvProfileName)
        tvRole = findViewById(R.id.tvProfileRole)
        tvJoinedDate = findViewById(R.id.tvProfileJoinedDate)

        tvCountSongs = findViewById(R.id.tvCountFavoriteSongs)
        tvCountPlaylists = findViewById(R.id.tvCountFavoritePlaylists)
        tvCountRecent = findViewById(R.id.tvCountRecentlyPlayed)

        tvLabelSongs = findViewById(R.id.tvLabelSongs)
        tvLabelPlaylists = findViewById(R.id.tvLabelPlaylists)
        imgHeartSongs = findViewById(R.id.imgHeartSongs)
        imgHeartPlaylists = findViewById(R.id.imgHeartPlaylists)

        layoutFavoriteSongs = findViewById(R.id.layoutFavoriteSongs)
        layoutFavoritePlaylists = findViewById(R.id.layoutFavoritePlaylists)
        layoutRecent = findViewById(R.id.layoutRecent)

        findViewById<View>(R.id.cardAvatar).setOnClickListener {
            val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
            pickImageLauncher.launch(intent)
        }

        // Bắt sự kiện click
        layoutRecent.setOnClickListener { openRecentlyPlayed() }
        
        // Cả 2 nút Bài hát và Playlist yêu thích đều mở trang Yêu thích chung
        layoutFavoriteSongs.setOnClickListener { openFavoritePage() }
        layoutFavoritePlaylists.setOnClickListener { openFavoritePage() }
    }

    private fun openRecentlyPlayed() {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("OPEN_FRAGMENT", "RECENTLY_PLAYED")
        }
        startActivity(intent)
        finish()
    }

    private fun openFavoritePage() {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("OPEN_FRAGMENT", "FAVORITE_SONGS")
        }
        startActivity(intent)
        finish()
    }

    private fun startCrop(uri: Uri) {
        val destinationUri = Uri.fromFile(File(cacheDir, "avatar_crop_${System.currentTimeMillis()}.jpg"))

        val options = UCrop.Options()
        options.setCircleDimmedLayer(true)
        options.setShowCropFrame(false)
        options.setShowCropGrid(false)
        options.setCompressionFormat(Bitmap.CompressFormat.JPEG)
        options.setCompressionQuality(90)
        options.setToolbarTitle("Chỉnh sửa ảnh")

        val uCropIntent = UCrop.of(uri, destinationUri)
            .withAspectRatio(1f, 1f)
            .withMaxResultSize(1000, 1000)
            .withOptions(options)
            .getIntent(this)

        cropImageLauncher.launch(uCropIntent)
    }

    private fun loadUserData() {
        if (userId == -1) return

        val user = userDb.getUserById(userId)
        user?.let {
            userRole = it.role ?: "user"
            tvName.text = it.username
            tvRole.text = when(userRole) {
                "admin" -> "Quản trị viên"
                "artist" -> "Nghệ sĩ"
                else -> "Thành viên"
            }

            it.avatarPath?.let { path ->
                val file = File(path)
                if (file.exists()) {
                    Glide.with(this@ProfileActivity )
                        .load(file)
                        .signature(ObjectKey(file.lastModified().toString()))
                        .diskCacheStrategy(DiskCacheStrategy.NONE)
                        .skipMemoryCache(true)
                        .placeholder(R.drawable.ic_avatar)
                        .error(R.drawable.ic_avatar)
                        .centerCrop()
                        .into(imgAvatar)
                }
            }

            it.createdAt?.let { timestamp ->
                try {
                    val date = Date(timestamp.toLong())
                    val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                    tvJoinedDate.text = "Tham gia: ${sdf.format(date)}"
                } catch (e: Exception) {
                    tvJoinedDate.text = "Tham gia: Chưa rõ"
                }
            }

            updateLabelsByRole()
            loadStatistics()
        }
    }

    private fun updateLabelsByRole() {
        when (userRole) {
            "admin" -> {
                tvLabelSongs.text = "Bài hát"
                tvLabelPlaylists.text = "Playlist"
                imgHeartSongs.visibility = View.GONE
                imgHeartPlaylists.visibility = View.GONE
            }
            "artist" -> {
                tvLabelSongs.text = "Đã đăng"
                tvLabelPlaylists.text = "Album"
                imgHeartSongs.visibility = View.GONE
                imgHeartPlaylists.visibility = View.GONE
            }
            else -> {
                tvLabelSongs.text = "Bài hát"
                tvLabelPlaylists.text = "Playlist"
                imgHeartSongs.visibility = View.VISIBLE
                imgHeartPlaylists.visibility = View.VISIBLE
            }
        }
    }

    private fun loadStatistics() {
        if (userId == -1) return

        val favSongsCount = songDb.getFavoriteSongs().size
        val favPlaylistsCount = songDb.getFavoritePlaylists(userId).size
        val recentSongsCount = songDb.getRecentlyPlayedSongs(userId).size

        tvCountSongs.text = favSongsCount.toString()
        tvCountPlaylists.text = favPlaylistsCount.toString()
        tvCountRecent.text = recentSongsCount.toString()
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
                if (userDb.updateAvatar(userId, path)) {
                    loadUserData()
                    Toast.makeText(this, "Đã cập nhật ảnh đại diện", Toast.LENGTH_SHORT).show()
                }
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Lỗi khi lưu ảnh", Toast.LENGTH_SHORT).show()
        }
    }
}
