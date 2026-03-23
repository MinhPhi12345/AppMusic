package com.example.project.model

/**
 * Model đại diện cho Nghệ sĩ
 * @param name: Tên nghệ sĩ
 * @param imagePath: Đường dẫn ảnh lưu trong bộ nhớ máy (String)
 */
data class Artist(
    val name: String,
    val imagePath: String? = null // Dùng String? để tránh lỗi nếu không có ảnh
)