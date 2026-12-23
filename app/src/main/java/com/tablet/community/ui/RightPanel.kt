package com.tablet.community.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Reply
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.SentimentDissatisfied
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.AnnotatedString
import android.widget.Toast
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.tablet.community.CommunityViewModel
import com.tablet.community.core.AppDestination
import com.tablet.community.core.CaseStructureReservation
import com.tablet.community.core.Comment
import com.tablet.community.core.DetailTarget
import com.tablet.community.core.ME_ID
import com.tablet.community.core.PaymentReadiness
import com.tablet.community.core.Post
import com.tablet.community.core.PostMedia
import com.tablet.community.core.PostKind
import com.tablet.community.core.TargetType
import kotlinx.coroutines.delay

val PanelBg = Color(0xFFFBFAF7)

/**
 * 详情页：铺满整屏的独立页面（非弹窗卡片），左上角返回列表。
 */
@Composable
fun DetailOverlay(vm: CommunityViewModel) {
    val target = vm.selectedDetail ?: return
    BackHandler { vm.closeDetail() }
    Surface(modifier = Modifier.fillMaxSize(), color = PanelBg) {
        key(target.type, target.id, target.commentId) {
            when (target.type) {
                TargetType.POST -> PostDetailPanel(vm, target.id, target.commentId)
                TargetType.RESOURCE -> ResourceDetailPanel(vm, target.id)
                TargetType.BOUNTY -> BountyDetailPanel(vm, target.id)
            }
        }
    }
}

/**
 * 详情内容面板（普通帖子 / 原创资源 / 吃瓜悬赏），供详情弹层复用。
 * 发布 / 消息 / 我的等页面已直接占满内容区，不再需要常驻右栏。
 */
@Composable
fun RightPanel(vm: CommunityViewModel, modifier: Modifier = Modifier) {
    Box(modifier = modifier.background(PanelBg)) {
        // 左侧分隔线
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxSize()
                .width(1.dp)
                .background(Line)
        )
        val target = vm.selectedDetail
        when {
            vm.destination == AppDestination.PUBLISH -> PublishGuidePanel(vm)
            vm.destination == AppDestination.MESSAGES -> MessagesGuidePanel(vm)
            vm.destination == AppDestination.PROFILE -> BoundaryPanel(vm)
            target != null -> key(target.type, target.id, target.commentId) {
                when (target.type) {
                    TargetType.POST -> PostDetailPanel(vm, target.id, target.commentId)
                    TargetType.RESOURCE -> ResourceDetailPanel(vm, target.id)
                    TargetType.BOUNTY -> BountyDetailPanel(vm, target.id)
                }
            }
            else -> NoSelectionPanel(vm)
        }
    }
}

// ---------------------------------------------------------------------------
// 面板基础骨架
// ---------------------------------------------------------------------------

@Composable
fun PanelScaffold(
    title: String,
    badge: String? = null,
    onClose: (() -> Unit)? = null,
    headerExtra: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().background(PanelBg)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(start = 16.dp, end = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                color = Ink,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            if (badge != null) {
                Spacer(Modifier.width(7.dp))
                TestBadge(badge)
            }
            Spacer(Modifier.weight(1f))
            if (headerExtra != null) headerExtra()
            if (onClose != null) {
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Cream)
                        .clickable(onClick = onClose),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "关闭详情",
                        tint = InkSoft,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
        ThinDivider(color = Line)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 28.dp),
            content = content
        )
    }
}

@Composable
fun PanelTextField(
    label: String? = null,
    value: String,
    onValueChange: (String) -> Unit,
    hint: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 3,
    maxChars: Int = 300,
    counter: Boolean = false
) {
    Column(modifier = modifier.fillMaxWidth()) {
        if (label != null || counter) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (label != null) {
                    Text(label, color = Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.weight(1f))
                if (counter) {
                    Text("${value.length}/$maxChars", color = InkGhost, fontSize = 10.5.sp)
                }
            }
            Spacer(Modifier.height(6.dp))
        }
        BasicTextField(
            value = value,
            onValueChange = { if (it.length <= maxChars) onValueChange(it) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = singleLine,
            minLines = if (singleLine) 1 else minLines,
            maxLines = if (singleLine) 1 else 8,
            textStyle = TextStyle(fontSize = 13.sp, lineHeight = 21.sp, color = Ink),
            cursorBrush = SolidColor(Orange),
            decorationBox = { inner ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(13.dp))
                        .background(Color(0xFFFCFBF8))
                        .border(1.dp, Line, RoundedCornerShape(13.dp))
                        .padding(horizontal = 12.dp, vertical = if (singleLine) 10.dp else 11.dp)
                ) {
                    if (value.isEmpty()) {
                        Text(
                            text = hint,
                            color = InkGhost,
                            fontSize = 12.sp,
                            lineHeight = 19.sp,
                            maxLines = if (singleLine) 1 else 3
                        )
                    }
                    inner()
                }
            }
        )
    }
}

@Composable
private fun PanelSectionTitle(title: String, subtitle: String? = null, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(title, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(subtitle, color = InkFaint, fontSize = 11.sp, lineHeight = 16.sp)
        }
    }
}

@Composable
private fun MetaDot() {
    Text("·", color = InkGhost, fontSize = 11.sp)
}

// ---------------------------------------------------------------------------
// 未选中内容：使用提示
// ---------------------------------------------------------------------------

