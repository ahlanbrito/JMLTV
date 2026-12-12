package com.focuslauncher.tv.ui

import androidx.recyclerview.widget.DiffUtil
import com.focuslauncher.tv.model.AppEntry

class AppDiffCallback : DiffUtil.ItemCallback<AppEntry>() {
    override fun areItemsTheSame(oldItem: AppEntry, newItem: AppEntry): Boolean {
        return oldItem.key == newItem.key
    }

    override fun areContentsTheSame(oldItem: AppEntry, newItem: AppEntry): Boolean {
        return oldItem.label == newItem.label &&
            oldItem.isFavorite == newItem.isFavorite &&
            oldItem.isTvApp == newItem.isTvApp &&
            oldItem.packageName == newItem.packageName
    }
}
