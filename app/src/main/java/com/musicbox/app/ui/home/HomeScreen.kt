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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.musicbox.app.model.AlbumSummary
import com.musicbox.app.model.PlaylistSummary
import com.musicbox.app.model.Song
import com.musicbox.app.ui.components.Entrance
import com.musicbox.app.ui.components.MusicIcons
import com.musicbox.app.ui.theme.ArtworkImage
import com.musicbox.app.ui.theme.THUMB_EDGE_PX
import java.util.Locale

/**
 * 「发现」页：iOS 27 式内容优先版式。
 *
 * 版式规则（对应 iOS 26/27 的 Apple Music 主页）：
 * 1. 顶部是大标题「发现」+ 右上角唯一的搜索入口，没有汉堡菜单、没有第二个搜索框；
 * 2. 区块标题 20sp 半粗、左对齐，不再用整屏强调色大字；
 * 3. 卡片封面统一为**正方形**，圆角 16dp，标题与信息行左对齐、单行省略；
 * 4. 区块顺序：新碟上架 → 最近播放（眼睛按钮可折叠）→ 每日推荐 → 推荐歌单 → 排行榜；
 * 5. 下拉刷新，失败时保留上一次内容。
 *
 * 「我的歌单 / 私人 FM / 设置」等个人功能只在底部「我的」标签出现，首页不再重复。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: HomeUiState,
    history: List<Song>,
    historyVisible: Boolean,
    nowPlayingSongId: Long?,
    onRefresh: () -> Unit,
    onOpenTarget: (PlaylistTarget) -> Unit,
    onToggleHistoryVisible: () -> Unit,
    onPlayList: (List<Song>, Int) -> Unit,
    onOpenSearch: () -> Unit,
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
    val hasAnyContent = state.daily.isNotEmpty() || state.newAlbums.isNotEmpty() ||
        state.recommendPlaylists.isNotEmpty() || state.toplists.isNotEmpty() || history.isNotEmpty()
    val showError = state.error != null && !hasAnyContent && !state.loading

    Column(modifier = modifier.fillMaxSize()) {
        HomeLargeTitle(onOpenSearch = onOpenSearch)

        PullToRefreshBox(
            isRefreshing = state.loading && hasAnyContent,
            onRefresh = onRefresh,
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState),
            ) {
                if (showError) {
                    HomeErrorState(
                        message = state.error.orEmpty(),
                        onRetry = onRefresh,
                    )
                } else {
                    // 1. 新碟上架
                    if (state.newAlbums.isNotEmpty() || state.loading) {
                        Entrance(index = 1, animate = animateEntrance) {
                            HomeSectionHeader(title = "新碟上架")
                        }
                        Entrance(index = 2, animate = animateEntrance) {
                            if (state.newAlbums.isNotEmpty()) {
                                AlbumRow(
                                    albums = state.newAlbums,
                                    onOpen = { album ->
                                        onOpenTarget(
                                            PlaylistTarget(
                                                title = album.name,
                                                coverUrl = album.coverUrl,
                                                subtitle = album.metaLine,
                                                albumId = album.id,
                                            ),
                                        )
                                    },
                                )
                            } else {
                                SkeletonRow()
                            }
                        }
                    }

                    // 2. 最近播放（眼睛按钮折叠，状态持久化）
                    if (history.isNotEmpty()) {
                        Entrance(index = 3, animate = animateEntrance) {
                            HomeSectionHeader(
                                title = "最近播放",
                                action = {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .clickable(onClick = onToggleHistoryVisible),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = if (historyVisible) {
                                                Icons.Rounded.Visibility
                                            } else {
                                                Icons.Rounded.VisibilityOff
                                            },
                                            contentDescription = if (historyVisible) {
                                                "隐藏最近播放"
                                            } else {
                                                "显示最近播放"
                                            },
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(19.dp),
                                        )
                                    }
                                },
                            )
                        }
                        if (historyVisible) {
                            Entrance(index = 4, animate = animateEntrance) {
                                HistoryRow(
                                    history = history,
                                    nowPlayingSongId = nowPlayingSongId,
                                    onPlay = { index -> onPlayList(history, index) },
                                )
                            }
                        }
                    }

                    // 3. 每日推荐
                    if (state.daily.isNotEmpty() || state.loading) {
                        Entrance(index = 5, animate = animateEntrance) {
                            HomeSectionHeader(
                                title = "每日推荐",
                                onTitleClick = if (state.daily.isNotEmpty()) {
                                    { onOpenTarget(dailyTarget) }
                                } else {
                                    null
                                },
                                action = if (state.daily.isNotEmpty()) {
                                    {
                                        Text(
                                            text = "播放全部",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { onPlayList(state.daily, 0) }
                                                .padding(horizontal = 8.dp, vertical = 6.dp),
                                        )
                                    }
                                } else {
                                    null
                                },
                            )
                        }
                        Entrance(index = 6, animate = animateEntrance) {
                            if (state.daily.isNotEmpty()) {
                                DailyRow(
                                    daily = state.daily,
                                    nowPlayingSongId = nowPlayingSongId,
                                    onPlay = { index -> onPlayList(state.daily, index) },
                                )
                            } else {
                                SkeletonRow()
                            }
                        }
                    }

                    // 4. 推荐歌单
                    if (state.recommendPlaylists.isNotEmpty() || state.loading) {
                        Entrance(index = 7, animate = animateEntrance) {
                            HomeSectionHeader(title = "推荐歌单")
                        }
                        Entrance(index = 8, animate = animateEntrance) {
                            if (state.recommendPlaylists.isNotEmpty()) {
                                RecommendPlaylistRow(
                                    playlists = state.recommendPlaylists,
                                    onOpen = { playlist ->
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
                            } else {
                                SkeletonRow()
                            }
                        }
                    }

                    // 5. 排行榜
                    if (state.toplists.isNotEmpty() || state.loading) {
                        Entrance(index = 9, animate = animateEntrance) {
                            HomeSectionHeader(title = "排行榜")
                        }
                        Entrance(index = 10, animate = animateEntrance) {
                            if (state.toplists.isNotEmpty()) {
                                ToplistRow(
                                    toplists = state.toplists,
                                    onOpen = { chart ->
                                        onOpenTarget(
                                            PlaylistTarget(
                                                title = chart.name,
                                                coverUrl = chart.coverUrl,
                                                subtitle = "${chart.trackCount} 首 · 排行榜",
                                                playlistId = chart.id,
                                            ),
                                        )
                                    },
                                )
                            } else {
                                SkeletonRow()
                            }
                        }
                    }
                }

                // 内容区底部留白：底部浮层（迷你条 + 导航）已由主壳层避让，这里只留呼吸感
                Spacer(modifier = Modifier.height(28.dp))
            }
        }
    }
}

/** 大标题栏：左侧小字品牌 + 34sp 标题，右侧唯一的搜索入口。 */
@Composable
private fun HomeLargeTitle(onOpenSearch: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = PAGE_PADDING, end = 12.dp, top = 8.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Z-MUSIC",
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 2.4.sp,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = "发现",
                fontSize = 34.sp,
                lineHeight = 40.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.6).sp,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.50f))
                .border(
                    width = 0.5.dp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f),
                    shape = CircleShape,
                )
                .clickable(onClick = onOpenSearch),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = MusicIcons.Search,
                contentDescription = "搜索",
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(19.dp),
            )
        }
    }
}

