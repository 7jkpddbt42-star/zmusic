package com.musicbox.app.ui.home

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.musicbox.app.data.NetEaseSession
import com.musicbox.app.model.AlbumSummary
import com.musicbox.app.model.PlaylistSummary
import com.musicbox.app.model.Song
import com.musicbox.app.ui.components.Entrance
import com.musicbox.app.ui.components.MusicIcons
import com.musicbox.app.ui.theme.ArtworkImage
import com.musicbox.app.ui.theme.THUMB_EDGE_PX
import java.util.Locale

/**
 * 「发现」页：按 Melodia 首页的版式与交互逻辑重做，同时保留本应用自己的冷调液态玻璃语言。
 *
 * Melodia 首页的骨架（逐项对应）：
 * 1. 顶栏：左菜单按钮、居中强调色应用名、右应用 Logo；
 * 2. 固定在顶部的搜索框：强调色描边 + 柔光，输入时在下方浮出最多 3 条匹配的搜索历史；
 * 3. 整页竖滚 + 每个区块独立横滑，区块标题是 26sp 强调色粗体；
 * 4. 竖版大圆角封面卡（约 136×170dp，20dp 圆角），封面下是居中标题 + 粗体信息行；
 * 5. 区块顺序：新碟上架 → 最近播放（眼睛按钮可折叠）→ 每日推荐 → 推荐歌单 → 排行榜 → 我的歌单；
 * 6. 下拉刷新。
 *
 * 本应用自己的特点：冷调强调色随主题/封面变化、液态玻璃底栏与迷你条、淡入入场动画、
 * 搜索历史与底部搜索页打通。播放页未做任何改动。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: HomeUiState,
    session: NetEaseSession,
    history: List<Song>,
    historyVisible: Boolean,
    searchHistory: List<String>,
    fmLoading: Boolean,
    nowPlayingSongId: Long?,
    onOpenMenu: () -> Unit,
    onRefresh: () -> Unit,
    onPlayFm: () -> Unit,
    onOpenTarget: (PlaylistTarget) -> Unit,
    onOpenPlaylists: () -> Unit,
    onOpenHistory: () -> Unit,
    onToggleHistoryVisible: () -> Unit,
    onPlayList: (List<Song>, Int) -> Unit,
    onSubmitSearch: (String) -> Unit,
    onLogin: () -> Unit,
    modifier: Modifier = Modifier,
    // 页面状态由主壳层持有：切走再切回来时滚动位置保留、入场动画不重播
    scrollState: ScrollState = rememberScrollState(),
    animateEntrance: Boolean = true,
) {
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val accent = MaterialTheme.colorScheme.primary

    var query by rememberSaveable { mutableStateOf("") }
    var searchFocused by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    // 与 Melodia 一致：未输入时展示最近 3 条历史，输入后按包含关系过滤（不区分大小写）
    val suggestions = remember(searchHistory, query) {
        val keyword = query.trim()
        if (keyword.isEmpty()) {
            searchHistory.take(SUGGESTION_LIMIT)
        } else {
            searchHistory.filter { it.contains(keyword, ignoreCase = true) }.take(SUGGESTION_LIMIT)
        }
    }
    val showSuggestions = searchFocused && suggestions.isNotEmpty()

    val submit: (String) -> Unit = { raw ->
        val keyword = raw.trim()
        if (keyword.isNotEmpty()) {
            query = ""
            searchFocused = false
            focusManager.clearFocus()
            keyboard?.hide()
            onSubmitSearch(keyword)
        }
    }

    val dailyTarget = PlaylistTarget(
        title = "每日推荐",
        coverUrl = state.daily.firstOrNull()?.coverUrl,
        subtitle = "${state.daily.size} 首",
    )
    val hasAnyContent = state.daily.isNotEmpty() || state.newAlbums.isNotEmpty() ||
        state.recommendPlaylists.isNotEmpty() || state.toplists.isNotEmpty() || history.isNotEmpty()
    val showError = state.error != null && !hasAnyContent && !state.loading

    Box(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            // 点空白处收起键盘与搜索历史下拉；子组件（搜索框、卡片）自己消费点击，不受影响
            .pointerInput(Unit) {
                detectTapGestures(onTap = { focusManager.clearFocus() })
            },
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // ── 固定头部：品牌栏 + 搜索框（对应 Melodia 的 AppBar + 常驻搜索框）──
            Column(modifier = Modifier.padding(top = 2.dp)) {
                HomeTopBar(accent = accent, onOpenMenu = onOpenMenu)
                Spacer(modifier = Modifier.height(6.dp))
                HomeSearchField(
                    query = query,
                    onQueryChange = { query = it },
                    focused = searchFocused,
                    onFocusChanged = { searchFocused = it },
                    focusRequester = focusRequester,
                    onSubmit = { submit(query) },
                    onClear = { query = "" },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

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
                        // 1. 新碟上架（Melodia: New Albums）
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

                        // 2. 最近播放（Melodia: History + 眼睛按钮折叠）
                        if (history.isNotEmpty()) {
                            Entrance(index = 3, animate = animateEntrance) {
                                HomeSectionHeader(
                                    title = "最近播放",
                                    action = {
                                        IconButton(
                                            onClick = onToggleHistoryVisible,
                                            modifier = Modifier.size(36.dp),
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
                                                tint = accent,
                                                modifier = Modifier.size(20.dp),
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

                        // 3. 每日推荐（本应用核心内容，沿用 Melodia 卡片语言）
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
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = accent,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable { onPlayList(state.daily, 0) }
                                                    .padding(horizontal = 6.dp, vertical = 5.dp),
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

                        // 4. 推荐歌单（Melodia: Featured Playlists）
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

                        // 5. 排行榜（Melodia: Other Playlists，封面 + 标题，点开即歌单）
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

                        // 6. 我的歌单（本应用自己的私人 FM / 我喜欢的 / 个人歌单）
                        Entrance(index = 11, animate = animateEntrance) {
                            HomeSectionHeader(
                                title = "我的歌单",
                                action = {
                                    Text(
                                        text = if (session.isLoggedIn) "全部" else "登录",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = accent,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                if (session.isLoggedIn) onOpenPlaylists() else onLogin()
                                            }
                                            .padding(horizontal = 6.dp, vertical = 5.dp),
                                    )
                                },
                            )
                        }
                        Entrance(index = 12, animate = animateEntrance) {
                            MyPlaylistRow(
                                state = state,
                                session = session,
                                fmLoading = fmLoading,
                                onPlayFm = onPlayFm,
                                onLogin = onLogin,
                                onOpenPlaylists = onOpenPlaylists,
                                onOpenTarget = onOpenTarget,
                            )
                        }
                    }

                    // 内容区底部留白：底部浮层（迷你条 + 导航）已由主壳层避让，这里只留呼吸感
                    Spacer(modifier = Modifier.height(28.dp))
                }
            }
        }

        // 搜索历史下拉：浮在内容之上，最多 3 条（Melodia 首页同样只留 3 条）
        if (showSuggestions) {
            SearchHistoryDropdown(
                entries = suggestions,
                onPick = { submit(it) },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 16.dp, end = 16.dp, top = SEARCH_DROPDOWN_TOP)
                    .zIndex(2f),
            )
        }
    }
}

/** 顶栏：左菜单、中品牌名、右 Logo（对应 Melodia 的 menu / title / logo 三段式）。 */
@Composable
private fun HomeTopBar(
    accent: Color,
    onOpenMenu: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onOpenMenu, modifier = Modifier.size(40.dp)) {
            Icon(
                imageVector = Icons.Rounded.Menu,
                contentDescription = "菜单",
                tint = accent,
                modifier = Modifier.size(24.dp),
            )
        }
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
            Text(
                text = "z-music",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp,
                color = accent,
            )
        }
        // 品牌 Logo 徽标：渐变圆角方块 + 音符，呼应 Melodia 右上角的应用图标
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(
                    Brush.linearGradient(
                        listOf(accent, MaterialTheme.colorScheme.tertiary),
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = MusicIcons.MusicNote,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(19.dp),
            )
        }
    }
}

