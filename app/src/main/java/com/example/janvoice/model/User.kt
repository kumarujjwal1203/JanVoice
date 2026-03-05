package com.example.janvoice.model

import com.google.firebase.Timestamp

data class User(
    val userId: String = "",
    val name: String = "",
    val email: String = "",
    val dob: String = "",
    val gender: String = "",
    val city: String = "",
    val profileImage: String = "",
    val bio: String = "",
    val totalProblemsPosted: Int = 0,
    val totalVotesGiven: Int = 0,
    val role: String = "USER", // USER, ADMIN
    val createdAt: Timestamp? = null
)
