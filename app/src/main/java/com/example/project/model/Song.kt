package com.example.project.model

import java.io.Serializable

data class Song(
    val id: Long = 0L,
    val coverPath: String?,
    val title: String,
    val artist: String,
    val audioPath: String?,
    val lyrics: String? = null,
    val isFavorite: Boolean = false,
    val album: String? = null,
    val duration: String?,
    val albumId: Long = -1L,
    val artistId: Int = -1,
    val isPublic: Int = 0 //Trạng thái hiển thị cho artist (0: Private, 1: Public)
) : Serializable