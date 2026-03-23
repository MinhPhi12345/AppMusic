package com.example.project.model

data class Song(
    val id: Long = 0L,
    val coverPath: String?,
    val title: String,
    val artist: String,
    val audioPath: String?,
    val lyrics: String? = null,
    val isFavorite: Boolean = false,
    val album: String? = null,
    val duration: String?
)