package com.lekhani.android.data.settings

import android.app.Application
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.SharedPreferences
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.os.Bundle

/**
 * Direct-Boot-safe internal [ContentProvider] that owns `lekhani_device_prefs` in the
 * default IME process so `LekhaniSettingsActivity` can run in `android:process=":settings"`
 * without pinning Compose settings UI or theme preview bitmaps inside the keyboard process.
 *
 * Because writes happen against the real `SharedPreferences` instance in the IME process,
 * `OnSharedPreferenceChangeListener` fires immediately for live Theme Studio previews,
 * ripple overrides, height sliders, and layout switches.
 */
class LekhaniPrefsProvider : ContentProvider() {

    private val backingPrefs: SharedPreferences?
        get() {
            val ctx = context ?: return null
            val safeCtx = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                ctx.createDeviceProtectedStorageContext()
            } else {
                ctx
            }
            return safeCtx.getSharedPreferences(KeyboardPreferences.PREFS_NAME, Context.MODE_PRIVATE)
        }

    override fun onCreate(): Boolean = true

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle? {
        val prefs = backingPrefs ?: return null
        return when (method) {
            METHOD_GET_ALL -> bundleFromMap(prefs.all)
            METHOD_APPLY_BATCH -> {
                if (extras != null) {
                    val editor = prefs.edit()
                    if (extras.getBoolean(KEY_CLEAR, false)) {
                        editor.clear()
                    }
                    extras.getStringArrayList(KEY_REMOVED)?.forEach { key ->
                        editor.remove(key)
                    }
                    val values = extras.getBundle(KEY_VALUES)
                    if (values != null) {
                        for (key in values.keySet()) {
                            @Suppress("DEPRECATION")
                            when (val v = values.get(key)) {
                                is String -> editor.putString(key, v)
                                is Boolean -> editor.putBoolean(key, v)
                                is Int -> editor.putInt(key, v)
                                is Long -> editor.putLong(key, v)
                                is Float -> editor.putFloat(key, v)
                                is ArrayList<*> -> {
                                    @Suppress("UNCHECKED_CAST")
                                    editor.putStringSet(key, (v as ArrayList<String>).toSet())
                                }
                            }
                        }
                    }
                    editor.apply()
                }
                context?.let {
                    it.contentResolver.notifyChange(contentUri(it), null)
                }
                Bundle.EMPTY
            }
            else -> super.call(method, arg, extras)
        }
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor? = null

    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = 0

    companion object {
        const val METHOD_GET_ALL = "get_all"
        const val METHOD_APPLY_BATCH = "apply_batch"
        const val KEY_CLEAR = "__clear__"
        const val KEY_REMOVED = "__removed__"
        const val KEY_VALUES = "__values__"

        fun authority(context: Context): String = "${context.packageName}.prefs"

        fun contentUri(context: Context): Uri = Uri.parse("content://${authority(context)}/prefs")

        fun isSettingsProcess(context: Context): Boolean {
            val procName = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                Application.getProcessName()
            } else {
                ""
            }
            return procName.endsWith(":settings")
        }

        /** Returns the appropriate [SharedPreferences] instance for the current process. */
        fun getDevicePrefs(context: Context): SharedPreferences =
            if (isSettingsProcess(context)) {
                RemoteSharedPreferences(context.applicationContext)
            } else {
                val safeCtx = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    context.createDeviceProtectedStorageContext()
                } else {
                    context
                }
                safeCtx.getSharedPreferences(KeyboardPreferences.PREFS_NAME, Context.MODE_PRIVATE)
            }

        private fun bundleFromMap(map: Map<String, *>): Bundle {
            val out = Bundle()
            for ((k, v) in map) {
                when (v) {
                    is String -> out.putString(k, v)
                    is Boolean -> out.putBoolean(k, v)
                    is Int -> out.putInt(k, v)
                    is Long -> out.putLong(k, v)
                    is Float -> out.putFloat(k, v)
                    is Set<*> -> {
                        @Suppress("UNCHECKED_CAST")
                        out.putStringArrayList(k, ArrayList(v as Set<String>))
                    }
                }
            }
            return out
        }
    }
}

/**
 * Lightweight [SharedPreferences] wrapper used only inside `:settings`.
 * Reads from a fast in-memory snapshot fetched from [LekhaniPrefsProvider]
 * and pushes writes atomically back to the owning IME process.
 */
class RemoteSharedPreferences(private val context: Context) : SharedPreferences {
    private val cache = HashMap<String, Any?>()
    private val listeners = HashSet<SharedPreferences.OnSharedPreferenceChangeListener>()

    init {
        refresh()
    }

