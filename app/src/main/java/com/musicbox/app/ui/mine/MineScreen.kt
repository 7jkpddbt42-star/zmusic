package com.musicbox.app.ui.mine

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.musicbox.app.data.NetEaseSession
import com.musicbox.app.model.PlaylistSummary
import com.musicbox.app.model.Song
import com.musicbox.app.ui.components.Entrance
import com.musicbox.app.ui.components.GlassPanel
import com.musicbox.app.ui.components.MusicIcons
import com.musicbox.app.ui.components.PlaylistRow
import com.musicbox.app.ui.home.PlaylistTarget
import com.musicbox.app.ui.theme.ArtworkImage

/**
 * 「我的」页：iOS 27 式的个人资料 + 分组列表。
 *
 * 与旧版的区别：
 * - 顶部 34sp 大标题「我的」，右上角唯一的设置入口；
 * - 原来四个大图标快捷入口换成一张 iOS「inset group」玻璃分组表，
 *   每行都有图标、数量与右箭头，可点区域更大、信息密度更高；
 * - 私人 FM 只在「我的」出现，首页不再重复「我的歌单」整块内容；
 * - 未登录时不再铺一张大登录卡，而是在分组里放一行明确的登录入口。
 */
@Composable
fun MineScreen(
    session: NetEaseSession,
    history: List<Song>,
    liked: PlaylistSummary?,
    playlists: List<PlaylistSummary>,
    /** 本机累计收听秒数，来自 [com.musicbox.app.data.ListeningStatsStore]。 */
    listeningSeconds: Long,
    /** 本机已下载歌曲数。 */
    downloadedCount: Int,
    /** 私人 FM 正在取歌时为 true，行尾显示加载状态。 */
    fmLoading: Boolean,
    onLogin: () -> Unit,
    onLogout: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenTarget: (PlaylistTarget) -> Unit,
    onOpenPlaylists: () -> Unit,
    onPlayFm: () -> Unit,
    modifier: Modifier = Modifier,
    // 页面状态由主壳层持有：切走再切回来时滚动位置保留、入场动画不重播
    scrollState: ScrollState = rememberScrollState(),
    animateEntrance: Boolean = true,
) {
    val openLiked = {
        if (!session.isLoggedIn) {
            onLogin()
        } else {
            onOpenTarget(
                PlaylistTarget(
                    title = "我喜欢的音乐",
                    coverUrl = liked?.coverUrl,
                    subtitle = liked?.let { "${it.trackCount} 首 · 网易云同步" } ?: "网易云同步",
                    playlistId = liked?.id,
                    isLiked = true,
                ),
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = PAGE_PADDING),
    ) {
        Entrance(index = 0, animate = animateEntrance) {
            MineLargeTitle(onOpenSettings = onOpenSettings)
        }

        Entrance(index = 1, animate = animateEntrance) {
            AccountHeader(
                session = session,
                listeningSeconds = listeningSeconds,
                onLogin = onLogin,
            )
        }

        Entrance(index = 2, animate = animateEntrance) {
            MineGroup {
                MineRow(
                    icon = MusicIcons.Heart,
                    label = "我喜欢的音乐",
                    value = when {
                        !session.isLoggedIn -> "登录后同步"
                        liked != null -> "${liked.trackCount} 首"
                        else -> "已收藏"
                    },
                    onClick = openLiked,
                )
                RowDivider()
                MineRow(
                    icon = MusicIcons.Speed,
                    label = "私人 FM",
                    value = if (fmLoading) "正在加载…" else "根据口味随机播放",
                    onClick = onPlayFm,
                )
                RowDivider()
                MineRow(
                    icon = MusicIcons.History,
                    label = "最近播放",
                    value = "${history.size} 首",
                    onClick = onOpenHistory,
                )
                RowDivider()
                MineRow(
                    icon = MusicIcons.DownloadDone,
                    label = "已下载",
                    value = "$downloadedCount 首",
                    onClick = onOpenDownloads,
                )
            }
        }

        Entrance(index = 3, animate = animateEntrance) {
            PlaylistSectionHeader(
                showAll = session.isLoggedIn && playlists.size > PLAYLIST_PREVIEW,
                onOpenPlaylists = onOpenPlaylists,
            )
        }

        Entrance(index = 4, animate = animateEntrance) {
            when {
                !session.isLoggedIn -> MineGroup {
                    MineRow(
                        icon = MusicIcons.MusicNote,
                        label = "登录后同步歌单",
                        value = "扫码授权网易云音乐",
                        onClick = onLogin,
                    )
                }

                playlists.isEmpty() -> Text(
                    text = "还没有创建歌单，在网易云音乐创建后会同步到这里",
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp, bottom = 4.dp),
                )

                else -> GlassPanel(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    tint = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(6.dp)) {
                        // 只渲染预览条目，完整列表走「全部歌单」的 LazyColumn
                        playlists.take(PLAYLIST_PREVIEW).forEach { playlist ->
                            PlaylistRow(
                                summary = playlist,
                                onClick = {
                                    onOpenTarget(
                                        PlaylistTarget(
                                            title = playlist.name,
                                            coverUrl = playlist.coverUrl,
                                            subtitle = "${playlist.trackCount} 首 · 我的歌单",
                                            playlistId = playlist.id,
                                        ),
                                    )
                                },
                            )
                        }
                    }
                }
            }
        }

        if (session.isLoggedIn) {
            Entrance(index = 5, animate = animateEntrance) {
                Text(
                    text = "退出登录",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.9f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 20.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onLogout)
                        .padding(vertical = 10.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

private const val PLAYLIST_PREVIEW = 8

/** 页面左右留白，与首页大标题/卡片边距一致。 */
private val PAGE_PADDING = 20.dp

/** 大标题行：34sp「我的」+ 右侧设置玻璃圆钮。 */
@Composable
private fun MineLargeTitle(onOpenSettings: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "我的",
            fontSize = 34.sp,
            lineHeight = 40.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.6).sp,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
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
                .clickable(onClick = onOpenSettings),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = MusicIcons.Sliders,
                contentDescription = "设置",
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/** 账号行：头像 + 昵称 + 一行状态（累计听歌 / 本机收听时长）。 */
@Composable
private fun AccountHeader(
    session: NetEaseSession,
    listeningSeconds: Long,
    onLogin: () -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(primary.copy(alpha = 0.14f))
                .clickable(enabled = !session.isLoggedIn, onClick = onLogin),
            contentAlignment = Alignment.Center,
        ) {
            if (!session.avatarUrl.isNullOrBlank()) {
                ArtworkImage(
                    url = session.avatarUrl,
                    modifier = Modifier.size(56.dp),
                    shape = CircleShape,
                    maxEdgePx = AVATAR_EDGE_PX,
                )
            } else {
                Icon(
                    imageVector = MusicIcons.Person,
                    contentDescription = null,
                    tint = primary,
                    modifier = Modifier.size(26.dp),
                )
            }
        }

        Column(modifier = Modifier.weight(1f).padding(start = 14.dp)) {
            Text(
                text = if (session.isLoggedIn) session.nickname ?: "已登录网易云" else "点击登录",
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clickable(enabled = !session.isLoggedIn, onClick = onLogin),
            )
            Text(
                text = accountSubtitle(session, listeningSeconds),
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 3.dp),
            )
        }
    }
}

/** iOS「inset group」容器：一整块玻璃圆角卡，行与行之间只有极细的分隔线。 */
@Composable
private fun MineGroup(content: @Composable () -> Unit) {
    GlassPanel(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        tint = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            content()
        }
    }
}

