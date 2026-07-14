package com.campus.lostfound.data.model

import com.google.firebase.firestore.Exclude

/**
 * Firestore document: chatThreads/{threadId}
 * threadId is deterministic: sorted uid pair + itemId, so re-opening a chat
 * about the same item between the same two users reuses the thread.
 */
data class ChatThread(
    @get:Exclude var id: String = "",
    var itemId: String = "",
    var itemTitle: String = "",
    var participantUids: List<String> = emptyList(),
    var participantNames: Map<String, String> = emptyMap(),
    var participantPhotos: Map<String, String> = emptyMap(),
    var lastMessage: String = "",
    var lastMessageAt: Long = System.currentTimeMillis(),
    var lastMessageSenderUid: String = "",
    var unreadCount: Map<String, Long> = emptyMap() // uid -> unread count for that user
) {
    fun toMap(): Map<String, Any> = mapOf(
        "itemId" to itemId,
        "itemTitle" to itemTitle,
        "participantUids" to participantUids,
        "participantNames" to participantNames,
        "participantPhotos" to participantPhotos,
        "lastMessage" to lastMessage,
        "lastMessageAt" to lastMessageAt,
        "lastMessageSenderUid" to lastMessageSenderUid,
        "unreadCount" to unreadCount
    )

    companion object {
        fun buildThreadId(uid1: String, uid2: String, itemId: String): String {
            val sorted = listOf(uid1, uid2).sorted()
            return "${sorted[0]}_${sorted[1]}_$itemId"
        }
    }
}

/**
 * Firestore document: chatThreads/{threadId}/messages/{messageId}
 */
data class ChatMessage(
    @get:Exclude var id: String = "",
    var senderUid: String = "",
    var senderName: String = "",
    var text: String = "",
    var timestamp: Long = System.currentTimeMillis(),
    var seen: Boolean = false
) {
    fun toMap(): Map<String, Any> = mapOf(
        "senderUid" to senderUid,
        "senderName" to senderName,
        "text" to text,
        "timestamp" to timestamp,
        "seen" to seen
    )
}
