package com.focuslauncher.app.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.focuslauncher.app.ui.components.VectorAppIcons
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Loads installed launchable apps off the main thread, pre-warms vector icon glyphs on IO,
 * listens for package install/remove broadcasts, captures ApplicationInfo.category for vector
 * icon matching, and resolves smart default favourites (Phone, Messages, Camera, Notes).
 */
class AppRepository(context: Context) {

    private val appContext = context.applicationContext
    private val pm: PackageManager = appContext.packageManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _installedApps = MutableStateFlow<List<AppInfo>>(emptyList())
    val installedApps: StateFlow<List<AppInfo>> = _installedApps.asStateFlow()

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            refreshApps()
        }
    }

    init {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(
            appContext,
            packageReceiver,
            filter,
            ContextCompat.RECEIVER_EXPORTED
        )
        refreshApps()
    }

    fun refreshApps() {
        scope.launch {
            val apps = queryLaunchableApps()
            // Pre-warm lazy vector glyphs on Dispatchers.IO so scrolling never builds ImageVectors
            apps.forEach { app ->
                VectorAppIcons.resolve(app.packageName, app.label, app.category)
            }
            _installedApps.value = apps
        }
    }

    private fun queryLaunchableApps(): List<AppInfo> {
        val launcherIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(
                launcherIntent,
                PackageManager.ResolveInfoFlags.of(0L)
            )
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(launcherIntent, 0)
        }

        val selfPackage = appContext.packageName
        return resolveInfos
            .asSequence()
            .mapNotNull { info ->
                val activityInfo = info.activityInfo ?: return@mapNotNull null
                val pkg = activityInfo.packageName ?: return@mapNotNull null
                if (pkg == selfPackage) return@mapNotNull null
                val label = info.loadLabel(pm).toString().trim()
                if (label.isEmpty()) return@mapNotNull null
                val appInfo = activityInfo.applicationInfo
                val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                val category = appInfo.category
                AppInfo(
                    packageName = pkg,
                    label = label,
                    isSystemApp = isSystem,
                    category = category
                )
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
            .toList()
    }

    fun getAppLabel(packageName: String): String {
        _installedApps.value.firstOrNull { it.packageName == packageName }?.let { return it.label }
        return runCatching {
            val ai = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getApplicationInfo(packageName, 0)
            }
            pm.getApplicationLabel(ai).toString()
        }.getOrDefault(packageName)
    }

    fun launchApp(packageName: String): Boolean {
        val intent = pm.getLaunchIntentForPackage(packageName) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            appContext.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun unregister() {
        runCatching { appContext.unregisterReceiver(packageReceiver) }.getOrNull()
    }

    companion object {
        /**
         * Resolves default favourites in mockup order: Phone, Messages, Camera, Notes
         * (with sensible utility fallbacks if one is missing — never alphabetical).
         */
        fun resolveDefaultFavorites(apps: List<AppInfo>): List<AppInfo> {
            if (apps.isEmpty()) return emptyList()
            val picked = mutableListOf<AppInfo>()
            val used = mutableSetOf<String>()

            fun pickFirst(predicate: (AppInfo) -> Boolean) {
                val match = apps.firstOrNull { it.packageName !in used && predicate(it) }
                if (match != null) {
                    picked.add(match)
                    used.add(match.packageName)
                }
            }

            // 1. Phone / Dialer
            pickFirst { app ->
                val p = app.packageName.lowercase()
                val l = app.label.lowercase()
                p.contains("dialer") || p == "com.android.contacts" && l == "phone" ||
                    l == "phone" || l == "calls"
            }

            // 2. Messages / SMS
            pickFirst { app ->
                val p = app.packageName.lowercase()
                val l = app.label.lowercase()
                p.contains("messaging") || p.contains("mms") ||
                    l == "messages" || l == "messaging" || l == "sms"
            }

            // 3. Camera
            pickFirst { app ->
                val p = app.packageName.lowercase()
                val l = app.label.lowercase()
                p.contains("camera") || l == "camera"
            }

            // 4. Notes (or Keep / MIUI Notes)
            pickFirst { app ->
                val p = app.packageName.lowercase()
                val l = app.label.lowercase()
                p.contains("notes") || p.contains("keep") ||
                    l.contains("notes") || l == "keep" || l == "notepad"
            }

            // Fallbacks if any of the 4 aren't installed on this device
            val fallbackMatchers: List<(AppInfo) -> Boolean> = listOf(
                { it.label.lowercase().contains("clock") || it.packageName.lowercase().contains("deskclock") },
                { it.label.lowercase().contains("chrome") || it.label.lowercase().contains("browser") || it.packageName.lowercase().contains("brave") },
                { it.label.lowercase().contains("calc") },
                { it.label.lowercase().contains("files") || it.packageName.lowercase().contains("filemanager") }
            )
            for (matcher in fallbackMatchers) {
                if (picked.size >= 4) break
                pickFirst(matcher)
            }

            return picked.take(4)
        }
    }
}
