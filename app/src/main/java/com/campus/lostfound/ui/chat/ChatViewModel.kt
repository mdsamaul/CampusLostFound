package com.campus.lostfound.ui.chat

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.campus.lostfound.data.model.ChatMessage
import com.campus.lostfound.data.repository.AuthRepository
import com.campus.lostfound.data.repository.ChatRepository
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.launch

class ChatViewModel(
    private val chatRepo: ChatRepository = ChatRepository(),
    private val authRepo: AuthRepository = AuthRepository()
) : ViewModel() {

    private val _messages = MutableLiveData<List<ChatMessage>>(emptyList())
    val messages: LiveData<List<ChatMessage>> = _messages

    private var listener: ListenerRegistration? = null
    private var threadId: String = ""

    val myUid: String? get() = authRepo.currentUser?.uid
    private val myName: String get() = authRepo.currentUser?.email ?: "Student"

    fun startListening(threadId: String) {
        this.threadId = threadId
        listener?.remove()
        listener = chatRepo.listenToMessages(threadId) { messages ->
            _messages.value = messages
        }
        markAsRead()
    }

    fun sendMessage(text: String, otherUid: String) {
        val trimmed = text.trim()
        if (trimmed.isBlank()) return
        val uid = authRepo.currentUser?.uid ?: return

        viewModelScope.launch {
            // fetch my display name from profile for accurate sender attribution
            val profile = authRepo.getUserProfile(uid).getOrNull()
            val message = ChatMessage(
                senderUid = uid,
                senderName = profile?.name ?: myName,
                text = trimmed
            )
            chatRepo.sendMessage(threadId, message, otherUid)
        }
    }

    fun markAsRead() {
        val uid = authRepo.currentUser?.uid ?: return
        if (threadId.isBlank()) return
        viewModelScope.launch {
            chatRepo.markThreadAsRead(threadId, uid)
        }
    }

    override fun onCleared() {
        super.onCleared()
        listener?.remove()
    }
}
