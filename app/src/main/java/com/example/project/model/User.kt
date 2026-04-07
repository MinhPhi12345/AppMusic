package com.example.project.model

data class User(
    val id: Int,
    val username: String,
    val role: String,
    val name: String = "",
    val phone: String? = null,
    val email: String? = null,
    val createdAt: String? = null,
    val avatarPath: String? = null
)