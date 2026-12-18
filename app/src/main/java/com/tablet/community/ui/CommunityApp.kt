package com.tablet.community.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tablet.community.BuildConfig
import com.tablet.community.CommunityViewModel
import com.tablet.community.core.AppDestination
import com.tablet.community.core.HomeTab

/**
 * 平板横屏根布局：内容区占满全宽，底部固定白色导航栏。
 * 首页不再使用左侧导航或右侧常驻详情，详情通过弹层返回。
 */
@Composable
fun CommunityApp(vm: CommunityViewModel) {
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(vm.toastNonce) {
        val message = vm.toastMessage ?: return@LaunchedEffect
        snackbarHostState.currentSnackbarData?.dismiss()
        snackbarHostState.showSnackbar(
            message = message,
            actionLabel = "知道了",
            duration = SnackbarDuration.Short
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CardWhite)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (vm.destination) {
                    AppDestination.HOME -> HomeScreen(vm)
                    // 集市 / + / 消息 的页面内容已清空，仅保留底栏入口，后续再逐步开发。
                    AppDestination.MARKET,
                    AppDestination.PUBLISH,
                    AppDestination.MESSAGES -> EmptySection()
                    // “我”页为空白占位，底部常显版本号，便于区分每次安装的构建。
                    AppDestination.PROFILE -> EmptySection(
                        footer = "瓜条 v${BuildConfig.VERSION_NAME} · build ${BuildConfig.VERSION_CODE}"
                    )
                }
            }
            // 社区频道下不再显示「首页」入口和中间的「+」发布按钮，只保留集市 / 消息 / 我。
            HomeBottomBar(
                vm = vm,
                communityMode = vm.destination == AppDestination.HOME &&
                    vm.homeTab == HomeTab.COMMUNITY
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 18.dp, end = 18.dp, bottom = 86.dp)
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = Ink,
                contentColor = Color.White,
                actionColor = OrangeLight,
                shape = RoundedCornerShape(14.dp)
            )
        }

        DetailOverlay(vm)

        // 社区页：从详情页的社区卡片进入，铺满整屏
        if (vm.openedCommunityId != null) {
            CommunityPage(vm)
        }

        // 举报页：帖子或评论，铺满整屏并盖在最上层
        if (vm.reportVisible) {
            ReportPage(vm)
        }
    }
}

/** 尚未开发的空白页面：白底无内容，只保留底部导航；footer 用于展示版本号等辅助信息。 */
@Composable
private fun EmptySection(footer: String? = null) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CardWhite)
    ) {
        if (footer != null) {
            Text(
                text = footer,
                color = InkSoft.copy(alpha = 0.65f),
                fontSize = 12.sp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 18.dp)
            )
        }
    }
}

/**
 * 白色固定底栏：首页 / 集市 / 圆形红底 + / 消息 / 我。
 * 四个文字入口不配图标，按等宽五等分排布。
 */
@Composable
private fun HomeBottomBar(vm: CommunityViewModel, communityMode: Boolean = false) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(CardWhite)
    ) {
        ThinDivider(color = Color(0xFFEDEAE4))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!communityMode) {
                BottomTextItem(
                    label = "首页",
                    selected = vm.destination == AppDestination.HOME,
                    onClick = { vm.navigateTo(AppDestination.HOME) }
                )
            }
            BottomTextItem(
                label = "集市",
                selected = vm.destination == AppDestination.MARKET,
                onClick = { vm.navigateTo(AppDestination.MARKET) }
            )
            if (!communityMode) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFF3B30))
                            .noRippleClickable { vm.startCompose() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "+",
                            color = Color.White,
                            fontSize = 25.sp,
                            lineHeight = 25.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
            BottomTextItem(
                label = "消息",
                selected = vm.destination == AppDestination.MESSAGES,
                onClick = { vm.navigateTo(AppDestination.MESSAGES) }
            )
            BottomTextItem(
                label = "我",
                selected = vm.destination == AppDestination.PROFILE,
                onClick = { vm.navigateTo(AppDestination.PROFILE) }
            )
        }
    }
}

@Composable
private fun RowScope.BottomTextItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .clip(RoundedCornerShape(8.dp))
            .noRippleClickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        // 与顶栏 关注 / 发现 / 视频 保持同一套选中样式：当前项加粗放大，其余常规。
        Text(
            text = label,
            color = if (selected) Ink else InkSoft,
            fontSize = if (selected) 19.sp else 17.sp,
            lineHeight = 26.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
        )
    }
}
