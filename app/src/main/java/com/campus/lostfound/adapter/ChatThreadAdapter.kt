package com.campus.lostfound.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.campus.lostfound.R
import com.campus.lostfound.data.model.ChatThread
import com.campus.lostfound.databinding.ItemThreadCardBinding

class ChatThreadAdapter(
    private val myUid: String,
    private val onClick: (ChatThread) -> Unit
) : ListAdapter<ChatThread, ChatThreadAdapter.ThreadViewHolder>(DiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ThreadViewHolder {
        val binding = ItemThreadCardBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ThreadViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ThreadViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ThreadViewHolder(private val binding: ItemThreadCardBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(thread: ChatThread) {
            val otherUid = thread.participantUids.firstOrNull { it != myUid } ?: ""
            val otherName = thread.participantNames[otherUid] ?: "Student"
            val otherPhoto = thread.participantPhotos[otherUid] ?: ""

            binding.tvOtherName.text = otherName
            binding.tvItemTitle.text = "Re: ${thread.itemTitle}"
            binding.tvLastMessage.text = thread.lastMessage.ifBlank { "Say hello 👋" }

            if (otherPhoto.isNotBlank()) {
                Glide.with(binding.ivAvatar.context).load(otherPhoto).into(binding.ivAvatar)
            } else {
                binding.ivAvatar.setImageResource(R.drawable.ic_profile)
            }

            val unread = thread.unreadCount[myUid] ?: 0L
            if (unread > 0) {
                binding.tvUnreadBadge.visibility = View.VISIBLE
                binding.tvUnreadBadge.text = if (unread > 9) "9+" else unread.toString()
            } else {
                binding.tvUnreadBadge.visibility = View.GONE
            }

            binding.root.setOnClickListener { onClick(thread) }
        }
    }

    class DiffCallback : DiffUtil.ItemCallback<ChatThread>() {
        override fun areItemsTheSame(oldItem: ChatThread, newItem: ChatThread) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: ChatThread, newItem: ChatThread) = oldItem == newItem
    }
}
