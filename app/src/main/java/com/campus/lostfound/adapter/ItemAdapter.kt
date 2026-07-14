package com.campus.lostfound.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.campus.lostfound.R
import com.campus.lostfound.data.model.Item
import com.campus.lostfound.databinding.ItemCardBinding

class ItemAdapter(
    private val onItemClick: (Item) -> Unit
) : ListAdapter<Item, ItemAdapter.ItemViewHolder>(DiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ItemViewHolder {
        val binding = ItemCardBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ItemViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ItemViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ItemViewHolder(private val binding: ItemCardBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: Item) {
            binding.tvTitle.text = item.title
            binding.tvCategory.text = "${item.category} • ${item.color}"
            binding.tvBuilding.text = "📍 ${item.building}"

            val isLost = item.type == "LOST"
            binding.tvTypeBadge.text = if (isLost) binding.root.context.getString(R.string.lost)
                                        else binding.root.context.getString(R.string.found)
            binding.tvTypeBadge.setBackgroundResource(
                if (isLost) R.drawable.bg_badge_lost else R.drawable.bg_badge_found
            )

            if (item.imageUrls.isNotEmpty()) {
                Glide.with(binding.ivItemImage.context)
                    .load(item.imageUrls.first())
                    .placeholder(R.drawable.ic_placeholder)
                    .centerCrop()
                    .into(binding.ivItemImage)
            } else {
                binding.ivItemImage.setImageResource(R.drawable.ic_placeholder)
            }

            binding.root.setOnClickListener { onItemClick(item) }
        }
    }

    class DiffCallback : DiffUtil.ItemCallback<Item>() {
        override fun areItemsTheSame(oldItem: Item, newItem: Item) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Item, newItem: Item) = oldItem == newItem
    }
}