/** 区块标题：20sp 半粗、左对齐；右侧可挂动作。 */
@Composable
private fun HomeSectionHeader(
    title: String,
    onTitleClick: (() -> Unit)? = null,
    action: (@Composable RowScope.() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = PAGE_PADDING, end = 12.dp, top = 26.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            fontSize = 20.sp,
            lineHeight = 24.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.2).sp,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = if (onTitleClick != null) {
                Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onTitleClick)
                    .padding(vertical = 2.dp)
            } else {
                Modifier.padding(vertical = 2.dp)
            },
        )
        Spacer(modifier = Modifier.weight(1f))
        action?.invoke(this)
    }
}

/** 新碟上架：正方形专辑卡 + 标题 + 「年份 • 歌手」。 */
@Composable
private fun AlbumRow(
    albums: List<AlbumSummary>,
    onOpen: (AlbumSummary) -> Unit,
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = PAGE_PADDING),
        horizontalArrangement = Arrangement.spacedBy(CARD_SPACING),
    ) {
        items(albums.take(CARD_PREVIEW), key = { it.id }) { album ->
            CoverCard(
                title = album.name,
                meta = album.metaLine,
                onClick = { onOpen(album) },
                cover = {
                    ArtworkImage(
                        url = album.coverUrl,
                        shape = CardShape,
                        modifier = Modifier.matchParentSize(),
                        maxEdgePx = THUMB_EDGE_PX * 2,
                    )
                },
            )
        }
    }
}

