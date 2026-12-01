package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.OfficialBasimChannel
import com.example.data.model.QasidaFilterMode
import com.example.data.model.QasidaPlaylist
import com.example.data.model.QasidaVideo
import com.example.ui.theme.DangerRose
import com.example.ui.theme.FerozaBright
import com.example.ui.theme.FerozaPrimary
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LiquidGlassCircleButton
import com.example.ui.theme.LiquidGlassPill
import com.example.ui.theme.ShrineGold
import com.example.ui.theme.ShrineGoldBright
import com.example.ui.theme.TextMutedLight
import com.example.ui.theme.TextPrimaryLight
import com.example.ui.theme.TextSecondaryLight
import com.example.ui.viewmodel.QasidasUiState

@Composable
fun QasidasScreen(
    state: QasidasUiState,
    onSelectFilter: (QasidaFilterMode) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onRemoteSearch: () -> Unit,
    onRefreshChannel: () -> Unit,
    onLoadMore: () -> Unit,
    onSelectPlaylist: (QasidaPlaylist) -> Unit,
    onBackFromPlaylist: () -> Unit,
    onPlayQasida: (QasidaVideo) -> Unit,
    onToggleFavorite: (QasidaVideo) -> Unit,
    modifier: Modifier = Modifier
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val listState = rememberLazyListState()
    val favoriteIds = remember(state.favorites) {
        state.favorites.map { it.videoId }.toHashSet()
    }
    val displayed = state.displayedVideos

    // Auto-load next official YouTube channel page as the user scrolls toward the bottom
    val shouldLoadMore by remember(displayed.size, state.hasMorePages, state.isLoadingMore) {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            state.hasMorePages && !state.isLoadingMore && displayed.isNotEmpty() && lastVisible >= displayed.size - 4
        }
    }
    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) onLoadMore()
    }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(
            top = 12.dp,
            bottom = if (state.currentQasida != null) 112.dp else 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Official Channel Hero Card
        item {
            LiquidGlassCard(
                goldAccent = true,
                contentPadding = PaddingValues(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = OfficialBasimChannel.CHANNEL_TITLE,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = ShrineGoldBright
                                )
                                Icon(
                                    imageVector = Icons.Filled.Verified,
                                    contentDescription = "قناة رسمية موثقة",
                                    tint = FerozaBright,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = "القناة الرسمية على يوتيوب (${OfficialBasimChannel.HANDLE}) • التشغيل داخل التطبيق",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondaryLight
                            )
                        }

                        LiquidGlassCircleButton(
                            onClick = onRefreshChannel,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("qasidas_refresh_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "تحديث القناة",
                                tint = FerozaBright
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LiquidGlassPill(
                            selected = true,
                            accentColor = FerozaPrimary,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = state.catalogSource.arabicBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = FerozaBright
                            )
                        }
                        if (displayed.isNotEmpty()) {
                            Text(
                                text = "${displayed.size} قصيدة محملة",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMutedLight
                            )
                        }
                    }
                }
            }
        }

        // 2. Search Bar (instant filter + remote search across full @BasimKarbalaei archive)
        item {
            LiquidGlassCard(contentPadding = PaddingValues(12.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = onSearchQueryChange,
                        singleLine = true,
                        placeholder = {
                            Text(
                                text = "ابحث عن أي قصيدة (مثلاً: قارورة، ما سامحك، يا عباس...)",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMutedLight
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                                tint = FerozaBright
                            )
                        },
                        trailingIcon = {
                            if (state.searchQuery.isNotBlank()) {
                                IconButton(
                                    onClick = { onSearchQueryChange("") },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "مسح البحث",
                                        tint = TextMutedLight
                                    )
                                }
                            }
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                keyboardController?.hide()
                                onRemoteSearch()
                            }
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = FerozaPrimary,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                            focusedTextColor = TextPrimaryLight,
                            unfocusedTextColor = TextPrimaryLight,
                            cursorColor = FerozaBright
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("qasidas_search_input")
                    )

                    if (state.searchQuery.isNotBlank()) {
                        LiquidGlassPill(
                            selected = true,
                            accentColor = ShrineGold,
                            onClick = {
                                keyboardController?.hide()
                                onRemoteSearch()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("qasidas_remote_search_button")
                        ) {
                            Text(
                                text = "البحث في كامل أرشيف قناة باسم الكربلائي عن \"${state.searchQuery.trim()}\"",
                                style = MaterialTheme.typography.labelLarge,
                                color = ShrineGoldBright,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 3. Filter Mode Pills
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(QasidaFilterMode.entries) { mode ->
                    val countSuffix = if (mode == QasidaFilterMode.FAVORITES && state.favorites.isNotEmpty()) {
                        " (${state.favorites.size})"
                    } else ""
                    LiquidGlassPill(
                        selected = state.activeFilter == mode,
                        accentColor = if (mode == QasidaFilterMode.PLAYLISTS) ShrineGold else FerozaPrimary,
                        onClick = { onSelectFilter(mode) },
                        modifier = Modifier.testTag("qasida_filter_${mode.name.lowercase()}")
                    ) {
                        Text(
                            text = mode.arabicLabel + countSuffix,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (state.activeFilter == mode) TextPrimaryLight else TextSecondaryLight
                        )
                    }
                }
            }
        }

        // Active Playlist Banner (when inside a selected playlist)
        val activePlaylist = state.selectedPlaylist
        if (activePlaylist != null && state.activeFilter == QasidaFilterMode.PLAYLISTS) {
            item {
                LiquidGlassCard(
                    accentGlowColor = ShrineGold,
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LiquidGlassCircleButton(
                            onClick = onBackFromPlaylist,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "العودة لقوائم التشغيل",
                                tint = ShrineGoldBright
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activePlaylist.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = ShrineGoldBright,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = activePlaylist.videoCountText.ifBlank { "قائمة تشغيل رسمية" },
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondaryLight
                            )
                        }
                    }
                }
            }
        }

        // Error/Offline status note
        state.errorMessage?.let { msg ->
            item {
                LiquidGlassCard(
                    accentGlowColor = ShrineGold,
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = ShrineGoldBright
                    )
                }
            }
        }

        // Content: Playlists Directory OR Qasida Videos List
        if (state.activeFilter == QasidaFilterMode.PLAYLISTS && state.selectedPlaylist == null) {
            if (state.isPlaylistsLoading) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = ShrineGoldBright)
                    }
                }
            } else {
                items(state.playlists, key = { it.playlistId }) { playlist ->
                    PlaylistGlassItem(
                        playlist = playlist,
                        onClick = { onSelectPlaylist(playlist) }
                    )
                }
            }
        } else if (state.isLoading) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(42.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(color = FerozaBright)
                        Text(
                            text = "جاري جلب القصائد من القناة الرسمية...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondaryLight
                        )
                    }
                }
            }
        } else if (displayed.isEmpty()) {
            item {
                LiquidGlassCard(contentPadding = PaddingValues(24.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlaylistPlay,
                            contentDescription = null,
                            tint = TextMutedLight,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = if (state.activeFilter == QasidaFilterMode.FAVORITES) {
                                "لا توجد قصائد في المفضلة بعد — اضغط على القلب لحفظ أي قصيدة"
                            } else {
                                "لم يتم العثور على نتائج مطابقة، جرّب البحث في أرشيف القناة"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondaryLight
                        )
                    }
                }
            }
        } else {
            items(displayed, key = { it.videoId }) { video ->
                val isCurrent = state.currentQasida?.videoId == video.videoId
                QasidaVideoGlassItem(
                    video = video,
                    isCurrent = isCurrent,
                    isPlaying = isCurrent && state.isPlaying,
                    isFavorite = video.videoId in favoriteIds,
                    onPlay = { onPlayQasida(video) },
                    onToggleFavorite = { onToggleFavorite(video) }
                )
            }

            if (state.hasMorePages && state.activeFilter != QasidaFilterMode.FAVORITES) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (state.isLoadingMore) {
                            CircularProgressIndicator(
                                color = FerozaBright,
                                modifier = Modifier.size(28.dp)
                            )
                        } else {
                            LiquidGlassPill(
                                selected = true,
                                accentColor = FerozaPrimary,
                                onClick = onLoadMore,
                                modifier = Modifier.testTag("qasidas_load_more_button")
                            ) {
                                Text(
                                    text = "تحميل المزيد من القصائد",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimaryLight
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QasidaVideoGlassItem(
    video: QasidaVideo,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isFavorite: Boolean,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    LiquidGlassCard(
        goldAccent = isCurrent,
        accentGlowColor = if (isCurrent) ShrineGoldBright else FerozaPrimary,
        contentPadding = PaddingValues(10.dp),
        onClick = onPlay,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("qasida_card_${video.videoId}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(126.dp)
                    .height(74.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF0A171F))
            ) {
                AsyncImage(
                    model = video.thumbnailUrl,
                    contentDescription = video.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            if (isCurrent) Color(0x55000000) else Color(0x28000000)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(
                                if (isCurrent) ShrineGold.copy(alpha = 0.88f)
                                else Color(0xAA061015)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.GraphicEq else Icons.Filled.PlayArrow,
                            contentDescription = "تشغيل القصيدة",
                            tint = if (isCurrent) Color(0xFF061015) else FerozaBright,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                if (video.durationText.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(5.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xCC061015))
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = video.durationText,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimaryLight
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (isCurrent) ShrineGoldBright else TextPrimaryLight,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                val meta = listOf(video.publishedText, video.viewCountText)
                    .filter { it.isNotBlank() }
                    .joinToString(" • ")
                Text(
                    text = meta.ifBlank { video.subtitle },
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondaryLight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = "تفضيل القصيدة",
                    tint = if (isFavorite) DangerRose else TextMutedLight
                )
            }
        }
    }
}

@Composable
private fun PlaylistGlassItem(
    playlist: QasidaPlaylist,
    onClick: () -> Unit
) {
    LiquidGlassCard(
        goldAccent = true,
        contentPadding = PaddingValues(12.dp),
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("qasida_playlist_${playlist.playlistId}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(96.dp)
                    .height(62.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF0A1D26)),
                contentAlignment = Alignment.Center
            ) {
                if (playlist.thumbnailUrl.isNotBlank()) {
                    AsyncImage(
                        model = playlist.thumbnailUrl,
                        contentDescription = playlist.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0x55061015)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlaylistPlay,
                        contentDescription = null,
                        tint = ShrineGoldBright,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = playlist.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimaryLight,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (playlist.videoCountText.isNotBlank()) {
                    Text(
                        text = playlist.videoCountText,
                        style = MaterialTheme.typography.labelSmall,
                        color = ShrineGoldBright
                    )
                }
            }
        }
    }
}
