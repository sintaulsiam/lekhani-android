package com.lekhani.android.data.emoji

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Persists recent and favorite emojis in Device Protected Storage.
 */
class EmojiRecentsManager(context: Context) {

    private val prefs = context
        .createDeviceProtectedStorageContext()
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val recentsList: MutableList<String> = mutableListOf()
    private val favoritesSet: MutableSet<String> = mutableSetOf()
    private val _recentsFlow = MutableStateFlow<List<String>>(emptyList())
    val recentsFlow: StateFlow<List<String>> = _recentsFlow.asStateFlow()
    private val _favoritesFlow = MutableStateFlow<List<String>>(emptyList())
    val favoritesFlow: StateFlow<List<String>> = _favoritesFlow.asStateFlow()

    init {
        val savedRecents = prefs.getString(KEY_RECENTS, "") ?: ""
        if (savedRecents.isNotEmpty()) {
            recentsList.addAll(
                savedRecents.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            )
        }
        _recentsFlow.value = recentsList.toList()

        val savedFavs = prefs.getStringSet(KEY_FAVORITES, emptySet()) ?: emptySet()
        favoritesSet.addAll(savedFavs)
        _favoritesFlow.value = favoritesSet.toList()
    }

    fun addRecent(emoji: String) {
        val trimmed = emoji.trim()
        if (trimmed.isEmpty()) return
        recentsList.remove(trimmed)
        recentsList.add(0, trimmed)
        if (recentsList.size > MAX_RECENTS) {
            recentsList.removeAt(recentsList.size - 1)
        }
        _recentsFlow.value = recentsList.toList()
        prefs.edit { putString(KEY_RECENTS, recentsList.joinToString(",")) }
    }

    fun removeRecent(emoji: String) {
        if (recentsList.remove(emoji.trim())) {
            _recentsFlow.value = recentsList.toList()
            prefs.edit { putString(KEY_RECENTS, recentsList.joinToString(",")) }
        }
    }

    fun clearRecents() {
        if (recentsList.isNotEmpty()) {
            recentsList.clear()
            _recentsFlow.value = emptyList()
            prefs.edit { remove(KEY_RECENTS) }
        }
    }

    fun getRecents(): List<String> = recentsList.toList()

    fun toggleFavorite(emoji: String): Boolean {
        val isFav = if (favoritesSet.contains(emoji)) {
            favoritesSet.remove(emoji)
            false
        } else {
            favoritesSet.add(emoji)
            true
        }
        _favoritesFlow.value = favoritesSet.toList()
        prefs.edit { putStringSet(KEY_FAVORITES, HashSet(favoritesSet)) }
        return isFav
    }

    var defaultSkinToneIndex: Int
        get() = prefs.getInt(KEY_DEFAULT_SKIN_TONE_INDEX, -1)
        set(value) = prefs.edit { putInt(KEY_DEFAULT_SKIN_TONE_INDEX, value) }

    fun isFavorite(emoji: String): Boolean = emoji in favoritesSet

    fun getFavorites(): List<String> = favoritesSet.toList()

    companion object {
        private const val PREFS_NAME = "lekhani_emoji_recents"
        private const val KEY_RECENTS = "recent_emojis"
        private const val KEY_FAVORITES = "favorite_emojis"
        private const val KEY_DEFAULT_SKIN_TONE_INDEX = "default_skin_tone_index"
        private const val MAX_RECENTS = 40
    }
}