/** 分组表里的一行：图标 + 标题 + 右侧说明 + 箭头。 */
@Composable
private fun MineRow(
    icon: ImageVector,
    label: String,
    value: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            fontSize = 15.sp,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            modifier = Modifier.weight(1f).padding(start = 12.dp),
        )
        Text(
            text = value,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 8.dp),
        )
        Icon(
            imageVector = MusicIcons.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
            modifier = Modifier.size(16.dp).padding(start = 2.dp),
        )
    }
}

/** 行分隔线：从文字起始位置缩进，保持 iOS 分组表的细节。 */
@Composable
private fun RowDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f),
        thickness = 0.5.dp,
        modifier = Modifier.padding(start = 46.dp, end = 14.dp),
    )
}

/** 「我的歌单」区块标题，右侧是「全部」。 */
@Composable
private fun PlaylistSectionHeader(
    showAll: Boolean,
    onOpenPlaylists: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 26.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "我的歌单",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.2).sp,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (showAll) {
            Text(
                text = "全部",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenPlaylists)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            )
        }
    }
}

/** 网易云头像按显示尺寸解码，避免列表里拉全尺寸位图。 */
private const val AVATAR_EDGE_PX = 240

/** 账号副标题：网易云累计听歌（首）与本机收听时长（真实播放时长）拼在同一行。 */
private fun accountSubtitle(session: NetEaseSession, listeningSeconds: Long): String {
    if (!session.isLoggedIn) return "登录后同步收藏、歌单与听歌记录"
    val parts = buildList {
        if (session.listenSongs > 0) add("累计听歌 ${session.listenSongs} 首")
        if (listeningSeconds > 0) add("本机收听 ${formatListeningTime(listeningSeconds)}")
    }
    return parts.joinToString(" · ").ifEmpty {
        if (session.userId > 0) "网易云 ID ${session.userId}" else "正在同步账号信息…"
    }
}

/** 秒 → 「X 小时 Y 分」/「Y 分钟」/「Z 秒」。 */
private fun formatListeningTime(seconds: Long): String {
    if (seconds < 60) return "${seconds} 秒"
    val totalMinutes = seconds / 60
    if (totalMinutes < 60) return "$totalMinutes 分钟"
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return if (minutes == 0L) "$hours 小时" else "$hours 小时 $minutes 分"
}
