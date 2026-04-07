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
import com.example.project.database.UserDatabaseHelper
import com.example.project.utils.SessionManager
import java.io.File

class SettingsFragment : Fragment(R.layout.fragment_settings) {

    private lateinit var sessionManager: SessionManager
    private lateinit var userDb: UserDatabaseHelper
    private lateinit var imgSettingsAvatar: ImageView
    private lateinit var tvUsername: TextView

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        sessionManager = SessionManager(requireContext())
        userDb = UserDatabaseHelper(requireContext())

        initUserSection(view)
        initAdminSection(view)
        initInterfaceSection(view)
        initLogoutSection(view)
    }

    override fun onResume() {
        super.onResume()
        // Cập nhật lại dữ liệu khi quay lại từ ProfileActivity
        loadUserData()
    }

    private fun initUserSection(view: View) {
        val btnViewProfile = view.findViewById<View>(R.id.btnViewProfile)
        imgSettingsAvatar = view.findViewById(R.id.imgSettingsAvatar)
        tvUsername = view.findViewById(R.id.tvUsername)

        loadUserData()

        btnViewProfile.setOnClickListener {
            val intent = Intent(requireContext(), ProfileActivity::class.java)
            startActivity(intent)
        }
    }

    private fun loadUserData() {
        val userId = sessionManager.getUserId()
        if (userId != -1) {
            val user = userDb.getUserById(userId)
            user?.let {
                tvUsername.text = it.name ?: "Người dùng"
                
                it.avatarPath?.let { path ->
                    val file = File(path)
                    if (file.exists()) {
                        Glide.with(this)
                            .load(file)
                            .signature(ObjectKey(file.lastModified())) // Buộc Glide tải lại khi file đổi
                            .diskCacheStrategy(DiskCacheStrategy.NONE)
                            .skipMemoryCache(true)
                            .placeholder(R.drawable.ic_avatar)
                            .error(R.drawable.ic_avatar)
                            .centerCrop() // Để ảnh lấp đầy khung hình tròn
                            .into(imgSettingsAvatar)
                    }
                } ?: run {
                    imgSettingsAvatar.setImageResource(R.drawable.ic_avatar)
                }
            }
        }
    }

    private fun initAdminSection(view: View) {
        val adminPanel = view.findViewById<View>(R.id.adminPanel)
        val adminTitle = view.findViewById<View>(R.id.tvAdminTitle)

        if (sessionManager.getUserRole() == "admin") {
            adminPanel.visibility = View.VISIBLE
            adminTitle.visibility = View.VISIBLE
            adminPanel.setOnClickListener {
                startActivity(Intent(requireContext(), AdminActivity::class.java))
            }
        } else {
            adminPanel.visibility = View.GONE
            adminTitle.visibility = View.GONE
        }
    }

    private fun initInterfaceSection(view: View) {
        val switchDarkMode = view.findViewById<SwitchCompat>(R.id.switchDarkMode)
        val sharedPreferences = requireActivity().getSharedPreferences("AppPrefs", Context.MODE_PRIVATE)
        
        switchDarkMode.isChecked = sharedPreferences.getBoolean("isDarkMode", false)

        switchDarkMode.setOnCheckedChangeListener { _, isChecked ->
            sharedPreferences.edit().putBoolean("isDarkMode", isChecked).apply()
            AppCompatDelegate.setDefaultNightMode(
                if (isChecked) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
            )
        }
    }

    private fun initLogoutSection(view: View) {
        view.findViewById<View>(R.id.btnLogout).setOnClickListener {
            performLogout()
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