@Composable
private fun NoSelectionPanel(vm: CommunityViewModel) {
    PanelScaffold(title = "详情", badge = "右侧详情") {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(CardWhite)
                .border(1.dp, Line, RoundedCornerShape(22.dp))
                .padding(18.dp)
        ) {
            SoftIconBadge(
                icon = Icons.Rounded.Explore,
                background = OrangeSoft,
                foreground = Orange,
                size = 44.dp,
                iconSize = 24.dp
            )
            Spacer(Modifier.height(12.dp))
            Text("点一张卡片，在这里看详情", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(
                text = "首页与商店保持多列浏览；点击帖子、原创资源或吃瓜悬赏后，详情、评论、测试支付、交付与悬赏投稿都在右侧完成，不打断浏览。",
                color = InkSoft,
                fontSize = 12.5.sp,
                lineHeight = 20.sp
            )
            Spacer(Modifier.height(13.dp))
            PanelBullet("图文 / 提问", "看正文、测试配图与视频占位，点赞、收藏、评论与评论点赞。")
            PanelBullet("原创资源", "所有人可看预览；测试支付或免费领取后展示交付凭证与交付内容，并完成已购评价。")
            PanelBullet("吃瓜悬赏", "发布者看投稿、采纳结算、退回或撤回；其他机友在开放悬赏下投稿。")
        }
        Spacer(Modifier.height(12.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(CardWhite)
                .border(1.dp, Line, RoundedCornerShape(20.dp))
                .padding(15.dp)
        ) {
            PanelSectionTitle("快捷入口", "当前账号：橙子机友（本地内测账号）")
            Spacer(Modifier.height(11.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SecondaryActionButton(
                    text = "去发现",
                    onClick = {
                        vm.navigateTo(AppDestination.HOME)
                        vm.selectHomeTab(com.tablet.community.core.HomeTab.DISCOVER)
                    },
                    icon = Icons.Rounded.Home,
                    height = 36.dp,
                    modifier = Modifier.weight(1f),
                    container = CardWhite
                )
                SecondaryActionButton(
                    text = "逛商店",
                    onClick = { vm.navigateTo(AppDestination.MARKET) },
                    icon = Icons.Rounded.Storefront,
                    height = 36.dp,
                    modifier = Modifier.weight(1f),
                    container = CardWhite
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SecondaryActionButton(
                    text = "去发布",
                    onClick = { vm.startCompose() },
                    icon = Icons.Rounded.AddCircle,
                    height = 36.dp,
                    modifier = Modifier.weight(1f),
                    container = CardWhite
                )
                SecondaryActionButton(
                    text = "我的瓜子",
                    onClick = { vm.navigateTo(AppDestination.PROFILE) },
                    icon = Icons.Rounded.Payments,
                    height = 36.dp,
                    modifier = Modifier.weight(1f),
                    container = CardWhite
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        NoticeCard(
            title = "内测环境说明",
            body = "当前所有内容、瓜子余额、订单与悬赏均为本机持久化测试数据；支付为模拟，重启应用后保留。",
            icon = Icons.Rounded.Info,
            background = OrangeSoft.copy(alpha = 0.72f),
            foreground = OrangeDeep
        )
    }
}

@Composable
private fun PanelBullet(title: String, body: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .padding(top = 6.dp)
                .size(6.dp)
                .clip(CircleShape)
                .background(Orange)
        )
        Spacer(Modifier.width(9.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Ink, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(1.dp))
            Text(body, color = InkSoft, fontSize = 11.5.sp, lineHeight = 18.sp)
        }
    }
}

// ---------------------------------------------------------------------------
// 普通帖子详情（参考小红书笔记详情：左大图 + 右详情/评论 + 底部操作栏）
// ---------------------------------------------------------------------------


/** 小米社区风格的小图标：橙色渐变圆角方块 + 白色“米”。 */
@Composable
private fun XiaomiCommunityLogo(size: androidx.compose.ui.unit.Dp = 16.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.3f))
            .background(
                Brush.linearGradient(listOf(Color(0xFFFF9A4D), Color(0xFFFF5A1F)))
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "米",
            color = Color.White,
            fontSize = (size.value * 0.68f).sp,
            fontWeight = FontWeight.Bold
        )
    }
}

internal val ipRegionPool = listOf("山东", "北京", "广东", "浙江", "江苏", "四川", "上海", "湖北")

internal fun ipRegionOf(seed: String): String = ipRegionPool[(seed.hashCode() and 0x7FFFFFFF) % ipRegionPool.size]
@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun PostDetailPanel(vm: CommunityViewModel, postId: String, focusCommentId: String? = null) {
    val state = vm.state
    val post = state.post(postId)
    if (post == null) {
        PanelScaffold(title = "帖子详情", onClose = vm::closeDetail) {
            EmptyState(
                icon = Icons.Rounded.Info,
                title = "这条内容不存在",
                body = "该内容可能已被删除，回到列表选择其他内容。"
            )
        }
        return
    }
    val community = state.community(post.communityId)
    val author = state.user(post.authorId)
    val isMine = post.authorId == ME_ID
    val following = state.isFollowing(post.authorId)

    var input by remember(post.id) { mutableStateOf("") }
    var replyTo by remember(post.id) { mutableStateOf<String?>(null) }
    var replyTargetId by remember(post.id) { mutableStateOf<String?>(null) }
    var composerExpanded by remember(post.id) { mutableStateOf(false) }
    val scroll = rememberScrollState()
    val commentFocus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    var composerBounds by remember(post.id) { mutableStateOf<Rect?>(null) }
    val firstMedia = post.media.firstOrNull()
    var mediaSheetOpen by remember(post.id) { mutableStateOf(false) }
    var fullscreenImage by remember(post.id) { mutableStateOf<String?>(null) }
    var actionComment by remember(post.id) { mutableStateOf<Comment?>(null) }
    var favoritedComments by remember(post.id) { mutableStateOf<Set<String>>(emptySet()) }
    var dislikedComments by remember(post.id) { mutableStateOf<Set<String>>(emptySet()) }
    var collectTip by remember(post.id) { mutableStateOf<String?>(null) }
    var threadShowCount by remember(post.id) { mutableStateOf<Map<String, Int>>(emptyMap()) }
    val targetCommentBringIntoView = remember(post.id, focusCommentId) { BringIntoViewRequester() }
    LaunchedEffect(collectTip) {
        if (collectTip != null) {
            delay(1500)
            collectTip = null
        }
    }
    // 从「我 → 评论」进入时：先展开目标回复所在的楼层，再滚动到这条评论的位置。
    LaunchedEffect(post.id, focusCommentId) {
        val targetId = focusCommentId ?: return@LaunchedEffect
        val all = post.comments
        val target = all.firstOrNull { it.id == targetId } ?: return@LaunchedEffect
        var root = target
        val seen = mutableSetOf<String>()
        while (!root.parentId.isNullOrEmpty() && seen.add(root.id)) {
            val parent = all.firstOrNull { it.id == root.parentId } ?: break
            root = parent
        }
        if (root.id != target.id) {
            val replies = all.filter { it.parentId == root.id }.sortedBy { it.createdAt }
            val directIndex = replies.indexOfFirst { it.id == target.id }
            var needed = 1
            if (directIndex >= 0) {
                needed = directIndex + 1
            } else {
                val parent = all.firstOrNull { it.id == target.parentId }
                val parentIndex = replies.indexOfFirst { it.id == parent?.id }
                if (parent != null && parentIndex >= 0) {
                    val nested = all.filter { it.parentId == parent.id }.sortedBy { it.createdAt }
                    val nestedIndex = nested.indexOfFirst { it.id == target.id }
                    if (nestedIndex >= 0) needed = maxOf(parentIndex + 1, nestedIndex + 1)
                }
            }
            val current = threadShowCount[root.id] ?: 1
            if (needed > current) {
                threadShowCount = threadShowCount + (root.id to needed)
            }
        }
        withFrameNanos { }
        withFrameNanos { }
        delay(60)
        runCatching { targetCommentBringIntoView.bringIntoView() }
    }
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    fun startReply(authorName: String, parentCommentId: String? = null) {
        replyTo = authorName
        replyTargetId = parentCommentId
        composerExpanded = true
        runCatching { commentFocus.requestFocus() }
        keyboard?.show()
    }

    fun publishComment() {
        val content = input.trim()
        if (content.length < 2) return
        val result = vm.addComment(post.id, content, replyTo, replyTargetId)
        if (result.ok) {
            input = ""
            replyTo = null
            replyTargetId = null
            composerExpanded = false
            focusManager.clearFocus()
            keyboard?.hide()
        }
    }

    /** 点击输入框/输入法以外区域：收起输入框并清空未发送评论。 */
    fun collapseComposerAndClear() {
        input = ""
        replyTo = null
        replyTargetId = null
        composerExpanded = false
        focusManager.clearFocus()
        keyboard?.hide()
    }

    LaunchedEffect(composerExpanded) {
        if (composerExpanded) {
            delay(80)
            runCatching { commentFocus.requestFocus() }
            keyboard?.show()
        }
    }

    val portrait = LocalConfiguration.current.let { it.screenHeightDp >= it.screenWidthDp }

    // 配图区：横屏放左侧，竖屏放在正文上方；fillWidth=true 时占满可用宽度（竖屏）
    val mediaPane: @Composable (Modifier, Boolean) -> Unit = { paneModifier, fillWidth ->
        // 图片四周不再铺灰色，直接是白色背景，只显示图片本身
        BoxWithConstraints(modifier = paneModifier.background(CardWhite)) {
                val galleries = when {
                    post.media.isEmpty() -> listOf(PostMedia(palette = 0, label = post.title))
                    !post.isSeed && post.kind == PostKind.IMAGE_TEXT && post.video == null -> {
                        // 文字图片帖：保留展开说说里插入的真实图片；其余文字按「一行 6 字、一页 5 行」重新分页。
                        val imageMedias = post.media.filter { !it.imageUrl.isNullOrBlank() }
                        val textMedias = post.media.filter { it.imageUrl.isNullOrBlank() }
                        val pages = coverRepaginate(textMedias.map { it.label })
                        val textCards = pages.mapIndexed { index, label ->
                            PostMedia(
                                palette = textMedias.getOrNull(index)?.palette
                                    ?: textMedias.firstOrNull()?.palette ?: 0,
                                label = label
                            )
                        }
                        imageMedias + textCards
                    }
                    else -> post.media
                }
                val showDots = galleries.size > 1
                val dotsHeight = if (showDots) 24.dp else 0.dp
                val availWidth = if (fillWidth) maxWidth else maxWidth - 36.dp
                // 竖屏：图片通栏满宽、无圆角无留白；横屏：按可用高度反算 9:16 宽度，完整显示不裁切
                val availHeight = if (fillWidth) maxHeight else maxHeight - 28.dp - dotsHeight - 20.dp
                val artHeight = if (fillWidth) maxHeight else minOf(availWidth * 16f / 9f, availHeight)
                val artWidth = if (fillWidth) maxWidth else artHeight * 9f / 16f
                val pagerState = rememberPagerState(pageCount = { galleries.size })
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .then(
                            if (fillWidth) Modifier
                            else Modifier
                                .padding(start = 18.dp, end = 18.dp)
                                .padding(top = 22.dp, bottom = 6.dp)
                        )
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = if (fillWidth) Alignment.TopCenter else Alignment.Center
                    ) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier
                            .width(artWidth)
                            .height(artHeight),
                        pageSpacing = if (fillWidth) 0.dp else 10.dp
                    ) { page ->
                        val item = galleries[page]
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(artHeight)
                                .combinedClickable(
                                    onClick = {
                                        if (!item.imageUrl.isNullOrBlank()) fullscreenImage = item.imageUrl
                                    },
                                    onLongClick = { mediaSheetOpen = true }
                                )
                        ) {
                            val isTextCover = item.imageUrl.isNullOrBlank() &&
                            !post.isSeed && post.kind == PostKind.IMAGE_TEXT &&
                            post.video == null && post.media.isNotEmpty()
                        if (isTextCover) {
                            val textPageCount = galleries.count { it.imageUrl.isNullOrBlank() }
                            val textPage = galleries.take(page).count { it.imageUrl.isNullOrBlank() }
                            CoverCard(
                                text = item.label,
                                style = item.palette,
                                variant = 0,
                                page = textPage,
                                pageCount = textPageCount.coerceAtLeast(1),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(artHeight),
                                maxFontRatio = 0.66f,
                                cornerRadius = if (fillWidth) 0.dp else 6.dp
                            )
                        } else {
                            CoverArt(
                                palette = item.palette,
                                label = item.label,
                                modifier = Modifier.fillMaxWidth(),
                                height = artHeight,
                                cornerRadius = if (fillWidth) 0.dp else 6.dp,
                                videoDuration = post.video?.duration,
                                watermark = if (post.video != null) "测试视频封面占位" else "内测配图",
                                labelMaxLines = 5,
                                labelSize = 30.sp,
                                centerLabel = true,
                                imageUrl = item.imageUrl
                            )
                        }
                        }
                    }
                    }
                    if (showDots) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = if (fillWidth) 10.dp else 30.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(galleries.size) { index ->
                                val active = pagerState.currentPage == index
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 3.dp)
                                        .size(7.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(if (active) Color(0xFFE23A2E) else Color(0xFFD9D3C9))
                                )
                            }
                        }
                    }
                }
        }
    }

    // 内容区：作者 / 正文 / 标签 / 社区 / 评论 / 操作栏
    val contentPane: @Composable (Modifier) -> Unit = { paneModifier ->
            Column(
                modifier = paneModifier
                    .padding(top = if (portrait) 0.dp else 22.dp, bottom = if (portrait) 0.dp else 6.dp)
                    .then(if (portrait) Modifier.background(CardWhite) else Modifier)
            ) {
                // 竖屏：复刻小红书帖子页，顶部作者栏固定不滚动
                if (portrait) {
                    AuthorBarRow(
                        name = post.authorName,
                        badge = author?.badge,
                        palette = author?.palette ?: 0,
                        following = following,
                        isMine = isMine,
                        onBack = { vm.closeDetail() },
                        onFollow = { vm.toggleFollow(post.authorId) },
                        onShare = { mediaSheetOpen = true },
                        onReport = { vm.openPostReport(post.id) }
                    )
                    ThinDivider(color = Color(0xFFF0EEE9))
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(scroll)
                ) {
                    // 竖屏：图片通栏满宽铺满，无圆角无左右留白
                    if (portrait) {
                        val mediaHeight = (LocalConfiguration.current.screenWidthDp * 1.2f).dp
                        mediaPane(Modifier.fillMaxWidth().height(mediaHeight), true)
                        Spacer(Modifier.height(12.dp))
                    }
                    // 横屏作者行 + 关注（竖屏时作者栏固定在顶部，这里不再重复）
                    if (!portrait) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        InitialAvatar(name = post.authorName, palette = author?.palette ?: 0, size = 34.dp)
                        Spacer(Modifier.width(9.dp))
                        Text(
                            text = post.authorName,
                            color = Ink,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                        Spacer(Modifier.weight(1f))
                        if (isMine) {
                            AppTag(text = "我发布的", background = Color(0xFFF2EFEA), foreground = InkSoft)
                        } else {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .border(
                                        1.dp,
                                        if (following) Line else Color(0xFFE23A2E),
                                        RoundedCornerShape(999.dp)
                                    )
                                    .clickable { vm.toggleFollow(post.authorId) }
                                    .padding(horizontal = 26.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (following) "已关注" else "关注",
                                    color = if (following) InkSoft else Color(0xFFE23A2E),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 1.5.sp
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    ThinDivider(color = Line)
                    Spacer(Modifier.height(14.dp))
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (portrait) Modifier.padding(horizontal = 16.dp) else Modifier)
                    ) {
                    // 标题 + 更多（举报）
                    var reportMenu by remember(post.id) { mutableStateOf(false) }
                    Row(verticalAlignment = Alignment.Top) {
                        Text(
                            text = post.title,
                            color = Ink,
                            fontSize = 20.sp,
                            lineHeight = 28.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        if (!portrait) {
                        Box {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .clickable { reportMenu = true },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreHoriz,
                                    contentDescription = "更多",
                                    tint = InkFaint,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = reportMenu,
                                onDismissRequest = { reportMenu = false },
                                shape = RoundedCornerShape(8.dp),
                                containerColor = CardWhite
                            ) {
                                DropdownMenuItem(
                                    text = { Text("举报", color = Ink, fontSize = 13.sp) },
                                    onClick = {
                                        reportMenu = false
                                        vm.openPostReport(post.id)
                                    }
                                )
                            }
                        }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // 正文：展开说说里插入的图片按输入顺序直接显示在正文区域，不放进封面图集。
                    if (post.inlineBlocks.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            post.inlineBlocks.forEach { block ->
                                val imageUrl = block.imageUrl
                                if (!imageUrl.isNullOrBlank()) {
                                    NetworkImage(
                                        url = imageUrl,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(220.dp)
                                            .clickable { fullscreenImage = imageUrl },
                                        cornerRadius = 12.dp,
                                        contentScale = ContentScale.Fit
                                    )
                                } else if (block.text.isNotEmpty()) {
                                    Text(
                                        text = block.text,
                                        color = Ink.copy(alpha = 0.9f),
                                        fontSize = 15.5.sp,
                                        lineHeight = 26.sp
                                    )
                                }
                            }
                        }
                    } else {
                        Text(
                            text = post.content,
                            color = Ink.copy(alpha = 0.9f),
                            fontSize = 15.5.sp,
                            lineHeight = 26.sp
                        )
                    }

                    // 行内话题标签
                    if (post.tags.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            post.tags.forEach { tag ->
                                Text(
                                    text = "#$tag",
                                    color = Color(0xFF2B5A9E),
                                    fontSize = 14.3.sp,
                                    lineHeight = 23.sp
                                )
                            }
                        }
                    }
                    // 详情页信息区（对齐网页）：社区卡片 → 发布时间 / 阅读 / IP 属地
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFF2F2F2))
                            .border(1.dp, Color(0xFFE5E5E5), RoundedCornerShape(8.dp))
                            .clickable { vm.openCommunityChannel(post.communityId) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        InitialAvatar(
                            name = community?.name ?: "社区",
                            palette = community?.palette ?: 0,
                            size = 44.dp,
                            square = true
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = community?.name ?: "社区",
                                color = Ink,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = community?.description?.takeIf { it.isNotBlank() }
                                    ?: "平板上的一切讨论都在这里",
                                color = InkFaint,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .padding(end = 22.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color.White)
                                .border(1.dp, Color(0xFFF04438), RoundedCornerShape(999.dp))
                                .padding(horizontal = 18.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "进入社区",
                                color = Color(0xFFF04438),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 2.sp,
                                maxLines = 1
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "发布于 ${formatRelativeTime(post.createdAt)} · 阅读 ${formatCount(post.viewTotal)} · IP 属地：北京",
                        color = InkFaint,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    // 视频信息
                    val video = post.video
                    if (video != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "测试视频 · ${video.title} · 时长 ${video.duration} · 片段占位 ${video.testClipId}",
                            color = InkFaint,
                            fontSize = 11.sp,
                            lineHeight = 16.sp
                        )
                    }

                    // 关联资源 / 悬赏入口
                    if (post.kind == PostKind.RESOURCE) {
                        state.resourceByPost(post.id)?.let { resource ->
                            Spacer(Modifier.height(12.dp))
                            PanelLinkCard(
                                title = "这是一条原创资源帖",
                                body = "前往原创资源详情查看预览、测试支付与交付内容。",
                                onClick = { vm.openDetail(DetailTarget(TargetType.RESOURCE, resource.id)) }
                            )
                        }
                    }
                    Spacer(Modifier.height(15.dp))
                    ThinDivider(color = Line)
                    Spacer(Modifier.height(14.dp))

                    // 评论入口：头像 + 输入框（放在分割线下面）
                    val me = state.user(ME_ID)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        InitialAvatar(
                            name = me?.name ?: "我",
                            palette = me?.palette ?: 0,
                            size = 30.dp
                        )
                        Spacer(Modifier.width(9.dp))
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0xFFF4F4F4))
                                .clickable { commentFocus.requestFocus() }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = null,
                                tint = InkFaint,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(7.dp))
                            Text(
                                text = if (replyTo != null) "回复 @$replyTo…" else "写下你的评论…",
                                color = InkFaint,
                                fontSize = 13.5.sp,
                                maxLines = 1
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))

                    // 评论区
                    Text(
                        text = "共 ${post.comments.size} 条评论",
                        color = Ink,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(12.dp))
                    if (post.comments.isEmpty()) {
                        Text(
                            text = "还没有评论，来写下第一条内测评论。",
                            color = InkFaint,
                            fontSize = 12.sp,
                            lineHeight = 18.sp
                        )
                    } else {
                        val allComments = post.comments
                        val pinnedId = post.pinnedCommentId
                        fun rootIdOf(id: String): String {
                            var current = allComments.firstOrNull { it.id == id } ?: return id
                            val seen = mutableSetOf<String>()
                            while (!current.parentId.isNullOrEmpty() && seen.add(current.id)) {
                                current = allComments.firstOrNull { it.id == current.parentId } ?: break
                            }
                            return current.id
                        }
                        val pinnedRootId = pinnedId?.let { rootIdOf(it) }
                        val pinnedIsTopLevel = pinnedId != null && allComments.any {
                            it.id == pinnedId && it.parentId.isNullOrEmpty()
                        }
                        val topLevel = allComments.filter { it.parentId.isNullOrEmpty() }
                            .sortedWith(
                                compareByDescending<Comment> { it.id == pinnedRootId }
                                    .thenByDescending { it.createdAt }
                            )
                        fun childrenOf(id: String) =
                            allComments.filter { it.parentId == id }.sortedBy { it.createdAt }
                        topLevel.forEach { comment ->
                            CommentRow(
                                comment = comment,
                                canReply = true,
                                canLike = true,
                                onLike = { vm.toggleCommentLike(post.id, comment.id) },
                                onReply = { startReply(comment.authorName, comment.id) },
                                onReport = { vm.openCommentReport(post.id, comment.id) },
                                isPostAuthor = comment.authorId == post.authorId,
                                pinned = comment.id == pinnedId,
                                disliked = dislikedComments.contains(comment.id),
                                onDislike = { dislikedComments = dislikedComments + comment.id },
                                onLongPress = { actionComment = comment },
                                modifier = if (comment.id == focusCommentId) {
                                    Modifier.bringIntoViewRequester(targetCommentBringIntoView)
                                } else Modifier
                            )
                            val replies = childrenOf(comment.id)
                            if (replies.isNotEmpty()) {
                                // 每条评论只用一个统一计数：默认展示 1 条（含该回复下的回复），每次点击多展示 5 条，直到全部展示
                                // 置顶的是回复时，自动展开其所在楼层，保证置顶内容可见。
                                val limit = if (!pinnedIsTopLevel && comment.id == pinnedRootId) 999
                                else threadShowCount[comment.id] ?: 1
                                val visibleReplies = replies.take(limit)
                                val hiddenCount = (replies.size - visibleReplies.size) + visibleReplies.sumOf { r ->
                                    val c = childrenOf(r.id).size
                                    (c - minOf(c, limit)).coerceAtLeast(0)
                                }
                                val hasMoreTotal = replies.size > 1 || replies.any { childrenOf(it.id).isNotEmpty() }
                                Spacer(Modifier.height(2.dp))
                                Column(modifier = Modifier.padding(start = 42.dp)) {
                                    visibleReplies.forEach { reply ->
                                        ReplyRow(
                                            comment = reply,
                                            avatarSize = 24.dp,
                                            showReplyTo = false,
                                            onLike = { vm.toggleCommentLike(post.id, reply.id) },
                                            onReply = { startReply(reply.authorName, reply.id) },
                                            onReport = { vm.openCommentReport(post.id, reply.id) },
                                            isPostAuthor = reply.authorId == post.authorId,
                                            pinned = reply.id == pinnedId,
                                            disliked = dislikedComments.contains(reply.id),
                                            onDislike = { dislikedComments = dislikedComments + reply.id },
                                            onLongPress = { actionComment = reply },
                                            modifier = if (reply.id == focusCommentId) {
                                                Modifier.bringIntoViewRequester(targetCommentBringIntoView)
                                            } else Modifier
                                        )
                                        val nested = childrenOf(reply.id)
                                        if (nested.isNotEmpty()) {
                                            // 回复的回复与评论的回复保持同一起点，不再额外缩进
                                            nested.take(limit).forEach { child ->
                                                ReplyRow(
                                                    comment = child,
                                                    avatarSize = 22.dp,
                                                    showReplyTo = true,
                                                    onLike = { vm.toggleCommentLike(post.id, child.id) },
                                                    onReply = { startReply(child.authorName, reply.id) },
                                                    onReport = { vm.openCommentReport(post.id, child.id) },
                                                    isPostAuthor = child.authorId == post.authorId,
                                                    pinned = child.id == pinnedId,
                                                    disliked = dislikedComments.contains(child.id),
                                                    onDislike = { dislikedComments = dislikedComments + child.id },
                                                    onLongPress = { actionComment = child },
                                                    modifier = if (child.id == focusCommentId) {
                                                        Modifier.bringIntoViewRequester(targetCommentBringIntoView)
                                                    } else Modifier
                                                )
                                            }
                                        }
                                    }
                                    // 所有展开/收起按钮统一放在同一块，并与评论的回复左对齐
                                    if (hiddenCount > 0) {
                                        XhsExpandReplies(
                                            text = if (limit <= 1) "展开 $hiddenCount 条回复" else "展开更多回复",
                                            onClick = {
                                                threadShowCount = threadShowCount + (comment.id to (limit + 5))
                                            }
                                        )
                                    } else if (hasMoreTotal) {
                                        XhsExpandReplies(
                                            text = "收起回复",
                                            onClick = { threadShowCount = threadShowCount - comment.id }
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    }
                }

                // 操作栏与评论区之间的分割线
                ThinDivider(color = Line)

                // 底部操作栏：点击输入框或点击回复后展开为大输入框（小红书风格）
                if (composerExpanded) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned { composerBounds = it.boundsInRoot() }
                            .background(CardWhite)
                            .padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 96.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFF4F4F4))
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            BasicTextField(
                                value = input,
                                onValueChange = { if (it.length <= 300) input = it },
                                maxLines = 6,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 76.dp)
                                    .focusRequester(commentFocus)
                                    .onFocusChanged { state -> if (state.isFocused) composerExpanded = true },
                                textStyle = TextStyle(fontSize = 15.5.sp, color = Ink, lineHeight = 22.sp),
                                cursorBrush = SolidColor(Orange),
                                decorationBox = { inner ->
                                    Box {
                                        if (input.isEmpty()) {
                                            Text(
                                                text = if (replyTo != null) "回复 $replyTo…" else "说点什么…",
                                                color = InkFaint,
                                                fontSize = 15.5.sp
                                            )
                                        }
                                        inner()
                                    }
                                }
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        Toast.makeText(context, "图片功能暂未开放", Toast.LENGTH_SHORT).show()
                                    }
                                    .padding(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Image,
                                    contentDescription = "图片",
                                    tint = InkSoft,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        if (input.length <= 290) input = input + "😀"
                                    }
                                    .padding(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EmojiEmotions,
                                    contentDescription = "表情",
                                    tint = InkSoft,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (input.isNotBlank()) Color(0xFFE23A2E) else Color(0x66E23A2E))
                                    .clickable(enabled = input.isNotBlank()) { publishComment() }
                                    .padding(horizontal = 24.dp, vertical = 9.dp)
                            ) {
                                Text(
                                    text = if (replyTo != null) "回复" else "发送",
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = if (portrait) 13.dp else 0.dp,
                                end = if (portrait) 6.dp else 0.dp,
                                top = 10.dp,
                                bottom = if (portrait) 10.dp else 0.dp
                            ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0xFFF4F4F4))
                                .padding(start = 14.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = "写评论",
                                tint = InkFaint,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(7.dp))
                            BasicTextField(
                                value = input,
                                onValueChange = { if (it.length <= 300) input = it },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .focusRequester(commentFocus)
                                    .onFocusChanged { state -> if (state.isFocused) composerExpanded = true },
                                textStyle = TextStyle(fontSize = 15.5.sp, color = Ink),
                                cursorBrush = SolidColor(Orange),
                                decorationBox = { inner ->
                                    Box {
                                        if (input.isEmpty()) {
                                            Text(
                                                text = if (replyTo != null) "回复 $replyTo…" else "说点什么…",
                                                color = InkFaint,
                                                fontSize = 15.5.sp
                                            )
                                        }
                                        inner()
                                    }
                                }
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        XhsAction(
                            icon = if (post.likedByMe) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            text = formatCount(post.likes),
                            active = post.likedByMe,
                            onClick = { vm.toggleLike(post.id) }
                        )
                        Spacer(Modifier.width(2.dp))
                        XhsAction(
                            icon = if (post.favoritedByMe) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            text = formatCount(post.favorites),
                            active = post.favoritedByMe,
                            onClick = { vm.toggleFavorite(post.id) }
                        )
                        Spacer(Modifier.width(2.dp))
                        XhsAction(
                            icon = Icons.Rounded.ChatBubbleOutline,
                            text = formatCount(post.comments.size),
                            active = false,
                            onClick = {
                                replyTo = null
                                replyTargetId = null
                                composerExpanded = true
                                runCatching { commentFocus.requestFocus() }
                                keyboard?.show()
                            }
                        )
                    }
                }
            }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (composerExpanded) Modifier.pointerInput(post.id) {
                    awaitEachGesture {
                        val down = awaitFirstDown(
                            requireUnconsumed = false,
                            pass = PointerEventPass.Initial
                        )
                        val insideComposer = composerBounds?.contains(down.position) == true
                        if (!insideComposer) {
                            down.consume()
                            collapseComposerAndClear()
                        }
                    }
                } else Modifier
            )
    ) {
        if (portrait) {
            contentPane(Modifier.fillMaxSize().background(CardWhite))
        } else {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .background(PanelBg)
                    .padding(end = 18.dp)
            ) {
                mediaPane(Modifier.weight(0.40f).fillMaxHeight(), false)
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(Color(0xFFD6D6D6))
                )
                Spacer(Modifier.width(26.dp))
                contentPane(Modifier.weight(0.60f).fillMaxHeight())
            }
        }

        if (mediaSheetOpen) {
            PostMediaActionSheet(
                onDismiss = { mediaSheetOpen = false },
                onDislike = {
                    mediaSheetOpen = false
                    Toast.makeText(context, "已标记为不喜欢，将减少同类内容推荐", Toast.LENGTH_SHORT).show()
                },
                onReport = {
                    mediaSheetOpen = false
                    vm.openPostReport(post.id)
                },
                onShare = {
                    mediaSheetOpen = false
                    val shareText = "【瓜条】${post.authorName}：${post.title.ifBlank { post.content.take(30) }}"
                    clipboard.setText(AnnotatedString(shareText))
                    Toast.makeText(context, "已复制分享内容，可粘贴分享给好友", Toast.LENGTH_SHORT).show()
                },
                showPushZhihu = vm.canPushToZhihu,
                onPushZhihu = {
                    mediaSheetOpen = false
                    vm.pushPostToZhihu(post.id)
                }
            )
        }

        actionComment?.let { c ->
            CommentActionSheet(
                favorited = favoritedComments.contains(c.id),
                disliked = dislikedComments.contains(c.id),
                isOwn = c.authorId == ME_ID,
                canPin = post.authorId == ME_ID,
                pinned = post.pinnedCommentId == c.id,
                onDismiss = { actionComment = null },
                onReply = {
                    actionComment = null
                    val all = post.comments
                    val parent = all.firstOrNull { it.id == c.parentId }
                    val anchor = when {
                        c.parentId.isNullOrEmpty() -> c.id
                        parent != null && parent.parentId.isNullOrEmpty() -> c.id
                        else -> c.parentId
                    }
                    startReply(c.authorName, anchor)
                },
                onFavorite = {
                    val wasFav = favoritedComments.contains(c.id)
                    favoritedComments = if (wasFav) favoritedComments - c.id else favoritedComments + c.id
                    actionComment = null
                    collectTip = if (wasFav) "已取消收藏" else "收藏成功"
                },
                onCopy = {
                    clipboard.setText(AnnotatedString(c.content))
                    actionComment = null
                    Toast.makeText(context, "已复制评论", Toast.LENGTH_SHORT).show()
                },
                onDislike = {
                    dislikedComments = dislikedComments + c.id
                    actionComment = null
                    Toast.makeText(context, "已标记为不喜欢", Toast.LENGTH_SHORT).show()
                },
                onReport = {
                    actionComment = null
                    vm.openCommentReport(post.id, c.id)
                },
                onDelete = {
                    actionComment = null
                    vm.deleteComment(post.id, c.id)
                },
                onPin = {
                    actionComment = null
                    vm.togglePinComment(post.id, c.id)
                }
            )
        }

        // 收藏提示：显示在底部评论输入框的正上方
        collectTip?.let { tip ->
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 86.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xCC1A1A1A))
                    .padding(horizontal = 18.dp, vertical = 9.dp)
            ) {
                Text(
                    text = tip,
                    color = Color.White,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        fullscreenImage?.let { url ->
            FullscreenImageViewer(url = url, onDismiss = { fullscreenImage = null })
        }
    }
}

