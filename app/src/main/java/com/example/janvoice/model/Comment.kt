package com.example.janvoice.model

import com.google.firebase.Timestamp

data class Comment(
    val commentId: String = "",
    val problemId: String = "",
    val userId: String = "",
    val username: String = "",
    val userProfileImage: String = "", // Keeping this for UI
    val text: String = "",
    val timestamp: Timestamp? = null
)
