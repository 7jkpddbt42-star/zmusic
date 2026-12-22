package com.musicbox.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.musicbox.app.ui.components.MusicIcons

/**
 * 首页左上角打开的全屏菜单，照 Melodia 的 Menu 页做：
 * 顶部居中强调色标题 + 左侧返回箭头；下面是整页滚动的大号强调色条目，
 * 每项「图标 + 标题 + 灰色副标题」，没有分隔线和卡片底。
 *
 * 条目按本应用的功能裁剪：喜欢、最近播放、已下载、我的歌单、每日推荐、私人 FM、设置，
 * 未登录时末尾补「登录网易云」。
 */
@Composable
fun HomeMenuScreen(
    isLoggedIn: Boolean,
    onBack: () -> Unit,
    onOpenLiked: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenPlaylists: () -> Unit,
    onOpenDaily: () -> Unit,
    onOpenFm: () -> Unit,
    onOpenSettings: () -> Unit,
    onLogin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            // 轻压一层主题底色，保证在视频/图片背景上菜单文字始终清晰
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 4.dp),
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 4.dp),
            ) {
                Icon(
                    imageVector = MusicIcons.ChevronLeft,
                    contentDescription = "返回",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp),
                )
            }
            Text(
                text = "菜单",
                modifier = Modifier.align(Alignment.Center),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
                .padding(top = 10.dp, bottom = 36.dp),
        ) {
            MenuEntry(
                title = "我喜欢的音乐",
                subtitle = "收藏的歌曲都在这里",
                icon = MusicIcons.HeartFilled,
                onClick = onOpenLiked,
            )
            MenuEntry(
                title = "最近播放",
                subtitle = "听过的歌都在这里",
                icon = MusicIcons.History,
                onClick = onOpenHistory,
            )
            MenuEntry(
                title = "已下载",
                subtitle = "离线也能听的歌",
                icon = MusicIcons.Download,
                onClick = onOpenDownloads,
            )
            MenuEntry(
                title = "我的歌单",
                subtitle = "收藏与自建歌单",
                icon = MusicIcons.Queue,
                onClick = onOpenPlaylists,
            )
            MenuEntry(
                title = "每日推荐",
                subtitle = "每天为你挑选的新歌",
                icon = MusicIcons.Compass,
                onClick = onOpenDaily,
            )
            MenuEntry(
                title = "私人 FM",
                subtitle = "根据口味随机播放",
                icon = MusicIcons.Speed,
                onClick = onOpenFm,
            )
            MenuEntry(
                title = "设置",
                subtitle = "调整外观、歌词与播放偏好",
                icon = MusicIcons.Sliders,
                onClick = onOpenSettings,
            )
            if (!isLoggedIn) {
                MenuEntry(
                    title = "登录网易云",
                    subtitle = "同步歌单与收藏",
                    icon = MusicIcons.Person,
                    onClick = onLogin,
                )
            }
        }
    }
}

/** 菜单条目：左侧强调色图标，右侧强调色粗体标题 + 灰色副标题（与 Melodia 菜单一致）。 */
@Composable
private fun MenuEntry(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp),
        )
        Spacer(modifier = Modifier.width(18.dp))
        Column {
            Text(
                text = title,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
