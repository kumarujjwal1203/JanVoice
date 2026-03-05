package com.example.janvoice.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.IgnoreExtraProperties

@IgnoreExtraProperties
data class Problem(
    val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userProfilePic: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "",
    val location: String = "",
    val imageUrl: String = "",
    val supportCount: Int = 0,
    val urgentCount: Int = 0,
    val notSupportCount: Int = 0,
    val priorityScore: Int = 0,
    val commentCount: Int = 0,
    val status: String = "Pending",
    val statusHistory: List<StatusUpdate>? = emptyList(),
    val createdAt: Timestamp? = null,
    val supportedBy: List<String>? = emptyList(),
    val markedUrgentBy: List<String>? = emptyList(),
    val notSupportedBy: List<String>? = emptyList(),
    val isAnonymous: Boolean = false,
    val latitude: Double? = null,
    val longitude: Double? = null
)
