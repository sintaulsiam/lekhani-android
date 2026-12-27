package com.lekhani.android.data.clipboard

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * A single clipboard entry in Lekhani's local clipboard manager.
 *
 * @param id          Unique timestamp-based ID
 * @param text        The clipboard text content
 * @param timestamp   Epoch millisecond when clipped
 * @param isPinned    True if user has pinned this to the top (immune to auto-clear)
 * @param isSaved     True if user has permanently saved this to their personal vault
 * @param isSensitive True if content contains OTPs, passwords, or credit card numbers
 */
data class ClipItem(
    val id: Long,
    val text: String,
    val timestamp: Long,
    val isPinned: Boolean = false,
    val isSaved: Boolean = false,
    val isSensitive: Boolean = false,
)

/**
 * A snapshot backup of clipboard items taken at a specific point in time.
 */
data class ClipboardSnapshot(
    val id: Long,
    val title: String,
    val timestamp: Long,
    val items: List<ClipItem>,
)

/**
 * A URL link extracted from clipboard items.
 */
data class ExtractedLink(
    val url: String,
    val domain: String,
    val sourceClipId: Long,
    val sourceClipText: String,
    val timestamp: Long,
    val isSaved: Boolean = false,
)

/**
 * Configurable auto-clearing retention periods.
 */
enum class RetentionPeriod(val minutes: Int, val labelBengali: String, val labelEnglish: String) {
    ONE_HOUR(60, "১ ঘণ্টা (ডিফল্ট)", "1 Hour (Default)"),
    SIX_HOURS(360, "৬ ঘণ্টা", "6 Hours"),
    TWENTY_FOUR_HOURS(1440, "২৪ ঘণ্টা", "24 Hours"),
    SEVEN_DAYS(10080, "৭ দিন", "7 Days"),
    NEVER(0, "কখনো নয় (ম্যানুয়াল)", "Never (Manual Clear)"),
    ;

    companion object {
        fun fromMinutes(minutes: Int): RetentionPeriod =
            entries.find { it.minutes == minutes } ?: ONE_HOUR
    }
}

/**
 * LekhaniClipboardStore
 *
 * Smart, power-packed 100% on-device clipboard history & vault manager.
 *
 * Capabilities:
 *   - Zero Network: All data stored strictly in Device Protected Storage.
 *   - Configurable Auto-Clear: Default 1 hour; customizable to 6h, 24h, 7d, or Never.
 *   - Pinning & Long-Term Vault: Pin items to top and save notes/snippets permanently.
 *   - Clipboard Snapshots: Capture full historical snapshots with instant restore.
 *   - Combine All Items as Text: Concatenate all/filtered clips into a single text block.
 *   - Automatic Link Parser & Extractor: Parse URLs, deduplicate, and save into vault.
 *   - Privacy Guard: Auto-detection of sensitive OTPs, cards, and password field freezing.
 */
class LekhaniClipboardStore(context: Context) {

    private val deviceContext = context.createDeviceProtectedStorageContext()
    private val prefs = deviceContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val clipsFile = java.io.File(deviceContext.filesDir, "clipboard_clips.json")
    private val snapshotsFile = java.io.File(deviceContext.filesDir, "clipboard_snapshots.json")
    @Volatile private var cachedClipsLastModified: Long = -1L
    @Volatile private var cachedSnapshotsLastModified: Long = -1L

    private val idCounter = java.util.concurrent.atomic.AtomicLong(System.currentTimeMillis())

    private fun nextId(): Long {
        val now = System.currentTimeMillis()
        return idCounter.updateAndGet { current ->
            if (now > current) now else current + 1
        }
    }

    private val _clips = MutableStateFlow<List<ClipItem>>(emptyList())
    val clips: StateFlow<List<ClipItem>>
        get() {
            refreshFromDiskIfModified()
            return _clips.asStateFlow()
        }

    private val _snapshots = MutableStateFlow<List<ClipboardSnapshot>>(emptyList())
    val snapshots: StateFlow<List<ClipboardSnapshot>>
        get() {
            refreshFromDiskIfModified()
            return _snapshots.asStateFlow()
        }

