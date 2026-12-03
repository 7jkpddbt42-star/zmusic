package com.musicbox.app.ui.home

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.musicbox.app.data.NetEaseSession
import com.musicbox.app.model.PlaylistSummary
import com.musicbox.app.model.Song
import com.musicbox.app.ui.components.Entrance
import com.musicbox.app.ui.components.GlassPill
import com.musicbox.app.ui.components.MusicIcons
import com.musicbox.app.ui.theme.ArtworkImage
import com.musicbox.app.ui.theme.THUMB_EDGE_PX

/**
 * 「发现」页：借鉴 Melodia 首页的版式重新编排。
 *
 * 结构：品牌栏（头像 / 居中 Logo / 刷新）→ 大搜索框 → 每日推荐横滑 → 最近播放横滑 →
 * 我的歌单横滑（私人 FM、我喜欢的排在最前）。
 *
 * 交互逻辑与 Melodia 一致：整页竖向滚动，各区块内部独立横向滚动；
 * 点歌卡片直接播放，点区块标题查看详情，右侧动作进入「更多 / 播放全部」。
 * 配色仍沿用应用本身的冷调主题与液态玻璃，不改播放页。
 */
@Composable
fun HomeScreen(
    state: HomeUiState,
    session: NetEaseSession,
    history: List<Song>,
    fmLoading: Boolean,
    nowPlayingSongId: Long?,
    onLogin: () -> Unit,
    onRefresh: () -> Unit,
    onPlayFm: () -> Unit,
    onOpenTarget: (PlaylistTarget) -> Unit,
    onOpenPlaylists: () -> Unit,
    onOpenHistory: () -> Unit,
    onPlayList: (List<Song>, Int) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenMine: () -> Unit,
    modifier: Modifier = Modifier,
    // 页面状态由主壳层持有：切走再切回来时滚动位置保留、入场动画不重播
    scrollState: ScrollState = rememberScrollState(),
    animateEntrance: Boolean = true,
) {
    val dailyTarget = PlaylistTarget(
        title = "每日推荐",
        coverUrl = state.daily.firstOrNull()?.coverUrl,
        subtitle = "${state.daily.size} 首",
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState),
    ) {
        // 品牌栏 + 搜索
        Entrance(index = 0, animate = animateEntrance) {
            Column(modifier = Modifier.padding(horizontal = 18.dp)) {
                HomeTopBar(
                    loading = state.loading,
                    onRefresh = onRefresh,
                    onOpenMine = onOpenMine,
                )
                Spacer(modifier = Modifier.height(16.dp))
                SearchBar(onClick = onOpenSearch)
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // 每日推荐：标题可点进详情，右侧「播放全部」
        Entrance(index = 1, animate = animateEntrance) {
            DailySection(
                state = state,
                nowPlayingSongId = nowPlayingSongId,
                onOpen = { if (state.daily.isNotEmpty()) onOpenTarget(dailyTarget) },
                onPlayAll = { if (state.daily.isNotEmpty()) onPlayList(state.daily, 0) },
                onPlay = { index -> onPlayList(state.daily, index) },
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // 最近播放：有历史才出现
        if (history.isNotEmpty()) {
            Entrance(index = 2, animate = animateEntrance) {
                SectionHeader(title = "最近播放") {
                    MoreAction(text = "更多", onClick = onOpenHistory)
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Entrance(index = 3, animate = animateEntrance) {
                RecentRow(
                    history = history,
                    nowPlayingSongId = nowPlayingSongId,
                    onPlay = { index -> onPlayList(history, index) },
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
        }

        // 我的歌单：私人 FM 与「我喜欢的」固定排在最前，未登录时补一张登录卡
        Entrance(index = 4, animate = animateEntrance) {
            SectionHeader(title = "我的歌单") {
                if (session.isLoggedIn) {
                    MoreAction(text = "全部", onClick = onOpenPlaylists)
                } else {
                    MoreAction(text = "登录", onClick = onLogin)
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Entrance(index = 5, animate = animateEntrance) {
            PlaylistRow(
                state = state,
                session = session,
                fmLoading = fmLoading,
                onPlayFm = onPlayFm,
                onLogin = onLogin,
                onOpenPlaylists = onOpenPlaylists,
                onOpenTarget = onOpenTarget,
            )
        }

        // 底部多留一点：迷你条与导航胶囊悬浮在内容之上，最后一行文字不至于贴边
        Spacer(modifier = Modifier.height(40.dp))
    }
}

/** 顶部品牌栏：左头像进「我的」，中间居中 Logo，右侧刷新。 */
@Composable
private fun HomeTopBar(
    loading: Boolean,
    onRefresh: () -> Unit,
    onOpenMine: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxWidth().padding(top = 14.dp)) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(38.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.60f))
                .border(
                    width = 0.5.dp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                    shape = CircleShape,
                )
                .clickable(onClick = onOpenMine),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = MusicIcons.Person,
                contentDescription = "我的",
                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                modifier = Modifier.size(19.dp),
            )
        }

        // 品牌字标：用主题主色，和 Melodia 的居中 Logo 一个位置关系
        Text(
            text = "z-music",
            modifier = Modifier.align(Alignment.Center),
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp,
            color = MaterialTheme.colorScheme.primary,
        )

        GlassPill(
            onClick = onRefresh,
            modifier = Modifier.align(Alignment.CenterEnd),
            tint = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(13.dp),
                    strokeWidth = 1.8.dp,
                    color = MaterialTheme.colorScheme.primary,
                )
            } else {
                Text(
                    text = "刷新",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
                )
            }
        }
    }
}

/** 搜索栏：点一下直接跳到搜索页，不在首页塞输入框。 */
@Composable
private fun SearchBar(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(46.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f))
            // 主色细描边：呼应 Melodia 搜索框的强调色轮廓，但在深色底上更克制
            .border(
                width = 0.8.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.20f),
                shape = RoundedCornerShape(16.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = MusicIcons.Search,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
            modifier = Modifier.size(19.dp),
        )
        Spacer(modifier = Modifier.width(9.dp))
        Text(
            text = "搜索歌曲、歌手或歌单",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** 区块标题：主色大标题，右侧放动作。点标题可进详情（由调用方决定是否可点）。 */
@Composable
private fun SectionHeader(
    title: String,
    onTitleClick: (() -> Unit)? = null,
    action: (@Composable RowScope.() -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = if (onTitleClick != null) {
                Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onTitleClick)
                    .padding(vertical = 2.dp)
            } else {
                Modifier.padding(vertical = 2.dp)
            },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                // 中文标题给一点字距，避免大字号下显得挤
                letterSpacing = 0.3.sp,
                color = MaterialTheme.colorScheme.primary,
            )
            if (onTitleClick != null) {
                Icon(
                    imageVector = MusicIcons.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Spacer(modifier = Modifier.weight(1f))
        action?.invoke(this)
    }
}

/** 「更多 ›」：区块右侧的轻量动作。 */
@Composable
private fun MoreAction(text: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Icon(
            imageVector = MusicIcons.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(14.dp),
        )
    }
}

/** 「播放全部」小胶囊：主色浅底，和区块标题区分开。 */
@Composable
private fun PlayAllPill(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = MusicIcons.Play,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(12.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = "播放全部",
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

/** 每日推荐：横向歌曲卡，点单卡直接播放。 */
@Composable
private fun DailySection(
    state: HomeUiState,
    nowPlayingSongId: Long?,
    onOpen: () -> Unit,
    onPlayAll: () -> Unit,
    onPlay: (Int) -> Unit,
) {
    // 注意：本函数会被 Entrance 的 Box 直接承载，多条兄弟节点必须自己用 Column 排，
    // 否则标题、间距和列表会在 Box 里重叠。
    Column {
        SectionHeader(
            title = "每日推荐",
            onTitleClick = if (state.daily.isNotEmpty()) onOpen else null,
            action = if (state.daily.isNotEmpty()) {
                { PlayAllPill(onClick = onPlayAll) }
            } else {
                null
            },
        )
        Spacer(modifier = Modifier.height(12.dp))

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.daily.isEmpty()) {
                item(key = "placeholder") {
                    PlaceholderCard(
                        loading = state.loading,
                        text = if (state.loading) "正在为你准备" else "暂无推荐",
                    )
                }
            } else {
                itemsIndexed(state.daily, key = { _, song -> song.id }) { index, song ->
                    SongCard(
                        song = song,
                        isPlaying = song.id == nowPlayingSongId,
                        onClick = { onPlay(index) },
                    )
                }
            }
        }
    }
}

/** 最近播放：Melodia 的 History 行，封面卡只放歌名。 */
@Composable
private fun RecentRow(
    history: List<Song>,
    nowPlayingSongId: Long?,
    onPlay: (Int) -> Unit,
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        itemsIndexed(
            items = history.take(CARD_PREVIEW),
            key = { _, song -> song.id },
        ) { index, song ->
            Column(
                modifier = Modifier
                    .width(124.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onPlay(index) },
            ) {
                Box(modifier = Modifier.size(124.dp)) {
                    ArtworkImage(
                        url = song.coverUrl,
                        modifier = Modifier
                            .matchParentSize()
                            .clip(RoundedCornerShape(16.dp)),
                        maxEdgePx = THUMB_EDGE_PX,
                    )
                    if (song.id == nowPlayingSongId) {
                        NowPlayingBadge()
                    }
                }
                Spacer(modifier = Modifier.height(7.dp))
                Text(
                    text = song.name,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = song.artists.joinToString(" / "),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** 歌单行：私人 FM、我喜欢的、登录卡、用户歌单，统一横向排列。 */
@Composable
private fun PlaylistRow(
    state: HomeUiState,
    session: NetEaseSession,
    fmLoading: Boolean,
    onPlayFm: () -> Unit,
    onLogin: () -> Unit,
    onOpenPlaylists: () -> Unit,
    onOpenTarget: (PlaylistTarget) -> Unit,
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 私人 FM：品牌色渐变封面 + 电台图标
        item(key = "fm") {
            SpecialCard(
                title = "私人 FM",
                subtitle = if (fmLoading) "正在加载…" else "根据口味随机播放",
                icon = MusicIcons.Speed,
                loading = fmLoading,
                onClick = onPlayFm,
            )
        }

        // 我喜欢的音乐
        item(key = "liked") {
            if (session.isLoggedIn) {
                LikedCard(
                    liked = state.liked,
                    onClick = {
                        onOpenTarget(
                            PlaylistTarget(
                                title = "我喜欢的音乐",
                                coverUrl = state.liked?.coverUrl,
                                subtitle = state.liked?.let { "${it.trackCount} 首" } ?: "",
                                playlistId = state.liked?.id,
                                isLiked = true,
                            ),
                        )
                    },
                )
            } else {
                SpecialCard(
                    title = "我喜欢的音乐",
                    subtitle = "登录后同步",
                    icon = MusicIcons.Heart,
                    onClick = onLogin,
                )
            }
        }

        if (session.isLoggedIn) {
            items(
                items = state.playlists.take(PLAYLIST_PREVIEW),
                key = { it.id },
            ) { playlist ->
                PlaylistCard(
                    playlist = playlist,
                    onClick = {
                        onOpenTarget(
                            PlaylistTarget(
                                title = playlist.name,
                                coverUrl = playlist.coverUrl,
                                subtitle = "${playlist.trackCount} 首",
                                playlistId = playlist.id,
                            ),
                        )
                    },
                )
            }
            // 歌单很多时，尾部放一张「全部歌单」卡片，比只靠标题右侧动作更直观
            if (state.playlists.size > 3) {
                item(key = "more") {
                    MorePlaylistsCard(
                        count = state.playlists.size,
                        onClick = onOpenPlaylists,
                    )
                }
            }
        } else {
            item(key = "login") {
                SpecialCard(
                    title = "登录同步歌单",
                    subtitle = "收藏与自建歌单",
                    icon = MusicIcons.Person,
                    onClick = onLogin,
                )
            }
        }
    }
}

/** 每日推荐单曲卡：封面 + 歌名 + 歌手。 */
@Composable
private fun SongCard(
    song: Song,
    isPlaying: Boolean,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(140.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
    ) {
        Box(modifier = Modifier.size(140.dp)) {
            ArtworkImage(
                url = song.coverUrl,
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(18.dp)),
                maxEdgePx = THUMB_EDGE_PX * 2,
            )
            if (isPlaying) NowPlayingBadge()
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = song.name,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = song.artists.joinToString(" / "),
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** 普通歌单卡：封面 + 曲目数角标 + 名称。 */
@Composable
private fun PlaylistCard(
    playlist: PlaylistSummary,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(126.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
    ) {
        Box(modifier = Modifier.size(126.dp)) {
            ArtworkImage(
                url = playlist.coverUrl,
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(16.dp)),
                maxEdgePx = THUMB_EDGE_PX,
            )
            CountBadge(text = "${playlist.trackCount} 首")
        }
        Spacer(modifier = Modifier.height(7.dp))
        Text(
            text = playlist.name,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "歌单",
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** 我喜欢的音乐：有封面用封面，没有就用心形渐变占位。 */
@Composable
private fun LikedCard(
    liked: PlaylistSummary?,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(126.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .size(126.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.92f),
                            MaterialTheme.colorScheme.tertiary.copy(alpha = 0.72f),
                        ),
                    ),
                ),
        ) {
            if (liked?.coverUrl != null) {
                ArtworkImage(
                    url = liked.coverUrl,
                    modifier = Modifier.matchParentSize(),
                    maxEdgePx = THUMB_EDGE_PX,
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(Color.Black.copy(alpha = 0.18f)),
                )
            }
            Icon(
                imageVector = MusicIcons.HeartFilled,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.95f),
                modifier = Modifier.align(Alignment.Center).size(34.dp),
            )
            if (liked != null) {
                CountBadge(text = "${liked.trackCount} 首")
            }
        }
        Spacer(modifier = Modifier.height(7.dp))
        Text(
            text = "我喜欢的音乐",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = liked?.let { "${it.trackCount} 首" } ?: "已收藏",
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** 功能卡：渐变底 + 图标，用于私人 FM / 未登录时的入口。 */
@Composable
private fun SpecialCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    loading: Boolean = false,
) {
    Column(
        modifier = Modifier
            .width(126.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .size(126.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.88f),
                            MaterialTheme.colorScheme.tertiary.copy(alpha = 0.62f),
                        ),
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(26.dp),
                    strokeWidth = 2.dp,
                    color = Color.White,
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.95f),
                    modifier = Modifier.size(34.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(7.dp))
        Text(
            text = title,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtitle,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** 尾部「全部歌单」卡。 */
@Composable
private fun MorePlaylistsCard(count: Int, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(126.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .size(126.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f))
                .border(
                    width = 0.5.dp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f),
                    shape = RoundedCornerShape(16.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "全部歌单",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.height(7.dp))
        Text(
            text = "查看全部",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "共 $count 个",
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** 每日推荐为空时的占位卡。 */
@Composable
private fun PlaceholderCard(loading: Boolean, text: String) {
    Column(modifier = Modifier.width(140.dp)) {
        Box(
            modifier = Modifier
                .size(140.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f))
                .border(
                    width = 0.5.dp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f),
                    shape = RoundedCornerShape(18.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary,
                )
            } else {
                Icon(
                    imageVector = MusicIcons.MusicNote,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(26.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = text,
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** 封面左下角的「正在播放」角标。 */
@Composable
private fun BoxScope.NowPlayingBadge() {
    Text(
        text = "正在播放",
        fontSize = 10.sp,
        color = Color.White,
        modifier = Modifier
            .align(Alignment.BottomStart)
            .padding(6.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(Color.Black.copy(alpha = 0.56f))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

/** 封面右下角的曲目数角标。 */
@Composable
private fun BoxScope.CountBadge(text: String) {
    Text(
        text = text,
        fontSize = 10.sp,
        color = Color.White.copy(alpha = 0.92f),
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(6.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(Color.Black.copy(alpha = 0.38f))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

/** 最近播放最多展示多少张卡。 */
private const val CARD_PREVIEW = 10

/** 首页最多展示多少个用户歌单（其余走「全部歌单」）。 */
private const val PLAYLIST_PREVIEW = 10
