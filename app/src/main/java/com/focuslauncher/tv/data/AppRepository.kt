package com.focuslauncher.tv.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import com.focuslauncher.tv.model.AppEntry

class AppRepository(private val context: Context) {

    private val pm: PackageManager = context.packageManager

    fun loadApps(includeNonTv: Boolean, favorites: Set<String>): List<AppEntry> {
        val tvApps = queryApps(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER),
            isTv = true
        )
        val mobileApps = if (includeNonTv) {
            queryApps(
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),
                isTv = false
            )
        } else {
            emptyList()
        }

        // Merge by package (not component) to avoid duplicates like TvActivity + MainActivity.
        // Prefer TV/leanback entry for the same package.
        val byPackage = linkedMapOf<String, AppEntry>()
        for (app in tvApps + mobileApps) {
            val existing = byPackage[app.packageName]
            if (existing == null || (app.isTvApp && !existing.isTvApp)) {
                byPackage[app.packageName] = app
            }
        }

        val self = context.packageName
        return byPackage.values
            .filter { it.packageName != self }
            .filter { !isSystemApp(it.packageName) }
            .map { it.copy(isFavorite = favorites.contains(it.packageName)) }
            .sortedWith(
                compareBy<AppEntry> { appOrder(it.packageName) }
                    .thenByDescending { it.isFavorite }
                    .thenBy { it.label.lowercase() }
            )
    }

    private fun appOrder(packageName: String): Int {
        return when (packageName) {
            "com.wbd.stream" -> 0
            "com.netflix.ninja" -> 1
            "com.spotify.tv.android" -> 2
            "com.google.android.youtube.tv" -> 3
            "com.android.vending" -> 4
            else -> 5
        }
    }

    private fun isSystemApp(packageName: String): Boolean {
        return try {
            val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getApplicationInfo(packageName, 0)
            }
            val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val isUpdatedSystem = (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
            // Hide pure system apps. Keep user apps and updated system apps.
            isSystem && !isUpdatedSystem
        } catch (_: Exception) {
            false
        }
    }

    private fun queryApps(intent: Intent, isTv: Boolean): List<AppEntry> {
        val activities = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }

        return activities.mapNotNull { ri ->
            val activityInfo = ri.activityInfo ?: return@mapNotNull null
            val component = ComponentName(activityInfo.packageName, activityInfo.name)
            val label = ri.loadLabel(pm)?.toString()?.trim().orEmpty().ifEmpty { activityInfo.packageName }
            val icon = try { ri.loadIcon(pm) } catch (_: Exception) { null }
            val banner = try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
                    ri.activityInfo.loadBanner(pm) ?: ri.activityInfo.applicationInfo?.loadBanner(pm)
                } else null
            } catch (_: Exception) { null }
            AppEntry(
                label = label,
                packageName = activityInfo.packageName,
                componentName = component,
                icon = icon,
                banner = banner,
                isTvApp = isTv
            )
        }
    }

    fun resolveLaunchIntent(entry: AppEntry): Intent? {
        val leanback = pm.getLeanbackLaunchIntentForPackage(entry.packageName)
        if (leanback != null) return leanback
        val launch = pm.getLaunchIntentForPackage(entry.packageName)
        if (launch != null) return launch
        return Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            component = entry.componentName
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
        }
    }
}