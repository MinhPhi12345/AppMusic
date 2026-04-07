package com.example.project.model

data class Artist(
    val id: Int = 0,
    val userId: Int? = null, // Khóa ngoại trỏ về User.id (Để biết tài khoản nào quản lý profile artist này)
    val name: String,        // Nghệ danh
    val imagePath: String? = null
)