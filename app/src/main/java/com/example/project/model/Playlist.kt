package com.example.project.model

data class Playlist(
    val id: Long = 0L,
    val name: String,
    val coverPath: String?,
    val songCount: Int = 0,
    var isFavorite: Boolean,
    val type: Int = 0, // 0: User, 1: Suggested
    val createdAt: Long = System.currentTimeMillis()
)