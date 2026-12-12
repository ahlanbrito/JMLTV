package com.focuslauncher.tv

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.focuslauncher.tv.data.AppRepository
import com.focuslauncher.tv.data.FavoritesStore
import com.focuslauncher.tv.databinding.ActivityMainBinding
import com.focuslauncher.tv.model.AppEntry
import com.focuslauncher.tv.ui.AppsAdapter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var repository: AppRepository
    private lateinit var favoritesStore: FavoritesStore
    private lateinit var adapter: AppsAdapter

    private var allApps: List<AppEntry> = emptyList()
    private var filteredApps: List<AppEntry> = emptyList()
    private var selectedApp: AppEntry? = null
    private var query: String = ""

    // Keep only two bitmaps in memory for crossfade.
    private val backgrounds = intArrayOf(
        R.drawable.bg_anime_1,
        R.drawable.bg_anime_2,
        R.drawable.bg_anime_3,
        R.drawable.bg_anime_4
    )
    private var bgIndex = 0
    private var showingA = true
    private val bgRunnable = object : Runnable {
        override fun run() {
            if (isFinishing || isDestroyed) return
            bgIndex = (bgIndex + 1) % backgrounds.size
            crossfadeBackground(backgrounds[bgIndex])
            binding.bgImageA.postDelayed(this, 10000L)
        }
    }

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            loadApps()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        repository = AppRepository(this)
        favoritesStore = FavoritesStore(this)

        adapter = AppsAdapter(
            onClick = { launchApp(it) },
            onLongClick = { showAppOptions(it) },
            onFocused = { onAppFocused(it) }
        )

        binding.appsRow.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        binding.appsRow.adapter = adapter
        binding.appsRow.setHasFixedSize(true)
        binding.appsRow.itemAnimator = null

        setupActions()
        refreshClock()
        startBackgroundRotation()
    }

    override fun onResume() {
        super.onResume()
        refreshClock()
        loadApps()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        registerReceiver(packageReceiver, filter)
    }

    override fun onPause() {
        super.onPause()
        try { unregisterReceiver(packageReceiver) } catch (_: Exception) {}
    }

    override fun onDestroy() {
        binding.bgImageA.removeCallbacks(bgRunnable)
        binding.clockText.removeCallbacks(clockRunnable)
        super.onDestroy()
    }

    @Deprecated("Launcher should not close on back")
    override fun onBackPressed() {
        if (binding.searchInput.visibility == View.VISIBLE) {
            binding.searchInput.text?.clear()
            binding.searchInput.visibility = View.GONE
            query = ""
            applyFilter()
            return
        }
        // Intentionally do nothing on HOME launcher.
    }

    private fun setupActions() {
        binding.searchButton.setOnClickListener { toggleSearch() }
        binding.settingsButton.setOnClickListener { openSystemSettings() }
        binding.profileButton.setOnClickListener { openSystemSettings() }
        binding.networkButton.setOnClickListener { openNetworkSettings() }
        binding.inputsButton.setOnClickListener { openInputs() }


        binding.searchInput.addTextChangedListener(SimpleTextWatcher { text ->
            query = text.trim()
            applyFilter()
        })
        binding.searchInput.setOnEditorActionListener { _, _, _ ->
            query = binding.searchInput.text?.toString().orEmpty().trim()
            applyFilter()
            true
        }
    }

    private fun loadApps() {
        lifecycleScope.launch {
            val favorites = favoritesStore.getFavorites()
            val apps = withContext(Dispatchers.IO) {
                // Show all apps (TV and installed) in one list.
                repository.loadApps(includeNonTv = true, favorites = favorites)
            }
            allApps = apps
            applyFilter()
        }
    }

    private fun applyFilter() {
        val filtered = if (query.isBlank()) {
            allApps
        } else {
            val q = query.lowercase()
            allApps.filter { it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q) }
        }

        val favorites = filtered.filter { it.isFavorite }
        val others = filtered.filter { !it.isFavorite }
        filteredApps = favorites + others

        adapter.submitList(filteredApps) {
            if (selectedApp == null || filteredApps.none { it.key == selectedApp?.key }) {
                selectedApp = filteredApps.firstOrNull()
            }
            updateHero(selectedApp)
        }

        binding.emptyState.visibility = if (filteredApps.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun onAppFocused(app: AppEntry) {
        selectedApp = app
        updateHero(app)
        val index = filteredApps.indexOfFirst { it.key == app.key }
        if (index >= 0) binding.appsRow.smoothScrollToPosition(index)
    }

    private fun updateHero(app: AppEntry?) {
        if (app == null) {
            binding.heroTitle.text = getString(R.string.no_apps)
            binding.heroMeta.text = ""
            return
        }
        binding.heroTitle.text = app.label
        val type = if (app.isTvApp) getString(R.string.tv_app) else getString(R.string.app)
        binding.heroMeta.text = getString(R.string.hero_meta_format, type, app.packageName)
    }

    private fun launchApp(entry: AppEntry) {
        val intent = repository.resolveLaunchIntent(entry)
        if (intent == null) {
            Toast.makeText(this, getString(R.string.cannot_open_app), Toast.LENGTH_SHORT).show()
            return
        }
        try { startActivity(intent) } catch (_: Exception) {
            Toast.makeText(this, getString(R.string.cannot_open_app), Toast.LENGTH_SHORT).show()
        }
    }

    private fun showAppOptions(entry: AppEntry) {
        val favLabel = if (entry.isFavorite) getString(R.string.remove_favorite) else getString(R.string.add_favorite)
        val options = arrayOf(favLabel, getString(R.string.app_info), getString(R.string.uninstall))
        AlertDialog.Builder(this, R.style.ThemeOverlay_FocusLauncher_Dialog)
            .setTitle(entry.label)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> { favoritesStore.toggle(entry.packageName); loadApps() }
                    1 -> openAppInfo(entry)
                    2 -> uninstallApp(entry)
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun openAppInfo(entry: AppEntry) {
        try {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", entry.packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        } catch (_: Exception) {
            Toast.makeText(this, getString(R.string.cannot_open_settings), Toast.LENGTH_SHORT).show()
        }
    }

    private fun uninstallApp(entry: AppEntry) {
        try {
            startActivity(Intent(Intent.ACTION_DELETE).apply { data = Uri.fromParts("package", entry.packageName, null) })
        } catch (_: Exception) {
            Toast.makeText(this, getString(R.string.cannot_uninstall), Toast.LENGTH_SHORT).show()
        }
    }

    private fun openSystemSettings() {
        try { startActivity(Intent(Settings.ACTION_SETTINGS)) } catch (_: Exception) {
            Toast.makeText(this, getString(R.string.cannot_open_settings), Toast.LENGTH_SHORT).show()
        }
    }

    private fun openNetworkSettings() {
        val intents = listOf(
            Intent(Settings.ACTION_WIFI_SETTINGS),
            Intent(Settings.ACTION_WIRELESS_SETTINGS),
            Intent(Settings.ACTION_SETTINGS)
        )
        for (intent in intents) {
            try { startActivity(intent); return } catch (_: Exception) {}
        }
        Toast.makeText(this, getString(R.string.cannot_open_settings), Toast.LENGTH_SHORT).show()
    }

    private fun openInputs() {
        // Open TV inputs/HDMI settings, then fall back.
        val intents = listOf(
            Intent("android.settings.HDMI_SETTINGS"),
            Intent("com.android.tv.settings.action.INPUTS"),
            Intent(Settings.ACTION_DISPLAY_SETTINGS),
            Intent(Settings.ACTION_SETTINGS)
        )
        for (intent in intents) {
            try { startActivity(intent); return } catch (_: Exception) {}
        }
        Toast.makeText(this, getString(R.string.cannot_open_settings), Toast.LENGTH_SHORT).show()
    }

    private fun toggleSearch() {
        val showing = binding.searchInput.visibility == View.VISIBLE
        if (showing) {
            binding.searchInput.text?.clear()
            binding.searchInput.visibility = View.GONE
            query = ""
            applyFilter()
        } else {
            binding.searchInput.visibility = View.VISIBLE
            binding.searchInput.requestFocus()
        }
    }

    private val clockRunnable = object : Runnable {
        override fun run() {
            if (isFinishing || isDestroyed) return
            val now = Date()
            binding.clockText.text = DateFormat.getTimeInstance(DateFormat.SHORT).format(now)
            binding.clockText.postDelayed(this, 30_000L)
        }
    }

    private fun refreshClock() {
        binding.clockText.removeCallbacks(clockRunnable)
        clockRunnable.run()
    }

    private fun startBackgroundRotation() {
        bgIndex = 0
        showingA = true
        val first = decodeBg(backgrounds[0])
        binding.bgImageA.setImageBitmap(first)
        binding.bgImageA.alpha = 1f
        binding.bgImageB.alpha = 0f
        binding.bgImageA.removeCallbacks(bgRunnable)
        binding.bgImageA.postDelayed(bgRunnable, 10000L)
    }

    private fun crossfadeBackground(resId: Int) {
        val show = if (showingA) binding.bgImageB else binding.bgImageA
        val hide = if (showingA) binding.bgImageA else binding.bgImageB
        lifecycleScope.launch {
            val bmp = withContext(Dispatchers.IO) { decodeBg(resId) }
            if (isFinishing || isDestroyed || bmp == null) return@launch
            show.setImageBitmap(bmp)
            show.animate().cancel()
            hide.animate().cancel()
            show.alpha = 0f
            show.visibility = View.VISIBLE
            show.animate().alpha(1f).setDuration(1200).setInterpolator(android.view.animation.AccelerateDecelerateInterpolator()).start()
            hide.animate().alpha(0f).setDuration(1200).setInterpolator(android.view.animation.AccelerateDecelerateInterpolator()).withEndAction {
                if (!isFinishing && !isDestroyed) hide.setImageDrawable(null)
            }.start()
            showingA = !showingA
        }
    }

    private fun decodeBg(resId: Int): android.graphics.Bitmap? {
        return try {
            val opts = BitmapFactory.Options().apply {
                inPreferredConfig = android.graphics.Bitmap.Config.RGB_565 // lower RAM use
                inSampleSize = 1
            }
            BitmapFactory.decodeResource(resources, resId, opts)
        } catch (_: Exception) {
            null
        }
    }
}

class SimpleTextWatcher(private val onChanged: (String) -> Unit) : android.text.TextWatcher {
    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
    override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { onChanged(s?.toString().orEmpty()) }
    override fun afterTextChanged(s: android.text.Editable?) {}
}
