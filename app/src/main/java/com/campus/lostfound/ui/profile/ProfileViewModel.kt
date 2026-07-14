package com.campus.lostfound.ui.profile

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.campus.lostfound.data.model.Item
import com.campus.lostfound.data.model.User
import com.campus.lostfound.data.repository.AuthRepository
import com.campus.lostfound.data.repository.ItemRepository
import kotlinx.coroutines.launch

class ProfileViewModel(
    private val authRepo: AuthRepository = AuthRepository(),
    private val itemRepo: ItemRepository = ItemRepository()
) : ViewModel() {

    private val _profile = MutableLiveData<User?>()
    val profile: LiveData<User?> = _profile

    private val _myPosts = MutableLiveData<List<Item>>(emptyList())
    val myPosts: LiveData<List<Item>> = _myPosts

    fun load() {
        val uid = authRepo.currentUser?.uid ?: return
        viewModelScope.launch {
            _profile.value = authRepo.getUserProfile(uid).getOrNull()
            _myPosts.value = itemRepo.getItemsByOwner(uid).getOrNull() ?: emptyList()
        }
    }

    fun logout() {
        authRepo.logout()
    }
}
