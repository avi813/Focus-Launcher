package com.focuslauncher.app.data

import android.app.ActivityManager
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private val Context.focusDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "focus_launcher_prefs"
)

class FocusRepository(context: Context) {

    private val appContext = context.applicationContext
    private val dataStore = appContext.focusDataStore

    private val isLowRamDevice: Boolean = run {
        val am = appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        am?.isLowRamDevice == true
    }

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val ACCENT_COLOR_ARGB = intPreferencesKey("accent_color_argb")
        val ACCENT_LABEL = stringPreferencesKey("accent_label")
        val SHOW_HIDDEN_APPS = booleanPreferencesKey("show_hidden_apps")
        val FAVORITES_CUSTOMIZED = booleanPreferencesKey("favorites_customized")
        val LITE_MODE = booleanPreferencesKey("lite_mode")
        val LITE_MODE_USER_SET = booleanPreferencesKey("lite_mode_user_set")
        val FAVORITE_PACKAGES = stringPreferencesKey("favorite_packages_ordered")
        val HIDDEN_PACKAGES = stringSetPreferencesKey("hidden_packages")
        val LOCKED_PACKAGES = stringSetPreferencesKey("locked_packages")
        val DISTRACTING_PACKAGES = stringSetPreferencesKey("distracting_packages")
        val DAILY_LIMITS_JSON = stringPreferencesKey("daily_limits_json")
        val TASKS_JSON = stringPreferencesKey("tasks_json")
        val NOTES_JSON = stringPreferencesKey("notes_json")
        val SCHEDULES_JSON = stringPreferencesKey("schedules_json")
        val FOCUS_RUNNING = booleanPreferencesKey("focus_running")
        val FOCUS_IS_BREAK = booleanPreferencesKey("focus_is_break")
        val FOCUS_WORK_MIN = intPreferencesKey("focus_work_min")
        val FOCUS_BREAK_MIN = intPreferencesKey("focus_break_min")
        val FOCUS_END_MILLIS = longPreferencesKey("focus_end_millis")
        val FOCUS_TOTAL_MILLIS = longPreferencesKey("focus_total_millis")
        val LOCK_SYSTEM_SETTINGS = booleanPreferencesKey("lock_system_settings")
        val LOCK_LAUNCHER_SETTINGS = booleanPreferencesKey("lock_launcher_settings")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val LOCK_TYPE = stringPreferencesKey("lock_type")
        val PASSWORD_HASH = stringPreferencesKey("password_hash")
        val PASSWORD_SALT = stringPreferencesKey("password_salt")
        val RECOVERY_HASH = stringPreferencesKey("recovery_hash")
        val RECOVERY_SALT = stringPreferencesKey("recovery_salt")
        val FAILED_ATTEMPTS = intPreferencesKey("failed_attempts")
        val LOCKOUT_UNTIL_MILLIS = longPreferencesKey("lockout_until_millis")
    }

    val settingsFlow: Flow<LauncherSettings> = dataStore.data.map { prefs ->
        val userSetLite = prefs[Keys.LITE_MODE_USER_SET] ?: false
        val liteMode = if (userSetLite) {
            prefs[Keys.LITE_MODE] ?: isLowRamDevice
        } else {
            isLowRamDevice
        }
        val pwHash = prefs[Keys.PASSWORD_HASH].orEmpty()
        val pwSalt = prefs[Keys.PASSWORD_SALT].orEmpty()
        val favList = decodeStringList(prefs[Keys.FAVORITE_PACKAGES]).take(5)

        LauncherSettings(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            themeMode = prefs[Keys.THEME_MODE]?.let {
                runCatching { ThemeMode.valueOf(it) }.getOrDefault(ThemeMode.DARK)
            } ?: ThemeMode.DARK,
            dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: false,
            accentColorArgb = prefs[Keys.ACCENT_COLOR_ARGB] ?: AccentPresets.VIOLET.argb,
            accentLabel = prefs[Keys.ACCENT_LABEL] ?: AccentPresets.VIOLET.name,
            showHiddenApps = prefs[Keys.SHOW_HIDDEN_APPS] ?: false,
            favoritesCustomized = (prefs[Keys.FAVORITES_CUSTOMIZED] ?: false) || favList.isNotEmpty(),
            liteMode = liteMode,
            liteModeAutoDetected = isLowRamDevice && !userSetLite,
            favoritePackages = favList,
            hiddenPackages = prefs[Keys.HIDDEN_PACKAGES] ?: emptySet(),
            lockedPackages = prefs[Keys.LOCKED_PACKAGES] ?: emptySet(),
            distractingPackages = prefs[Keys.DISTRACTING_PACKAGES] ?: emptySet(),
            dailyLimitsMinutes = decodeLimitsMap(prefs[Keys.DAILY_LIMITS_JSON]),
            tasks = decodeTasks(prefs[Keys.TASKS_JSON]),
            notes = decodeNotes(prefs[Keys.NOTES_JSON]),
            schedules = decodeSchedules(prefs[Keys.SCHEDULES_JSON]),
            focusSession = FocusSessionState(
                isRunning = prefs[Keys.FOCUS_RUNNING] ?: false,
                isBreakPhase = prefs[Keys.FOCUS_IS_BREAK] ?: false,
                workMinutes = prefs[Keys.FOCUS_WORK_MIN] ?: 25,
                breakMinutes = prefs[Keys.FOCUS_BREAK_MIN] ?: 5,
                phaseEndTimeMillis = prefs[Keys.FOCUS_END_MILLIS] ?: 0L,
                totalPhaseDurationMillis = prefs[Keys.FOCUS_TOTAL_MILLIS] ?: (25L * 60_000L)
            ),
            lockSystemSettings = prefs[Keys.LOCK_SYSTEM_SETTINGS] ?: false,
            lockLauncherSettings = prefs[Keys.LOCK_LAUNCHER_SETTINGS] ?: false,
            biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: false,
            lockType = prefs[Keys.LOCK_TYPE]?.let {
                runCatching { LockType.valueOf(it) }.getOrDefault(LockType.PASSWORD)
            } ?: LockType.PASSWORD,
            hasPasswordSet = pwHash.isNotEmpty() && pwSalt.isNotEmpty(),
            passwordHash = pwHash,
            passwordSalt = pwSalt,
            recoveryHash = prefs[Keys.RECOVERY_HASH].orEmpty(),
            recoverySalt = prefs[Keys.RECOVERY_SALT].orEmpty(),
            failedAttempts = prefs[Keys.FAILED_ATTEMPTS] ?: 0,
            lockoutUntilMillis = prefs[Keys.LOCKOUT_UNTIL_MILLIS] ?: 0L
        )
    }

    suspend fun getSnapshot(): LauncherSettings = settingsFlow.first()

    suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        dataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun setAccentColor(argb: Int, label: String) {
        dataStore.edit {
            it[Keys.ACCENT_COLOR_ARGB] = argb
            it[Keys.ACCENT_LABEL] = label
            it[Keys.DYNAMIC_COLOR] = false
        }
    }

    suspend fun setShowHiddenApps(enabled: Boolean) {
        dataStore.edit { it[Keys.SHOW_HIDDEN_APPS] = enabled }
    }

    suspend fun setLiteMode(enabled: Boolean) {
        dataStore.edit {
            it[Keys.LITE_MODE_USER_SET] = true
            it[Keys.LITE_MODE] = enabled
        }
    }

    suspend fun toggleFavorite(packageName: String, fallbackSeed: List<String> = emptyList()) {
        dataStore.edit { prefs ->
            val wasCustomized = (prefs[Keys.FAVORITES_CUSTOMIZED] ?: false)
            val stored = decodeStringList(prefs[Keys.FAVORITE_PACKAGES])
            val current = if (!wasCustomized && stored.isEmpty() && fallbackSeed.isNotEmpty()) {
                fallbackSeed.toMutableList()
            } else {
                stored.toMutableList()
            }
            if (current.contains(packageName)) {
                current.remove(packageName)
            } else if (current.size < 5) {
                current.add(packageName)
            }
            prefs[Keys.FAVORITES_CUSTOMIZED] = true
            prefs[Keys.FAVORITE_PACKAGES] = encodeStringList(current)
        }
    }

    suspend fun toggleHidden(packageName: String) {
        dataStore.edit { prefs ->
            val current = (prefs[Keys.HIDDEN_PACKAGES] ?: emptySet()).toMutableSet()
            if (!current.add(packageName)) {
                current.remove(packageName)
            }
            prefs[Keys.HIDDEN_PACKAGES] = current
            if (current.contains(packageName)) {
                val favs = decodeStringList(prefs[Keys.FAVORITE_PACKAGES]).filterNot { it == packageName }
                prefs[Keys.FAVORITE_PACKAGES] = encodeStringList(favs)
            }
        }
    }

    suspend fun toggleLocked(packageName: String) {
        dataStore.edit { prefs ->
            val current = (prefs[Keys.LOCKED_PACKAGES] ?: emptySet()).toMutableSet()
            if (!current.add(packageName)) {
                current.remove(packageName)
            }
            prefs[Keys.LOCKED_PACKAGES] = current
        }
    }

    suspend fun toggleDistracting(packageName: String) {
        dataStore.edit { prefs ->
            val current = (prefs[Keys.DISTRACTING_PACKAGES] ?: emptySet()).toMutableSet()
            if (!current.add(packageName)) {
                current.remove(packageName)
            }
            prefs[Keys.DISTRACTING_PACKAGES] = current
        }
    }

    suspend fun setDailyLimit(packageName: String, minutes: Int?) {
        dataStore.edit { prefs ->
            val map = decodeLimitsMap(prefs[Keys.DAILY_LIMITS_JSON]).toMutableMap()
            if (minutes == null || minutes <= 0) {
                map.remove(packageName)
            } else {
                map[packageName] = minutes
            }
            prefs[Keys.DAILY_LIMITS_JSON] = encodeLimitsMap(map)
        }
    }

    suspend fun addTask(title: String, isPriority: Boolean = false) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        dataStore.edit { prefs ->
            val list = decodeTasks(prefs[Keys.TASKS_JSON]).toMutableList()
            list.add(
                0,
                TaskItem(
                    id = UUID.randomUUID().toString(),
                    title = trimmed,
                    isDone = false,
                    isPriority = isPriority,
                    createdAt = System.currentTimeMillis()
                )
            )
            prefs[Keys.TASKS_JSON] = encodeTasks(list)
        }
    }

    suspend fun toggleTaskDone(taskId: String) {
        dataStore.edit { prefs ->
            val updated = decodeTasks(prefs[Keys.TASKS_JSON]).map {
                if (it.id == taskId) it.copy(isDone = !it.isDone) else it
            }
            prefs[Keys.TASKS_JSON] = encodeTasks(updated)
        }
    }

    suspend fun toggleTaskPriority(taskId: String) {
        dataStore.edit { prefs ->
            val updated = decodeTasks(prefs[Keys.TASKS_JSON]).map {
                if (it.id == taskId) it.copy(isPriority = !it.isPriority) else it
            }
            prefs[Keys.TASKS_JSON] = encodeTasks(updated)
        }
    }

    suspend fun deleteTask(taskId: String) {
        dataStore.edit { prefs ->
            val updated = decodeTasks(prefs[Keys.TASKS_JSON]).filterNot { it.id == taskId }
            prefs[Keys.TASKS_JSON] = encodeTasks(updated)
        }
    }

    suspend fun saveNote(id: String?, title: String, body: String) {
        val cleanTitle = title.trim()
        val cleanBody = body.trim()
        if (cleanTitle.isEmpty() && cleanBody.isEmpty()) return
        dataStore.edit { prefs ->
            val list = decodeNotes(prefs[Keys.NOTES_JSON]).toMutableList()
            val now = System.currentTimeMillis()
            if (id != null) {
                val idx = list.indexOfFirst { it.id == id }
                if (idx >= 0) {
                    list[idx] = list[idx].copy(title = cleanTitle, body = cleanBody, updatedAt = now)
                } else {
                    list.add(0, NoteItem(id = id, title = cleanTitle, body = cleanBody, updatedAt = now))
                }
            } else {
                list.add(0, NoteItem(id = UUID.randomUUID().toString(), title = cleanTitle, body = cleanBody, updatedAt = now))
            }
            prefs[Keys.NOTES_JSON] = encodeNotes(list)
        }
    }

    suspend fun deleteNote(noteId: String) {
        dataStore.edit { prefs ->
            val updated = decodeNotes(prefs[Keys.NOTES_JSON]).filterNot { it.id == noteId }
            prefs[Keys.NOTES_JSON] = encodeNotes(updated)
        }
    }

    suspend fun addSchedule(name: String, startMinute: Int, endMinute: Int, days: Set<Int>) {
        if (name.isBlank() || days.isEmpty()) return
        dataStore.edit { prefs ->
            val list = decodeSchedules(prefs[Keys.SCHEDULES_JSON]).toMutableList()
            list.add(
                BlockSchedule(
                    id = UUID.randomUUID().toString(),
                    name = name.trim(),
                    startMinuteOfDay = startMinute.coerceIn(0, 1439),
                    endMinuteOfDay = endMinute.coerceIn(0, 1439),
                    daysOfWeek = days,
                    enabled = true
                )
            )
            prefs[Keys.SCHEDULES_JSON] = encodeSchedules(list)
        }
    }

    suspend fun toggleSchedule(scheduleId: String) {
        dataStore.edit { prefs ->
            val updated = decodeSchedules(prefs[Keys.SCHEDULES_JSON]).map {
                if (it.id == scheduleId) it.copy(enabled = !it.enabled) else it
            }
            prefs[Keys.SCHEDULES_JSON] = encodeSchedules(updated)
        }
    }

    suspend fun deleteSchedule(scheduleId: String) {
        dataStore.edit { prefs ->
            val updated = decodeSchedules(prefs[Keys.SCHEDULES_JSON]).filterNot { it.id == scheduleId }
            prefs[Keys.SCHEDULES_JSON] = encodeSchedules(updated)
        }
    }

    suspend fun startFocusSession(workMinutes: Int, breakMinutes: Int, isBreak: Boolean = false) {
        val durationMillis = (if (isBreak) breakMinutes else workMinutes).coerceAtLeast(1) * 60_000L
        val endMillis = System.currentTimeMillis() + durationMillis
        dataStore.edit { prefs ->
            prefs[Keys.FOCUS_RUNNING] = true
            prefs[Keys.FOCUS_IS_BREAK] = isBreak
            prefs[Keys.FOCUS_WORK_MIN] = workMinutes.coerceIn(1, 180)
            prefs[Keys.FOCUS_BREAK_MIN] = breakMinutes.coerceIn(0, 60)
            prefs[Keys.FOCUS_END_MILLIS] = endMillis
            prefs[Keys.FOCUS_TOTAL_MILLIS] = durationMillis
        }
    }

    suspend fun stopFocusSession() {
        dataStore.edit { prefs ->
            prefs[Keys.FOCUS_RUNNING] = false
            prefs[Keys.FOCUS_IS_BREAK] = false
            prefs[Keys.FOCUS_END_MILLIS] = 0L
        }
    }

    suspend fun setLockSystemSettings(enabled: Boolean) {
        dataStore.edit { it[Keys.LOCK_SYSTEM_SETTINGS] = enabled }
    }

    suspend fun setLockLauncherSettings(enabled: Boolean) {
        dataStore.edit { it[Keys.LOCK_LAUNCHER_SETTINGS] = enabled }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.BIOMETRIC_ENABLED] = enabled }
    }

    suspend fun setPasswordAndRecovery(secret: String, lockType: LockType = LockType.PASSWORD): String {
        val pwHashed = SecurityManager.hashSecret(secret)
        val recoveryCode = SecurityManager.generateRecoveryCode()
        val recHashed = SecurityManager.hashSecret(SecurityManager.normalizeRecoveryCode(recoveryCode))
        dataStore.edit { prefs ->
            prefs[Keys.LOCK_TYPE] = lockType.name
            prefs[Keys.PASSWORD_HASH] = pwHashed.hashBase64
            prefs[Keys.PASSWORD_SALT] = pwHashed.saltBase64
            prefs[Keys.RECOVERY_HASH] = recHashed.hashBase64
            prefs[Keys.RECOVERY_SALT] = recHashed.saltBase64
            prefs[Keys.FAILED_ATTEMPTS] = 0
            prefs[Keys.LOCKOUT_UNTIL_MILLIS] = 0L
        }
        return recoveryCode
    }

    suspend fun updatePasswordOnly(newSecret: String, lockType: LockType = LockType.PASSWORD) {
        val pwHashed = SecurityManager.hashSecret(newSecret)
        dataStore.edit { prefs ->
            prefs[Keys.LOCK_TYPE] = lockType.name
            prefs[Keys.PASSWORD_HASH] = pwHashed.hashBase64
            prefs[Keys.PASSWORD_SALT] = pwHashed.saltBase64
            prefs[Keys.FAILED_ATTEMPTS] = 0
            prefs[Keys.LOCKOUT_UNTIL_MILLIS] = 0L
        }
    }

    suspend fun regenerateRecoveryCode(): String {
        val recoveryCode = SecurityManager.generateRecoveryCode()
        val recHashed = SecurityManager.hashSecret(SecurityManager.normalizeRecoveryCode(recoveryCode))
        dataStore.edit { prefs ->
            prefs[Keys.RECOVERY_HASH] = recHashed.hashBase64
            prefs[Keys.RECOVERY_SALT] = recHashed.saltBase64
        }
        return recoveryCode
    }

    suspend fun recordFailedAttempt(): Long {
        var lockoutUntil = 0L
        dataStore.edit { prefs ->
            val nextAttempts = (prefs[Keys.FAILED_ATTEMPTS] ?: 0) + 1
            val delayMs = SecurityManager.lockoutDelayMillisForAttempt(nextAttempts)
            lockoutUntil = if (delayMs > 0L) System.currentTimeMillis() + delayMs else 0L
            prefs[Keys.FAILED_ATTEMPTS] = nextAttempts
            prefs[Keys.LOCKOUT_UNTIL_MILLIS] = lockoutUntil
        }
        return lockoutUntil
    }

    suspend fun resetFailedAttempts() {
        dataStore.edit { prefs ->
            prefs[Keys.FAILED_ATTEMPTS] = 0
            prefs[Keys.LOCKOUT_UNTIL_MILLIS] = 0L
        }
    }

    private fun encodeStringList(items: List<String>): String {
        val arr = JSONArray()
        items.forEach { arr.put(it) }
        return arr.toString()
    }

    private fun decodeStringList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { arr.getString(it) }
        }.getOrDefault(emptyList())
    }

    private fun encodeLimitsMap(map: Map<String, Int>): String {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }

    private fun decodeLimitsMap(raw: String?): Map<String, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val result = mutableMapOf<String, Int>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                result[key] = obj.getInt(key)
            }
            result
        }.getOrDefault(emptyMap())
    }

    private fun encodeTasks(tasks: List<TaskItem>): String {
        val arr = JSONArray()
        tasks.forEach { t ->
            arr.put(
                JSONObject()
                    .put("id", t.id)
                    .put("title", t.title)
                    .put("done", t.isDone)
                    .put("priority", t.isPriority)
                    .put("created", t.createdAt)
            )
        }
        return arr.toString()
    }

    private fun decodeTasks(raw: String?): List<TaskItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                TaskItem(
                    id = o.getString("id"),
                    title = o.getString("title"),
                    isDone = o.optBoolean("done", false),
                    isPriority = o.optBoolean("priority", false),
                    createdAt = o.optLong("created", 0L)
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeNotes(notes: List<NoteItem>): String {
        val arr = JSONArray()
        notes.forEach { n ->
            arr.put(
                JSONObject()
                    .put("id", n.id)
                    .put("title", n.title)
                    .put("body", n.body)
                    .put("updated", n.updatedAt)
            )
        }
        return arr.toString()
    }

    private fun decodeNotes(raw: String?): List<NoteItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                NoteItem(
                    id = o.getString("id"),
                    title = o.optString("title", ""),
                    body = o.optString("body", ""),
                    updatedAt = o.optLong("updated", 0L)
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeSchedules(schedules: List<BlockSchedule>): String {
        val arr = JSONArray()
        schedules.forEach { s ->
            val daysArr = JSONArray()
            s.daysOfWeek.forEach { daysArr.put(it) }
            arr.put(
                JSONObject()
                    .put("id", s.id)
                    .put("name", s.name)
                    .put("start", s.startMinuteOfDay)
                    .put("end", s.endMinuteOfDay)
                    .put("days", daysArr)
                    .put("enabled", s.enabled)
            )
        }
        return arr.toString()
    }

    private fun decodeSchedules(raw: String?): List<BlockSchedule> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                val daysArr = o.optJSONArray("days")
                val days = mutableSetOf<Int>()
                if (daysArr != null) {
                    for (j in 0 until daysArr.length()) {
                        days.add(daysArr.getInt(j))
                    }
                }
                BlockSchedule(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    startMinuteOfDay = o.getInt("start"),
                    endMinuteOfDay = o.getInt("end"),
                    daysOfWeek = days,
                    enabled = o.optBoolean("enabled", true)
                )
            }
        }.getOrDefault(emptyList())
    }
}
