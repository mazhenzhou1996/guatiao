package com.tablet.community.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
    if (vm.needLogin) {
        LoginScreen(vm)
        return
    }
    val snackbarHostState = remember { SnackbarHostState() }
    // 点击底栏红色「+」后弹出的发布入口菜单（仿小红书：从相册选择 / 相机 / 写文字 / 取消）
    var plusSheet by remember { mutableStateOf(false) }
    // 顶部搜索按钮点击后进入的独立搜索页
    var searchVisible by remember { mutableStateOf(false) }
    // 知乎问题详情页（仿知乎问题 + 回答详情）：状态放在 vm 中，知乎信息流与知乎社区共用
    val zhihuDetailPostId = vm.zhihuDetailPostId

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
                    AppDestination.HOME -> HomeScreen(
                        vm,
                        onOpenSearch = { searchVisible = true },
                        onOpenZhihuPost = { vm.zhihuDetailPostId = it }
                    )
                    // 发帖页：社区内右下角「+」进入，可发布图文 / 提问 / 悬赏 / 资源。
                    AppDestination.PUBLISH -> PublishScreen(vm)
                    // 商店：仿小红书市集（搜索 + 分类 + 服务入口 + 双列瀑布流）
                    AppDestination.MARKET -> MarketHomeScreen(vm)
                    // 消息：仿小红书消息主页（快捷分类 + 会话列表）
                    AppDestination.MESSAGES -> MessagesScreen(vm)
                    // “我”页：仿小红书个人主页布局（资料头部 + 笔记/评论/收藏/赞过）。
                    AppDestination.PROFILE -> ProfileScreen(vm)
                    // 设置页：更新版本等功能。
                    AppDestination.SETTINGS -> SettingsScreen(vm)
                }
            }
            // 社区频道下不再显示「首页」入口和中间的「+」发布按钮，只保留商店 / 消息 / 我。
            // 发布页（写文字流程）与设置页为全屏页面，不显示底栏。
            if (vm.destination != AppDestination.PUBLISH && vm.destination != AppDestination.SETTINGS &&
                !(vm.destination == AppDestination.MESSAGES && vm.messageSubpageOpen)
            ) {
                HomeBottomBar(
                    vm = vm,
                    communityMode = vm.destination == AppDestination.HOME &&
                        vm.homeTab == HomeTab.COMMUNITY,
                    onPublishClick = { plusSheet = true }
                )
            }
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

        // 发布入口弹层打开时，返回键先关闭弹层
        if (plusSheet) {
            BackHandler { plusSheet = false }
        }

        // 设置页返回「我的」页
        if (vm.destination == AppDestination.SETTINGS) {
            BackHandler { vm.navigateTo(AppDestination.PROFILE) }
        }

        // 社区频道的返回层级：社区内部 → 社区主页 → 发现页。
        if (vm.destination == AppDestination.HOME && vm.homeTab == HomeTab.COMMUNITY) {
            BackHandler {
                if (vm.channelCommunityId != null) {
                    vm.selectChannelCommunity(null)
                } else {
                    vm.selectHomeTab(HomeTab.DISCOVER)
                }
            }
        }

        // 独立搜索页：覆盖内容区与底栏，返回时清空搜索词
        if (searchVisible) {
            BackHandler {
                vm.clearSearch()
                searchVisible = false
            }
            SearchPage(
                vm = vm,
                marketOnly = false,
                onClose = {
                    vm.clearSearch()
                    searchVisible = false
                }
            )
        }

        DetailOverlay(vm)

        // 知乎问题详情：盖住内容区与底栏，返回后回到知乎信息流
        zhihuDetailPostId?.let { postId ->
            val closeZhihuDetail = {
                vm.zhihuDetailPostId = null
                vm.zhihuAnswerAutoOpen = false
            }
            BackHandler { closeZhihuDetail() }
            ZhihuDetailPage(
                vm = vm,
                postId = postId,
                onClose = closeZhihuDetail,
                startWithAnswerEditor = vm.zhihuAnswerAutoOpen,
                onOpenWriteAnswer = { vm.zhihuWriteAnswerPostId = postId }
            )
        }

        // 独立「写回答」页面：盖在详情页/信息流之上
        vm.zhihuWriteAnswerPostId?.let { postId ->
            BackHandler { vm.zhihuWriteAnswerPostId = null }
            ZhihuWriteAnswerPage(
                vm = vm,
                postId = postId,
                onClose = { vm.zhihuWriteAnswerPostId = null }
            )
        }

        // 社区页：从详情页的社区卡片进入，铺满整屏
        if (vm.openedCommunityId != null) {
            CommunityPage(vm)
        }

        // 举报页：帖子或评论，铺满整屏并盖在最上层
        if (vm.reportVisible) {
            ReportPage(vm)
        }

        // 底栏「+」发布入口菜单（小红书底部弹层样式）
        if (plusSheet) {
            PlusPublishSheet(
                onDismiss = { plusSheet = false },
                onPickAlbum = {
                    plusSheet = false
                    vm.startCompose()
                },
                onCamera = {
                    plusSheet = false
                    vm.startCompose()
                },
                onWriteText = {
                    plusSheet = false
                    vm.startCompose()
                }
            )
        }
    }
}

