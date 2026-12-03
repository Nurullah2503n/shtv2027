package com.shtv.player.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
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

private val StudioBg = Color(0xFF07090F)
private val ElevatedPanel = Color(0xFF0E1320)
private val CardSurface = Color(0xFF131B2E)
private val CardSurfaceAlt = Color(0xFF19233B)
private val BorderSubtle = Color(0xFF23304A)
private val LiveAccentRed = Color(0xFFE11D48)
private val LiveAccentRedBright = Color(0xFFF43F5E)
private val BroadcastGold = Color(0xFFFBBF24)
private val TextPrimary = Color(0xFFF8FAFC)
private val TextSecondary = Color(0xFF94A3B8)
private val LiveBadgeGreen = Color(0xFF10B981)

@Composable
fun HomeScreen(viewModel: TvViewModel) {
    val items = viewModel.currentPlayableList()
    val groups = viewModel.availableGroups()
    val prefs = viewModel.prefsState
    var showPlaylistManager by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0C1220),
                        StudioBg
                    )
                )
            )
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(ElevatedPanel)
                .border(1.dp, BorderSubtle, RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(LiveAccentRed)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "LIVE",
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column {
                    Text(
                        text = "SH TV PLAYER",
                        color = TextPrimary,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${viewModel.activeSourceLabel()} • ${items.size} / ${viewModel.allItems.size} kanal",
                        color = BroadcastGold,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { showPlaylistManager = true },
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = CardSurfaceAlt,
                        contentColor = BroadcastGold
                    ),
                    border = BorderStroke(1.dp, BroadcastGold.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Default.PlaylistAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Listeler")
                }

                IconButton(
                    onClick = { viewModel.refreshCurrentPlaylist() },
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(CardSurfaceAlt)
                        .border(1.dp, BorderSubtle, RoundedCornerShape(10.dp))
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Yenile", tint = TextPrimary)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = viewModel.searchQuery,
            onValueChange = { viewModel.updateSearchQuery(it) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = {
                Text(
                    "Kanal adı, kategori veya kanal no ara...",
                    color = TextSecondary
                )
            },
            leadingIcon = {
                Icon(Icons.Default.Search, contentDescription = null, tint = BroadcastGold)
            },
            trailingIcon = {
                if (viewModel.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                        Icon(Icons.Default.Clear, contentDescription = "Temizle", tint = TextPrimary)
                    }
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                focusedBorderColor = BroadcastGold,
                unfocusedBorderColor = BorderSubtle,
                focusedContainerColor = ElevatedPanel,
                unfocusedContainerColor = ElevatedPanel
            ),
            shape = RoundedCornerShape(12.dp)
        )

        Spacer(modifier = Modifier.height(10.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(MainSection.entries) { section ->
                val selected = viewModel.selectedSection == section
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) LiveAccentRed else CardSurface)
                        .border(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) BroadcastGold else BorderSubtle,
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable { viewModel.selectSection(section) }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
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

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(groups) { grp ->
                val selected = viewModel.selectedGroup.equals(grp, ignoreCase = true)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) BroadcastGold else ElevatedPanel)
                        .border(
                            width = 1.dp,
                            color = if (selected) BroadcastGold else BorderSubtle,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .clickable { viewModel.selectGroup(grp) }
                        .padding(horizontal = 11.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = grp,
                        color = if (selected) Color(0xFF090C12) else TextSecondary,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }

        if (viewModel.statusBanner != null) {
            Spacer(modifier = Modifier.height(8.dp))
            InfoBanner(
                text = viewModel.statusBanner!!,
                bgColor = Color(0xFF0E291E),
                borderColor = LiveBadgeGreen,
                textColor = Color(0xFFA7F3D0),
                onDismiss = { viewModel.dismissBanner() }
            )
        }

        if (viewModel.errorBanner != null) {
            Spacer(modifier = Modifier.height(8.dp))
            InfoBanner(
                text = viewModel.errorBanner!!,
                bgColor = Color(0xFF2A0E16),
                borderColor = LiveAccentRedBright,
                textColor = Color(0xFFFECDD3),
                onDismiss = { viewModel.dismissBanner() }
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        when {
            viewModel.isLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = BroadcastGold)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Yayın listesi yükleniyor...", color = TextPrimary)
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
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { showPlaylistManager = true },
                            colors = ButtonDefaults.buttonColors(containerColor = LiveAccentRed)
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
            style = MaterialTheme.typography.bodyMedium,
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
    var isFocused by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (isFocused) CardSurfaceAlt else CardSurface)
            .border(
                width = if (isFocused) 2.dp else 1.dp,
                color = if (isFocused) BroadcastGold else BorderSubtle,
                shape = RoundedCornerShape(12.dp)
            )
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(50.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(ElevatedPanel)
                .padding(vertical = 5.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "#${item.number}",
                color = BroadcastGold,
                fontWeight = FontWeight.ExtraBold,
                style = MaterialTheme.typography.labelLarge
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(StudioBg)
                .border(1.dp, BorderSubtle, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (!item.logoUrl.isNullOrBlank()) {
                AsyncImage(
                    model = item.logoUrl,
                    contentDescription = item.title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().padding(5.dp)
                )
            } else {
                Icon(Icons.Default.LiveTv, contentDescription = null, tint = TextSecondary)
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                color = TextPrimary,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${item.section.title} • ${item.group}",
                color = TextSecondary,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (isFocused) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(LiveAccentRed)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "İZLE",
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
        }

        IconButton(onClick = onToggleFavorite) {
            Icon(
                imageVector = if (isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                contentDescription = "Favori",
                tint = if (isFavorite) BroadcastGold else TextSecondary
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
        containerColor = ElevatedPanel,
        titleContentColor = TextPrimary,
        textContentColor = TextPrimary,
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
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(CardSurface)
                            .border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Yeni M3U / M3U8 Listesi Ekle",
                            color = BroadcastGold,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelLarge
                        )

                        OutlinedTextField(
                            value = nameInput,
                            onValueChange = { nameInput = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            label = { Text("Liste Adı (Opsiyonel)") },
                            placeholder = { Text("Örn: Spor Kanalları") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedBorderColor = BroadcastGold,
                                unfocusedBorderColor = BorderSubtle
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
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedBorderColor = BroadcastGold,
                                unfocusedBorderColor = BorderSubtle
                            )
                        )

                        if (validationError != null) {
                            Text(
                                text = validationError!!,
                                color = LiveAccentRedBright,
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
                            colors = ButtonDefaults.buttonColors(containerColor = LiveAccentRed)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Listeyi Ekle ve Kullan")
                        }
                    }
                }

                item {
                    val autoActive = prefsState.activeSourceId == PlaylistPreferencesState.DEFAULT_SOURCE_ID &&
                        !prefsState.defaultPlaylistCleared

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(CardSurface)
                            .border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Otomatik Gelen Liste",
                            color = BroadcastGold,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelLarge
                        )

                        if (!prefsState.defaultPlaylistCleared) {
                            Text(
                                text = if (autoActive) "Durum: Aktif" else "Durum: Kayıtlı (Pasif)",
                                color = if (autoActive) LiveBadgeGreen else TextSecondary,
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
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = LiveAccentRedBright)
                                ) {
                                    Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Otomatik Listeyi Temizle")
                                }
                            }
                        } else {
                            Text(
                                text = "Otomatik liste temizlendi.",
                                color = LiveAccentRedBright,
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

                if (prefsState.customPlaylists.isNotEmpty()) {
                    item {
                        Text(
                            text = "Eklenen Listeler (${prefsState.customPlaylists.size})",
                            color = BroadcastGold,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    items(prefsState.customPlaylists, key = { it.id }) { src ->
                        val isSelected = prefsState.activeSourceId == src.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) CardSurfaceAlt else ElevatedPanel)
                                .border(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) BroadcastGold else BorderSubtle,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable {
                                    onSelectSource(src.id)
                                    onDismiss()
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = src.name,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = src.url,
                                    color = TextSecondary,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { onRemoveCustom(src) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Listeyi Sil", tint = LiveAccentRedBright)
                            }
                        }
                    }
                }

                item {
                    TextButton(
                        onClick = {
                            onClearAll()
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Tüm Listeleri Temizle", color = LiveAccentRedBright)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Kapat", color = BroadcastGold)
            }
        }
    )
}