/** 最近播放：正方形卡，点卡即播，正在播放的卡片带强调色描边。 */
@Composable
private fun HistoryRow(
    history: List<Song>,
    nowPlayingSongId: Long?,
    onPlay: (Int) -> Unit,
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = PAGE_PADDING),
        horizontalArrangement = Arrangement.spacedBy(CARD_SPACING),
    ) {
        // 这里刻意不传 key：刚播放的歌会插到 history 头部，如果按 key 锚定，
        // LazyRow 会把新歌挤到屏幕左侧之外，看起来像「最近播放」停在旧位置。
        itemsIndexed(items = history.take(CARD_PREVIEW)) { index, song ->
            CoverCard(
                title = song.name,
                meta = song.artists.joinToString(" / "),
                onClick = { onPlay(index) },
                isPlaying = song.id == nowPlayingSongId,
                cover = {
                    ArtworkImage(
                        url = song.coverUrl,
                        shape = CardShape,
                        modifier = Modifier.matchParentSize(),
                        maxEdgePx = THUMB_EDGE_PX,
                    )
                },
            )
        }
    }
}

/** 每日推荐：封面 + 歌名 + 歌手。 */
@Composable
private fun DailyRow(
    daily: List<Song>,
    nowPlayingSongId: Long?,
    onPlay: (Int) -> Unit,
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = PAGE_PADDING),
        horizontalArrangement = Arrangement.spacedBy(CARD_SPACING),
    ) {
        itemsIndexed(daily, key = { _, song -> song.id }) { index, song ->
            CoverCard(
                title = song.name,
                meta = song.artists.joinToString(" / "),
                onClick = { onPlay(index) },
                isPlaying = song.id == nowPlayingSongId,
                cover = {
                    ArtworkImage(
                        url = song.coverUrl,
                        shape = CardShape,
                        modifier = Modifier.matchParentSize(),
                        maxEdgePx = THUMB_EDGE_PX * 2,
                    )
                },
            )
        }
    }
}

/** 推荐歌单：封面 + 歌单名 + 播放量。 */
@Composable
private fun RecommendPlaylistRow(
    playlists: List<PlaylistSummary>,
    onOpen: (PlaylistSummary) -> Unit,
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = PAGE_PADDING),
        horizontalArrangement = Arrangement.spacedBy(CARD_SPACING),
    ) {
        items(playlists.take(CARD_PREVIEW), key = { it.id }) { playlist ->
            val count = formatPlayCount(playlist.playCount)
            CoverCard(
                title = playlist.name,
                meta = if (count.isNotEmpty()) "$count 次播放" else "${playlist.trackCount} 首",
                onClick = { onOpen(playlist) },
                cover = {
                    ArtworkImage(
                        url = playlist.coverUrl,
                        shape = CardShape,
                        modifier = Modifier.matchParentSize(),
                        maxEdgePx = THUMB_EDGE_PX,
                    )
                },
            )
        }
    }
}

