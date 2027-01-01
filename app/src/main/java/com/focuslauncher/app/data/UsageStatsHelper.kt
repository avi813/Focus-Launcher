package com.focuslauncher.app.data

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import android.os.Process
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Computes accurate per-app daily usage, 7-day screen time summaries, and
 * closed-vs-minimized lifecycle detection using UsageEvents.
 */
class UsageStatsHelper(context: Context) {

    private val appContext = context.applicationContext
    private val usageStatsManager =
        appContext.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager

    fun hasUsageAccess(): Boolean {
        val appOps = appContext.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
            ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                appContext.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                appContext.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun getTodayForegroundMillisForPackage(packageName: String): Long {
        if (!hasUsageAccess() || usageStatsManager == null) return 0L
        val startOfDay = startOfDayMillis(0)
        val now = System.currentTimeMillis()
        val totals = computeForegroundDurations(startOfDay, now)
        return totals[packageName] ?: 0L
    }

    /**
     * Returns true if [packageName] had an ACTIVITY_DESTROYED event after leaving the foreground
     * (e.g. user pressed Back to exit the app or swiped it closed from the App Switcher),
     * and false if it was merely minimized or kept alive in the App Switcher.
     */
    fun wasPackageClosedSince(packageName: String, leftForegroundAtMillis: Long): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        if (!hasUsageAccess()) return false
        val manager = usageStatsManager ?: return false

        val now = System.currentTimeMillis()
        val queryStart = (leftForegroundAtMillis - 1_500L).coerceAtLeast(0L)
        val events = runCatching { manager.queryEvents(queryStart, now) }.getOrNull()
            ?: return false

        var closedAfterLastSession = false
        val event = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.packageName != packageName) continue

            val type = event.eventType
            val isResumed = type == UsageEvents.Event.ACTIVITY_RESUMED ||
                @Suppress("DEPRECATION")
                (type == UsageEvents.Event.MOVE_TO_FOREGROUND)

            if (isResumed && event.timeStamp <= leftForegroundAtMillis + 250L) {
                // Sub-activity destroyed while user was still inside the app before minimizing
                closedAfterLastSession = false
            } else if (type == EVENT_ACTIVITY_DESTROYED) {
                closedAfterLastSession = true
            }
        }
        return closedAfterLastSession
    }

    suspend fun buildScreenTimeReport(labelResolver: (String) -> String): ScreenTimeReport =
        withContext(Dispatchers.IO) {
            if (!hasUsageAccess() || usageStatsManager == null) {
                return@withContext ScreenTimeReport(hasPermission = false)
            }
            val now = System.currentTimeMillis()
            val todayStart = startOfDayMillis(0)
            val todayMap = computeForegroundDurations(todayStart, now)
                .filterKeys { it != appContext.packageName }

            val todayTotal = todayMap.values.sum()
            val topApps = todayMap.entries
                .filter { it.value >= 60_000L }
                .sortedByDescending { it.value }
                .take(10)
                .map { (pkg, ms) ->
                    AppUsageSummary(
                        packageName = pkg,
                        label = labelResolver(pkg),
                        foregroundMillis = ms
                    )
                }

            val dayFormat = SimpleDateFormat("EEE", Locale.getDefault())
            val last7 = (6 downTo 0).map { daysAgo ->
                val dayStart = startOfDayMillis(daysAgo)
                val dayEnd = if (daysAgo == 0) now else startOfDayMillis(daysAgo - 1)
                val dayTotals = computeForegroundDurations(dayStart, dayEnd)
                    .filterKeys { it != appContext.packageName }
                val cal = Calendar.getInstance().apply { timeInMillis = dayStart }
                DailyUsagePoint(
                    dayLabel = dayFormat.format(cal.time),
                    totalMillis = dayTotals.values.sum()
                )
            }

            ScreenTimeReport(
                hasPermission = true,
                todayTotalMillis = todayTotal,
                topAppsToday = topApps,
                last7Days = last7
            )
        }

    private fun computeForegroundDurations(startMillis: Long, endMillis: Long): Map<String, Long> {
        val manager = usageStatsManager ?: return emptyMap()
        val events = runCatching { manager.queryEvents(startMillis, endMillis) }.getOrNull()
            ?: return emptyMap()

        val totals = mutableMapOf<String, Long>()
        val activeStarts = mutableMapOf<String, Long>()
        val event = UsageEvents.Event()

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val pkg = event.packageName ?: continue
            val isResumed = event.eventType == UsageEvents.Event.ACTIVITY_RESUMED ||
                @Suppress("DEPRECATION")
                (event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND)
            val isPaused = event.eventType == UsageEvents.Event.ACTIVITY_PAUSED ||
                @Suppress("DEPRECATION")
                (event.eventType == UsageEvents.Event.MOVE_TO_BACKGROUND)

            if (isResumed) {
                activeStarts[pkg] = event.timeStamp
            } else if (isPaused) {
                val start = activeStarts.remove(pkg)
                if (start != null && event.timeStamp > start) {
                    val delta = (event.timeStamp - start).coerceAtMost(4L * 60L * 60L * 1000L)
                    totals[pkg] = (totals[pkg] ?: 0L) + delta
                }
            }
        }

        // Account for any app still in foreground at endMillis
        activeStarts.forEach { (pkg, start) ->
            if (endMillis > start) {
                val delta = (endMillis - start).coerceAtMost(4L * 60L * 60L * 1000L)
                totals[pkg] = (totals[pkg] ?: 0L) + delta
            }
        }

        return totals
    }

    private fun startOfDayMillis(daysAgo: Int): Long {
        return Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -daysAgo)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    companion object {
        // AOSP UsageEvents.Event.ACTIVITY_DESTROYED (hidden in public SDK stubs, emitted on API 29+)
        private const val EVENT_ACTIVITY_DESTROYED = 24
    }
}
