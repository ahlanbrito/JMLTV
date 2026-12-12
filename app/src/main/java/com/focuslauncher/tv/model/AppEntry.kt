package com.focuslauncher.tv.model

import android.content.ComponentName
import android.graphics.drawable.Drawable

data class AppEntry(
    val label: String,
    val packageName: String,
    val componentName: ComponentName,
    val icon: Drawable?,
    val banner: Drawable?,
    val isTvApp: Boolean,
    var isFavorite: Boolean = false
) {
    val key: String get() = componentName.flattenToString()
}