/** 排行榜：封面 + 榜单名 + 歌曲数。 */
@Composable
private fun ToplistRow(
    toplists: List<PlaylistSummary>,
    onOpen: (PlaylistSummary) -> Unit,
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = PAGE_PADDING),
        horizontalArrangement = Arrangement.spacedBy(CARD_SPACING),
    ) {
        items(toplists.take(CARD_PREVIEW), key = { it.id }) { chart ->
            CoverCard(
                title = chart.name,
                meta = "${chart.trackCount} 首",
                onClick = { onOpen(chart) },
                cover = {
                    ArtworkImage(
                        url = chart.coverUrl,
                        shape = CardShape,
                        modifier = Modifier.matchParentSize(),
                        maxEdgePx = THUMB_EDGE_PX,
                    )
                },
            )
        }
    }
}

/**
 * iOS 式正方形卡片：[CARD_WIDTH] 宽的正方形封面（16dp 圆角），下方左对齐标题与信息行。
 * 专辑 / 歌曲 / 歌单 / 榜单共用同一套尺寸，横向滚动时基线完全对齐。
 */
@Composable
private fun CoverCard(
    title: String,
    onClick: () -> Unit,
    cover: @Composable BoxScope.() -> Unit,
    modifier: Modifier = Modifier,
    meta: String? = null,
    isPlaying: Boolean = false,
) {
    Column(
        modifier = modifier
            .width(CARD_WIDTH)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(CardShape)
                .then(
                    if (isPlaying) {
                        Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CardShape)
                    } else {
                        Modifier
                    },
                ),
        ) {
            cover()
        }
        Spacer(modifier = Modifier.height(9.dp))
        Text(
            text = title,
            fontSize = 13.sp,
            lineHeight = 17.sp,
            fontWeight = FontWeight.Medium,
            color = if (isPlaying) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 1.dp),
        )
        if (!meta.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = meta,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 1.dp),
            )
        }
    }
}

/** 加载中的骨架卡：与真实卡片同尺寸，数据到位后不跳动。 */
@Composable
private fun SkeletonRow() {
    val block = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.34f)
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = PAGE_PADDING),
        horizontalArrangement = Arrangement.spacedBy(CARD_SPACING),
    ) {
        repeat(3) {
            Column(modifier = Modifier.width(CARD_WIDTH)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(CardShape)
                        .background(block),
                )
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.82f)
                        .height(11.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(block),
                )
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.52f)
                        .height(9.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(block.copy(alpha = 0.7f)),
                )
            }
        }
    }
}

/** 首页加载失败（且没有任何缓存内容可展示）时的错误态。 */
@Composable
private fun HomeErrorState(
    message: String,
    onRetry: () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 32.dp, end = 32.dp, top = 96.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = MusicIcons.WifiOff,
            contentDescription = null,
            tint = accent.copy(alpha = 0.8f),
            modifier = Modifier.size(34.dp),
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = message,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "重试",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = accent,
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(accent.copy(alpha = 0.14f))
                .clickable(onClick = onRetry)
                .padding(horizontal = 20.dp, vertical = 8.dp),
        )
    }
}

/** 播放量：1.2万 / 3.5亿，和网易云的展示方式一致。 */
private fun formatPlayCount(count: Long): String = when {
    count >= 100_000_000L -> String.format(Locale.CHINA, "%.1f亿", count / 100_000_000.0)
    count >= 10_000L -> String.format(Locale.CHINA, "%.1f万", count / 10_000.0)
    count > 0L -> count.toString()
    else -> ""
}

/** 页面左右留白：20dp，与 iOS 大标题/分组的边距一致。 */
private val PAGE_PADDING = 20.dp

/** 正方形卡片宽度：一屏露出两张半，保持内容密度。 */
private val CARD_WIDTH = 148.dp
private val CARD_SPACING = 14.dp
private val CardShape = RoundedCornerShape(16.dp)

/** 每个横向区块最多展示多少张卡。 */
private const val CARD_PREVIEW = 10
