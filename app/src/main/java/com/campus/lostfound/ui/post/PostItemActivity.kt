package com.campus.lostfound.ui.post

import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.campus.lostfound.data.model.ItemType
import com.campus.lostfound.databinding.ActivityPostItemBinding
import com.campus.lostfound.adapter.ImagePickerAdapter
import com.campus.lostfound.util.UiState

class PostItemActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPostItemBinding
    private val viewModel: PostItemViewModel by viewModels()
    private lateinit var imageAdapter: ImagePickerAdapter
    private val selectedImages = mutableListOf<Uri>()

    private val pickImages = registerForActivityResult(
        ActivityResultContracts.GetMultipleContents()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            val remainingSlots = 5 - selectedImages.size
            selectedImages.addAll(uris.take(remainingSlots))
            imageAdapter.submitImages(selectedImages)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPostItemBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        imageAdapter = ImagePickerAdapter(
            onAddClick = { pickImages.launch("image/*") },
            onRemoveClick = { uri ->
                selectedImages.remove(uri)
                imageAdapter.submitImages(selectedImages)
            }
        )
        binding.rvImages.layoutManager =
            LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        binding.rvImages.adapter = imageAdapter

        binding.btnSubmit.setOnClickListener { submit() }

        viewModel.submitState.observe(this) { state ->
            when (state) {
                is UiState.Loading -> {
                    binding.progressBar.visibility = View.VISIBLE
                    binding.btnSubmit.isEnabled = false
                }
                is UiState.Success -> {
                    binding.progressBar.visibility = View.GONE
                    Toast.makeText(this, "Item posted successfully", Toast.LENGTH_SHORT).show()
                    finish()
                }
                is UiState.Error -> {
                    binding.progressBar.visibility = View.GONE
                    binding.btnSubmit.isEnabled = true
                    Toast.makeText(this, state.message, Toast.LENGTH_LONG).show()
                }
                else -> Unit
            }
        }
    }

    private fun submit() {
        val type = if (binding.btnTypeFound.isChecked) ItemType.FOUND.name else ItemType.LOST.name
        viewModel.submitItem(
            type = type,
            title = binding.etTitle.text.toString(),
            description = binding.etDescription.text.toString(),
            category = binding.etCategory.text.toString(),
            color = binding.etColor.text.toString(),
            building = binding.etBuilding.text.toString(),
            contactInfo = binding.etContact.text.toString(),
            imageUris = selectedImages
        )
    }
}
