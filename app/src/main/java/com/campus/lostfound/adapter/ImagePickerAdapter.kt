package com.campus.lostfound.adapter

import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.campus.lostfound.databinding.ItemAddPhotoTileBinding
import com.campus.lostfound.databinding.ItemImageThumbBinding

private const val TYPE_ADD = 0
private const val TYPE_IMAGE = 1
private const val MAX_IMAGES = 5

class ImagePickerAdapter(
    private val onAddClick: () -> Unit,
    private val onRemoveClick: (Uri) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private val images = mutableListOf<Uri>()

    fun submitImages(newImages: List<Uri>) {
        images.clear()
        images.addAll(newImages)
        notifyDataSetChanged()
    }

    fun getImages(): List<Uri> = images.toList()

    override fun getItemViewType(position: Int): Int {
        return if (position < images.size) TYPE_IMAGE else TYPE_ADD
    }

    override fun getItemCount(): Int = images.size + if (images.size < MAX_IMAGES) 1 else 0

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return if (viewType == TYPE_ADD) {
            val binding = ItemAddPhotoTileBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            AddTileHolder(binding.root)
        } else {
            val binding = ItemImageThumbBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            ImageHolder(binding)
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder is AddTileHolder) {
            holder.itemView.setOnClickListener { onAddClick() }
        } else if (holder is ImageHolder) {
            val uri = images[position]
            Glide.with(holder.binding.ivThumb.context).load(uri).centerCrop().into(holder.binding.ivThumb)
            holder.binding.ivRemove.setOnClickListener { onRemoveClick(uri) }
        }
    }

    class AddTileHolder(view: View) : RecyclerView.ViewHolder(view)
    class ImageHolder(val binding: ItemImageThumbBinding) : RecyclerView.ViewHolder(binding.root)
}