/** 固定搜索框：Melodia 式强调色描边 + 柔光；可直接输入、回车搜索、清空。 */
@Composable
private fun HomeSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    focused: Boolean,
    onFocusChanged: (Boolean) -> Unit,
    focusRequester: FocusRequester,
    onSubmit: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            // 彩色柔光：对应 Melodia 搜索框的 accent boxShadow
            .shadow(
                elevation = if (dark) 8.dp else 4.dp,
                shape = shape,
                ambientColor = accent,
                spotColor = accent,
            )
            .clip(shape)
            .background(
                if (dark) {
                    Color.Black.copy(alpha = 0.55f)
                } else {
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                },
            )
            .border(
                width = 1.dp,
                color = accent.copy(alpha = if (focused) 0.95f else 0.70f),
                shape = shape,
            )
            .padding(start = 12.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = MusicIcons.Search,
            contentDescription = null,
            tint = accent.copy(alpha = 0.85f),
            modifier = Modifier.size(21.dp),
        )
        Spacer(modifier = Modifier.width(9.dp))
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (query.isEmpty()) {
                Text(
                    text = "搜索歌曲、歌手或歌单",
                    fontSize = 16.sp,
                    color = accent.copy(alpha = 0.55f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                cursorBrush = SolidColor(accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .onFocusChanged { onFocusChanged(it.isFocused) },
            )
        }
        if (query.isNotEmpty()) {
            IconButton(onClick = onClear, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = MusicIcons.Close,
                    contentDescription = "清空",
                    tint = accent.copy(alpha = 0.8f),
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

/** 搜索历史下拉：强调色文字，点击直接搜索。 */
@Composable
private fun SearchHistoryDropdown(
    entries: List<String>,
    onPick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.97f))
            .border(0.5.dp, accent.copy(alpha = 0.25f), shape),
    ) {
        entries.forEach { entry ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onPick(entry) }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = MusicIcons.History,
                    contentDescription = null,
                    tint = accent.copy(alpha = 0.75f),
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = entry,
                    fontSize = 14.sp,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** 区块标题：26sp 强调色粗体（对应 Melodia 的 28sp 强调色标题），右侧可挂动作。 */
@Composable
private fun HomeSectionHeader(
    title: String,
    onTitleClick: (() -> Unit)? = null,
    action: (@Composable RowScope.() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            fontSize = 26.sp,
            lineHeight = 30.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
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

/** 新碟上架：专辑卡（封面 + 居中标题 + 粗体「年份 • 歌手」）。 */
@Composable
private fun AlbumRow(
    albums: List<AlbumSummary>,
    onOpen: (AlbumSummary) -> Unit,
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(albums.take(CARD_PREVIEW), key = { it.id }) { album ->
            CoverCard(
                title = album.name,
                onClick = { onOpen(album) },
                cover = {
                    ArtworkImage(
                        url = album.coverUrl,
                        shape = CardShape,
                        modifier = Modifier.matchParentSize(),
                        maxEdgePx = THUMB_EDGE_PX * 2,
                    )
                },
                meta = {
                    MetaText(album.metaLine)
                },
            )
        }
    }
}

/** 最近播放：Melodia 的 History 卡，封面下只放歌名，点卡即播。 */
@Composable
private fun HistoryRow(
    history: List<Song>,
    nowPlayingSongId: Long?,
    onPlay: (Int) -> Unit,
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        itemsIndexed(
            items = history.take(CARD_PREVIEW),
            key = { _, song -> song.id },
        ) { index, song ->
            CoverCard(
                title = song.name,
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

/** 每日推荐：封面 + 歌名 + 歌手（粗体信息行）。 */
@Composable
private fun DailyRow(
    daily: List<Song>,
    nowPlayingSongId: Long?,
    onPlay: (Int) -> Unit,
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        itemsIndexed(daily, key = { _, song -> song.id }) { index, song ->
            CoverCard(
                title = song.name,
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
                meta = {
                    MetaText(song.artists.joinToString(" / "))
                },
            )
        }
    }
}

/** 推荐歌单：封面 + 歌单名 + 「歌单」+ 播放量（对应 Melodia 的类型 + 关注数两行）。 */
@Composable
private fun RecommendPlaylistRow(
    playlists: List<PlaylistSummary>,
    onOpen: (PlaylistSummary) -> Unit,
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(playlists.take(CARD_PREVIEW), key = { it.id }) { playlist ->
            CoverCard(
                title = playlist.name,
                onClick = { onOpen(playlist) },
                cover = {
                    ArtworkImage(
                        url = playlist.coverUrl,
                        shape = CardShape,
                        modifier = Modifier.matchParentSize(),
                        maxEdgePx = THUMB_EDGE_PX,
                    )
                },
                meta = {
                    MetaText("推荐歌单")
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = MusicIcons.Play,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                            modifier = Modifier.size(9.dp),
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        // 这里不能复用 fillMaxWidth 的 MetaText，否则文字会撑满整行、把图标挤到最左
                        Text(
                            text = formatPlayCount(playlist.playCount),
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                            maxLines = 1,
                        )
                    }
                },
            )
        }
    }
}

/** 排行榜：Melodia 的 Other Playlists 卡，封面下只放榜单名，点开进歌单详情。 */
@Composable
private fun ToplistRow(
    toplists: List<PlaylistSummary>,
    onOpen: (PlaylistSummary) -> Unit,
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(toplists.take(CARD_PREVIEW), key = { it.id }) { chart ->
            CoverCard(
                title = chart.name,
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

/** 我的歌单：私人 FM、我喜欢的音乐、个人歌单，卡片语言与上面保持完全一致。 */
@Composable
private fun MyPlaylistRow(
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
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 私人 FM
        item(key = "fm") {
            CoverCard(
                title = "私人 FM",
                onClick = onPlayFm,
                cover = {
                    GradientCover(
                        icon = MusicIcons.Speed,
                        loading = fmLoading,
                    )
                },
                meta = {
                    MetaText(if (fmLoading) "正在加载…" else "根据口味随机播放")
                },
            )
        }

        // 我喜欢的音乐
        item(key = "liked") {
            val liked = state.liked
            CoverCard(
                title = "我喜欢的音乐",
                onClick = {
                    if (session.isLoggedIn) {
                        onOpenTarget(
                            PlaylistTarget(
                                title = "我喜欢的音乐",
                                coverUrl = liked?.coverUrl,
                                subtitle = liked?.let { "${it.trackCount} 首" } ?: "",
                                playlistId = liked?.id,
                                isLiked = true,
                            ),
                        )
                    } else {
                        onLogin()
                    }
                },
                cover = {
                    if (session.isLoggedIn && liked?.coverUrl != null) {
                        ArtworkImage(
                            url = liked.coverUrl,
                            shape = CardShape,
                            modifier = Modifier.matchParentSize(),
                            maxEdgePx = THUMB_EDGE_PX,
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(Color.Black.copy(alpha = 0.22f)),
                        )
                        Icon(
                            imageVector = MusicIcons.HeartFilled,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.95f),
                            modifier = Modifier.align(Alignment.Center).size(38.dp),
                        )
                    } else {
                        GradientCover(
                            icon = MusicIcons.HeartFilled,
                            loading = false,
                        )
                    }
                },
                meta = {
                    MetaText(
                        when {
                            !session.isLoggedIn -> "登录后同步"
                            liked != null -> "${liked.trackCount} 首"
                            else -> "已收藏"
                        },
                    )
                },
            )
        }

        if (session.isLoggedIn) {
            items(
                items = state.playlists.take(PLAYLIST_PREVIEW),
                key = { it.id },
            ) { playlist ->
                CoverCard(
                    title = playlist.name,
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
                    cover = {
                        ArtworkImage(
                            url = playlist.coverUrl,
                            shape = CardShape,
                            modifier = Modifier.matchParentSize(),
                            maxEdgePx = THUMB_EDGE_PX,
                        )
                    },
                    meta = {
                        MetaText("${playlist.trackCount} 首")
                    },
                )
            }
            if (state.playlists.size > PLAYLIST_PREVIEW) {
                item(key = "more") {
                    CoverCard(
                        title = "全部歌单",
                        onClick = onOpenPlaylists,
                        cover = {
                            GradientCover(
                                icon = MusicIcons.Queue,
                                loading = false,
                            )
                        },
                        meta = {
                            MetaText("共 ${state.playlists.size} 个")
                        },
                    )
                }
            }
        } else {
            item(key = "login") {
                CoverCard(
                    title = "登录同步歌单",
                    onClick = onLogin,
                    cover = {
                        GradientCover(
                            icon = MusicIcons.Person,
                            loading = false,
                        )
                    },
                    meta = {
                        MetaText("收藏与自建歌单")
                    },
                )
            }
        }
    }
}

/**
 * Melodia 式竖版卡片：136×170dp 大圆角封面（圆角 20dp），封面下居中标题 + 粗体信息行。
 * 封面用插槽传入，专辑 / 歌曲 / 歌单 / 渐变功能卡共用同一套尺寸与排版。
 */
@Composable
private fun CoverCard(
    title: String,
    onClick: () -> Unit,
    cover: @Composable BoxScope.() -> Unit,
    modifier: Modifier = Modifier,
    meta: (@Composable ColumnScope.() -> Unit)? = null,
    isPlaying: Boolean = false,
    titleMaxLines: Int = 2,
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
                .height(CARD_COVER_HEIGHT)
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
            if (isPlaying) PlayingBadge()
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = title,
            fontSize = 14.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = titleMaxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
        )
        if (meta != null) {
            Spacer(modifier = Modifier.height(4.dp))
            meta()
        }
    }
}

/** 卡片下方的粗体信息行（对应 Melodia 卡片里的 12sp bold 元信息）。 */
@Composable
private fun MetaText(text: String) {
    Text(
        text = text,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
    )
}

/** 渐变功能封面：用于私人 FM / 我喜欢的 / 登录入口，保持与封面卡一致的尺寸。 */
@Composable
private fun BoxScope.GradientCover(
    icon: ImageVector,
    loading: Boolean,
) {
    Box(
        modifier = Modifier
            .matchParentSize()
            .background(
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.95f),
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.72f),
                        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.86f),
                    ),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        // 半透明圆环 + 细描边，让纯色渐变封面也有层次，延续液态玻璃的质感
        Box(
            modifier = Modifier
                .size(84.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.10f))
                .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape),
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
                    tint = Color.White.copy(alpha = 0.96f),
                    modifier = Modifier.size(38.dp),
                )
            }
        }
    }
}

