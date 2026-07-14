package com.campus.lostfound.data.repository

import com.campus.lostfound.data.firebase.FirestorePaths
import com.campus.lostfound.data.model.ChatMessage
import com.campus.lostfound.data.model.ChatThread
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await

class ChatRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private val threadsRef get() = db.collection(FirestorePaths.CHAT_THREADS)

    /**
     * Gets an existing thread for (me, otherUser, item) or creates it.
     * Thread id is deterministic so re-opening chat about the same item reuses history.
     */
    suspend fun getOrCreateThread(
        myUid: String, myName: String, myPhoto: String,
        otherUid: String, otherName: String, otherPhoto: String,
        itemId: String, itemTitle: String
    ): Result<ChatThread> {
        return try {
            val threadId = ChatThread.buildThreadId(myUid, otherUid, itemId)
            val docRef = threadsRef.document(threadId)
            val existing = docRef.get().await()

            if (existing.exists()) {
                val thread = existing.toObject(ChatThread::class.java)?.copy(id = existing.id)
                    ?: return Result.failure(Exception("Failed to parse thread"))
                Result.success(thread)
            } else {
                val thread = ChatThread(
                    id = threadId,
                    itemId = itemId,
                    itemTitle = itemTitle,
                    participantUids = listOf(myUid, otherUid),
                    participantNames = mapOf(myUid to myName, otherUid to otherName),
                    participantPhotos = mapOf(myUid to myPhoto, otherUid to otherPhoto),
                    lastMessage = "",
                    lastMessageAt = System.currentTimeMillis(),
                    unreadCount = mapOf(myUid to 0L, otherUid to 0L)
                )
                docRef.set(thread.toMap()).await()
                Result.success(thread)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /** Real-time listener for all chat threads the given user participates in. */
    fun listenToThreads(uid: String, onUpdate: (List<ChatThread>) -> Unit): ListenerRegistration {
        return threadsRef
            .whereArrayContains("participantUids", uid)
            .orderBy("lastMessageAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, _ ->
                if (snap != null) {
                    val threads = snap.documents.mapNotNull {
                        it.toObject(ChatThread::class.java)?.copy(id = it.id)
                    }
                    onUpdate(threads)
                }
            }
    }

    /** Real-time listener for messages within a thread, oldest first. */
    fun listenToMessages(threadId: String, onUpdate: (List<ChatMessage>) -> Unit): ListenerRegistration {
        return threadsRef.document(threadId)
            .collection(FirestorePaths.MESSAGES)
            .orderBy("timestamp", Query.Direction.ASCENDING)
            .addSnapshotListener { snap, _ ->
                if (snap != null) {
                    val messages = snap.documents.mapNotNull {
                        it.toObject(ChatMessage::class.java)?.copy(id = it.id)
                    }
                    onUpdate(messages)
                }
            }
    }

    suspend fun sendMessage(threadId: String, message: ChatMessage, recipientUid: String): Result<Unit> {
        return try {
            val threadDoc = threadsRef.document(threadId)
            threadDoc.collection(FirestorePaths.MESSAGES).document().set(message.toMap()).await()

            // Update thread summary + bump recipient's unread counter
            val snapshot = threadDoc.get().await()
            val currentUnread = (snapshot.get("unreadCount") as? Map<*, *>)
                ?.mapKeys { it.key.toString() }
                ?.mapValues { (it.value as? Long) ?: 0L }
                ?.toMutableMap() ?: mutableMapOf()
            currentUnread[recipientUid] = (currentUnread[recipientUid] ?: 0L) + 1

            threadDoc.update(
                mapOf(
                    "lastMessage" to message.text,
                    "lastMessageAt" to message.timestamp,
                    "lastMessageSenderUid" to message.senderUid,
                    "unreadCount" to currentUnread
                )
            ).await()

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun markThreadAsRead(threadId: String, myUid: String): Result<Unit> {
        return try {
            threadsRef.document(threadId).update("unreadCount.$myUid", 0L).await()

            // Mark unseen messages from the other participant as seen
            val messages = threadsRef.document(threadId)
                .collection(FirestorePaths.MESSAGES)
                .whereEqualTo("seen", false)
                .get()
                .await()

            for (doc in messages.documents) {
                val senderUid = doc.getString("senderUid")
                if (senderUid != myUid) {
                    doc.reference.update("seen", true).await()
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
