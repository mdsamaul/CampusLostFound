package com.campus.lostfound.ui.home

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.campus.lostfound.data.model.Item
import com.campus.lostfound.data.repository.ItemRepository
import com.campus.lostfound.util.UiState
import kotlinx.coroutines.launch

class HomeViewModel(
    private val repo: ItemRepository = ItemRepository()
) : ViewModel() {

    private val _items = MutableLiveData<UiState<List<Item>>>(UiState.Idle)
    val items: LiveData<UiState<List<Item>>> = _items

    fun loadRecentItems() {
        _items.value = UiState.Loading
        viewModelScope.launch {
            val result = repo.getRecentItems()
            _items.value = result.fold(
                onSuccess = { UiState.Success(it) },
                onFailure = { UiState.Error(it.message ?: "Failed to load items") }
            )
        }
    }
}