    /**
     * Cross-process safe reload: refreshes in-memory StateFlows whenever :settings or IME
     * has modified the backing JSON files on disk (mirrors CustomThemeManager pattern).
     */
    fun refreshFromDiskIfModified() {
        val clipsMod = if (clipsFile.exists()) clipsFile.lastModified() else 0L
        val snapsMod = if (snapshotsFile.exists()) snapshotsFile.lastModified() else 0L
        if (clipsMod != cachedClipsLastModified && clipsMod > 0L) {
            ioExecutor.execute { loadClips() }
        }
        if (snapsMod != cachedSnapshotsLastModified && snapsMod > 0L) {
            ioExecutor.execute { loadSnapshots() }
        }
    }

    private fun writeFileAtomic(target: java.io.File, content: String) {
        target.parentFile?.mkdirs()
        val tmp = java.io.File(target.parentFile, ".${target.name}.${android.os.Process.myPid()}.tmp")
        tmp.writeText(content, Charsets.UTF_8)
        if (!tmp.renameTo(target)) {
            target.writeText(content, Charsets.UTF_8)
            tmp.delete()
        }
    }

    private val ioExecutor = java.util.concurrent.Executors.newSingleThreadExecutor { r ->
        Thread(r, "LekhaniClipboardIO").apply { isDaemon = true }
    }

    /** Configurable auto-clear retention period in minutes (default: 60 = 1 hour) */
    var retentionMinutes: Int
        get() = prefs.getInt(KEY_RETENTION_MINUTES, DEFAULT_RETENTION_MINUTES)
        set(value) {
            if (prefs.getInt(KEY_RETENTION_MINUTES, DEFAULT_RETENTION_MINUTES) == value) return
            prefs.edit { putInt(KEY_RETENTION_MINUTES, value) }
            pruneExpiredClips()
        }

    init {
        ioExecutor.execute {
            loadClips()
            loadSnapshots()
            pruneExpiredClips()
        }
    }

