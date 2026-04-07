package com.example.project.model

data class ArtistRequest(
    val requestId: Int,
    val userId: Int,
    val username: String,
    val socialLink: String,
    val status: String,
    val requestDate: String
)