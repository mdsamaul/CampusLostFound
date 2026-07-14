package com.campus.lostfound.ui.chat

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.campus.lostfound.data.model.ChatThread
import com.campus.lostfound.data.repository.AuthRepository
import com.campus.lostfound.data.repository.ChatRepository
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.launch

class ChatListViewModel(
    private val chatRepo: ChatRepository = ChatRepository(),
    private val authRepo: AuthRepository = AuthRepository()
) : ViewModel() {

    private val _threads = MutableLiveData<List<ChatThread>>(emptyList())
    val threads: LiveData<List<ChatThread>> = _threads

    private var listener: ListenerRegistration? = null

    val myUid: String? get() = authRepo.currentUser?.uid

    fun startListening() {
        val uid = authRepo.currentUser?.uid ?: return
        listener?.remove()
        listener = chatRepo.listenToThreads(uid) { threads ->
            _threads.value = threads
        }
    }

    override fun onCleared() {
        super.onCleared()
        listener?.remove()
    }
}
