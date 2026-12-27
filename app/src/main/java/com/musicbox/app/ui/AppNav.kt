package com.musicbox.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.musicbox.app.ui.components.MusicIcons
import com.musicbox.app.ui.components.liquidglass.LocalGlassBackdrop
import com.musicbox.app.ui.components.liquidglass.liquidGlass

/** 底部三标签。用自写 `when` 切换，不引入 navigation-compose（保持轻量）。 */
enum class MainTab(val label: String) {
    HOME("发现"),
    SEARCH("搜索"),
    MINE("我的"),
}

/** 展开态高度：与收起态一致，只改宽度，避免底部浮层高度变化推动内容。 */
private val TABS_HEIGHT = 64.dp

/** 收起态宽度：只留三枚图标。 */
private val TABS_COMPACT_WIDTH = 176.dp

/**
 * iOS 26/27 式动态玻璃标签栏。
 *
 * - 悬浮胶囊、四周留白，玻璃边缘有高光与暗边（上亮下暗的 0.5dp 描边）；
 * - 选中项是一枚主题色玻璃药丸，图标轻微放大，文字不加粗跳变；
 * - [compact] 为 true 时宽度收成只放图标的小胶囊（iOS 的 scroll-to-minimize），
 *   高度保持不变，因此不会反向推动页面滚动位置。
 */
@Composable
fun BottomTabs(
    current: MainTab,
    onSelect: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        val shape = RoundedCornerShape(32.dp)
        val width by animateDpAsState(
            targetValue = if (compact) TABS_COMPACT_WIDTH else maxWidth,
            animationSpec = spring(
                stiffness = Spring.StiffnessMediumLow,
                dampingRatio = Spring.DampingRatioNoBouncy,
            ),
            label = "tabsWidth",
        )
        Box(
            modifier = Modifier
                .width(width)
                .height(TABS_HEIGHT)
                .liquidGlass(
                    backdrop = LocalGlassBackdrop.current,
                    shape = shape,
                    blurRadius = 8.dp,
                    // 与迷你条同一层玻璃：浅色页面底部也保持清晰的悬浮轮廓
                    tint = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.46f),
                )
                // iOS 27 的玻璃边缘：上沿更亮、下沿更暗，给胶囊一圈明确的实体边界
                .border(
                    width = 0.5.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.30f),
                            Color.White.copy(alpha = 0.04f),
                            Color.Black.copy(alpha = 0.10f),
                        ),
                    ),
                    shape = shape,
                ),
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 7.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                MainTab.entries.forEach { tab ->
                    NavItem(
                        tab = tab,
                        selected = tab == current,
                        compact = compact,
                        onClick = { onSelect(tab) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun NavItem(
    tab: MainTab,
    selected: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    val idle = MaterialTheme.colorScheme.onSurfaceVariant
    val iconTint by animateColorAsState(
        targetValue = if (selected) primary else idle.copy(alpha = 0.88f),
        animationSpec = tween(durationMillis = 180),
        label = "navIconTint",
    )
    // 标签文字用前景色而不是主题色：冷调主题的 primary 在浅色玻璃上偏淡，
    // 选中态靠「彩色图标 + 加粗文字 + 药丸底」三层区分，比单靠颜色更清楚。
    val labelColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onSurface else idle,
        animationSpec = tween(durationMillis = 180),
        label = "navLabelColor",
    )
    val pillColor by animateColorAsState(
        targetValue = if (selected) primary.copy(alpha = 0.15f) else Color.Transparent,
        animationSpec = tween(durationMillis = 220),
        label = "navPill",
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.04f else 0.94f,
        animationSpec = spring(
            stiffness = Spring.StiffnessMediumLow,
            dampingRatio = Spring.DampingRatioNoBouncy,
        ),
        label = "navIconScale",
    )
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(50))
            .background(pillColor)
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            )
            .animateContentSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = when (tab) {
                MainTab.HOME -> MusicIcons.Compass
                MainTab.SEARCH -> MusicIcons.Search
                MainTab.MINE -> MusicIcons.Person
            },
            contentDescription = tab.label,
            tint = iconTint,
            modifier = Modifier.size(22.dp).graphicsLayer {
                scaleX = iconScale
                scaleY = iconScale
            },
        )
        AnimatedVisibility(
            visible = !compact,
            enter = fadeIn(tween(160)),
            exit = fadeOut(tween(90)),
        ) {
            Text(
                text = tab.label,
                color = labelColor,
                fontSize = 10.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}
