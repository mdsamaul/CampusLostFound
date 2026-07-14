package com.campus.lostfound.data.model

/**
 * Firestore document: users/{uid}
 */
data class User(
    var uid: String = "",
    var name: String = "",
    var email: String = "",
    var studentId: String = "",
    var photoUrl: String = "",
    var createdAt: Long = System.currentTimeMillis()
) {
    // No-arg constructor required by Firestore is provided by default values above.
    fun toMap(): Map<String, Any> = mapOf(
        "uid" to uid,
        "name" to name,
        "email" to email,
        "studentId" to studentId,
        "photoUrl" to photoUrl,
        "createdAt" to createdAt
    )
}