/** 帖子图片全屏预览：黑色背景完整显示图片，点击或返回关闭。 */
@Composable
private fun FullscreenImageViewer(url: String, onDismiss: () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.Center
        ) {
            NetworkImage(
                url = url,
                modifier = Modifier.fillMaxSize(),
                cornerRadius = 0.dp,
                contentScale = ContentScale.Fit,
                backgroundColor = Color.Transparent
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 10.dp, end = 14.dp)
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color(0x66000000))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "关闭全屏图片",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

/** 长按帖子图片弹出的底部菜单（复刻小红书）：不喜欢 / 举报 / 分享。直接画在应用最上层，避让系统导航栏。 */
@Composable
private fun PostMediaActionSheet(
    onDismiss: () -> Unit,
    onDislike: () -> Unit,
    onReport: () -> Unit,
    onShare: () -> Unit,
    showPushZhihu: Boolean = false,
    onPushZhihu: () -> Unit = {}
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x66000000))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                .background(Color(0xFFF3F3F3))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(bottom = 14.dp)
        ) {
            Box(
                modifier = Modifier.fillMaxWidth().height(22.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(38.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFFC8C8C8))
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(CardWhite)
            ) {
                CommentSheetRow(
                    icon = Icons.Rounded.SentimentDissatisfied,
                    label = "不喜欢",
                    onClick = onDislike
                )
                CommentSheetDivider()
                CommentSheetRow(
                    icon = Icons.Rounded.ReportProblem,
                    label = "举报",
                    trailingChevron = true,
                    onClick = onReport
                )
                CommentSheetDivider()
                CommentSheetRow(
                    icon = Icons.Rounded.NorthEast,
                    label = "分享",
                    onClick = onShare
                )
                if (showPushZhihu) {
                    CommentSheetDivider()
                    CommentSheetRow(
                        icon = Icons.Rounded.Send,
                        label = "推送知乎",
                        onClick = onPushZhihu
                    )
                }
            }
        }
    }
}

