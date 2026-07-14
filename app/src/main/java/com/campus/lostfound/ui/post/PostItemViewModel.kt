package com.campus.lostfound.ui.post

import android.net.Uri
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.campus.lostfound.data.model.Item
import com.campus.lostfound.data.repository.AuthRepository
import com.campus.lostfound.data.repository.ItemRepository
import com.campus.lostfound.util.UiState
import kotlinx.coroutines.launch

class PostItemViewModel(
    private val itemRepo: ItemRepository = ItemRepository(),
    private val authRepo: AuthRepository = AuthRepository()
) : ViewModel() {

    private val _submitState = MutableLiveData<UiState<Item>>(UiState.Idle)
    val submitState: LiveData<UiState<Item>> = _submitState

    fun submitItem(
        type: String,
        title: String,
        description: String,
        category: String,
        color: String,
        building: String,
        contactInfo: String,
        imageUris: List<Uri>
    ) {
        val user = authRepo.currentUser
        if (user == null) {
            _submitState.value = UiState.Error("You must be logged in to post an item")
            return
        }
        if (title.isBlank() || category.isBlank() || building.isBlank()) {
            _submitState.value = UiState.Error("Please fill in title, category, and building")
            return
        }

        _submitState.value = UiState.Loading
        viewModelScope.launch {
            val imageUrls = if (imageUris.isNotEmpty()) {
                val uploadResult = itemRepo.uploadImages(imageUris, user.uid)
                if (uploadResult.isFailure) {
                    _submitState.value = UiState.Error(
                        uploadResult.exceptionOrNull()?.message ?: "Image upload failed"
                    )
                    return@launch
                }
                uploadResult.getOrNull() ?: emptyList()
            } else emptyList()

            val profileResult = authRepo.getUserProfile(user.uid)
            val ownerName = profileResult.getOrNull()?.name ?: (user.email ?: "Student")

            val item = Item(
                title = title.trim(),
                description = description.trim(),
                category = category.trim(),
                color = color.trim(),
                type = type,
                building = building.trim(),
                contactInfo = contactInfo.trim(),
                imageUrls = imageUrls,
                ownerUid = user.uid,
                ownerName = ownerName,
                ownerPhotoUrl = profileResult.getOrNull()?.photoUrl ?: ""
            )

            val result = itemRepo.createItem(item)
            _submitState.value = result.fold(
                onSuccess = { UiState.Success(it) },
                onFailure = { UiState.Error(it.message ?: "Failed to post item") }
            )
        }
    }
}
