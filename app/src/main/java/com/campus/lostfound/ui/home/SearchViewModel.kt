package com.campus.lostfound.ui.home

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.campus.lostfound.data.model.Item
import com.campus.lostfound.data.repository.ItemRepository
import com.campus.lostfound.util.UiState
import kotlinx.coroutines.launch

class SearchViewModel(
    private val repo: ItemRepository = ItemRepository()
) : ViewModel() {

    private val _results = MutableLiveData<UiState<List<Item>>>(UiState.Idle)
    val results: LiveData<UiState<List<Item>>> = _results

    private var currentQuery: String = ""
    private var currentType: String? = null

    fun setType(type: String?) {
        currentType = type
        search()
    }

    fun setQuery(query: String) {
        currentQuery = query
        search()
    }

    fun search() {
        _results.value = UiState.Loading
        viewModelScope.launch {
            val result = repo.searchItems(query = currentQuery, type = currentType)
            _results.value = result.fold(
                onSuccess = { UiState.Success(it) },
                onFailure = { UiState.Error(it.message ?: "Search failed") }
            )
        }
    }
}