/** 帖子顶部的作者横条（复刻小红书）：左返回+头像+网名，右关注 / 分享。 */
@Composable
private fun AuthorBarRow(
    name: String,
    badge: String?,
    palette: Int,
    following: Boolean,
    isMine: Boolean,
    onBack: () -> Unit,
    onFollow: () -> Unit,
    onShare: () -> Unit,
    onReport: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .padding(start = 6.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 返回：细线「<」，尺寸对齐小红书（约 10dp 宽 × 18dp 高）
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .clickable(onClick = onBack),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(24.dp)) {
                val w = size.width
                val h = size.height
                val stroke = 1.8.dp.toPx()
                drawLine(
                    color = Ink,
                    start = Offset(w * 0.60f, h * 0.15f),
                    end = Offset(w * 0.30f, h * 0.50f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Ink,
                    start = Offset(w * 0.30f, h * 0.50f),
                    end = Offset(w * 0.60f, h * 0.85f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
            }
        }
        Spacer(Modifier.width(4.dp))
        InitialAvatar(name = name, palette = palette, size = 32.dp)
        Spacer(Modifier.width(12.dp))
        Text(
            text = name,
            color = Ink,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        if (isMine) {
            AppTag(text = "我发布的", background = Color(0xFFF2EFEA), foreground = InkSoft)
        } else {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .border(
                        1.dp,
                        if (following) Line else Color(0xFFE23A2E),
                        RoundedCornerShape(999.dp)
                    )
                    .clickable(onClick = onFollow)
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (following) "已关注" else "关注",
                    color = if (following) InkSoft else Color(0xFFE23A2E),
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.sp
                )
            }
        }
        Spacer(Modifier.width(6.dp))
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .clickable(onClick = onShare),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.NorthEast,
                contentDescription = "分享",
                tint = Ink,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun XhsAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String?,
    active: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = text,
            tint = if (active) Orange else InkSoft,
            modifier = Modifier.size(22.dp)
        )
        if (text != null) {
            Spacer(Modifier.width(6.dp))
            Text(
                text = text,
                color = if (active) Orange else InkSoft,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}


@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CommentRow(
    comment: Comment,
    canReply: Boolean,
    canLike: Boolean,
    onLike: () -> Unit,
    onReply: () -> Unit,
    onReport: () -> Unit = {},
    isPostAuthor: Boolean = false,
    pinned: Boolean = false,
    disliked: Boolean = false,
    onDislike: () -> Unit = {},
    onLongPress: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val author = comment.authorId
    Column(modifier = modifier.fillMaxWidth().padding(bottom = 18.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = { if (canReply) onReply() },
                    onLongClick = onLongPress
                ),
            verticalAlignment = Alignment.Top
        ) {
            InitialAvatar(
                name = comment.authorName,
                palette = if (author == ME_ID) 0 else (author.hashCode() and 0x7FFFFFFF) % 8,
                size = 32.dp
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = comment.authorName,
                        color = XhsGray,
                        fontSize = 13.5.sp,
                        maxLines = 1
                    )
                    if (pinned) {
                        Spacer(Modifier.width(5.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFFFFE8EB))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "置顶",
                                color = Color(0xFFFF2442),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    if (isPostAuthor) {
                        Spacer(Modifier.width(5.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFFFFE8EB))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "作者",
                                color = Color(0xFFFF2442),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = comment.content,
                    color = Color(0xFF222222),
                    fontSize = 15.sp,
                    lineHeight = 23.sp
                )
                Spacer(Modifier.height(7.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatRelativeTime(comment.createdAt),
                        color = XhsGray,
                        fontSize = 12.5.sp,
                        maxLines = 1
                    )
                    if (canReply) {
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "回复",
                            color = Color(0xFF4B4844),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable(onClick = onReply)
                                .padding(vertical = 2.dp)
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    CommentReactionGroup(
                        comment = comment,
                        canLike = canLike,
                        disliked = disliked,
                        onLike = onLike,
                        onDislike = onDislike
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 二级 / 三级回复：二级只显示（回复内容），三级显示 回复 网名：（回复内容）
// ---------------------------------------------------------------------------
private fun formatReplyContent(content: String, replyToAuthor: String?, showReplyTo: Boolean): AnnotatedString {
    val clean = content.trim().replace(Regex("^回复\\s*@?[^：:]{1,40}[：:]\\s*"), "").trim().ifEmpty { content.trim() }
    return if (showReplyTo && !replyToAuthor.isNullOrBlank()) {
        buildAnnotatedString {
            append("回复 ")
            withStyle(SpanStyle(color = Color(0xFF9A9A9A))) { append(replyToAuthor) }
            append("：")
            append(clean)
        }
    } else {
        buildAnnotatedString { append(clean) }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ReplyRow(
    comment: Comment,
    avatarSize: Dp,
    showReplyTo: Boolean,
    onLike: () -> Unit,
    onReply: () -> Unit,
    onReport: () -> Unit,
    isPostAuthor: Boolean = false,
    pinned: Boolean = false,
    disliked: Boolean = false,
    onDislike: () -> Unit = {},
    onLongPress: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val author = comment.authorId
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 2.dp, bottom = 14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(onClick = onReply, onLongClick = onLongPress),
            verticalAlignment = Alignment.Top
        ) {
            InitialAvatar(
                name = comment.authorName,
                palette = if (author == ME_ID) 0 else (author.hashCode() and 0x7FFFFFFF) % 8,
                size = avatarSize
            )
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = comment.authorName,
                        color = XhsGray,
                        fontSize = 12.5.sp,
                        maxLines = 1
                    )
                    if (pinned) {
                        Spacer(Modifier.width(4.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFFFFE8EB))
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        ) {
                            Text("置顶", color = Color(0xFFFF2442), fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    if (isPostAuthor) {
                        Spacer(Modifier.width(4.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFFFFE8EB))
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        ) {
                            Text("作者", color = Color(0xFFFF2442), fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = formatReplyContent(
                        content = comment.content,
                        replyToAuthor = comment.replyToAuthor,
                        showReplyTo = showReplyTo
                    ),
                    color = Color(0xFF222222),
                    fontSize = 14.5.sp,
                    lineHeight = 22.sp
                )
                Spacer(Modifier.height(5.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatRelativeTime(comment.createdAt),
                        color = XhsGray,
                        fontSize = 12.sp,
                        maxLines = 1
                    )
                    Spacer(Modifier.width(9.dp))
                    Text(
                        text = "回复",
                        color = Color(0xFF4B4844),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onReply)
                            .padding(vertical = 2.dp)
                    )
                    Spacer(Modifier.weight(1f))
                    CommentReactionGroup(
                        comment = comment,
                        canLike = true,
                        disliked = disliked,
                        onLike = onLike,
                        onDislike = onDislike
                    )
                }
            }
        }
    }
}

/** 评论/回复右侧点赞与不喜欢：固定槽位宽度，保证所有层级的图标位置完全对齐。 */
@Composable
private fun CommentReactionGroup(
    comment: Comment,
    canLike: Boolean,
    disliked: Boolean,
    onLike: () -> Unit,
    onDislike: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (canLike) {
            Row(
                modifier = Modifier
                    .width(52.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onLike)
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (comment.likedByMe) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = if (comment.likedByMe) "取消评论点赞" else "评论点赞",
                    tint = if (comment.likedByMe) Orange else XhsGray,
                    modifier = Modifier.size(18.dp)
                )
                if (comment.likes > 0) {
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = comment.likes.toString(),
                        color = if (comment.likedByMe) Orange else XhsGray,
                        fontSize = 12.5.sp,
                        maxLines = 1
                    )
                }
            }
        } else {
            Spacer(Modifier.width(52.dp))
        }
        Spacer(Modifier.width(6.dp))
        Box(
            modifier = Modifier
                .size(27.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onDislike),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.SentimentDissatisfied,
                contentDescription = "不喜欢",
                tint = if (disliked) Orange else XhsGray,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

private val XhsGray = Color(0xFF9C9A95)

/** 「展开 N 条回复」/「收起回复」按钮，无前导横线。 */
@Composable
private fun XhsExpandReplies(text: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(start = 32.dp, top = 6.dp, bottom = 6.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            color = Color(0xFF3A3733),
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

/**
 * 评论长按底部菜单（复刻小红书）：回复 / 收藏 / 复制 + 不喜欢 / 举报。
 * 直接画在应用自己的界面层级最上层（不用 Dialog），这样能正确避让系统导航栏/手势条。
 */
@Composable
private fun CommentActionSheet(
    favorited: Boolean,
    disliked: Boolean,
    isOwn: Boolean,
    canPin: Boolean,
    pinned: Boolean,
    onDismiss: () -> Unit,
    onReply: () -> Unit,
    onFavorite: () -> Unit,
    onCopy: () -> Unit,
    onDislike: () -> Unit,
    onReport: () -> Unit,
    onDelete: () -> Unit,
    onPin: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x66000000))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                .background(Color(0xFFF3F3F3))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(bottom = 14.dp)
        ) {
            Box(
                modifier = Modifier.fillMaxWidth().height(22.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(38.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFFC8C8C8))
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(CardWhite)
            ) {
                CommentSheetRow(icon = Icons.Rounded.ChatBubbleOutline, label = "回复", onClick = onReply)
                CommentSheetDivider()
                CommentSheetRow(
                    icon = if (favorited) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    label = "收藏",
                    onClick = onFavorite
                )
                CommentSheetDivider()
                CommentSheetRow(icon = Icons.Rounded.ContentCopy, label = "复制", onClick = onCopy)
            }
            Spacer(Modifier.height(8.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(CardWhite)
            ) {
                if (canPin) {
                    CommentSheetRow(
                        icon = Icons.Rounded.PushPin,
                        label = if (pinned) "取消置顶" else "置顶",
                        tint = if (pinned) Orange else Color(0xFF2B2A27),
                        onClick = onPin
                    )
                    CommentSheetDivider()
                }
                if (isOwn) {
                    CommentSheetRow(
                        icon = Icons.Rounded.Delete,
                        label = "删除",
                        tint = Color(0xFFE23A2E),
                        onClick = onDelete
                    )
                } else {
                    CommentSheetRow(
                        icon = Icons.Rounded.SentimentDissatisfied,
                        label = "不喜欢",
                        tint = if (disliked) Orange else Color(0xFF2B2A27),
                        onClick = onDislike
                    )
                    CommentSheetDivider()
                    CommentSheetRow(
                        icon = Icons.Rounded.ReportProblem,
                        label = "举报",
                        trailingChevron = true,
                        onClick = onReport
                    )
                }
            }
        }
    }
}

@Composable
private fun CommentSheetRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    tint: Color = Color(0xFF2B2A27),
    trailingChevron: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp)
            .height(54.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(14.dp))
        Text(
            text = label,
            color = Color(0xFF1A1A1A),
            fontSize = 16.sp,
            modifier = Modifier.weight(1f)
        )
        if (trailingChevron) {
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = Color(0xFFB5B2AC),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun CommentSheetDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 52.dp)
            .height(1.dp)
            .background(Color(0xFFF0F0F0))
    )
}

// ---------------------------------------------------------------------------
// 发布须知（发布页右栏）
// ---------------------------------------------------------------------------

@Composable
private fun PublishGuidePanel(vm: CommunityViewModel) {
    val draft = vm.publishDraft
    PanelScaffold(title = "发布须知", badge = "仅四种类型") {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(CardWhite)
                .border(1.dp, Line, RoundedCornerShape(20.dp))
                .padding(15.dp)
        ) {
            Text("统一发布，四种类型", color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(3.dp))
            Text(
                text = "顶部与侧栏都不提供视频、二创或其他发布入口；视频仅作为「图文」的可选附带内容。",
                color = InkFaint,
                fontSize = 11.5.sp,
                lineHeight = 17.sp
            )
            Spacer(Modifier.height(11.dp))
            PublishTypeNote(
                title = "图文（可带测试视频）",
                body = "标题 4-60 字、正文至少 10 字；可选一段测试视频占位和 8 套本地渐变配图之一。发布后进入推荐、关注与视频频道（若带视频）。",
                selected = draft.kind == PostKind.IMAGE_TEXT,
                onClick = { vm.changePublishKind(PostKind.IMAGE_TEXT) }
            )
            PublishTypeNote(
                title = "提问",
                body = "不带视频与配图，聚焦问题描述；发布后进入推荐、关注流，热度计算略有加权，可在右侧详情获得评论与回复。",
                selected = draft.kind == PostKind.QUESTION,
                onClick = { vm.changePublishKind(PostKind.QUESTION) }
            )
            PublishTypeNote(
                title = "悬赏",
                body = "固定发布到「吃瓜情报局」并立即冻结悬赏瓜子（最低 10）。仅支持瓜子，不支持现金；采纳后结算，可退回投稿，撤回则全额退回冻结。",
                selected = draft.kind == PostKind.BOUNTY,
                onClick = { vm.changePublishKind(PostKind.BOUNTY) }
            )
            PublishTypeNote(
                title = "资源",
                body = "原创资源：公开预览要点 + 价格（0 为免费，最高 999 瓜子）+ 仅已购可见的交付内容。发布后可在商店与资源频道展示。",
                selected = draft.kind == PostKind.RESOURCE,
                onClick = { vm.changePublishKind(PostKind.RESOURCE) }
            )
        }
        Spacer(Modifier.height(12.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(CardWhite)
                .border(1.dp, Line, RoundedCornerShape(20.dp))
                .padding(15.dp)
        ) {
            PanelSectionTitle("发布规则", "所有校验在本地完成，校验失败不会产生半成品数据或资金变动")
            Spacer(Modifier.height(9.dp))
            RuleLine("统一社群", "可发布到任意内测社群；向未加入的社群发帖会自动加入该社群，成员计数 +1。")
            RuleLine("标签", "可选，用空格分隔，最多 4 个；每个标签自动截取前 12 个字并去重。")
            RuleLine("测试标识", "种子内容显示「内测样本」，你新发布的内容显示「本机测试」。")
            RuleLine("持久化", "发布成功后立即写入本机 SharedPreferences，重启应用后保留。")
            RuleLine("真实边界", "不上传图片或视频、不调用真实支付、不提交到任何线上服务。")
        }
        Spacer(Modifier.height(12.dp))

        NoticeCard(
            title = "当前草稿：${draft.kind.label}",
            body = when (draft.kind) {
                PostKind.IMAGE_TEXT -> "发布到「${vm.state.community(draft.communityId)?.name ?: "未选择"}」；${if (draft.videoTitle.isNotBlank()) "附带测试视频，将出现在视频频道。" else "未附带视频。"}"
                PostKind.QUESTION -> "发布到「${vm.state.community(draft.communityId)?.name ?: "未选择"}」；不带视频。"
                PostKind.BOUNTY -> "发布即冻结 ${draft.bountyReward} 瓜子；当前可用 ${vm.state.wallet.balance} 瓜子。"
                PostKind.RESOURCE -> if (draft.resourcePrice == 0) "免费原创资源；用户点击免费领取后交付并可评价。" else "测试支付 ${draft.resourcePrice} 瓜子；交付内容仅已购用户与作者可见。"
            },
            icon = Icons.Rounded.Info,
            background = OrangeSoft.copy(alpha = 0.72f),
            foreground = OrangeDeep
        )
    }
}

@Composable
private fun PublishTypeNote(
    title: String,
    body: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) OrangeSoft.copy(alpha = 0.7f) else Color(0xFFF8F6F2))
            .border(1.dp, if (selected) Orange.copy(alpha = 0.3f) else Color.Transparent, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 9.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = if (selected) OrangeDeep else Ink, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            if (selected) {
                TestBadge("当前类型", background = Orange, foreground = Color.White)
            }
        }
        Spacer(Modifier.height(3.dp))
        Text(body, color = InkSoft, fontSize = 11.5.sp, lineHeight = 18.sp)
    }
}

@Composable
private fun RuleLine(title: String, body: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .padding(top = 6.dp)
                .size(5.dp)
                .clip(CircleShape)
                .background(Orange)
        )
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(body, color = InkSoft, fontSize = 11.5.sp, lineHeight = 18.sp)
        }
    }
}

