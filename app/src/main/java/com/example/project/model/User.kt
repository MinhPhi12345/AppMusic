package com.example.project.model

data class User(
    val id: Int,
    val role: String,
    val name: String = ""
)