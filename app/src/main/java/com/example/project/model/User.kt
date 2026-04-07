package com.example.project.model

data class User(
    val id: Int,
    val username: String,
    val role: String,
    val email: String? = null,
    val phone: String? = null
)