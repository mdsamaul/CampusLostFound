package com.campus.lostfound.ui.detail

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.campus.lostfound.data.model.ChatThread
import com.campus.lostfound.data.model.Item
import com.campus.lostfound.data.repository.AuthRepository
import com.campus.lostfound.data.repository.ChatRepository
import com.campus.lostfound.data.repository.ItemRepository
import com.campus.lostfound.util.Event
import com.campus.lostfound.util.UiState
import kotlinx.coroutines.launch

class ItemDetailViewModel(
    private val itemRepo: ItemRepository = ItemRepository(),
    private val chatRepo: ChatRepository = ChatRepository(),
    private val authRepo: AuthRepository = AuthRepository()
) : ViewModel() {

    private val _item = MutableLiveData<UiState<Item>>(UiState.Idle)
    val item: LiveData<UiState<Item>> = _item

    private val _matches = MutableLiveData<List<Pair<Item, Double>>>(emptyList())
    val matches: LiveData<List<Pair<Item, Double>>> = _matches

    private val _actionResult = MutableLiveData<Event<Result<String>>>()
    val actionResult: LiveData<Event<Result<String>>> = _actionResult

    private val _openChatEvent = MutableLiveData<Event<ChatThread>>()
    val openChatEvent: LiveData<Event<ChatThread>> = _openChatEvent

    val currentUserUid: String? get() = authRepo.currentUser?.uid

    fun loadItem(itemId: String) {
        _item.value = UiState.Loading
        viewModelScope.launch {
            val result = itemRepo.getItem(itemId)
            _item.value = result.fold(
                onSuccess = { UiState.Success(it) },
                onFailure = { UiState.Error(it.message ?: "Failed to load item") }
            )
            result.getOrNull()?.let { loadMatches(it) }
        }
    }

    private fun loadMatches(item: Item) {
        viewModelScope.launch {
            val result = itemRepo.findSimilarItems(item)
            _matches.value = result.getOrNull() ?: emptyList()
        }
    }

    fun markResolved(itemId: String) {
        viewModelScope.launch {
            val result = itemRepo.markResolved(itemId)
            _actionResult.value = Event(result.map { "Marked as resolved" })
            if (result.isSuccess) loadItem(itemId)
        }
    }

    fun deleteItem(itemId: String) {
        viewModelScope.launch {
            val result = itemRepo.deleteItem(itemId)
            _actionResult.value = Event(result.map { "Post deleted" })
        }
    }

    fun startChatWithOwner(item: Item) {
        val me = authRepo.currentUser ?: run {
            _actionResult.value = Event(Result.failure(Exception("You must be logged in to chat")))
            return
        }
        if (me.uid == item.ownerUid) {
            _actionResult.value = Event(Result.failure(Exception("This is your own post")))
            return
        }
        viewModelScope.launch {
            val profileResult = authRepo.getUserProfile(me.uid)
            val myName = profileResult.getOrNull()?.name ?: (me.email ?: "Student")
            val myPhoto = profileResult.getOrNull()?.photoUrl ?: ""

            val result = chatRepo.getOrCreateThread(
                myUid = me.uid, myName = myName, myPhoto = myPhoto,
                otherUid = item.ownerUid, otherName = item.ownerName, otherPhoto = item.ownerPhotoUrl,
                itemId = item.id, itemTitle = item.title
            )
            result.getOrNull()?.let { _openChatEvent.value = Event(it) }
            result.exceptionOrNull()?.let {
                _actionResult.value = Event(Result.failure(it))
            }
        }
    }
}
