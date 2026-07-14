package com.campus.lostfound.ui.detail

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.campus.lostfound.R
import com.campus.lostfound.adapter.ItemAdapter
import com.campus.lostfound.adapter.ImagePagerAdapter
import com.campus.lostfound.data.model.Item
import com.campus.lostfound.databinding.ActivityItemDetailBinding
import com.campus.lostfound.ui.chat.ChatActivity
import com.campus.lostfound.util.UiState

class ItemDetailActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_ITEM_ID = "extra_item_id"
    }

    private lateinit var binding: ActivityItemDetailBinding
    private val viewModel: ItemDetailViewModel by viewModels()
    private var currentItem: Item? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityItemDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val itemId = intent.getStringExtra(EXTRA_ITEM_ID)
        if (itemId.isNullOrBlank()) {
            Toast.makeText(this, "Item not found", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        binding.btnBack.setOnClickListener { finish() }
        binding.rvMatches.layoutManager = LinearLayoutManager(this)

        binding.btnContact.setOnClickListener {
            currentItem?.let { viewModel.startChatWithOwner(it) }
        }

        binding.btnMarkResolved.setOnClickListener {
            currentItem?.let { item ->
                AlertDialog.Builder(this)
                    .setTitle("Mark as Resolved")
                    .setMessage("Confirm this item has been returned to its owner?")
                    .setPositiveButton("Confirm") { _, _ -> viewModel.markResolved(item.id) }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
        }

        binding.btnDelete.setOnClickListener {
            currentItem?.let { item ->
                AlertDialog.Builder(this)
                    .setTitle("Delete Post")
                    .setMessage("This cannot be undone. Delete this post?")
                    .setPositiveButton("Delete") { _, _ ->
                        viewModel.deleteItem(item.id)
                        finish()
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
        }

        viewModel.item.observe(this) { state ->
            when (state) {
                is UiState.Success -> bindItem(state.data)
                is UiState.Error -> {
                    Toast.makeText(this, state.message, Toast.LENGTH_LONG).show()
                    finish()
                }
                else -> Unit
            }
        }

        viewModel.matches.observe(this) { matches ->
            if (matches.isEmpty()) {
                binding.tvMatchesHeader.visibility = View.GONE
                binding.rvMatches.visibility = View.GONE
            } else {
                binding.tvMatchesHeader.visibility = View.VISIBLE
                binding.rvMatches.visibility = View.VISIBLE
                val matchAdapter = ItemAdapter { matchedItem ->
                    val intent = Intent(this, ItemDetailActivity::class.java)
                    intent.putExtra(EXTRA_ITEM_ID, matchedItem.id)
                    startActivity(intent)
                }
                binding.rvMatches.adapter = matchAdapter
                matchAdapter.submitList(matches.map { it.first })
            }
        }

        viewModel.actionResult.observe(this) { event ->
            event.getContentIfNotHandled()?.let { result ->
                val msg = result.getOrNull() ?: result.exceptionOrNull()?.message ?: "Something went wrong"
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
            }
        }

        viewModel.openChatEvent.observe(this) { event ->
            event.getContentIfNotHandled()?.let { thread ->
                val intent = Intent(this, ChatActivity::class.java)
                intent.putExtra(ChatActivity.EXTRA_THREAD_ID, thread.id)
                intent.putExtra(ChatActivity.EXTRA_OTHER_NAME, currentItem?.ownerName)
                startActivity(intent)
            }
        }

        viewModel.loadItem(itemId)
    }

    private fun bindItem(item: Item) {
        currentItem = item
        binding.tvTitle.text = item.title
        binding.tvDescription.text = item.description.ifBlank { "No description provided." }
        binding.tvCategory.text = item.category
        binding.tvColor.text = item.color
        binding.tvBuilding.text = item.building
        binding.tvContact.text = item.contactInfo.ifBlank { "Not provided — use chat" }
        binding.tvPostedBy.text = getString(R.string.posted_by, item.ownerName)

        val isLost = item.type == "LOST"
        binding.tvTypeBadge.text = if (isLost) getString(R.string.lost) else getString(R.string.found)
        binding.tvTypeBadge.setBackgroundResource(
            if (isLost) R.drawable.bg_badge_lost else R.drawable.bg_badge_found
        )

        binding.imagePager.adapter = ImagePagerAdapter(item.imageUrls)
        binding.imagePager.visibility = if (item.imageUrls.isEmpty()) View.GONE else View.VISIBLE

        val isOwner = viewModel.currentUserUid == item.ownerUid
        binding.ownerActionsLayout.visibility = if (isOwner) View.VISIBLE else View.GONE
        binding.btnContact.visibility = if (isOwner) View.GONE else View.VISIBLE

        if (item.status == "RESOLVED") {
            binding.btnContact.visibility = View.GONE
            binding.btnMarkResolved.isEnabled = false
            binding.btnMarkResolved.text = "Resolved ✓"
        }
    }
}