    @Synchronized
    private fun loadClips() {
        val rawJson = if (clipsFile.exists()) {
            runCatching { clipsFile.readText(Charsets.UTF_8) }.getOrNull()
        } else {
            // One-time migration from legacy SharedPreferences (strip sensitive entries and delete legacy key).
            prefs.getString(KEY_CLIPS, null)?.also { legacy ->
                runCatching {
                    val sanitized = stripSensitiveClipsFromJson(legacy)
                    writeFileAtomic(clipsFile, sanitized)
                    prefs.edit { remove(KEY_CLIPS) }
                }
            }
        } ?: "[]"
        val list = mutableListOf<ClipItem>()
        val seenIds = mutableSetOf<Long>()
        try {
            val arr = JSONArray(rawJson)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                var id = obj.getLong("id")
                while (!seenIds.add(id)) {
                    id = nextId()
                }
                val rawText = obj.optString("text", "")
                if (!isValidClipText(rawText)) continue
                val text = rawText.trim().let { if (it.length > MAX_CLIP_CHARS) it.substring(0, MAX_CLIP_CHARS) else it }
                val legacySaved = obj.optBoolean("isSaved", false)
                val pinned = obj.optBoolean("isPinned", false) || legacySaved
                list.add(
                    ClipItem(
                        id = id,
                        text = text,
                        timestamp = obj.getLong("timestamp"),
                        isPinned = pinned,
                        isSaved = false,
                        isSensitive = obj.optBoolean("isSensitive", false),
                    )
                )
            }
        } catch (_: Exception) {}
        val isInitialLoad = cachedClipsLastModified < 0L
        val pending = _clips.value
        _clips.value = if (!isInitialLoad || pending.isEmpty()) {
            list
        } else {
            val pendingTexts = pending.mapTo(HashSet()) { it.text }
            pending + list.filterNot { it.text in pendingTexts }
        }
        cachedClipsLastModified = if (clipsFile.exists()) clipsFile.lastModified() else 0L
    }

    private fun saveClips(list: List<ClipItem>) {
        _clips.value = list
        val snapshot = ArrayList(list)
        ioExecutor.execute {
            try {
                val arr = JSONArray()
                for (item in snapshot) {
                    // Never persist sensitive clips (OTPs, card numbers, secrets) in plaintext DPS storage.
                    if (item.isSensitive) continue
                    val obj = JSONObject().apply {
                        put("id", item.id)
                        put("text", item.text)
                        put("timestamp", item.timestamp)
                        put("isPinned", item.isPinned)
                        put("isSaved", item.isSaved)
                        put("isSensitive", item.isSensitive)
                    }
                    arr.put(obj)
                }
                writeFileAtomic(clipsFile, arr.toString())
                cachedClipsLastModified = clipsFile.lastModified()
            } catch (_: Exception) {}
        }
    }

    private fun stripSensitiveClipsFromJson(rawJson: String): String {
        val src = JSONArray(rawJson)
        val out = JSONArray()
        for (i in 0 until src.length()) {
            val obj = src.optJSONObject(i) ?: continue
            if (obj.optBoolean("isSensitive", false)) continue
            out.put(obj)
        }
        return out.toString()
    }

    private fun stripSensitiveSnapshotsFromJson(rawJson: String): String {
        val src = JSONArray(rawJson)
        val out = JSONArray()
        for (i in 0 until src.length()) {
            val snapObj = src.optJSONObject(i) ?: continue
            val itemsArr = snapObj.optJSONArray("items") ?: JSONArray()
            val cleanItems = JSONArray()
            for (j in 0 until itemsArr.length()) {
                val itemObj = itemsArr.optJSONObject(j) ?: continue
                if (itemObj.optBoolean("isSensitive", false)) continue
                cleanItems.put(itemObj)
            }
            snapObj.put("items", cleanItems)
            out.put(snapObj)
        }
        return out.toString()
    }

    @Synchronized
    private fun loadSnapshots() {
        val rawJson = if (snapshotsFile.exists()) {
            runCatching { snapshotsFile.readText(Charsets.UTF_8) }.getOrNull()
        } else {
            prefs.getString(KEY_SNAPSHOTS, null)?.also { legacy ->
                runCatching {
                    val sanitized = stripSensitiveSnapshotsFromJson(legacy)
                    writeFileAtomic(snapshotsFile, sanitized)
                    prefs.edit { remove(KEY_SNAPSHOTS) }
                }
            }
        } ?: "[]"
        val list = mutableListOf<ClipboardSnapshot>()
        val seenSnapIds = mutableSetOf<Long>()
        try {
            val arr = JSONArray(rawJson)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                var snapId = obj.getLong("id")
                while (!seenSnapIds.add(snapId)) {
                    snapId = nextId()
                }
                val itemsArr = obj.getJSONArray("items")
                val items = mutableListOf<ClipItem>()
                val seenItemIds = mutableSetOf<Long>()
                for (j in 0 until itemsArr.length()) {
                    val itemObj = itemsArr.getJSONObject(j)
                    var itemId = itemObj.getLong("id")
                    while (!seenItemIds.add(itemId)) {
                        itemId = nextId()
                    }
                    val itemText = itemObj.optString("text", "")
                    if (!isValidClipText(itemText)) continue
                    items.add(
                        ClipItem(
                            id = itemId,
                            text = itemText.trim(),
                            timestamp = itemObj.getLong("timestamp"),
                            isPinned = itemObj.optBoolean("isPinned", false),
                            isSaved = itemObj.optBoolean("isSaved", false),
                            isSensitive = itemObj.optBoolean("isSensitive", false),
                        )
                    )
                }
                list.add(
                    ClipboardSnapshot(
                        id = snapId,
                        title = obj.getString("title"),
                        timestamp = obj.getLong("timestamp"),
                        items = items,
                    )
                )
            }
        } catch (_: Exception) {}
        _snapshots.value = list
        cachedSnapshotsLastModified = if (snapshotsFile.exists()) snapshotsFile.lastModified() else 0L
    }

    private fun saveSnapshots(list: List<ClipboardSnapshot>) {
        _snapshots.value = list
        val snapCopy = ArrayList(list)
        ioExecutor.execute {
            try {
                val arr = JSONArray()
                for (snap in snapCopy) {
                    val snapObj = JSONObject().apply {
                        put("id", snap.id)
                        put("title", snap.title)
                        put("timestamp", snap.timestamp)
                        val itemsArr = JSONArray()
                        for (item in snap.items) {
                            if (item.isSensitive) continue
                            itemsArr.put(
                                JSONObject().apply {
                                    put("id", item.id)
                                    put("text", item.text)
                                    put("timestamp", item.timestamp)
                                    put("isPinned", item.isPinned)
                                    put("isSaved", item.isSaved)
                                    put("isSensitive", item.isSensitive)
                                }
                            )
                        }
                        put("items", itemsArr)
                    }
                    arr.put(snapObj)
                }
                writeFileAtomic(snapshotsFile, arr.toString())
                cachedSnapshotsLastModified = snapshotsFile.lastModified()
            } catch (_: Exception) {}
        }
    }

    /**
     * Adds text to clipboard history.
     * Detects sensitive content (OTP or passwords) and excludes duplicates.
     */
    @Synchronized
    fun addClip(text: String?, isSaved: Boolean = false) {
        if (!isValidClipText(text)) return
        val rawTrimmed = text!!.trim()
        val trimmed = if (rawTrimmed.length > MAX_CLIP_CHARS) rawTrimmed.substring(0, MAX_CLIP_CHARS) else rawTrimmed

        val currentList = _clips.value
        // Fast path: skip full JSON rewrite when identical clip is already at top and pin state won't change
        val head = currentList.firstOrNull()
        if (head != null && head.text == trimmed && (!isSaved || head.isPinned)) {
            return
        }

        val isSensitive = detectSensitiveContent(trimmed)
        val id = nextId()
        val now = System.currentTimeMillis()

        val current = currentList.toMutableList()
        // Remove existing identical clip so it moves to top (preserve pinned/saved state)
        val existing = current.find { it.text == trimmed }
        val wasPinned = (existing?.isPinned ?: false) || (existing?.isSaved ?: false) || isSaved
        current.removeAll { it.text == trimmed }

        val newClip = ClipItem(
            id = id,
            text = trimmed,
            timestamp = now,
            isPinned = wasPinned,
            isSaved = false,
            isSensitive = isSensitive,
        )

        current.add(0, newClip)

        // Cap to MAX_CLIPS (prune oldest unpinned & unsaved items first)
        if (current.size > MAX_CLIPS) {
            val pruneIdx = current.indices.lastOrNull { !current[it].isPinned && !current[it].isSaved }
            if (pruneIdx != null) {
                current.removeAt(pruneIdx)
            } else {
                current.removeAt(current.size - 1)
            }
        }

        saveClips(current)
    }

    /**
     * Edits the text of an existing clip in place.
     */
    @Synchronized
    fun editClip(id: Long, newText: String) {
        if (!isValidClipText(newText)) return
        val trimmed = newText.trim()
        val isSensitive = detectSensitiveContent(trimmed)
        val updated = _clips.value.map {
            if (it.id == id) {
                it.copy(text = trimmed, isSensitive = isSensitive, timestamp = System.currentTimeMillis())
            } else {
                it
            }
        }
        saveClips(updated)
    }

    /** Toggle pin status of a clip (unifying any legacy isSaved state) */
    @Synchronized
    fun togglePin(id: Long) {
        val updated = _clips.value.map {
            if (it.id == id) it.copy(isPinned = !(it.isPinned || it.isSaved), isSaved = false) else it
        }
        saveClips(updated)
    }

    /** Seeds store with current system primaryClip if anything was copied while IME was closed */
    fun syncFromSystemClipboard(context: Context, isPrivateField: Boolean = false) {
        if (isPrivateField) return
        try {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager ?: return
            val clip = cm.primaryClip ?: return
            if (clip.itemCount == 0) return
            val desc = clip.description
            if (desc != null && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                val isSensitive = desc.extras?.getBoolean(android.content.ClipDescription.EXTRA_IS_SENSITIVE, false) == true
                if (isSensitive) return
            }
            val item = clip.getItemAt(0)
            // Never call coerceToText() on raw URI items — Android streams the entire file
            // into a giant StringBuilder on RAM. Only read direct text clips, capped early.
            val rawSeq = item?.text ?: return
            val boundedLen = rawSeq.length.coerceAtMost(MAX_CLIP_READ_CHARS)
            val text = rawSeq.subSequence(0, boundedLen).toString()
            if (isValidClipText(text)) {
                val trimmed = text.trim()
                val alreadyTop = _clips.value.firstOrNull()?.text == trimmed
                if (!alreadyTop) {
                    addClip(trimmed)
                }
            }
        } catch (_: Exception) {
            // Android 10+ blocks background clipboard reads when window lacks focus; ignore safely.
        }
    }

    /** Toggle saved long-term vault status of a clip */
    @Synchronized
    fun toggleSave(id: Long) {
        val updated = _clips.value.map {
            if (it.id == id) it.copy(isSaved = !it.isSaved) else it
        }
        saveClips(updated)
    }

    /** Delete a single clip */
    @Synchronized
    fun deleteClip(id: Long) {
        val updated = _clips.value.filter { it.id != id }
        saveClips(updated)
    }

    /** Clear all unpinned & unsaved clips */
    @Synchronized
    fun clearUnpinned() {
        val updated = _clips.value.filter { it.isPinned || it.isSaved }
        saveClips(updated)
    }

    /** Clear all clips unconditionally */
    @Synchronized
    fun clearAll() {
        saveClips(emptyList())
    }

    /**
     * Prunes unpinned & unsaved clips older than [retentionMinutes].
     * Pinned and Saved items are immune from auto-pruning.
     * If [retentionMinutes] is 0 (Never), no clips are pruned.
     */
    @Synchronized
    fun pruneExpiredClips() {
        val minutes = retentionMinutes
        if (minutes <= 0) return // Retention: Never auto-clear

        val cutoff = System.currentTimeMillis() - (minutes * 60 * 1000L)
        val updated = _clips.value.filter { it.isPinned || it.isSaved || it.timestamp > cutoff }
        if (updated.size != _clips.value.size) {
            saveClips(updated)
        }
    }

    // ── Snapshot Feature ──────────────────────────────────────────────────────

    /**
     * Creates an immutable snapshot of all current clipboard items.
     */
    @Synchronized
    fun takeSnapshot(customTitle: String? = null): ClipboardSnapshot {
        val now = System.currentTimeMillis()
        val snapId = nextId()
        val dateStr = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(now))
        val currentItems = _clips.value.filter { !it.isSensitive }
        val title = customTitle?.takeIf { it.isNotBlank() }
            ?: "স্ন্যাপশট (${currentItems.size}টি আইটেম • $dateStr)"

        val snapshot = ClipboardSnapshot(
            id = snapId,
            title = title,
            timestamp = now,
            items = currentItems,
        )

        val updated = _snapshots.value.toMutableList()
        updated.add(0, snapshot)
        if (updated.size > MAX_SNAPSHOTS) {
            updated.removeAt(updated.size - 1)
        }
        saveSnapshots(updated)
        return snapshot
    }

    /**
     * Restores items from a snapshot into the current clipboard.
     * @param replace If true, clears current clips before restoring; if false, prepends snapshot items.
     */
    @Synchronized
    fun restoreSnapshot(snapshotId: Long, replace: Boolean = false) {
        val snap = _snapshots.value.find { it.id == snapshotId } ?: return
        if (replace) {
            val sanitized = snap.items.map { it.copy(id = nextId()) }
            saveClips(sanitized)
        } else {
            val currentTexts = _clips.value.map { it.text }.toSet()
            val newItems = snap.items
                .filter { it.text !in currentTexts }
                .map { it.copy(id = nextId()) }
            saveClips(newItems + _clips.value)
        }
    }

    /**
     * Deletes a saved snapshot.
     */
    @Synchronized
    fun deleteSnapshot(snapshotId: Long) {
        val updated = _snapshots.value.filter { it.id != snapshotId }
        saveSnapshots(updated)
    }

    // ── Combined Text Feature ─────────────────────────────────────────────────

    /**
     * Combines all or filtered clipboard items into a single consolidated text block.
     * @param items The items to combine (defaults to all clips)
     * @param separator The delimiter between items (default: double newline)
     */
    fun getCombinedText(items: List<ClipItem> = _clips.value, separator: String = "\n\n"): String {
        return items.joinToString(separator) { it.text }
    }

    // ── Link Parser & Extractor ───────────────────────────────────────────────

    /**
     * Extracts all unique URL links from clipboard items.
     */
    fun extractLinks(items: List<ClipItem> = _clips.value): List<ExtractedLink> {
        val result = mutableListOf<ExtractedLink>()
        val seenUrls = mutableSetOf<String>()

        for (item in items) {
            if (item.isSensitive) continue
            val matches = URL_REGEX.findAll(item.text)
            for (match in matches) {
                var rawUrl = match.value.trim()
                // Strip trailing punctuation often copied accidentally with URLs
                rawUrl = rawUrl.trimEnd('.', ',', ';', ':', ')', ']', '>', '!')
                if (rawUrl.length < 4) continue

                val normalizedUrl = if (!rawUrl.startsWith("http://", ignoreCase = true) &&
                    !rawUrl.startsWith("https://", ignoreCase = true) &&
                    !rawUrl.startsWith("ftp://", ignoreCase = true)
                ) {
                    "https://$rawUrl"
                } else {
                    rawUrl
                }

                if (seenUrls.add(normalizedUrl.lowercase(Locale.ROOT))) {
                    val domain = runCatching {
                        normalizedUrl.substringAfter("://").substringBefore("/").removePrefix("www.")
                    }.getOrDefault(normalizedUrl)

                    result.add(
                        ExtractedLink(
                            url = normalizedUrl,
                            domain = domain,
                            sourceClipId = item.id,
                            sourceClipText = item.text,
                            timestamp = item.timestamp,
                            isSaved = item.isSaved,
                        )
                    )
                }
            }
        }
        return result
    }

    /**
     * Saves a list of extracted links into the clipboard history as permanently saved clips.
     */
    fun saveExtractedLinks(links: List<ExtractedLink>) {
        val sensitiveIds = _clips.value.filter { it.isSensitive }.mapTo(HashSet()) { it.id }
        for (link in links) {
            if (link.sourceClipId in sensitiveIds || detectSensitiveContent(link.url)) continue
            addClip(link.url, isSaved = true)
        }
    }

    /**
     * Inspects text for OTP tokens (4-8 digits) or common sensitive patterns.
     */
    fun detectSensitiveContent(text: String): Boolean {
        if (OTP_REGEX.matches(text)) return true
        if (CONTEXTUAL_OTP_REGEX.containsMatchIn(text)) return true
        if (CARD_REGEX.matches(text)) return true
        return false
    }

    companion object {
        @Volatile
        private var instance: LekhaniClipboardStore? = null

        fun getInstance(context: Context): LekhaniClipboardStore {
            return instance ?: synchronized(this) {
                instance ?: LekhaniClipboardStore(context.applicationContext).also { instance = it }
            }
        }

        private const val PREFS_NAME = "lekhani_clipboard"
        private const val KEY_CLIPS = "saved_clips"
        private const val KEY_SNAPSHOTS = "saved_snapshots"
        private const val KEY_RETENTION_MINUTES = "clipboard_retention_minutes"

        const val DEFAULT_RETENTION_MINUTES = 60 // 1 hour default
        private const val MAX_CLIPS = 100
        private const val MAX_SNAPSHOTS = 20
        private const val MAX_CLIP_CHARS = 8_000

        private val OTP_REGEX = Regex("^\\b\\d{4,8}\\b$")
        private val CONTEXTUAL_OTP_REGEX = Regex("(?i)(?:otp|code|pin|passcode|verification|কোড|পিন|ওটিপি)\\D{0,16}\\d{4,8}\\b")
        private val CARD_REGEX = Regex("^(?:\\d[ -]?){13,19}$")

        /**
         * Comprehensive URL regex matching http, https, ftp, www, and common TLDs.
         */
        val URL_REGEX = Regex(
            """(?i)\b(?:https?://|ftp://|www\.)[^\s<>"'{}|\\^`]+|\b[a-zA-Z0-9.-]+\.(?:com|org|net|edu|gov|io|ai|co|bd|dev|app|me|info|xyz|site|online)(?:/[^\s<>"'{}|\\^`]*)?"""
        )

        /**
         * Validates if text is meaningful clipboard content.
         * Rejects null, blank, literal "null", "undefined", or zero-width-only junk.
         */
        private const val MAX_CLIP_READ_CHARS = 8_000

        fun isValidClipText(text: String?): Boolean {
            if (text == null || text.isEmpty()) return false
            val end = text.length.coerceAtMost(MAX_CLIP_READ_CHARS)
            var start = 0
            while (start < end && text[start] <= ' ') start++
            var last = end - 1
            while (last >= start && text[last] <= ' ') last--
            if (start > last) return false
            val len = last - start + 1
            if (len == 4 && text.regionMatches(start, "null", 0, 4, ignoreCase = true)) return false
            if (len == 9 && text.regionMatches(start, "undefined", 0, 9, ignoreCase = true)) return false
            for (i in start..last) {
                val c = text[i]
                if (c > ' ' && c != '\u200B' && c != '\u200C' && c != '\u200D' && c != '\uFEFF') {
                    return true
                }
            }
            return false
        }
    }
}