    private fun refresh() {
        val result = runCatching {
            context.contentResolver.call(
                LekhaniPrefsProvider.contentUri(context),
                LekhaniPrefsProvider.METHOD_GET_ALL,
                null,
                null,
            )
        }.getOrNull() ?: return
        synchronized(cache) {
            cache.clear()
            for (key in result.keySet()) {
                @Suppress("DEPRECATION")
                when (val v = result.get(key)) {
                    is ArrayList<*> -> {
                        @Suppress("UNCHECKED_CAST")
                        cache[key] = (v as ArrayList<String>).toSet()
                    }
                    else -> cache[key] = v
                }
            }
        }
    }

    override fun getAll(): MutableMap<String, *> = synchronized(cache) { HashMap(cache) }
    override fun getString(key: String?, defValue: String?): String? =
        synchronized(cache) { (cache[key] as? String) ?: defValue }
    @Suppress("UNCHECKED_CAST")
    override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
        synchronized(cache) { (cache[key] as? Set<String>)?.toMutableSet() ?: defValues }
    override fun getInt(key: String?, defValue: Int): Int =
        synchronized(cache) { (cache[key] as? Int) ?: defValue }
    override fun getLong(key: String?, defValue: Long): Long =
        synchronized(cache) { (cache[key] as? Long) ?: defValue }
    override fun getFloat(key: String?, defValue: Float): Float =
        synchronized(cache) { (cache[key] as? Float) ?: defValue }
    override fun getBoolean(key: String?, defValue: Boolean): Boolean =
        synchronized(cache) { (cache[key] as? Boolean) ?: defValue }
    override fun contains(key: String?): Boolean = synchronized(cache) { cache.containsKey(key) }

    override fun edit(): SharedPreferences.Editor = RemoteEditor()

    override fun registerOnSharedPreferenceChangeListener(
        listener: SharedPreferences.OnSharedPreferenceChangeListener?,
    ) {
        if (listener != null) synchronized(listeners) { listeners.add(listener) }
    }

    override fun unregisterOnSharedPreferenceChangeListener(
        listener: SharedPreferences.OnSharedPreferenceChangeListener?,
    ) {
        if (listener != null) synchronized(listeners) { listeners.remove(listener) }
    }

    private inner class RemoteEditor : SharedPreferences.Editor {
        private var clearAll = false
        private val removed = ArrayList<String>()
        private val pending = HashMap<String, Any>()

        override fun putString(key: String?, value: String?) = apply {
            if (key != null) {
                if (value == null) removed.add(key) else pending[key] = value
            }
        }
        override fun putStringSet(key: String?, values: MutableSet<String>?) = apply {
            if (key != null) {
                if (values == null) removed.add(key) else pending[key] = HashSet(values)
            }
        }
        override fun putInt(key: String?, value: Int) = apply { if (key != null) pending[key] = value }
        override fun putLong(key: String?, value: Long) = apply { if (key != null) pending[key] = value }
        override fun putFloat(key: String?, value: Float) = apply { if (key != null) pending[key] = value }
        override fun putBoolean(key: String?, value: Boolean) = apply { if (key != null) pending[key] = value }
        override fun remove(key: String?) = apply { if (key != null) removed.add(key) }
        override fun clear() = apply { clearAll = true; pending.clear(); removed.clear() }

        override fun commit(): Boolean {
            push()
            return true
        }

        override fun apply() {
            push()
        }

        private fun push() {
            val changedKeys = HashSet<String>()
            synchronized(cache) {
                if (clearAll) {
                    changedKeys.addAll(cache.keys)
                    cache.clear()
                }
                for (k in removed) {
                    cache.remove(k)
                    changedKeys.add(k)
                }
                for ((k, v) in pending) {
                    cache[k] = v
                    changedKeys.add(k)
                }
            }
            val valuesBundle = Bundle()
            for ((k, v) in pending) {
                when (v) {
                    is String -> valuesBundle.putString(k, v)
                    is Boolean -> valuesBundle.putBoolean(k, v)
                    is Int -> valuesBundle.putInt(k, v)
                    is Long -> valuesBundle.putLong(k, v)
                    is Float -> valuesBundle.putFloat(k, v)
                    is Set<*> -> {
                        @Suppress("UNCHECKED_CAST")
                        valuesBundle.putStringArrayList(k, ArrayList(v as Set<String>))
                    }
                }
            }
            val payload = Bundle().apply {
                putBoolean(LekhaniPrefsProvider.KEY_CLEAR, clearAll)
                putStringArrayList(LekhaniPrefsProvider.KEY_REMOVED, removed)
                putBundle(LekhaniPrefsProvider.KEY_VALUES, valuesBundle)
            }
            runCatching {
                context.contentResolver.call(
                    LekhaniPrefsProvider.contentUri(context),
                    LekhaniPrefsProvider.METHOD_APPLY_BATCH,
                    null,
                    payload,
                )
            }
            val snapshot = synchronized(listeners) { listeners.toList() }
            for (k in changedKeys) {
                for (l in snapshot) {
                    l.onSharedPreferenceChanged(this@RemoteSharedPreferences, k)
                }
            }
        }
    }
}
