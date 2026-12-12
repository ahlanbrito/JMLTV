package com.focuslauncher.tv.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.focuslauncher.tv.databinding.ItemAppBinding
import com.focuslauncher.tv.model.AppEntry

class AppsAdapter(
    private val onClick: (AppEntry) -> Unit,
    private val onLongClick: (AppEntry) -> Unit,
    private val onFocused: (AppEntry) -> Unit
) : ListAdapter<AppEntry, AppsAdapter.AppViewHolder>(AppDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AppViewHolder {
        val binding = ItemAppBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return AppViewHolder(binding)
    }

    override fun onBindViewHolder(holder: AppViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class AppViewHolder(private val binding: ItemAppBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: AppEntry) {
            binding.appLabel.text = item.label
            binding.appIcon.setImageDrawable(item.icon ?: item.banner)
            binding.favoriteBadge.visibility = if (item.isFavorite) View.VISIBLE else View.GONE

            binding.root.setOnClickListener { onClick(item) }
            binding.root.setOnLongClickListener {
                onLongClick(item)
                true
            }
            binding.root.onFocusChangeListener = View.OnFocusChangeListener { v, hasFocus ->
                val scale = if (hasFocus) 1.18f else 1.0f
                val elevation = if (hasFocus) 18f else 0f
                v.animate()
                    .scaleX(scale)
                    .scaleY(scale)
                    .translationZ(elevation)
                    .setDuration(160)
                    .setInterpolator(DecelerateInterpolator())
                    .start()
                v.isSelected = hasFocus
                if (hasFocus) {
                    onFocused(item)
                }
            }
        }
    }
}
