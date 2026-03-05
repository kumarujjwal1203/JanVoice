package com.example.janvoice.model

import com.google.firebase.Timestamp

data class Notification(
    val id: String = "",
    val userId: String = "",
    val title: String = "",
    val message: String = "",
    val type: String = "", // e.g., "STATUS_UPDATE", "COMMENT"
    val problemId: String = "",
    val timestamp: Timestamp = Timestamp.now(),
    val isRead: Boolean = false
)
