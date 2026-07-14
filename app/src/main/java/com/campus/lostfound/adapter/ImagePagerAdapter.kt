package com.campus.lostfound.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.campus.lostfound.R
import com.campus.lostfound.databinding.ItemImagePageBinding

class ImagePagerAdapter(private val imageUrls: List<String>) :
    RecyclerView.Adapter<ImagePagerAdapter.PageHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PageHolder {
        val binding = ItemImagePageBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return PageHolder(binding)
    }

    override fun onBindViewHolder(holder: PageHolder, position: Int) {
        Glide.with(holder.binding.ivPage.context)
            .load(imageUrls[position])
            .placeholder(R.drawable.ic_placeholder)
            .into(holder.binding.ivPage)
    }

    override fun getItemCount(): Int = imageUrls.size

    class PageHolder(val binding: ItemImagePageBinding) : RecyclerView.ViewHolder(binding.root)
}
