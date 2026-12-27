package com.musicbox.app.ui.player

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.musicbox.app.player.PositionSource
import com.musicbox.app.ui.components.MusicIcons
import com.musicbox.app.ui.components.liquidglass.LocalGlassBackdrop
import com.musicbox.app.ui.components.liquidglass.liquidGlass
import com.musicbox.app.ui.lyric.rememberFramePosition
import com.musicbox.app.ui.theme.ArtworkImage
import com.musicbox.app.ui.theme.THUMB_EDGE_PX

/**
 * 底部迷你播放条（悬浮玻璃胶囊）。
 *
 * iOS 26/27 的迷你播放器只保留「封面 + 歌名 + 歌手 + 播放键 + 一条细进度线」。
 * 以前这里还有第三行实时歌词，46dp 封面高度塞三行字既挤又和播放页重复，已移除。
 */
@Composable
internal fun NowPlayingBar(
    state: PlaybackUiState,
    source: PositionSource,
    onExpand: () -> Unit,
    onTogglePlay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!state.hasCurrent) return

    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(26.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .liquidGlass(
                backdrop = LocalGlassBackdrop.current,
                shape = shape,
                blurRadius = 8.dp,
                // 纯白 8% 在浅色页面底部会完全融进背景，用带一点冷灰的 surfaceVariant 做底
                tint = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.46f),
                interactionSource = interactionSource,
            )
            .border(
                width = 0.5.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.28f),
                        Color.White.copy(alpha = 0.04f),
                        Color.Black.copy(alpha = 0.10f),
                    ),
                ),
                shape = shape,
            ),
    ) {
        Column(
            modifier = Modifier.clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onExpand,
            ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 8.dp, top = 8.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ArtworkImage(
                    url = state.artworkUrl,
                    modifier = Modifier.size(44.dp),
                    shape = RoundedCornerShape(10.dp),
                    maxEdgePx = THUMB_EDGE_PX,
                )
                Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(
                        text = state.title.orEmpty(),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = buildString {
                            append(state.artist.orEmpty())
                            if (state.isTrial) append(" · 试听片段")
                        },
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(Color.Transparent, RoundedCornerShape(50))
                        .clickable(onClick = onTogglePlay),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (state.isPlaying) MusicIcons.Pause else MusicIcons.Play,
                        contentDescription = if (state.isPlaying) "暂停" else "播放",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            MiniProgress(
                source = source,
                durationMs = state.durationMs,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 9.dp),
            )
        }
    }
}

/**
 * 迷你进度线：2dp 圆头细线。
 * 位置每帧从 [rememberFramePosition] 读取，且读取发生在 Canvas 的 draw lambda 内，
 * 只失效绘制阶段，不触发 Composable 重组。
 */
@Composable
private fun MiniProgress(
    source: PositionSource,
    durationMs: Long,
    modifier: Modifier = Modifier,
) {
    val position = rememberFramePosition(source)
    val trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
    val activeColor = MaterialTheme.colorScheme.primary
    Canvas(modifier = modifier.height(2.dp)) {
        val fraction = if (durationMs > 0L) {
            (position.value.toFloat() / durationMs).coerceIn(0f, 1f)
        } else {
            0f
        }
        val y = size.height / 2f
        drawLine(
            color = trackColor,
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = size.height,
            cap = StrokeCap.Round,
        )
        if (fraction > 0.001f) {
            drawLine(
                color = activeColor,
                start = Offset(0f, y),
                end = Offset(size.width * fraction, y),
                strokeWidth = size.height,
                cap = StrokeCap.Round,
            )
        }
    }
}
