package com.example.project.fragment

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatDelegate
import androidx.appcompat.widget.SwitchCompat
import androidx.fragment.app.Fragment
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.signature.ObjectKey
import com.example.project.R
import com.example.project.activity.AdminActivity
import com.example.project.activity.LoginActivity
import com.example.project.activity.MainActivity
import com.example.project.activity.ProfileActivity
import com.example.project.activity.RequestArtistActivity
import com.example.project.database.UserDatabaseHelper
import com.example.project.utils.SessionManager
import java.io.File

class SettingsFragment : Fragment(R.layout.fragment_settings) {

    private lateinit var sessionManager: SessionManager
    private lateinit var userDb: UserDatabaseHelper

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        sessionManager = SessionManager(requireContext())
        userDb = UserDatabaseHelper(requireContext())

        val userRole = sessionManager.getUserRole()

        // 1. Ánh xạ các View từ layout
        val adminPanel = view.findViewById<View>(R.id.adminPanel)
        val adminTitle = view.findViewById<View>(R.id.tvAdminTitle)
        val btnLogout = view.findViewById<View>(R.id.btnLogout)
        val switchDarkMode = view.findViewById<SwitchCompat>(R.id.switchDarkMode)

        val btnViewProfile = view.findViewById<View>(R.id.btnViewProfile)
        val cvUpgradeArtist = view.findViewById<View>(R.id.cvUpgradeArtist)
        val tvAccountTitle = view.findViewById<View>(R.id.tvAccountTitle)

        // 2. Xử lý mục QUẢN TRỊ VIÊN
        if (userRole != "admin") {
            adminPanel.visibility = View.GONE
            adminTitle.visibility = View.GONE
        } else {
            adminPanel.setOnClickListener {
                val intent = Intent(requireContext(), AdminActivity::class.java)
                startActivity(intent)
            }
        }

        // 3. Xử lý mục TRỞ THÀNH NGHỆ SĨ
        if (userRole == "admin" || userRole == "artist") {
            // Ẩn mục nâng cấp nếu đã là Admin hoặc Artist
            cvUpgradeArtist.visibility = View.GONE
            tvAccountTitle.visibility = View.GONE
        } else {
            cvUpgradeArtist.visibility = View.VISIBLE
            tvAccountTitle.visibility = View.VISIBLE
            cvUpgradeArtist.setOnClickListener {
                val intent = Intent(requireContext(), RequestArtistActivity::class.java)
                startActivity(intent)
            }
        }

        // 4. Xử lý mục XEM HỒ SƠ
        btnViewProfile.setOnClickListener {
            val intent = Intent(requireContext(), ProfileActivity::class.java)
            startActivity(intent)
        }

        // 5. Xử lý giao diện CHẾ ĐỘ TỐI (DARK MODE)
        val sharedPreferences = requireActivity().getSharedPreferences("AppPrefs", Context.MODE_PRIVATE)
        val isDarkMode = sharedPreferences.getBoolean("isDarkMode", false)
        switchDarkMode.isChecked = isDarkMode

        switchDarkMode.setOnCheckedChangeListener { _, isChecked ->
            sharedPreferences.edit().putBoolean("isDarkMode", isChecked).apply()
            if (isChecked) {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
            } else {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
            }
        }

        // 6. Xử lý ĐĂNG XUẤT
        btnLogout.setOnClickListener {
            performLogout()
        }

        // Tải thông tin người dùng lên UI
        loadUserInfo()
    }

    override fun onResume() {
        super.onResume()
        // Khi từ Profile quay lại (có thể đã đổi ảnh/tên), hàm này sẽ cập nhật lại giao diện
        loadUserInfo()
    }

    private fun loadUserInfo() {
        val userId = sessionManager.getUserId()
        if (userId == -1) return

        val user = userDb.getUserById(userId)
        user?.let {
            // Cập nhật Tên hiển thị
            view?.findViewById<TextView>(R.id.tvUsername)?.text = it.username

            // Cập nhật Ảnh đại diện
            val imgAvatar = view?.findViewById<ImageView>(R.id.imgSettingsAvatar)
            it.avatarPath?.let { path ->
                val file = File(path)
                if (file.exists() && imgAvatar != null) {
                    Glide.with(this)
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
        }
    }

    private fun performLogout() {
        sessionManager.logout()

        MainActivity.mediaPlayer?.let {
            if (it.isPlaying) it.stop()
            it.release()
            MainActivity.mediaPlayer = null
        }
        MainActivity.currentPlayingSong = null

        Toast.makeText(requireContext(), "Đã đăng xuất thành công", Toast.LENGTH_SHORT).show()

        val intent = Intent(requireContext(), LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)

        requireActivity().finish()
    }
}