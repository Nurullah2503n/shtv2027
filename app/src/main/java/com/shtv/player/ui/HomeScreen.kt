package com.shtv.player.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.shtv.player.data.CustomPlaylistSource
import com.shtv.player.data.PlaylistPreferencesState
import com.shtv.player.model.MainSection
import com.shtv.player.model.MediaItem

@Composable
fun HomeScreen(viewModel: TvViewModel) {
    val items = viewModel.currentPlayableList()
    val groups = viewModel.availableGroups()
    val prefs = viewModel.prefsState
    var showPlaylistManager by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B0E14))
            .padding(14.dp)
    ) {
        // Üst Başlık ve Hızlı Liste/Yenile Butonları
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "SH TV PLAYER",
                    color = Color(0xFFD32F2F),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Aktif: ${viewModel.activeSourceLabel()} • ${viewModel.allItems.size} yayın",
                    color = Color(0xFFFFD54F),
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { showPlaylistManager = true },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFFD54F)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF3A4863)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.PlaylistAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Listeler", style = MaterialTheme.typography.labelLarge)
                }

                IconButton(
                    onClick = { viewModel.refreshCurrentPlaylist() },
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF172030))
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Yenile", tint = Color.White)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Arama Kutusu
        OutlinedTextField(
            value = viewModel.searchQuery,
            onValueChange = { viewModel.updateSearchQuery(it) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text("Kanal adı, grup veya numara ara...", color = Color(0xFF8B9BB4)) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color(0xFFFFD54F)) },
            trailingIcon = {
                if (viewModel.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                        Icon(Icons.Default.Clear, contentDescription = "Temizle", tint = Color.White)
                    }
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = Color(0xFFFFD54F),
                unfocusedBorderColor = Color(0xFF283449),
                focusedContainerColor = Color(0xFF121824),
                unfocusedContainerColor = Color(0xFF121824)
            ),
            shape = RoundedCornerShape(10.dp)
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Ana Bölümler
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(MainSection.entries) { section ->
                val selected = viewModel.selectedSection == section
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) Color(0xFFD32F2F) else Color(0xFF151D2B))
                        .border(
                            width = if (selected) 1.dp else 0.dp,
                            color = if (selected) Color(0xFFFFD54F) else Color.Transparent,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .clickable { viewModel.selectSection(section) }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = section.title,
                        color = Color.White,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Grup Filtreleri
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(groups) { grp ->
                val selected = viewModel.selectedGroup.equals(grp, ignoreCase = true)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) Color(0xFFFFD54F) else Color(0xFF111722))
                        .clickable { viewModel.selectGroup(grp) }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = grp,
                        color = if (selected) Color(0xFF0B0E14) else Color(0xFFB7C4D8),
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }

        // Durum veya Hata Mesajı
        if (viewModel.statusBanner != null) {
            Spacer(modifier = Modifier.height(8.dp))
            InfoBanner(
                text = viewModel.statusBanner!!,
                bgColor = Color(0xFF162C22),
                borderColor = Color(0xFF2E7D32),
                textColor = Color(0xFFA5D6A7),
                onDismiss = { viewModel.dismissBanner() }
            )
        }

        if (viewModel.errorBanner != null) {
            Spacer(modifier = Modifier.height(8.dp))
            InfoBanner(
                text = viewModel.errorBanner!!,
                bgColor = Color(0xFF2E1518),
                borderColor = Color(0xFFD32F2F),
                textColor = Color(0xFFFF8A80),
                onDismiss = { viewModel.dismissBanner() }
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        when {
            viewModel.isLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = Color(0xFFFFD54F))
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Yayın listesi yükleniyor...", color = Color.White)
                    }
                }
            }

            items.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (prefs.defaultPlaylistCleared && prefs.customPlaylists.isEmpty()) {
                                "Aktif liste yok. Yeni bir M3U/M3U8 listesi ekleyebilirsin."
                            } else {
                                "Bu bölümde gösterilecek kanal bulunamadı."
                            },
                            color = Color(0xFFB7C4D8)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { showPlaylistManager = true },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F))
                        ) {
                            Icon(Icons.Default.PlaylistAdd, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Liste Ekle / Yönet")
                        }
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(items, key = { it.id }) { item ->
                        ChannelRowCard(
                            item = item,
                            isFavorite = viewModel.isFavorite(item),
                            onClick = { viewModel.playItem(item) },
                            onToggleFavorite = { viewModel.toggleFavorite(item) }
                        )
                    }
                }
            }
        }
    }

    if (showPlaylistManager) {
        PlaylistManagerDialog(
            prefsState = prefs,
            onDismiss = { showPlaylistManager = false },
            onAddPlaylist = { name, url -> viewModel.addPlaylist(name, url) },
            onSelectSource = { id -> viewModel.selectPlaylistSource(id) },
            onRemoveCustom = { src -> viewModel.removeCustomPlaylist(src) },
            onClearAuto = { viewModel.clearAutomaticPlaylist() },
            onRestoreAuto = { viewModel.restoreAutomaticPlaylist() },
            onClearAll = { viewModel.clearAllLists() }
        )
    }
}