/** 封面左下角的「播放中」角标（本应用自有提示，Melodia 用整卡进入播放页）。 */
@Composable
private fun BoxScope.PlayingBadge() {
    Text(
        text = "播放中",
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        color = Color.White,
        modifier = Modifier
            .align(Alignment.BottomStart)
            .padding(8.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color.Black.copy(alpha = 0.58f))
            .padding(horizontal = 7.dp, vertical = 3.dp),
    )
}

/** 加载中的骨架卡：保持与真实卡片一致的尺寸，数据到位后不跳动。 */
@Composable
private fun SkeletonRow() {
    val block = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.34f)
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        repeat(3) {
            Column(modifier = Modifier.width(CARD_WIDTH)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(CARD_COVER_HEIGHT)
                        .clip(CardShape)
                        .background(block),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .fillMaxWidth(0.78f)
                        .height(12.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(block),
                )
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .fillMaxWidth(0.5f)
                        .height(10.dp)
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
            fontWeight = FontWeight.Bold,
            color = accent,
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(accent.copy(alpha = 0.16f))
                .clickable(onClick = onRetry)
                .padding(horizontal = 20.dp, vertical = 8.dp),
        )
    }
}

/** 播放量：1.2万 / 3.5亿，和网易云、Melodia 的关注数展示方式一致。 */
private fun formatPlayCount(count: Long): String = when {
    count >= 100_000_000L -> String.format(Locale.CHINA, "%.1f亿", count / 100_000_000.0)
    count >= 10_000L -> String.format(Locale.CHINA, "%.1f万", count / 10_000.0)
    count > 0L -> count.toString()
    else -> ""
}

private val CARD_WIDTH = 136.dp
private val CARD_COVER_HEIGHT = 170.dp
private val CardShape = RoundedCornerShape(20.dp)

/** 搜索历史下拉距离页面顶部的距离：顶栏 44 + 间距 6 + 搜索框 48 + 间距 4 + 顶部 2。 */
private val SEARCH_DROPDOWN_TOP = 104.dp

/** 搜索历史下拉最多展示几条。 */
private const val SUGGESTION_LIMIT = 3

/** 每个横向区块最多展示多少张卡。 */
private const val CARD_PREVIEW = 10

/** 首页最多展示多少个用户歌单（其余走「全部歌单」）。 */
private const val PLAYLIST_PREVIEW = 10
