package com.example.janvoice.model

import com.google.firebase.Timestamp

data class StatusUpdate(
    val status: String = "",
    val message: String = "",
    val timestamp: Timestamp? = null
)