@Composable
private fun InfoBanner(
    text: String,
    bgColor: Color,
    borderColor: Color,
    textColor: Color,
    onDismiss: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = text,
            color = textColor,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
            Icon(Icons.Default.Close, contentDescription = "Kapat", tint = textColor, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun ChannelRowCard(
    item: MediaItem,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF141B29))
            .border(1.dp, Color(0xFF212B3E), RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "#${item.number}",
            color = Color(0xFFFFD54F),
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.width(46.dp)
        )

        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF0D121B)),
            contentAlignment = Alignment.Center
        ) {
            if (!item.logoUrl.isNullOrBlank()) {
                AsyncImage(
                    model = item.logoUrl,
                    contentDescription = item.title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().padding(4.dp)
                )
            } else {
                Icon(Icons.Default.LiveTv, contentDescription = null, tint = Color(0xFF6A7B99))
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${item.section.title} • ${item.group}",
                color = Color(0xFF94A3B8),
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        IconButton(onClick = onToggleFavorite) {
            Icon(
                imageVector = if (isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                contentDescription = "Favori",
                tint = if (isFavorite) Color(0xFFFFD54F) else Color(0xFF7D8DA6)
            )
        }
    }
}

@Composable
private fun PlaylistManagerDialog(
    prefsState: PlaylistPreferencesState,
    onDismiss: () -> Unit,
    onAddPlaylist: (name: String, url: String) -> Unit,
    onSelectSource: (sourceId: String) -> Unit,
    onRemoveCustom: (CustomPlaylistSource) -> Unit,
    onClearAuto: () -> Unit,
    onRestoreAuto: () -> Unit,
    onClearAll: () -> Unit
) {
    var nameInput by remember { mutableStateOf("") }
    var urlInput by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF121824),
        titleContentColor = Color.White,
        textContentColor = Color(0xFFD6E0F0),
        title = {
            Text(
                text = "M3U / M3U8 Listelerini Yönet",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Yeni Liste Ekleme Alanı
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF192233))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Yeni M3U / M3U8 Listesi Ekle",
                            color = Color(0xFFFFD54F),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelLarge
                        )

                        OutlinedTextField(
                            value = nameInput,
                            onValueChange = { nameInput = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            label = { Text("Liste Adı (Opsiyonel)") },
                            placeholder = { Text("Örn: Spor Listem") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = Color(0xFFFFD54F),
                                unfocusedBorderColor = Color(0xFF33415C)
                            )
                        )

                        OutlinedTextField(
                            value = urlInput,
                            onValueChange = {
                                urlInput = it
                                validationError = null
                            },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            label = { Text("M3U / M3U8 Bağlantısı") },
                            placeholder = { Text("https://.../liste.m3u8") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = Color(0xFFFFD54F),
                                unfocusedBorderColor = Color(0xFF33415C)
                            )
                        )

                        if (validationError != null) {
                            Text(
                                text = validationError!!,
                                color = Color(0xFFFF8A80),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }

                        Button(
                            onClick = {
                                val trimmed = urlInput.trim()
                                if (!trimmed.startsWith("http://", true) && !trimmed.startsWith("https://", true)) {
                                    validationError = "Lütfen http:// veya https:// ile başlayan geçerli bir adres girin."
                                } else {
                                    onAddPlaylist(nameInput, trimmed)
                                    nameInput = ""
                                    urlInput = ""
                                    validationError = null
                                    onDismiss()
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F))
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Listeyi Ekle ve Kullan")
                        }
                    }
                }

                // Otomatik Gelen Liste Bölümü
                item {
                    val autoActive = prefsState.activeSourceId == PlaylistPreferencesState.DEFAULT_SOURCE_ID &&
                        !prefsState.defaultPlaylistCleared

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF192233))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Otomatik Gelen Liste",
                            color = Color(0xFFFFD54F),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelLarge
                        )

                        if (!prefsState.defaultPlaylistCleared) {
                            Text(
                                text = if (autoActive) "Durum: Aktif" else "Durum: Kayıtlı (Pasif)",
                                color = if (autoActive) Color(0xFF81C784) else Color(0xFFB7C4D8),
                                style = MaterialTheme.typography.labelMedium
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (!autoActive) {
                                    OutlinedButton(
                                        onClick = {
                                            onSelectSource(PlaylistPreferencesState.DEFAULT_SOURCE_ID)
                                            onDismiss()
                                        }
                                    ) {
                                        Text("Aktif Et")
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        onClearAuto()
                                        onDismiss()
                                    },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFF8A80))
                                ) {
                                    Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Otomatik Listeyi Temizle")
                                }
                            }
                        } else {
                            Text(
                                text = "Otomatik liste temizlendi.",
                                color = Color(0xFFFF8A80),
                                style = MaterialTheme.typography.labelMedium
                            )
                            OutlinedButton(
                                onClick = {
                                    onRestoreAuto()
                                    onDismiss()
                                }
                            ) {
                                Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Otomatik Listeyi Geri Yükle")
                            }
                        }
                    }
                }

                // Eklenen Özel Listeler
                if (prefsState.customPlaylists.isNotEmpty()) {
                    item {
                        Text(
                            text = "Eklenen Listeler (${prefsState.customPlaylists.size})",
                            color = Color(0xFFFFD54F),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    items(prefsState.customPlaylists, key = { it.id }) { src ->
                        val isSelected = prefsState.activeSourceId == src.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) Color(0xFF26354F) else Color(0xFF172030))
                                .border(
                                    width = if (isSelected) 1.dp else 0.dp,
                                    color = if (isSelected) Color(0xFFFFD54F) else Color.Transparent,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable {
                                    onSelectSource(src.id)
                                    onDismiss()
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = src.name,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = src.url,
                                    color = Color(0xFF94A3B8),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { onRemoveCustom(src) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Listeyi Sil", tint = Color(0xFFFF8A80))
                            }
                        }
                    }
                }

                // Tüm Listeleri Sıfırlama
                item {
                    TextButton(
                        onClick = {
                            onClearAll()
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Tüm Listeleri Temizle", color = Color(0xFFFF8A80))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Kapat", color = Color(0xFFFFD54F))
            }
        }
    )
}