// ---------------------------------------------------------------------------
// 消息说明（消息页右栏）
// ---------------------------------------------------------------------------

@Composable
private fun MessagesGuidePanel(vm: CommunityViewModel) {
    val messages = vm.state.messages
    PanelScaffold(title = "消息说明", badge = "内测消息中心") {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(CardWhite)
                .border(1.dp, Line, RoundedCornerShape(20.dp))
                .padding(15.dp)
        ) {
            PanelSectionTitle("消息类型", "全部由本机业务动作生成，不接收推送或服务器通知")
            Spacer(Modifier.height(10.dp))
            MessageTypeNote(
                icon = Icons.Rounded.Whatshot,
                bg = AmberSoft,
                fg = Amber,
                title = "悬赏",
                count = messages.count { it.type == com.tablet.community.core.MessageType.BOUNTY },
                body = "投稿提交、投稿退回、悬赏采纳结算、悬赏撤回退回时生成；点击可跳转到该悬赏详情。"
            )
            MessageTypeNote(
                icon = Icons.Rounded.Storefront,
                bg = GreenSoft,
                fg = Green,
                title = "资源",
                count = messages.count { it.type == com.tablet.community.core.MessageType.RESOURCE },
                body = "资源测试支付或免费领取并交付后生成，带测试订单号与交付凭证，点击跳到资源详情。"
            )
            MessageTypeNote(
                icon = Icons.Rounded.Payments,
                bg = OrangeSoft,
                fg = OrangeDark,
                title = "瓜子",
                count = messages.count { it.type == com.tablet.community.core.MessageType.WALLET },
                body = "每日活跃奖励到账、测试充值到账时生成，记录奖励或充值档位，不含真实资金。"
            )
            MessageTypeNote(
                icon = Icons.Rounded.Favorite,
                bg = BlueSoft,
                fg = Blue,
                title = "互动与系统",
                count = messages.count {
                    it.type == com.tablet.community.core.MessageType.INTERACTION ||
                        it.type == com.tablet.community.core.MessageType.SYSTEM
                },
                body = "内测欢迎说明等系统消息，以及预置的互动示例消息。"
            )
        }
        Spacer(Modifier.height(12.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(CardWhite)
                .border(1.dp, Line, RoundedCornerShape(20.dp))
                .padding(15.dp)
        ) {
            PanelSectionTitle("已读与跳转", "未读数同步显示在左侧「消息」导航角标上")
            Spacer(Modifier.height(9.dp))
            RuleLine("点击消息", "标为已读并落盘；若消息带目标（悬赏 / 资源 / 帖子），自动切换到对应页面并打开右侧详情。")
            RuleLine("全部已读", "只把全部消息标为已读，不删除任何消息，也不改动其他数据。")
            RuleLine("通知范围", "本版本不申请通知权限，不发送系统通知，也不接入推送服务。")
        }
        Spacer(Modifier.height(12.dp))

        NoticeCard(
            title = "当前消息概况",
            body = "共 ${messages.size} 条消息，其中未读 ${vm.state.unreadMessageCount()} 条。",
            icon = Icons.Rounded.Info,
            background = OrangeSoft.copy(alpha = 0.72f),
            foreground = OrangeDeep
        )
    }
}

