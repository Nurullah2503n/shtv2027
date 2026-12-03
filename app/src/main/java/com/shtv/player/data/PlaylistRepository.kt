package com.shtv.player.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.shtv.player.model.MediaItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "shtv_prefs")

data class CustomPlaylistSource(
    val id: String,
    val name: String,
    val url: String
)

data class PlaylistPreferencesState(
    val defaultPlaylistCleared: Boolean = false,
    val customPlaylists: List<CustomPlaylistSource> = emptyList(),
    val activeSourceId: String = DEFAULT_SOURCE_ID,
    val favorites: Set<String> = emptySet(),
    val recentIds: List<String> = emptyList()
) {
    companion object {
        const val DEFAULT_SOURCE_ID = "default_auto_list"
    }
}

class PlaylistRepository(private val context: Context) {

    companion object {
        const val DEFAULT_PLAYLIST_URL = "https://tv-list.serlanhocamtekno2023.workers.dev/"

        private val KEY_DEFAULT_CLEARED = booleanPreferencesKey("default_playlist_cleared")
        private val KEY_CUSTOM_PLAYLISTS = stringPreferencesKey("custom_playlists_json")
        private val KEY_ACTIVE_SOURCE_ID = stringPreferencesKey("active_source_id")
        private val KEY_FAVORITES = stringPreferencesKey("favorites_csv")
        private val KEY_RECENTS = stringPreferencesKey("recents_csv")
    }

    val preferencesFlow: Flow<PlaylistPreferencesState> = context.dataStore.data.map { prefs ->
        val cleared = prefs[KEY_DEFAULT_CLEARED] ?: false
        val customList = decodeCustomPlaylists(prefs[KEY_CUSTOM_PLAYLISTS])
        val savedActiveId = prefs[KEY_ACTIVE_SOURCE_ID] ?: PlaylistPreferencesState.DEFAULT_SOURCE_ID

        val effectiveActiveId = when {
            savedActiveId == PlaylistPreferencesState.DEFAULT_SOURCE_ID && !cleared ->
                PlaylistPreferencesState.DEFAULT_SOURCE_ID
            customList.any { it.id == savedActiveId } -> savedActiveId
            !cleared -> PlaylistPreferencesState.DEFAULT_SOURCE_ID
            customList.isNotEmpty() -> customList.first().id
            else -> ""
        }

        val favs = prefs[KEY_FAVORITES]
            ?.split("||")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.toSet()
            ?: emptySet()

        val recents = prefs[KEY_RECENTS]
            ?.split("||")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?: emptyList()

        PlaylistPreferencesState(
            defaultPlaylistCleared = cleared,
            customPlaylists = customList,
            activeSourceId = effectiveActiveId,
            favorites = favs,
            recentIds = recents
        )
    }

    suspend fun addCustomPlaylist(name: String, rawUrl: String): Result<CustomPlaylistSource> {
        val cleanUrl = rawUrl.trim()
        if (!cleanUrl.startsWith("http://", ignoreCase = true) &&
            !cleanUrl.startsWith("https://", ignoreCase = true)
        ) {
            return Result.failure(IllegalArgumentException("Geçerli bir http:// veya https:// M3U/M3U8 bağlantısı girin."))
        }

        val cleanName = name.trim().ifEmpty {
            cleanUrl.substringAfterLast("/").substringBefore("?").ifBlank { "Özel Liste" }
        }

        val newSource = CustomPlaylistSource(
            id = "custom_${System.currentTimeMillis()}",
            name = cleanName,
            url = cleanUrl
        )

        context.dataStore.edit { prefs ->
            val current = decodeCustomPlaylists(prefs[KEY_CUSTOM_PLAYLISTS]).toMutableList()
            current.removeAll { it.url.equals(cleanUrl, ignoreCase = true) }
            current.add(0, newSource)
            prefs[KEY_CUSTOM_PLAYLISTS] = encodeCustomPlaylists(current)
            prefs[KEY_ACTIVE_SOURCE_ID] = newSource.id
        }
        return Result.success(newSource)
    }

