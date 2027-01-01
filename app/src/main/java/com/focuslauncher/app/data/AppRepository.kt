package com.focuslauncher.app.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.AdaptiveIconDrawable
import android.os.Build
import android.util.LruCache
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Loads installed launchable apps once off the main thread, listens for package install/remove
 * broadcasts, and decodes/caches both standard and Android 13+ monochrome icons at display size.
 */
class AppRepository(context: Context) {

    private val appContext = context.applicationContext
    private val pm: PackageManager = appContext.packageManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // Exact display size for 70% icon inside 42-56dp badges (approx 76-96px on POCO C55)
    private val iconSizePx: Int = (40f * appContext.resources.displayMetrics.density)
        .toInt()
        .coerceIn(64, 112)

    private val iconCache = LruCache<String, CachedAppIcon>(220)

    private val _installedApps = MutableStateFlow<List<AppInfo>>(emptyList())
    val installedApps: StateFlow<List<AppInfo>> = _installedApps.asStateFlow()

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val pkg = intent?.data?.schemeSpecificPart
            if (pkg != null) {
                iconCache.remove(pkg)
            }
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
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == selfPackage) return@mapNotNull null
                val label = info.loadLabel(pm).toString().trim()
                if (label.isEmpty()) return@mapNotNull null
                val isSystem = (info.activityInfo.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                AppInfo(
                    packageName = pkg,
                    label = label,
                    isSystemApp = isSystem
                )
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
            .toList()
    }

    fun getCachedIcon(packageName: String): CachedAppIcon? = iconCache.get(packageName)

    suspend fun loadIcon(packageName: String): CachedAppIcon? {
        iconCache.get(packageName)?.let { return it }
        return withContext(Dispatchers.IO) {
            runCatching {
                val drawable = pm.getApplicationIcon(packageName)
                val fullBitmap = drawable.toBitmap(width = iconSizePx, height = iconSizePx).asImageBitmap()
                val monoBitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    drawable is AdaptiveIconDrawable
                ) {
                    drawable.monochrome?.let { mono ->
                        mono.toBitmap(width = iconSizePx, height = iconSizePx).asImageBitmap()
                    }
                } else {
                    null
                }
                val entry = CachedAppIcon(fullColor = fullBitmap, monochrome = monoBitmap)
                iconCache.put(packageName, entry)
                entry
            }.getOrNull()
        }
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
}