@Composable
private fun MessageTypeNote(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    bg: Color,
    fg: Color,
    title: String,
    count: Int,
    body: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFFF8F6F2))
            .padding(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        SoftIconBadge(icon = icon, background = bg, foreground = fg, size = 32.dp, iconSize = 17.dp)
        Spacer(Modifier.width(9.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, color = Ink, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(6.dp))
                AppTag("$count 条", background = bg, foreground = fg)
            }
            Spacer(Modifier.height(3.dp))
            Text(body, color = InkSoft, fontSize = 11.5.sp, lineHeight = 18.sp)
        }
    }
}

// ---------------------------------------------------------------------------
// 内测边界（我的页右栏）
// ---------------------------------------------------------------------------

@Composable
private fun BoundaryPanel(vm: CommunityViewModel) {
    val template = remember { CaseStructureReservation.template(0L) }
    val state = vm.state
    PanelScaffold(title = "内测边界", badge = "V1 预留与限制") {
        // 真实支付就绪状态
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(CardWhite)
                .border(1.dp, Line, RoundedCornerShape(20.dp))
                .padding(15.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SoftIconBadge(
                    icon = Icons.Rounded.Payments,
                    background = OrangeSoft,
                    foreground = OrangeDark,
                    size = 36.dp,
                    iconSize = 19.dp
                )
                Spacer(Modifier.width(9.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("真实支付就绪状态", color = Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (PaymentReadiness.REAL_PAYMENT_ENABLED) "已启用" else "未启用 · REAL_PAYMENT_ENABLED = false",
                        color = if (PaymentReadiness.REAL_PAYMENT_ENABLED) Green else OrangeDark,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                TestBadge("待商户参数", background = AmberSoft, foreground = Amber)
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = PaymentReadiness.NOTICE,
                color = InkSoft,
                fontSize = 11.5.sp,
                lineHeight = 18.sp
            )
            Spacer(Modifier.height(10.dp))
            Text("接入真实支付前缺失的商户参数", color = Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            PaymentReadiness.missingMerchantParams.forEachIndexed { index, item ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.5.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = "${index + 1}.",
                        color = OrangeDark,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.width(18.dp)
                    )
                    Text(item, color = InkSoft, fontSize = 11.5.sp, lineHeight = 17.sp, modifier = Modifier.weight(1f))
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        // 案件结构预留
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(CardWhite)
                .border(1.dp, Line, RoundedCornerShape(20.dp))
                .padding(15.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SoftIconBadge(
                    icon = Icons.Rounded.Gavel,
                    background = PurpleSoft,
                    foreground = Purple,
                    size = 36.dp,
                    iconSize = 19.dp
                )
                Spacer(Modifier.width(9.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("陪审与 AI 审核 · 仅预留案件结构", color = Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "CaseStructureReservation.OPERATIONAL = ${CaseStructureReservation.OPERATIONAL}",
                        color = InkFaint,
                        fontSize = 11.sp
                    )
                }
                TestBadge("不开放入口", background = CreamDeep, foreground = InkSoft)
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "V1 仅在代码中保留案件、当事人、证据、陪审席位与 AI 审核席位的最小字段；不创建案件、不开放入口、不参与帖子、悬赏或资源流程。",
                color = InkSoft,
                fontSize = 11.5.sp,
                lineHeight = 18.sp
            )
            Spacer(Modifier.height(10.dp))
            CaseSlotRow("案件模板", "${template.id} · ${template.kind.label} · ${template.stage.label}")
            CaseSlotRow("陪审席位", "enabled = ${template.jury.enabled} · 需要陪审人数 ${template.jury.requiredJurorCount} · ${template.jury.note}")
            CaseSlotRow("AI 审核席位", "enabled = ${template.aiReview.enabled} · 模型 ${template.aiReview.modelId ?: "未配置"} · ${template.aiReview.note}")
        }
        Spacer(Modifier.height(12.dp))

        // V1 不包含
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(CardWhite)
                .border(1.dp, Line, RoundedCornerShape(20.dp))
                .padding(15.dp)
        ) {
            PanelSectionTitle("V1 内测版不实现", "这些能力不会出现在导航、发布类型或业务流程中")
            Spacer(Modifier.height(8.dp))
            ExclusionRow("礼仪测试", "不提供礼仪考试或相关准入。")
            ExclusionRow("二创", "不提供二创发布、授权或收益流程。")
            ExclusionRow("现金悬赏", "悬赏仅使用测试瓜子，不支持现金或提现。")
            ExclusionRow("背景认证", "不提供身份 / 背景认证，账号仅为本地测试账号。")
            ExclusionRow("真实媒体与文件", "配图、视频、资源交付均为本地占位或文本测试凭证。")
        }
        Spacer(Modifier.height(12.dp))

        // 当前数据状态
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(CardWhite)
                .border(1.dp, Line, RoundedCornerShape(20.dp))
                .padding(15.dp)
        ) {
            PanelSectionTitle("当前本地测试数据", "schemaVersion = ${state.schemaVersion} · 仅保存在本应用 SharedPreferences")
            Spacer(Modifier.height(9.dp))
            RuleLine("内容", "${state.posts.size} 条帖子、${state.resources.size} 个原创资源、${state.bounties.size} 个悬赏、${state.communities.size} 个社群。")
            RuleLine("瓜子", "可用 ${state.wallet.balance}、冻结 ${state.wallet.frozen}、总额 ${state.wallet.total}；账本 ${state.ledger.size} 笔测试流水。")
            RuleLine("交易与评价", "${state.purchases.size} 个已购/已领取记录、${state.reviews.size} 条资源评价；均带 TEST 订单号与凭证。")
            RuleLine("消息与账号", "${state.messages.size} 条消息（未读 ${state.unreadMessageCount()}）；关注 ${state.followedUserIds.size} 人、已加入 ${state.joinedCommunityIds.size} 个社群。")
            RuleLine("数据重置", "联网版不提供普通用户重置共享数据的入口，避免误删全站内容。")
        }
    }
}

@Composable
private fun CaseSlotRow(title: String, body: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFFF8F6F2))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(title, color = Ink, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(2.dp))
        Text(body, color = InkSoft, fontSize = 10.5.sp, lineHeight = 16.sp)
    }
}

@Composable
private fun ExclusionRow(title: String, body: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = null,
            tint = InkGhost,
            modifier = Modifier.size(14.dp)
        )
        Spacer(Modifier.width(7.dp))
        Text(title, color = Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(92.dp))
        Text(body, color = InkSoft, fontSize = 11.5.sp, lineHeight = 17.sp, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun PanelLinkCard(title: String, body: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(15.dp))
            .background(OrangeSoft.copy(alpha = 0.7f))
            .border(1.dp, Orange.copy(alpha = 0.22f), RoundedCornerShape(15.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = OrangeDeep, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(2.dp))
            Text(body, color = InkSoft, fontSize = 11.sp, lineHeight = 16.sp)
        }
        Spacer(Modifier.width(6.dp))
        Text("查看 →", color = OrangeDark, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
    }
}