    suspend fun removeCustomPlaylist(sourceId: String) {
        context.dataStore.edit { prefs ->
            val cleared = prefs[KEY_DEFAULT_CLEARED] ?: false
            val current = decodeCustomPlaylists(prefs[KEY_CUSTOM_PLAYLISTS]).filterNot { it.id == sourceId }
            prefs[KEY_CUSTOM_PLAYLISTS] = encodeCustomPlaylists(current)

            if (prefs[KEY_ACTIVE_SOURCE_ID] == sourceId) {
                prefs[KEY_ACTIVE_SOURCE_ID] = if (!cleared) {
                    PlaylistPreferencesState.DEFAULT_SOURCE_ID
                } else {
                    current.firstOrNull()?.id ?: ""
                }
            }
        }
    }

    suspend fun selectSource(sourceId: String) {
        context.dataStore.edit { prefs ->
            if (sourceId == PlaylistPreferencesState.DEFAULT_SOURCE_ID) {
                prefs[KEY_DEFAULT_CLEARED] = false
            }
            prefs[KEY_ACTIVE_SOURCE_ID] = sourceId
        }
    }

    suspend fun clearAutomaticPlaylist() {
        context.dataStore.edit { prefs ->
            val currentCustom = decodeCustomPlaylists(prefs[KEY_CUSTOM_PLAYLISTS])
            prefs[KEY_DEFAULT_CLEARED] = true
            if (prefs[KEY_ACTIVE_SOURCE_ID].isNullOrBlank() ||
                prefs[KEY_ACTIVE_SOURCE_ID] == PlaylistPreferencesState.DEFAULT_SOURCE_ID
            ) {
                prefs[KEY_ACTIVE_SOURCE_ID] = currentCustom.firstOrNull()?.id ?: ""
            }
        }
    }

    suspend fun restoreAutomaticPlaylist() {
        context.dataStore.edit { prefs ->
            prefs[KEY_DEFAULT_CLEARED] = false
            prefs[KEY_ACTIVE_SOURCE_ID] = PlaylistPreferencesState.DEFAULT_SOURCE_ID
        }
    }

    suspend fun clearAllListsAndHistory() {
        context.dataStore.edit { prefs ->
            prefs[KEY_DEFAULT_CLEARED] = true
            prefs[KEY_CUSTOM_PLAYLISTS] = "[]"
            prefs[KEY_ACTIVE_SOURCE_ID] = ""
            prefs[KEY_RECENTS] = ""
        }
    }

    suspend fun toggleFavorite(itemId: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[KEY_FAVORITES]
                ?.split("||")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?.toMutableSet()
                ?: mutableSetOf()

            if (!current.add(itemId)) {
                current.remove(itemId)
            }
            prefs[KEY_FAVORITES] = current.joinToString("||")
        }
    }

    suspend fun addRecent(itemId: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[KEY_RECENTS]
                ?.split("||")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() && it != itemId }
                ?.toMutableList()
                ?: mutableListOf()

            current.add(0, itemId)
            prefs[KEY_RECENTS] = current.take(30).joinToString("||")
        }
    }

    suspend fun fetchPlaylistItems(url: String): Result<List<MediaItem>> = withContext(Dispatchers.IO) {
        try {
            val conn = (URL(url.trim()).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = 12_000
                readTimeout = 20_000
                setRequestProperty("User-Agent", "VLC/3.0.20 LibVLC/3.0.20")
                setRequestProperty("Accept", "*/*")
            }

            val code = conn.responseCode
            if (code !in 200..299) {
                return@withContext Result.failure(IllegalStateException("Liste sunucusu HTTP $code döndürdü."))
            }

            val rawBody = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val items = M3uParser.parse(rawBody)
            if (items.isEmpty()) {
                return@withContext Result.failure(IllegalStateException("Bu bağlantıda oynatılabilir M3U/M3U8 yayını bulunamadı."))
            }

            Result.success(items)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun decodeCustomPlaylists(rawJson: String?): List<CustomPlaylistSource> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(rawJson)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val name = obj.optString("name").takeIf { it.isNotBlank() } ?: "Özel Liste"
                    val url = obj.optString("url").takeIf { it.isNotBlank() } ?: continue
                    add(CustomPlaylistSource(id = id, name = name, url = url))
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun encodeCustomPlaylists(list: List<CustomPlaylistSource>): String {
        val arr = JSONArray()
        list.forEach { src ->
            arr.put(
                JSONObject().apply {
                    put("id", src.id)
                    put("name", src.name)
                    put("url", src.url)
                }
            )
        }
        return arr.toString()
    }
}