/** 仿小红书「+」入口底部弹层：从相册选择 / 相机（拍摄与直播） / 写文字 / 取消。 */
@Composable
private fun PlusPublishSheet(
    onDismiss: () -> Unit,
    onPickAlbum: () -> Unit,
    onCamera: () -> Unit,
    onWriteText: () -> Unit
) {
    val sheetShape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
    Box(modifier = Modifier.fillMaxSize()) {
        // 半透明遮罩，点击关闭
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x66000000))
                .noRippleClickable(onClick = onDismiss)
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .clip(sheetShape)
                .background(Color.White)
        ) {
            SheetItem(text = "从相册选择", onClick = onPickAlbum)
            SheetDivider()
            SheetItem(text = "相机", onClick = onCamera)
            SheetDivider()
            SheetItem(text = "写文字", onClick = onWriteText)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .background(Color(0xFFF5F5F5))
            )
            SheetItem(text = "取消", onClick = onDismiss)
        }
    }
}

@Composable
private fun SheetItem(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .noRippleClickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(text = text, color = Ink, fontSize = 16.sp)
    }
}

@Composable
private fun SheetDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(0.6.dp)
            .background(Color(0xFFEDEDED))
    )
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
 * 白色固定底栏：首页 / 商店 / 圆形红底 + / 消息 / 我。
 * 四个文字入口不配图标，按等宽五等分排布。
 */
@Composable
private fun HomeBottomBar(
    vm: CommunityViewModel,
    communityMode: Boolean = false,
    onPublishClick: () -> Unit = {}
) {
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
            BottomTextItem(
                label = "首页",
                selected = vm.destination == AppDestination.HOME && vm.homeTab != HomeTab.COMMUNITY,
                onClick = {
                    vm.openHomeFeed()
                    vm.navigateTo(AppDestination.HOME)
                }
            )
            BottomTextItem(
                label = "商店",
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
                    // 小红书式发布按钮：红色圆角矩形 + 白色细线「+」
                    Box(
                        modifier = Modifier
                            .width(46.dp)
                            .height(31.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFFF2442))
                            .noRippleClickable { onPublishClick() },
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.foundation.Canvas(modifier = Modifier.size(16.dp)) {
                            val stroke = 2.2.dp.toPx()
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val half = size.width * 0.36f
                            drawLine(
                                color = Color.White,
                                start = androidx.compose.ui.geometry.Offset(cx - half, cy),
                                end = androidx.compose.ui.geometry.Offset(cx + half, cy),
                                strokeWidth = stroke,
                                cap = androidx.compose.ui.graphics.StrokeCap.Round
                            )
                            drawLine(
                                color = Color.White,
                                start = androidx.compose.ui.geometry.Offset(cx, cy - half),
                                end = androidx.compose.ui.geometry.Offset(cx, cy + half),
                                strokeWidth = stroke,
                                cap = androidx.compose.ui.graphics.StrokeCap.Round
                            )
                        }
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
