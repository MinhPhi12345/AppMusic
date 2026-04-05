package com.example.project.model

/**
 * Model đại diện cho một dòng lời bài hát kèm mốc thời gian
 * @param timeMs: Thời điểm bắt đầu dòng này (tính bằng mili giây)
 * @param content: Nội dung chữ của dòng nhạc
 */
data class LyricLine(
    val timeMs: Long,
    val content: String
)