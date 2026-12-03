package com.shtv.player.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.shtv.player.data.CustomPlaylistSource
import com.shtv.player.data.PlaylistPreferencesState
import com.shtv.player.data.PlaylistRepository
import com.shtv.player.model.MainSection
import com.shtv.player.model.MediaItem
import kotlinx.coroutines.launch

class TvViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = PlaylistRepository(application.applicationContext)

    var allItems by mutableStateOf<List<MediaItem>>(emptyList())
        private set

    var isLoading by mutableStateOf(false)
        private set

    var statusBanner by mutableStateOf<String?>(null)
        private set

    var errorBanner by mutableStateOf<String?>(null)
        private set

    var prefsState by mutableStateOf(PlaylistPreferencesState())
        private set

    var selectedSection by mutableStateOf(MainSection.LIVE_TV)
        private set

    var selectedGroup by mutableStateOf("Tümü")
        private set

    var searchQuery by mutableStateOf("")
        private set

    var currentPlayingItem by mutableStateOf<MediaItem?>(null)
        private set

    private var lastLoadedUrl: String? = null

    init {
        viewModelScope.launch {
            repository.preferencesFlow.collect { state ->
                prefsState = state
                val activeUrl = resolveActiveUrl(state)
                if (activeUrl.isNullOrBlank()) {
                    lastLoadedUrl = null
                    allItems = emptyList()
                    isLoading = false
                    errorBanner = if (state.defaultPlaylistCleared && state.customPlaylists.isEmpty()) {
                        "Otomatik liste temizlendi ve ekli özel liste bulunmuyor. Yeni bir M3U/M3U8 listesi ekleyebilir veya otomatik listeyi geri yükleyebilirsin."
                    } else {
                        null
                    }
                } else if (activeUrl != lastLoadedUrl) {
                    loadFromUrl(activeUrl)
                }
            }
        }
    }

    private fun resolveActiveUrl(state: PlaylistPreferencesState): String? {
        if (state.activeSourceId == PlaylistPreferencesState.DEFAULT_SOURCE_ID && !state.defaultPlaylistCleared) {
            return PlaylistRepository.DEFAULT_PLAYLIST_URL
        }
        val matchedCustom = state.customPlaylists.firstOrNull { it.id == state.activeSourceId }
        if (matchedCustom != null) {
            return matchedCustom.url
        }
        if (!state.defaultPlaylistCleared) {
            return PlaylistRepository.DEFAULT_PLAYLIST_URL
        }
        return state.customPlaylists.firstOrNull()?.url
    }

    fun activeSourceLabel(): String {
        val state = prefsState
        if (state.activeSourceId == PlaylistPreferencesState.DEFAULT_SOURCE_ID && !state.defaultPlaylistCleared) {
            return "Otomatik Liste"
        }
        val custom = state.customPlaylists.firstOrNull { it.id == state.activeSourceId }
        if (custom != null) {
            return custom.name
        }
        if (state.defaultPlaylistCleared) {
            return "Liste Temizlendi"
        }
        return "Otomatik Liste"
    }

    fun selectSection(section: MainSection) {
        selectedSection = section
        selectedGroup = "Tümü"
    }

    fun selectGroup(group: String) {
        selectedGroup = group
    }

    fun updateSearchQuery(query: String) {
        searchQuery = query
    }

    fun refreshCurrentPlaylist() {
        val activeUrl = resolveActiveUrl(prefsState)
        if (activeUrl.isNullOrBlank()) {
            errorBanner = "Yenilenecek aktif liste bulunmuyor."
            return
        }
        viewModelScope.launch {
            loadFromUrl(activeUrl, force = true)
        }
    }

    fun addPlaylist(name: String, url: String) {
        viewModelScope.launch {
            val res = repository.addCustomPlaylist(name, url)
            res.onSuccess { added ->
                statusBanner = "\"${added.name}\" listesi eklendi ve aktifleştirildi."
                errorBanner = null
                loadFromUrl(added.url, force = true)
            }.onFailure { err ->
                errorBanner = err.message ?: "Liste eklenemedi."
            }
        }
    }

    fun selectPlaylistSource(sourceId: String) {
        viewModelScope.launch {
            statusBanner = null
            errorBanner = null
            repository.selectSource(sourceId)
        }
    }

    fun removeCustomPlaylist(source: CustomPlaylistSource) {
        viewModelScope.launch {
            repository.removeCustomPlaylist(source.id)
            statusBanner = "\"${source.name}\" listesi silindi."
        }
    }

    fun clearAutomaticPlaylist() {
        viewModelScope.launch {
            lastLoadedUrl = null
            allItems = emptyList()
            currentPlayingItem = null
            repository.clearAutomaticPlaylist()
            statusBanner = "Otomatik liste temizlendi."
            errorBanner = null
        }
    }

    fun restoreAutomaticPlaylist() {
        viewModelScope.launch {
            errorBanner = null
            repository.restoreAutomaticPlaylist()
            statusBanner = "Otomatik liste geri yüklendi."
        }
    }

    fun clearAllLists() {
        viewModelScope.launch {
            lastLoadedUrl = null
            allItems = emptyList()
            currentPlayingItem = null
            repository.clearAllListsAndHistory()
            statusBanner = "Tüm listeler temizlendi."
            errorBanner = null
        }
    }

    fun dismissBanner() {
        statusBanner = null
        errorBanner = null
    }

    fun toggleFavorite(item: MediaItem) {
        viewModelScope.launch {
            repository.toggleFavorite(item.id)
        }
    }

    fun isFavorite(item: MediaItem): Boolean = prefsState.favorites.contains(item.id)

    fun playItem(item: MediaItem) {
        currentPlayingItem = item
        viewModelScope.launch {
            repository.addRecent(item.id)
        }
    }

    fun playByNumber(number: Int): Boolean {
        val match = currentPlayableList().firstOrNull { it.number == number }
            ?: allItems.firstOrNull { it.number == number }
        return if (match != null) {
            playItem(match)
            true
        } else {
            false
        }
    }

    fun playNextChannel() {
        val list = currentPlayableList()
        if (list.isEmpty()) return
        val current = currentPlayingItem ?: return
        val idx = list.indexOfFirst { it.id == current.id }
        val nextIdx = if (idx < 0) 0 else (idx + 1) % list.size
        playItem(list[nextIdx])
    }

    fun playPreviousChannel() {
        val list = currentPlayableList()
        if (list.isEmpty()) return
        val current = currentPlayingItem ?: return
        val idx = list.indexOfFirst { it.id == current.id }
        val prevIdx = if (idx <= 0) list.lastIndex else idx - 1
        playItem(list[prevIdx])
    }

    fun closePlayer() {
        currentPlayingItem = null
    }

    fun availableGroups(): List<String> {
        val base = sectionItems(selectedSection)
        val groups = base.map { it.group.trim() }.filter { it.isNotEmpty() }.distinct().sorted()
        return listOf("Tümü") + groups
    }

    fun currentPlayableList(): List<MediaItem> {
        val base = sectionItems(selectedSection)
        val groupFiltered = if (selectedGroup == "Tümü") {
            base
        } else {
            base.filter { it.group.equals(selectedGroup, ignoreCase = true) }
        }
        val q = searchQuery.trim()
        if (q.isEmpty()) return groupFiltered
        return groupFiltered.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.group.contains(q, ignoreCase = true) ||
                it.number.toString() == q
        }
    }

    private fun sectionItems(section: MainSection): List<MediaItem> {
        return when (section) {
            MainSection.FAVORITES -> allItems.filter { prefsState.favorites.contains(it.id) }
            MainSection.RECENTS -> {
                val mapById = allItems.associateBy { it.id }
                prefsState.recentIds.mapNotNull { mapById[it] }
            }
            else -> allItems.filter { it.section == section }
        }
    }

    private suspend fun loadFromUrl(url: String, force: Boolean = false) {
        if (!force && url == lastLoadedUrl && allItems.isNotEmpty()) return
        isLoading = true
        errorBanner = null
        val result = repository.fetchPlaylistItems(url)
        result.onSuccess { items ->
            lastLoadedUrl = url
            allItems = items
            errorBanner = null
        }.onFailure { err ->
            errorBanner = err.message ?: "Liste yüklenirken hata oluştu."
        }
        isLoading = false
    }
}
