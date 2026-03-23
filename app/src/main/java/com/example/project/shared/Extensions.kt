package com.example.project.shared

fun String?.formatDuration(): String {
    if (this.isNullOrBlank()) return "--:--"

    return try {
        val millis = this.toLongOrNull() ?: return "--:--"
        val totalSeconds = millis / 1000
        val seconds = totalSeconds % 60
        val minutes = (totalSeconds / 60) % 60
        val hours = totalSeconds / 3600

        when {
            hours > 0 -> String.format("%d:%02d:%02d", hours, minutes, seconds)
            else      -> String.format("%02d:%02d", minutes, seconds)
        }
    } catch (e: Exception) {
        "--:--"
    }
}