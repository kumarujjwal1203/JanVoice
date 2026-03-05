package com.example.janvoice.repository

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.janvoice.model.Comment
import com.example.janvoice.model.Notification
import com.example.janvoice.model.Problem
import com.example.janvoice.model.StatusUpdate
import com.example.janvoice.model.User
import com.example.janvoice.utils.ImageUtils
import com.example.janvoice.utils.Resource
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FirebaseRepository {

    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    // Auth
    fun getCurrentUserId(): String? = auth.currentUser?.uid

    suspend fun registerUser(user: User, password: String): Resource<String> {
        return try {
            val result = auth.createUserWithEmailAndPassword(user.email, password).await()
            val userId = result.user!!.uid
            val userWithId = user.copy(userId = userId, createdAt = Timestamp.now())
            firestore.collection("users").document(userId).set(userWithId).await()
            Resource.Success(userId)
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Registration failed")
        }
    }

    suspend fun loginUser(email: String, password: String): Resource<String> {
        return try {
            val result = auth.signInWithEmailAndPassword(email, password).await()
            Resource.Success(result.user!!.uid)
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Login failed")
        }
    }

    suspend fun sendPasswordResetEmail(email: String): Resource<Boolean> {
        return try {
            auth.sendPasswordResetEmail(email).await()
            Resource.Success(true)
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Failed to send reset email")
        }
    }

    fun logout() = auth.signOut()

    // User Data
    suspend fun getUserData(userId: String): Resource<User> {
        return try {
            val snapshot = firestore.collection("users").document(userId).get().await()
            val user = snapshot.toObject(User::class.java)
            if (user != null) Resource.Success(user) else Resource.Error("User not found")
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Error fetching user data")
        }
    }

    suspend fun updateProfile(context: Context, user: User, imageUri: Uri?): Resource<Boolean> {
        return try {
            var updatedUser = user
            if (imageUri != null) {
                val base64 = ImageUtils.uriToBase64(context, imageUri)
                if (base64 != null) {
                    updatedUser = user.copy(profileImage = "data:image/jpeg;base64,$base64")
                }
            }
            firestore.collection("users").document(user.userId).set(updatedUser).await()
            Resource.Success(true)
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Update failed")
        }
    }

    suspend fun uploadImageBase64(base64: String): Resource<String> {
        return Resource.Success("data:image/jpeg;base64,$base64")
    }

    suspend fun getProblemById(problemId: String): Resource<Problem> {
        return try {
            val snapshot = firestore.collection("problems").document(problemId).get().await()
            val problem = snapshot.toObject(Problem::class.java)
            if (problem != null) Resource.Success(problem) else Resource.Error("Report not found")
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Error fetching report details")
        }
    }

    suspend fun castVote(problemId: String, userId: String, voteType: String): Resource<Boolean> {
        return try {
            val docRef = firestore.collection("problems").document(problemId)
            val userRef = firestore.collection("users").document(userId)

            firestore.runTransaction { transaction ->
                val snapshot = transaction.get(docRef)
                val problem = snapshot.toObject(Problem::class.java) ?: return@runTransaction
                
                val supportedBy = problem.supportedBy?.toMutableList() ?: mutableListOf()
                val markedUrgentBy = problem.markedUrgentBy?.toMutableList() ?: mutableListOf()
                val notSupportedBy = problem.notSupportedBy?.toMutableList() ?: mutableListOf()

                // Check if user has already voted to update totalVotesGiven count correctly
                val hadVoted = supportedBy.contains(userId) || markedUrgentBy.contains(userId) || notSupportedBy.contains(userId)

                supportedBy.remove(userId)
                markedUrgentBy.remove(userId)
                notSupportedBy.remove(userId)

                when (voteType) {
                    "SUPPORT" -> supportedBy.add(userId)
                    "URGENT" -> markedUrgentBy.add(userId)
                    "NOT_SUPPORT" -> notSupportedBy.add(userId)
                }

                val priorityScore = (supportedBy.size * 1) + (markedUrgentBy.size * 3) - (notSupportedBy.size * 1)
                
                transaction.update(docRef, 
                    "supportedBy", supportedBy,
                    "markedUrgentBy", markedUrgentBy,
                    "notSupportedBy", notSupportedBy,
                    "supportCount", supportedBy.size,
                    "urgentCount", markedUrgentBy.size,
                    "notSupportCount", notSupportedBy.size,
                    "priorityScore", priorityScore
                )

                // Update user's total votes given count if they hadn't voted on this post before
                if (!hadVoted) {
                    transaction.update(userRef, "totalVotesGiven", FieldValue.increment(1))
                }
            }.await()

            // Trigger notification for upvote
            if (voteType == "SUPPORT") {
                val problemDoc = firestore.collection("problems").document(problemId).get().await()
                val problemData = problemDoc.toObject(Problem::class.java)
                if (problemData != null && problemData.userId != userId) {
                    createNotification(
                        userId = problemData.userId,
                        title = "New Support",
                        message = "Someone supported your report: ${problemData.title}",
                        type = "VOTE",
                        problemId = problemId
                    )
                }
            }

            Resource.Success(true)
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Vote failed")
        }
    }

    suspend fun createProblem(problem: Problem): Resource<Boolean> {
        return try {
            val isNew = problem.id.isEmpty()
            val ref = if (isNew) {
                firestore.collection("problems").document()
            } else {
                firestore.collection("problems").document(problem.id)
            }
            
            val problemToSave = if (isNew) {
                val initialHistory = listOf(StatusUpdate("Reported", "Report submitted by ${problem.userName}", Timestamp.now()))
                problem.copy(id = ref.id, createdAt = Timestamp.now(), statusHistory = initialHistory)
            } else {
                problem
            }
            
            ref.set(problemToSave).await()
            
            if (isNew) {
                firestore.collection("users").document(problem.userId)
                    .update("totalProblemsPosted", FieldValue.increment(1))
            }
            
            Resource.Success(true)
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Failed to save report")
        }
    }

    suspend fun addProblemUpdate(problemId: String, statusUpdate: StatusUpdate): Resource<Boolean> {
        return try {
            firestore.collection("problems").document(problemId)
                .update("statusHistory", FieldValue.arrayUnion(statusUpdate.copy(timestamp = Timestamp.now())))
                .await()
            Resource.Success(true)
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Failed to add update")
        }
    }

    suspend fun deleteProblem(problemId: String, userId: String): Resource<Boolean> {
        return try {
            // Check if user is the author (extra security layer)
            val doc = firestore.collection("problems").document(problemId).get().await()
            val problem = doc.toObject(Problem::class.java)
            if (problem?.userId != userId) {
                return Resource.Error("Unauthorized to delete this post")
            }

            firestore.runBatch { batch ->
                // Delete the problem
                batch.delete(firestore.collection("problems").document(problemId))
                
                // Decrease user's problem count
                batch.update(firestore.collection("users").document(userId), 
                    "totalProblemsPosted", FieldValue.increment(-1))
            }.await()

            // Delete associated comments
            val comments = firestore.collection("comments").whereEqualTo("problemId", problemId).get().await()
            val commentBatch = firestore.batch()
            comments.documents.forEach { commentBatch.delete(it.reference) }
            commentBatch.commit().await()

            // Delete associated notifications
            val notifications = firestore.collection("notifications").whereEqualTo("problemId", problemId).get().await()
            val notifyBatch = firestore.batch()
            notifications.documents.forEach { notifyBatch.delete(it.reference) }
            notifyBatch.commit().await()

            Resource.Success(true)
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Failed to delete problem")
        }
    }

    suspend fun updateProblemStatus(problemId: String, newStatus: String): Resource<Boolean> {
        return try {
            val problemDoc = firestore.collection("problems").document(problemId).get().await()
            val problem = problemDoc.toObject(Problem::class.java)
            
            val statusUpdate = StatusUpdate(newStatus, "Status updated to $newStatus", Timestamp.now())
            
            firestore.collection("problems").document(problemId).update(
                "status", newStatus,
                "statusHistory", FieldValue.arrayUnion(statusUpdate)
            ).await()
            
            if (problem != null) {
                createNotification(
                    userId = problem.userId,
                    title = "Status Updated",
                    message = "Your report \"${problem.title}\" is now $newStatus.",
                    type = "STATUS_UPDATE",
                    problemId = problemId
                )
            }
            
            Resource.Success(true)
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Failed to update status")
        }
    }

    suspend fun createNotification(userId: String, title: String, message: String, type: String, problemId: String) {
        try {
            val ref = firestore.collection("notifications").document()
            val notification = Notification(
                id = ref.id,
                userId = userId,
                title = title,
                message = message,
                type = type,
                problemId = problemId,
                timestamp = Timestamp.now(),
                isRead = false
            )
            ref.set(notification).await()
        } catch (e: Exception) {
            Log.e("FirebaseRepository", "Failed to create notification", e)
        }
    }

    fun getProblems(filter: String = "ALL"): Flow<Resource<List<Problem>>> = callbackFlow {
        trySend(Resource.Loading())
        val query = when (filter) {
            "TRENDING" -> firestore.collection("problems").orderBy("priorityScore", Query.Direction.DESCENDING)
            "ALL" -> firestore.collection("problems").orderBy("createdAt", Query.Direction.DESCENDING)
            else -> firestore.collection("problems")
        }
        
        val listener = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.e("FirebaseRepository", "Error fetching problems with filter $filter", error)
                trySend(Resource.Error(error.message ?: "Error fetching problems"))
                return@addSnapshotListener
            }
            
            try {
                val problemsList = snapshot?.toObjects(Problem::class.java) ?: emptyList()
                Log.d("FirebaseRepository", "getProblems($filter): Fetched ${problemsList.size} items")
                trySend(Resource.Success(problemsList))
            } catch (e: Exception) {
                Log.e("FirebaseRepository", "Error deserializing problems", e)
                trySend(Resource.Error("Data format error: ${e.message}"))
            }
        }
        awaitClose { listener.remove() }
    }

    fun getUserProblems(userId: String): Flow<Resource<List<Problem>>> = callbackFlow {
        trySend(Resource.Loading())
        val listener = firestore.collection("problems")
            .whereEqualTo("userId", userId)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("FirebaseRepository", "Error fetching user problems", error)
                    trySend(Resource.Error(error.message ?: "Error fetching user problems"))
                    return@addSnapshotListener
                }
                
                try {
                    val problemsList = snapshot?.toObjects(Problem::class.java) ?: emptyList()
                    Log.d("FirebaseRepository", "getUserProblems($userId): Fetched ${problemsList.size} items")
                    trySend(Resource.Success(problemsList))
                } catch (e: Exception) {
                    Log.e("FirebaseRepository", "Error deserializing user problems", e)
                    trySend(Resource.Error("Data format error: ${e.message}"))
                }
            }
        awaitClose { listener.remove() }
    }

    suspend fun addComment(comment: Comment): Resource<Boolean> {
        return try {
            val commentRef = firestore.collection("comments").document()
            val commentWithId = comment.copy(commentId = commentRef.id, timestamp = Timestamp.now())
            
            val problemDoc = firestore.collection("problems").document(comment.problemId).get().await()
            val problem = problemDoc.toObject(Problem::class.java)

            firestore.runBatch { batch ->
                batch.set(commentRef, commentWithId)
                batch.update(firestore.collection("problems").document(comment.problemId), 
                    "commentCount", FieldValue.increment(1))
            }.await()

            if (problem != null && problem.userId != comment.userId) {
                createNotification(
                    userId = problem.userId,
                    title = "New Comment",
                    message = "${comment.username} commented on your report: \"${comment.text}\"",
                    type = "COMMENT",
                    problemId = comment.problemId
                )
            }

            Resource.Success(true)
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Failed to add comment")
        }
    }

    suspend fun deleteComment(commentId: String, problemId: String): Resource<Boolean> {
        return try {
            firestore.runBatch { batch ->
                batch.delete(firestore.collection("comments").document(commentId))
                batch.update(firestore.collection("problems").document(problemId), 
                    "commentCount", FieldValue.increment(-1))
            }.await()
            Resource.Success(true)
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Failed to delete comment")
        }
    }

    fun getComments(problemId: String): Flow<Resource<List<Comment>>> = callbackFlow {
        trySend(Resource.Loading())
        
        val query = firestore.collection("comments")
            .whereEqualTo("problemId", problemId)
            .orderBy("timestamp", Query.Direction.ASCENDING)
            
        val listener = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.e("FirebaseRepository", "Error fetching comments", error)
                trySend(Resource.Error(error.message ?: "Error fetching comments"))
                return@addSnapshotListener
            }
            
            if (snapshot != null) {
                val commentsList = snapshot.toObjects(Comment::class.java)
                trySend(Resource.Success(commentsList))
            } else {
                trySend(Resource.Success(emptyList()))
            }
        }
        awaitClose { listener.remove() }
    }

    fun getNotifications(userId: String): Flow<Resource<List<Notification>>> = callbackFlow {
        trySend(Resource.Loading())
        val listener = firestore.collection("notifications")
            .whereEqualTo("userId", userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Resource.Error(error.message ?: "Error fetching notifications"))
                    return@addSnapshotListener
                }
                val list = snapshot?.toObjects(Notification::class.java) ?: emptyList()
                val sortedList = list.sortedByDescending { it.timestamp }
                trySend(Resource.Success(sortedList))
            }
        awaitClose { listener.remove() }
    }

    suspend fun markNotificationAsRead(notificationId: String): Resource<Boolean> {
        return try {
            firestore.collection("notifications").document(notificationId)
                .update("isRead", true).await()
            Resource.Success(true)
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Failed to update notification")
        }
    }

    suspend fun clearAllNotifications(userId: String): Resource<Boolean> {
        return try {
            val notifications = firestore.collection("notifications")
                .whereEqualTo("userId", userId)
                .get().await()

            if (notifications.isEmpty) {
                return Resource.Success(true)
            }

            val batch = firestore.batch()
            for (doc in notifications.documents) {
                batch.delete(doc.reference)
            }
            batch.commit().await()
            Resource.Success(true)
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Failed to clear notifications")
        }
    }
}
