package com.tablet.community.ui

import android.widget.Toast

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Headset
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.window.Dialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tablet.community.CommunityViewModel
import kotlinx.coroutines.delay
import com.tablet.community.core.AppDestination
import com.tablet.community.core.Community
import com.tablet.community.core.Comment
import com.tablet.community.core.DetailTarget
import com.tablet.community.core.DiscoverTab
import com.tablet.community.core.FeedRecommendationEngine
import com.tablet.community.core.HomeTab
import com.tablet.community.core.UserInterestEngine
import com.tablet.community.core.ME_ID
import com.tablet.community.core.Post
import com.tablet.community.core.PostKind
import com.tablet.community.core.SearchIndex
import com.tablet.community.core.TargetType
import kotlin.math.cos
import kotlin.math.sin

/** 帖子统一显示的 IP 归属地。 */
internal const val POST_IP = "河南"

/**
 * 参考图对应的首页：白色顶栏（关注 / 发现 / 视频 + 圆角搜索框），
 * 内容区为全宽四列可滚动图文卡片，底部固定白色导航。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeFeedScreen(
    vm: CommunityViewModel,
    onOpenSearch: () -> Unit = {},
    onOpenZhihuPost: (String) -> Unit = {}
) {
    val query = vm.searchQuery.trim()
    // 切换频道 / 二级标签 / 搜索词时重置滚动位置。
    val feedKey = Triple(vm.homeTab, vm.discoverTab, query)
    val gridState = key(feedKey) { rememberLazyGridState() }
    // 列表中上滑后隐藏二级标签（推荐 / 热点 / 吃瓜 / 资源），回到顶部再显示。
    val showSubtabs by remember(gridState) {
        derivedStateOf {
            gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset < 16
        }
    }
    // 点击频道 / 二级标签 / 首页按钮或下拉刷新时，显示顶部红色刷新圈。
    var showRefreshIndicator by remember { mutableStateOf(false) }
    LaunchedEffect(vm.refreshTrigger) {
        if (vm.refreshTrigger > 0) {
            showRefreshIndicator = true
            delay(850)
            showRefreshIndicator = false
        }
    }
    val pullState = rememberPullToRefreshState()

    Column(modifier = Modifier.fillMaxSize().background(CardWhite)) {
        HomeTopBar(vm, showSubtabs = showSubtabs, onSearchClick = onOpenSearch)
        PullToRefreshBox(
            isRefreshing = showRefreshIndicator,
            onRefresh = { vm.triggerRefresh() },
            modifier = Modifier.weight(1f).fillMaxWidth(),
            state = pullState,
            indicator = {
                PullToRefreshDefaults.Indicator(
                    state = pullState,
                    isRefreshing = showRefreshIndicator,
                    modifier = Modifier.align(Alignment.TopCenter),
                    containerColor = CardWhite,
                    color = Color(0xFFFF2442)
                )
            }
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (vm.homeTab == HomeTab.COMMUNITY && query.isEmpty()) {
                    CommunitySection(vm)
                    return@Box
                }
                // 知乎：仿知乎「推荐」单列问答信息流
                if (vm.homeTab == HomeTab.DISCOVER && vm.discoverTab == DiscoverTab.ZHIHU && query.isEmpty()) {
                    ZhihuFeedList(vm, onOpenZhihuPost, Modifier.fillMaxSize())
                    return@Box
                }
                val posts = if (query.isNotEmpty()) {
                    SearchIndex.posts(vm.state, query)
                        .filter { it.kind != PostKind.BOUNTY } // 悬赏功能暂未开放
                        .sortedByDescending { it.createdAt }
                } else {
                    homeFeedPosts(vm)
                }
                if (posts.isEmpty()) {
                    val (icon, title, body) = when {
                        query.isNotEmpty() -> Triple(
                            Icons.Rounded.Search,
                            "没有找到「$query」",
                            "换个关键词试试，支持搜索帖子标题、正文、标签、社群与原创资源。"
                        )
                        vm.homeTab == HomeTab.COMMUNITY -> Triple(
                            Icons.Rounded.Explore,
                            "还没有社区",
                            "社区列表为空，请稍后重试或联系管理员。"
                        )
                        vm.homeTab == HomeTab.FOLLOW -> Triple(
                            Icons.Rounded.Explore,
                            "关注流还是空的",
                            "加入社群或关注创作者后，他们的内容会出现在这里。"
                        )
                        else -> Triple(
                            Icons.Rounded.Explore,
                            "还没有内容",
                            "点击底部红色「+」发布第一条内测内容。"
                        )
                    }
                    EmptyState(icon = icon, title = title, body = body)
                } else {
                    HomePostGrid(vm = vm, posts = posts, gridState = gridState)
                }
            }
        }
    }
}

private fun homeFeedPosts(vm: CommunityViewModel): List<Post> {
    val state = vm.state
    return when (vm.homeTab) {
        HomeTab.FOLLOW -> {
            val joined = state.joinedCommunityIds
            val followed = state.followedUserIds
            state.posts
                .filter { it.kind != PostKind.BOUNTY } // 悬赏功能暂未开放，不展示悬赏帖
                .filter { it.communityId in joined || it.authorId in followed || it.authorId == ME_ID }
                .ifEmpty { state.posts.filter { it.kind != PostKind.BOUNTY } }
                .sortedByDescending { it.createdAt }
        }
        HomeTab.DISCOVER -> when (vm.discoverTab) {
            DiscoverTab.RECOMMEND -> {
                // 主页推荐：本地五维打分推荐引擎（兴趣/质量/新鲜度/关系/探索 + 混排 + 兜底）
                val now = System.currentTimeMillis()
                val ctx = UserInterestEngine.buildContext(state = state, nowMillis = now)
                val recommended = FeedRecommendationEngine()
                    .recommend(state = state, context = ctx, limit = 200, tab = DiscoverTab.RECOMMEND)
                    .items.map { it.post }
                // 自己刚发布的帖子（非种子）置顶展示，发布后首页立刻能看到
                val myFresh = state.posts
                    .filter { it.authorId == ME_ID && !it.isSeed && it.kind != PostKind.BOUNTY }
                    .sortedByDescending { it.createdAt }
                val myIds = myFresh.mapTo(HashSet()) { it.id }
                myFresh + recommended.filter { it.id !in myIds }
            }
            // 吃瓜就是普通瀑布流：只取吃瓜社区的普通帖子，不包含悬赏
            DiscoverTab.GOSSIP -> state.posts
                .filter { it.communityId == "c_gossip" && it.kind != PostKind.BOUNTY }
                .sortedByDescending { it.createdAt }
            // 资源：资源社区的帖子 + 原创资源帖，统一在首页「资源」标签展示
            DiscoverTab.RESOURCE -> state.posts
                .filter { (it.communityId == "c_resource" || it.kind == PostKind.RESOURCE) && it.kind != PostKind.BOUNTY }
                .sortedByDescending { it.createdAt }
            // 知乎：社区里的提问帖，按热度排序
            DiscoverTab.ZHIHU -> state.posts
                .filter { it.kind == PostKind.QUESTION }
                .sortedWith(
                    compareByDescending<Post> { it.hotScore }.thenByDescending { it.createdAt }
                )
        }
        HomeTab.COMMUNITY -> emptyList()
    }
}

@Composable
private fun HomePostGrid(
    vm: CommunityViewModel,
    posts: List<Post>,
    gridState: LazyGridState
) {
    val portrait = isPortraitScreen()
    val items = remember(posts, portrait) {
        val expanded = expandZhihuFeed(posts)
        if (portrait) {
            // 主页推荐竖屏：先展示 4 个普通帖子，下面只跟 1 条知乎帖子
            if (vm.homeTab == HomeTab.DISCOVER && vm.discoverTab == DiscoverTab.RECOMMEND) {
                val normal = expanded.filter { it.post.kind != PostKind.QUESTION }.take(4)
                val oneZhihu = expanded.firstOrNull { it.post.kind == PostKind.QUESTION }
                if (oneZhihu != null) normal + oneZhihu else normal
            } else {
                // 其他竖屏列表：知乎内容单列通栏显示，最多推送 20 个
                val chosenZhihu = expanded.filter { it.post.kind == PostKind.QUESTION }.take(20).map { it.key }.toSet()
                expanded.filter { it.post.kind != PostKind.QUESTION || it.key in chosenZhihu }
            }
        } else {
            // 横屏：知乎内容必定推送 1 个，并横向通栏显示
            val firstZhihu = expanded.firstOrNull { it.post.kind == PostKind.QUESTION }?.key
            expanded.filter { it.post.kind != PostKind.QUESTION || it.key == firstZhihu }
        }
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(if (portrait) 2 else 4),
        state = gridState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        gridItems(items, key = { it.key }, span = { entry ->
            if (entry.post.kind == PostKind.QUESTION) GridItemSpan(maxLineSpan) else GridItemSpan(1)
        }) { entry ->
            HomePostCard(vm = vm, post = entry.post, answer = entry.answer, compact = false)
        }
    }
}

/** 社区频道：打开某个社区时显示社区主页，否则是「关注社区 + 灰色分割 + 社区热帖」。 */
@Composable
private fun CommunitySection(vm: CommunityViewModel) {
    val communities = vm.state.communities
    if (communities.isEmpty()) {
        EmptyState(
            icon = Icons.Rounded.Explore,
            title = "还没有社区",
            body = "点击卡片进入社区，查看该社区的全部内测内容。"
        )
        return
    }
    val opened = communities.firstOrNull { it.id == vm.channelCommunityId }
    if (opened != null) {
        CommunityHomePane(vm = vm, community = opened)
    } else {
        CommunityFollowPane(vm = vm, communities = communities)
    }
}

/** 社区频道首页：关注社区卡片 + 灰色分割线 + 社区热帖。 */
@Composable
private fun CommunityFollowPane(vm: CommunityViewModel, communities: List<Community>) {
    val state = vm.state
    // 社区频道固定展示：瓜条社区、吃瓜、资源、知乎（不展示羊毛）。
    val followed = remember(communities) {
        val visibleIds = listOf("c_all", "c_gossip", "c_resource", "c_zhihu")
        communities.filter { it.id in visibleIds }.map {
            if (it.id == "c_all") {
                it.copy(description = "瓜条社区汇总全部帖子，吃瓜、资源、知乎的内容都会出现在这里。")
            } else it
        }
    }
    // 社区热帖时间范围：0=24小时，1=本周，2=本月，3=年度
    var hotRange by remember { mutableStateOf(0) }
    val hotRangeNames = listOf("24小时", "每周", "每月", "年度")
    val hotPosts = remember(state.posts, hotRange) {
        val nowMs = System.currentTimeMillis()
        val windowMs = when (hotRange) {
            0 -> 24L * 60 * 60 * 1000
            1 -> 7L * 24 * 60 * 60 * 1000
            2 -> 30L * 24 * 60 * 60 * 1000
            else -> 365L * 24 * 60 * 60 * 1000
        }
        state.posts
            .filter { it.kind != PostKind.BOUNTY } // 悬赏功能暂未开放
            .filter { it.createdAt <= nowMs && nowMs - it.createdAt <= windowMs }
            .sortedByDescending { p ->
                // 论坛热帖：互动做对数压缩 + 按最后回复时间做新鲜度衰减，避免老帖靠历史数据长期霸榜
                val engagement = kotlin.math.ln(
                    1.0 + p.likes + p.favorites * 2.0 + p.comments.size * 3.0
                )
                val replyAgeHours = ((nowMs - state.lastReplyAt(p)).coerceAtLeast(0L)) / 3600000.0
                val freshness = kotlin.math.exp(-kotlin.math.ln(2.0) * replyAgeHours / 96.0)
                engagement * 0.65 + freshness * 0.35
            }
            .take(12)
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CardWhite)
            .verticalScroll(rememberScrollState())
            .padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 24.dp)
    ) {
        Text(
            text = "关注社区",
            color = Ink,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(10.dp))
        Column(modifier = Modifier.fillMaxWidth()) {
            followed.chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowItems.forEach { community ->
                        CommunityRecCard(
                            community = community,
                            stats = communityStatsText(state, community),
                            selected = false,
                            onClick = { vm.selectChannelCommunity(community.id) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(2 - rowItems.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        ThinDivider(color = Line)
        Spacer(Modifier.height(12.dp))
        // 热帖时间维度：24小时 / 本周 / 本月 / 年度，点击切换对应的热帖
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            hotRangeNames.forEachIndexed { index, name ->
                val selected = hotRange == index
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (selected) Color(0xFFFF2442) else Color(0xFFF2F2F2))
                        .clickable { hotRange = index }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = name,
                        color = if (selected) Color.White else InkSoft,
                        fontSize = 13.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }
        Text(
            text = "社区热帖",
            color = Color(0xFFE23A2E),
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        if (hotPosts.isEmpty()) {
            Text(
                text = "这个时间段还没有热帖",
                color = InkFaint,
                fontSize = 12.5.sp,
                modifier = Modifier.padding(vertical = 12.dp)
            )
        }
        hotPosts.forEach { post ->
            HotPostRow(
                post = post,
                communityName = communities.firstOrNull { it.id == post.communityId }?.name ?: "",
                lastReplyAt = state.lastReplyAt(post),
                onClick = { vm.openDetail(DetailTarget(TargetType.POST, post.id)) }
            )
        }
    }
}

/** 左栏分区标题。 */
@Composable
private fun CommunitySectionLabel(text: String) {
    Text(
        text = text,
        color = InkSoft,
        fontSize = 12.5.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(vertical = 8.dp)
    )
}

/** 左栏社区行（关注列表）。 */
@Composable
private fun CommunityRow(community: Community, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) Color(0xFFF7F7F7) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 7.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        InitialAvatar(
            name = community.name,
            palette = community.palette,
            size = 30.dp,
            square = true
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = community.name,
                color = Ink,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(1.dp))
            Text(
                text = "${community.memberCount} 位成员",
                color = InkFaint,
                fontSize = 11.sp,
                maxLines = 1
            )
        }
    }
}

/** 右侧「社区推荐」卡片：方形 logo + 名称 / 成员数 + 简介。 */
@Composable
internal fun CommunityRecCard(
    community: Community,
    stats: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingLabel: String? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) Color(0xFFFAF4EE) else CardWhite)
            .border(
                width = 1.dp,
                color = if (selected) Color(0xFFE7D4C2) else Line,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            InitialAvatar(
                name = community.name,
                palette = community.palette,
                size = 36.dp,
                square = true
            )
            Spacer(Modifier.width(9.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = community.name,
                    color = Ink,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stats,
                    color = InkFaint,
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (trailingLabel != null) {
                Spacer(Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.White)
                        .border(1.dp, Color(0xFFF04438), RoundedCornerShape(999.dp))
                        .padding(horizontal = 19.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = trailingLabel,
                        color = Color(0xFFF04438),
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }
        Spacer(Modifier.height(7.dp))
        Text(
            text = community.description.ifBlank { community.slogan },
            color = InkSoft,
            fontSize = 11.sp,
            lineHeight = 15.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** 左侧「热帖」条目：标题 + 社区名 · 热度。 */
@Composable
private fun HotPostRow(post: Post, communityName: String, lastReplyAt: Long, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 7.dp)
    ) {
        Text(
            text = post.title,
            color = Ink,
            fontSize = 12.5.sp,
            lineHeight = 17.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = "$communityName · 点赞 ${formatCount(post.likes)} · 回复 ${post.comments.size} · 阅读 ${formatCount(post.viewTotal)}",
            color = InkFaint,
            fontSize = 10.5.sp,
            maxLines = 1
        )
    }
}

/** 置顶公告行：固定在帖子列表最上方，不参与「最后回复时间」排序。 */
@Composable
private fun PinnedNoticeRow(text: String) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 2.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFFE23A2E))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text("置顶", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
            }
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "社区公告",
                    color = Ink,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = text,
                    color = InkSoft,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp
                )
            }
        }
        ThinDivider(color = Line, modifier = Modifier.padding(horizontal = 18.dp))
    }
}

/** 社区内帖子行（贴吧/论坛式）：头像 + 网名 + 时间 / IP，标题、三行正文，底部赞 / 回复 + 最后回复时间。 */
@Composable
private fun ForumPostRow(
    vm: CommunityViewModel,
    post: Post,
    featured: Boolean = false,
    lastReplyAt: Long = post.createdAt
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { vm.openDetail(DetailTarget(TargetType.POST, post.id)) }
            .padding(horizontal = 18.dp, vertical = 12.dp)
    ) {
        // 作者行：头像 / 网名 / 发布时间 / IP，右侧三点（举报）
        Row(verticalAlignment = Alignment.CenterVertically) {
            InitialAvatar(
                name = post.authorName,
                palette = post.likes + post.title.length,
                size = 28.dp
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = post.authorName,
                color = Ink,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 180.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = formatRelativeTime(post.createdAt),
                color = InkFaint,
                fontSize = 11.5.sp,
                maxLines = 1
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.Top) {
            if (featured) {
                Box(
                    modifier = Modifier
                        .padding(top = 2.dp, end = 6.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFFFFF1E6))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text("精华", color = Color(0xFFE2691E), fontSize = 11.sp, fontWeight = FontWeight.Medium)
                }
            }
            Text(
                text = post.title,
                color = Ink,
                fontSize = 15.5.sp,
                lineHeight = 21.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
        if (post.content.isNotBlank()) {
            Spacer(Modifier.height(5.dp))
            Text(
                text = post.content,
                color = InkSoft,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(9.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PostStatItem(icon = Icons.Rounded.FavoriteBorder, count = post.likes)
            Spacer(Modifier.width(18.dp))
            PostStatItem(icon = Icons.Rounded.ChatBubbleOutline, count = post.comments.size)
            Spacer(Modifier.width(18.dp))
            PostStatItem(icon = Icons.Rounded.Headset, count = post.viewTotal)
            Spacer(Modifier.weight(1f))
            if (post.comments.isNotEmpty()) {
                Text(
                    text = "最后回复 ${formatRelativeTime(lastReplyAt)}",
                    color = InkFaint,
                    fontSize = 11.5.sp,
                    maxLines = 1
                )
            }
        }
    }
    ThinDivider(
        color = Line,
        modifier = Modifier.padding(horizontal = 18.dp)
    )
}

/** 帖子底部的一个统计项：小图标 + 数字。 */
@Composable
private fun PostStatItem(icon: ImageVector, count: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = InkFaint,
            modifier = Modifier.size(15.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = count.toString(),
            color = InkFaint,
            fontSize = 11.5.sp,
            maxLines = 1
        )
    }
}

/** 右侧：社区主页（logo + 名称 + 关注/发帖 + 横条封面 + 精华/帖子/商店）。 */
@Composable
private fun CommunityHomePane(
    vm: CommunityViewModel,
    community: Community
) {
    val state = vm.state
    // 瓜条社区（c_all）汇总所有社区的帖子，只保留「帖子」一个功能。
    val isAllCommunity = community.id == "c_all"
    val isZhihu = community.id == "c_zhihu"
    var noPermissionTip by remember { mutableStateOf(false) }
    val showNoPostPermission = { noPermissionTip = true }
    val rawPosts = if (isAllCommunity) state.posts else state.posts.filter { it.communityId == community.id }
    // 悬赏功能暂未开放：社区列表也不展示悬赏帖
    val posts = rawPosts.filter { it.kind != PostKind.BOUNTY }
    val joined = state.isJoined(community.id)
    val tabIndex = remember(community.id) { mutableStateOf(1) }
    val tab = tabIndex.value
    val query = remember(community.id) { mutableStateOf("") }
    // 「热门」标签的时间范围：0=24小时，1=本周，2=本月，3=年度（只统计本社区）
    val hotRangeState = remember(community.id) { mutableStateOf(0) }
    val hotRange = hotRangeState.value
    val hotRangeNames = listOf("24小时", "每周", "每月", "年度")
    val hotPostsOfCommunity = remember(posts, hotRange) {
        val nowMs = System.currentTimeMillis()
        val windowMs = when (hotRange) {
            0 -> 24L * 60 * 60 * 1000
            1 -> 7L * 24 * 60 * 60 * 1000
            2 -> 30L * 24 * 60 * 60 * 1000
            else -> 365L * 24 * 60 * 60 * 1000
        }
        posts
            .filter { it.createdAt <= nowMs && nowMs - it.createdAt <= windowMs }
            .sortedByDescending { p ->
                // 本社区热门：互动对数压缩 + 按最后回复时间做新鲜度衰减
                val engagement = kotlin.math.ln(
                    1.0 + p.likes + p.favorites * 2.0 + p.comments.size * 3.0
                )
                val replyAgeHours = ((nowMs - state.lastReplyAt(p)).coerceAtLeast(0L)) / 3600000.0
                val freshness = kotlin.math.exp(-kotlin.math.ln(2.0) * replyAgeHours / 96.0)
                engagement * 0.65 + freshness * 0.35
            }
    }
    val shown = if (isAllCommunity) {
        // 反算法时间线：谁的帖子有新回复，谁就排在最前面
        posts.sortedByDescending { state.lastReplyAt(it) }
    } else when (tab) {
        0 -> posts.sortedByDescending { it.hotScore }
        2 -> hotPostsOfCommunity
        3 -> posts
            .filter { it.kind == PostKind.RESOURCE }
            .sortedByDescending { state.lastReplyAt(it) }
        else -> posts.sortedByDescending { state.lastReplyAt(it) }
    }
    val keyword = query.value.trim()
    val visible = if (keyword.isEmpty()) {
        shown
    } else {
        shown.filter {
            it.title.contains(keyword, ignoreCase = true) ||
                it.content.contains(keyword, ignoreCase = true)
        }
    }
    val listState = rememberLazyListState()
    val headerBlock: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxWidth().background(CardWhite)) {
        // 顶部：社区 logo、名称、关注、发帖
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            InitialAvatar(
                name = community.name,
                palette = community.palette,
                size = 44.dp,
                square = true
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = community.name,
                    color = Ink,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = communityStatsText(vm.state, community),
                    color = InkFaint,
                    fontSize = 11.5.sp,
                    maxLines = 1
                )
            }
            // 关注按钮（瓜条社区只展示帖子，不显示关注/发帖）
            if (!isAllCommunity) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .border(
                            1.dp,
                            if (joined) InkGhost else Color(0xFFE23A2E),
                            RoundedCornerShape(6.dp)
                        )
                        .clickable { vm.toggleCommunityJoin(community.id) }
                        .padding(horizontal = 16.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = if (joined) "已关注" else "关注",
                        color = if (joined) InkSoft else Color(0xFFE23A2E),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Spacer(Modifier.width(18.dp))
                // 发帖按钮
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFFE23A2E))
                        .clickable {
                            if (isZhihu) {
                                showNoPostPermission()
                            } else {
                                vm.updateDraft(vm.publishDraft.copy(communityId = community.id))
                                vm.navigateTo(AppDestination.PUBLISH)
                            }
                        }
                        .padding(horizontal = 18.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = "发帖",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // 社区简介（左）+ 社区内搜索（右），紧贴关注/发帖下方
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = community.description.ifBlank { community.slogan },
                color = InkSoft,
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (!isAllCommunity) {
                Spacer(Modifier.width(16.dp))
                SearchField(
                    value = query.value,
                    onValueChange = { query.value = it },
                    placeholder = "搜索本社区帖子",
                    modifier = Modifier.width(250.dp),
                    containerColor = Color(0xFFF3F3F3),
                    borderColor = Color.Transparent,
                    height = 44.dp,
                    cornerRadius = 22.dp,
                    placeholderSize = 13.sp
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        ThinDivider(color = Line)

        // 精华 / 帖子 / 商店（瓜条社区只有帖子，不显示标签栏）
        if (!isAllCommunity) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .padding(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(26.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val tabItems = listOf("帖子" to 1, "商店" to 3)
                tabItems.forEach { (label, index) ->
                    val selected = tab == index
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .noRippleClickable { tabIndex.value = index },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = label,
                            color = if (selected) Ink else InkSoft,
                            fontSize = 14.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
            ThinDivider(color = Line)
            // 「热门」下的时间范围：24小时 / 本周 / 本月 / 年度，只统计本社区的热门帖子
            if (tab == 2) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    hotRangeNames.forEachIndexed { index, name ->
                        val selected = hotRange == index
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (selected) Color(0xFFFF2442) else Color(0xFFF2F2F2))
                                .clickable { hotRangeState.value = index }
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = name,
                                color = if (selected) Color.White else InkSoft,
                                fontSize = 12.5.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }

        }
    }

    Box(modifier = Modifier.fillMaxSize().background(CardWhite)) {
    Column(modifier = Modifier.fillMaxSize()) {
            LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                item(key = "__header__") { headerBlock() }
                // 置顶：社区公告固定在最上方，不参与时间线排序（瓜条社区只展示帖子，不显示公告）
                if (keyword.isEmpty() && !isAllCommunity && tab == 1) {
                    item(key = "__notice__") {
                        PinnedNoticeRow(
                            text = community.description.ifBlank { community.slogan }
                        )
                    }
                }
                if (visible.isEmpty()) {
                    item(key = "__empty__") {
                        Box(modifier = Modifier.fillMaxWidth().height(420.dp)) {
                            EmptyState(
                                icon = Icons.Rounded.Info,
                                title = if (keyword.isEmpty()) "这个标签下还没有内容" else "没有找到「$keyword」",
                                body = if (keyword.isEmpty()) {
                                    "换个标签看看，或者用右上角「发帖」发一条。"
                                } else {
                                    "试试其他关键词，或者切换到别的标签再搜。"
                                }
                            )
                        }
                    }
                } else if (isZhihu && tab == 1) {
                    val feedItems = expandZhihuFeed(visible)
                    items(feedItems, key = { it.key }) { entry ->
                        ZhihuFeedCard(
                            post = entry.post,
                            answer = entry.answer,
                            onClick = {
                                vm.zhihuAnswerAutoOpen = false
                                vm.zhihuDetailPostId = entry.post.id
                            }
                        )
                    }
                    item(key = "__zhihu_write_answer__") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 22.dp, vertical = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(62.dp)
                                    .clip(RoundedCornerShape(31.dp))
                                    .background(Color(0xFF1772F6))
                                    .clickable {
                                        val targetId = visible.firstOrNull()?.id
                                        if (targetId != null) {
                                            vm.zhihuAnswerAutoOpen = true
                                            vm.zhihuDetailPostId = targetId
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "写回答",
                                    color = Color.White,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                } else {
                    items(visible, key = { it.id }) { post ->
                        ForumPostRow(
                            vm = vm,
                            post = post,
                            featured = !isAllCommunity && tab == 0,
                            lastReplyAt = state.lastReplyAt(post)
                        )
                    }
                }
            }
    }

        // 右下角发帖：红色圆形 + 白色加号（瓜条社区不显示）
        if (noPermissionTip) {
            Dialog(onDismissRequest = { noPermissionTip = false }) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White,
                    shadowElevation = 16.dp
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 34.dp, vertical = 30.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "提示",
                            color = Ink,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = "您未获取发帖权限\n请联系客服申请。",
                            color = Ink,
                            fontSize = 20.sp,
                            lineHeight = 32.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(24.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0xFFE23A2E))
                                .clickable { noPermissionTip = false }
                                .padding(horizontal = 40.dp, vertical = 11.dp)
                        ) {
                            Text(
                                text = "我知道了",
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
        if (!isAllCommunity) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 26.dp, bottom = 24.dp)
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFE23A2E))
                    .noRippleClickable {
                        if (isZhihu) {
                            showNoPostPermission()
                        } else {
                            vm.updateDraft(vm.publishDraft.copy(communityId = community.id))
                            vm.navigateTo(AppDestination.PUBLISH)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "+",
                    color = Color.White,
                    fontSize = 34.sp,
                    lineHeight = 34.sp,
                    fontWeight = FontWeight.Light
                )
            }
        }
    }
}

@Composable
internal fun HomePostCard(vm: CommunityViewModel, post: Post, answer: Comment? = null, compact: Boolean = false) {
    val state = vm.state
    val isQuestion = post.kind == PostKind.QUESTION
    val plainZhihu = isQuestion
    val hasRealAnswer = !answer?.content.isNullOrBlank()
    val answerAuthorId = if (isQuestion) (if (hasRealAnswer) answer?.authorId.orEmpty() else "") else post.authorId
    val author = state.user(answerAuthorId) ?: if (isQuestion && !hasRealAnswer) null else state.user(post.authorId)
    val authorName = if (isQuestion) {
        if (hasRealAnswer) answer?.authorName?.takeIf { it.isNotBlank() } ?: "等待回答" else "等待回答"
    } else post.authorName
    val liked = post.likedByMe
    val answerExcerpt = if (isQuestion) {
        if (hasRealAnswer) answer?.content?.trim().orEmpty() else "还没有回答"
    } else ""

    // 无外框：照片铺满卡片宽度并直接作为圆角封面，文字紧随其下。
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .noRippleClickable {
                if (isQuestion) vm.zhihuDetailPostId = post.id else vm.openDetail(state.targetOf(post))
            }
    ) {
        val firstMedia = post.media.firstOrNull()
        // 用户发布的「文字图片」帖：没有真实图片时展示文字封面；有插入图片时优先展示真实图片。
        val isTextCover = !post.isSeed && post.kind == PostKind.IMAGE_TEXT &&
            firstMedia != null && firstMedia.imageUrl.isNullOrBlank()
        if (isQuestion) {
            // 提问帖：标题（提问）→ 答主 → 回答内容 → 提问封面 → 数据
        } else if (isTextCover) {
            val pages = coverRepaginate(
                post.media.filter { it.imageUrl.isNullOrBlank() }.map { it.label }
            )
            CoverCard(
                text = pages.firstOrNull() ?: firstMedia!!.label,
                style = firstMedia.palette,
                variant = 0,
                page = 0,
                pageCount = pages.size,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(3f / 4f)
                    .clip(RoundedCornerShape(12.dp)),
                maxFontRatio = 0.66f
            )
        } else if (!firstMedia?.imageUrl.isNullOrBlank()) {
            NetworkImage(
                url = firstMedia!!.imageUrl!!,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f),
                cornerRadius = 12.dp
            )
        } else {
            HomeCover(
                title = post.title,
                palette = firstMedia?.palette
                    ?: ((post.authorId.hashCode() and 0x7FFFFFFF) % 8),
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(3f / 4f)
                    .clip(RoundedCornerShape(12.dp))
            )
        }
        Column(modifier = Modifier.padding(start = if (isQuestion) 2.dp else 3.dp, end = if (isQuestion) 2.dp else 3.dp, top = if (isQuestion) 0.dp else 7.dp, bottom = 6.dp)) {
            if (isQuestion) {
                if (plainZhihu) {
                    // 知乎卡片（首页各分类统一）：无边框白底，标题 → 答主头像网名 → 回答摘要 → 赞同/收藏/评论
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(Color(0xFFE6E8EB))
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = post.title,
                        color = Ink,
                        fontSize = if (compact) 15.sp else 17.sp,
                        lineHeight = if (compact) 21.sp else 25.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        InitialAvatar(
                            name = authorName,
                            palette = author?.palette ?: 0,
                            size = if (compact) 18.dp else 20.dp
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = authorName,
                            color = Color(0xFF8D8983),
                            fontSize = if (compact) 11.5.sp else 12.5.sp,
                            lineHeight = 17.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = answerExcerpt,
                        color = InkSoft,
                        fontSize = if (compact) 13.sp else 15.sp,
                        lineHeight = if (compact) 19.sp else 23.sp,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "△",
                            color = Color(0xFF6B7280),
                            fontSize = if (compact) 15.sp else 17.sp,
                            lineHeight = 18.sp
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = formatCount(post.likes),
                            color = Color(0xFF6B7280),
                            fontSize = if (compact) 11.sp else 13.sp,
                            lineHeight = 18.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                        Spacer(Modifier.width(if (compact) 10.dp else 16.dp))
                        Icon(
                            imageVector = Icons.Rounded.StarBorder,
                            contentDescription = "收藏",
                            tint = Color(0xFF8A8F98),
                            modifier = Modifier.size(if (compact) 13.dp else 15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = formatCount(post.favorites.coerceAtLeast(post.likes)),
                            color = Color(0xFF6B7280),
                            fontSize = if (compact) 11.sp else 13.sp,
                            lineHeight = 18.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                        Spacer(Modifier.width(if (compact) 10.dp else 16.dp))
                        Icon(
                            imageVector = Icons.Rounded.ChatBubbleOutline,
                            contentDescription = "评论",
                            tint = Color(0xFF8A8F98),
                            modifier = Modifier.size(if (compact) 13.dp else 15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = formatCount(post.comments.size),
                            color = Color(0xFF6B7280),
                            fontSize = if (compact) 11.sp else 13.sp,
                            lineHeight = 18.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(Color(0xFFE6E8EB))
                    )
                } else {
                // 推荐/关注页知乎卡片：蓝框与正常帖子封面图片同尺寸（3:4），下方留出正常帖子标题区域的高度，
                // 让答主头像/网名与正常帖子的作者栏平齐
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(3f / 4f)
                        .clip(RoundedCornerShape(10.dp))
                        .border(2.dp, Color(0xFF2F6BFF), RoundedCornerShape(10.dp))
                        .padding(horizontal = 13.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = post.title,
                        color = Ink,
                        fontSize = 15.sp,
                        lineHeight = 21.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = answerExcerpt,
                        color = InkSoft,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        maxLines = 40,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                }
                // 正常帖子：封面 + 7dp 间距 + 两行标题 44dp + 6dp 间距 = 图片底部到作者栏 57dp
                Spacer(Modifier.height(65.dp))
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 3.dp)) {
                    InitialAvatar(
                        name = authorName,
                        palette = author?.palette ?: 0,
                        size = 20.dp
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = authorName,
                        color = Color(0xFF8D8983),
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(5.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Headset,
                            contentDescription = "观看",
                            tint = Color(0xFF9A9690),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = formatCount(post.viewTotal),
                            color = Color(0xFF7F7B75),
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .noRippleClickable { vm.toggleLike(post.id) }
                            .padding(horizontal = 2.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = if (liked) "取消点赞" else "点赞",
                            tint = if (liked) Color(0xFFF04444) else Color(0xFF9A9690),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = formatCount(post.likes),
                            color = if (liked) Color(0xFFF04444) else Color(0xFF7F7B75),
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                }
            } else {
            Text(
                text = post.title,
                color = Ink,
                fontSize = 16.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                minLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                    InitialAvatar(
                        name = post.authorName,
                        palette = author?.palette ?: 0,
                        size = 20.dp
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = post.authorName,
                        color = Color(0xFF8D8983),
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Headset,
                            contentDescription = "观看",
                            tint = Color(0xFF9A9690),
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = formatCount(post.viewTotal),
                            color = Color(0xFF7F7B75),
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .noRippleClickable { vm.toggleLike(post.id) }
                            .padding(horizontal = 2.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = if (liked) "取消点赞" else "点赞",
                            tint = if (liked) Color(0xFFF04444) else Color(0xFF9A9690),
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = formatCount(post.likes),
                            color = if (liked) Color(0xFFF04444) else Color(0xFF7F7B75),
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 首页封面：复用现有渐变调色板，由 Compose 本地绘制静物 / 风景，不加载外部图片。
// ---------------------------------------------------------------------------

private enum class HomeScene {
    LANDSCAPE, CITY, SEA, FOOD, PET, DESK, PLANT, FIREWORKS, SAKURA
}

private fun homeScene(title: String, palette: Int): HomeScene = when {
    title.contains("烟花") -> HomeScene.FIREWORKS
    title.contains("樱") || title.contains("花") -> HomeScene.SAKURA
    title.contains("猫") || title.contains("狗") || title.contains("毛孩子") || title.contains("宠物") -> HomeScene.PET
    title.contains("咖啡") || title.contains("早餐") || title.contains("炸鸡") || title.contains("营养") || title.contains("食") -> HomeScene.FOOD
    title.contains("桌面") || title.contains("办公") || title.contains("自律") ||
        title.contains("效率") || title.contains("居家") || title.contains("窗边") ||
        title.contains("绿植") || title.contains("笔记") -> HomeScene.DESK
    title.contains("城市") || title.contains("日落") -> HomeScene.CITY
    title.contains("海") || title.contains("湖") -> HomeScene.SEA
    else -> when (palette % 5) {
        0 -> HomeScene.LANDSCAPE
        1 -> HomeScene.SEA
        2 -> HomeScene.CITY
        3 -> HomeScene.PLANT
        else -> HomeScene.LANDSCAPE
    }
}

@Composable
internal fun HomeCover(
    title: String,
    palette: Int,
    modifier: Modifier = Modifier
) {
    val colors = coverPalette(palette)
    Box(
        modifier = modifier.background(
            Brush.verticalGradient(listOf(colors[0], colors[1], colors[2]))
        )
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawHomeScene(title = title, colors = colors, palette = palette)
        }
    }
}

private fun DrawScope.drawHomeScene(title: String, colors: List<Color>, palette: Int) {
    val w = size.width
    val h = size.height

    // 底层色调：保留既有封面调色板的识别度。
    drawRect(brush = Brush.verticalGradient(listOf(colors[0], colors[1], colors[2])))
    // 柔和日光
    drawCircle(
        color = Color.White.copy(alpha = 0.38f),
        radius = h * 0.075f,
        center = Offset(w * 0.76f, h * 0.22f)
    )

    when (homeScene(title, palette)) {
        HomeScene.LANDSCAPE -> drawLandscape(w, h, colors)
        HomeScene.CITY -> drawCity(w, h, colors)
        HomeScene.SEA -> drawSea(w, h, colors)
        HomeScene.FOOD -> drawFood(w, h)
        HomeScene.PET -> drawPet(w, h)
        HomeScene.DESK -> drawDesk(w, h)
        HomeScene.PLANT -> drawPlant(w, h)
        HomeScene.FIREWORKS -> drawFireworks(w, h)
        HomeScene.SAKURA -> drawSakura(w, h)
    }

    // 顶部柔光 + 底部轻微压暗，让卡片封面更接近照片质感。
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.14f), Color.Transparent)
        ),
        size = Size(w, h * 0.28f)
    )
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color.Transparent, Color.Black.copy(alpha = 0.12f))
        ),
        topLeft = Offset(0f, h * 0.64f),
        size = Size(w, h * 0.36f)
    )
}

private fun DrawScope.drawLandscape(w: Float, h: Float, colors: List<Color>) {
    val far = Path().apply {
        moveTo(0f, h * 0.64f)
        lineTo(w * 0.16f, h * 0.4f)
        lineTo(w * 0.31f, h * 0.57f)
        lineTo(w * 0.5f, h * 0.3f)
        lineTo(w * 0.71f, h * 0.58f)
        lineTo(w, h * 0.42f)
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(far, colors[0].copy(alpha = 0.42f))

    val near = Path().apply {
        moveTo(0f, h * 0.74f)
        lineTo(w * 0.22f, h * 0.56f)
        lineTo(w * 0.43f, h * 0.72f)
        lineTo(w * 0.66f, h * 0.52f)
        lineTo(w, h * 0.7f)
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(near, Color(0xFF263A35).copy(alpha = 0.48f))

    drawRect(
        color = Color.White.copy(alpha = 0.13f),
        topLeft = Offset(0f, h * 0.79f),
        size = Size(w, h * 0.21f)
    )
    for (i in 0..2) {
        val y = h * (0.85f + i * 0.045f)
        drawLine(
            color = Color.White.copy(alpha = 0.22f),
            start = Offset(w * 0.14f, y),
            end = Offset(w * 0.86f, y),
            strokeWidth = 2f
        )
    }
}

private fun DrawScope.drawCity(w: Float, h: Float, colors: List<Color>) {
    val base = h * 0.7f
    val buildings = listOf(
        0.04f to 0.11f, 0.17f to 0.08f, 0.27f to 0.14f, 0.43f to 0.1f,
        0.55f to 0.16f, 0.73f to 0.09f, 0.84f to 0.12f
    )
    buildings.forEachIndexed { index, (x, bw) ->
        val bh = h * (0.13f + (index % 3) * 0.08f)
        val left = w * x
        val top = base - bh
        drawRect(
            color = Color(0xFF29323F).copy(alpha = 0.56f),
            topLeft = Offset(left, top),
            size = Size(w * bw, h - top)
        )
        for (row in 0..2) {
            for (col in 0..1) {
                drawRect(
                    color = Color(0xFFFFE2A6).copy(alpha = 0.65f),
                    topLeft = Offset(left + w * bw * (0.18f + col * 0.42f), top + h * (0.05f + row * 0.07f)),
                    size = Size(w * 0.018f, h * 0.022f)
                )
            }
        }
    }
    drawRect(
        color = Color.White.copy(alpha = 0.12f),
        topLeft = Offset(0f, h * 0.8f),
        size = Size(w, h * 0.2f)
    )
    drawLine(
        color = Color(0xFFFFD9A0).copy(alpha = 0.55f),
        start = Offset(w * 0.1f, h * 0.76f),
        end = Offset(w * 0.9f, h * 0.76f),
        strokeWidth = 2f
    )
}

private fun DrawScope.drawSea(w: Float, h: Float, colors: List<Color>) {
    drawRect(
        color = colors[2].copy(alpha = 0.42f),
        topLeft = Offset(0f, h * 0.55f),
        size = Size(w, h * 0.45f)
    )
    drawLine(
        color = Color.White.copy(alpha = 0.5f),
        start = Offset(0f, h * 0.55f),
        end = Offset(w, h * 0.55f),
        strokeWidth = 2f
    )
    drawCircle(
        color = Color(0xFFFFF0C2).copy(alpha = 0.86f),
        radius = h * 0.09f,
        center = Offset(w * 0.68f, h * 0.4f)
    )
    drawRect(
        color = Color(0xFFFFF0C2).copy(alpha = 0.22f),
        topLeft = Offset(w * 0.64f, h * 0.58f),
        size = Size(w * 0.08f, h * 0.2f)
    )
    for (i in 0..3) {
        val y = h * (0.64f + i * 0.07f)
        drawLine(
            color = Color.White.copy(alpha = 0.28f),
            start = Offset(w * (0.12f + i * 0.04f), y),
            end = Offset(w * (0.72f - i * 0.03f), y),
            strokeWidth = 2f
        )
    }
}

private fun DrawScope.drawFood(w: Float, h: Float) {
    drawRect(
        color = Color(0xFFA9774B).copy(alpha = 0.55f),
        topLeft = Offset(0f, h * 0.62f),
        size = Size(w, h * 0.38f)
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.92f),
        radius = h * 0.23f,
        center = Offset(w * 0.5f, h * 0.6f)
    )
    drawCircle(
        color = Color(0xFFF2C56B).copy(alpha = 0.95f),
        radius = h * 0.12f,
        center = Offset(w * 0.44f, h * 0.56f)
    )
    drawCircle(
        color = Color(0xFFD97931).copy(alpha = 0.92f),
        radius = h * 0.085f,
        center = Offset(w * 0.57f, h * 0.63f)
    )
    drawCircle(
        color = Color(0xFF7FAE62).copy(alpha = 0.9f),
        radius = h * 0.05f,
        center = Offset(w * 0.6f, h * 0.52f)
    )
    drawCircle(
        color = Color(0xFFFFF4D8).copy(alpha = 0.9f),
        radius = h * 0.04f,
        center = Offset(w * 0.4f, h * 0.66f)
    )
}

private fun DrawScope.drawPet(w: Float, h: Float) {
    drawRect(
        color = Color(0xFF8FAE7A).copy(alpha = 0.42f),
        topLeft = Offset(0f, h * 0.7f),
        size = Size(w, h * 0.3f)
    )
    // 小狗身体与头部
    drawOval(
        color = Color(0xFFE8C79A),
        topLeft = Offset(w * 0.3f, h * 0.5f),
        size = Size(w * 0.32f, h * 0.2f)
    )
    drawCircle(
        color = Color(0xFFE8C79A),
        radius = h * 0.12f,
        center = Offset(w * 0.64f, h * 0.54f)
    )
    val ear = Path().apply {
        moveTo(w * 0.55f, h * 0.48f)
        lineTo(w * 0.54f, h * 0.36f)
        lineTo(w * 0.62f, h * 0.45f)
        close()
    }
    drawPath(ear, Color(0xFFD4AA76))
    drawCircle(
        color = Color(0xFF3B2A1F),
        radius = h * 0.013f,
        center = Offset(w * 0.61f, h * 0.52f)
    )
    drawCircle(
        color = Color(0xFF3B2A1F),
        radius = h * 0.013f,
        center = Offset(w * 0.68f, h * 0.52f)
    )
    drawCircle(
        color = Color(0xFF3B2A1F),
        radius = h * 0.018f,
        center = Offset(w * 0.645f, h * 0.57f)
    )
    drawRoundRect(
        color = Color(0xFFF7F1E6).copy(alpha = 0.85f),
        topLeft = Offset(w * 0.42f, h * 0.72f),
        size = Size(w * 0.16f, h * 0.045f),
        cornerRadius = CornerRadius(6f, 6f)
    )
}

private fun DrawScope.drawDesk(w: Float, h: Float) {
    drawRect(
        color = Color(0xFFB98B5E).copy(alpha = 0.5f),
        topLeft = Offset(0f, h * 0.68f),
        size = Size(w, h * 0.32f)
    )
    // 笔记本电脑
    drawRoundRect(
        color = Color(0xFF454B55).copy(alpha = 0.9f),
        topLeft = Offset(w * 0.29f, h * 0.4f),
        size = Size(w * 0.34f, h * 0.25f),
        cornerRadius = CornerRadius(7f, 7f)
    )
    drawRoundRect(
        color = Color(0xFFDDE9F5).copy(alpha = 0.92f),
        topLeft = Offset(w * 0.32f, h * 0.43f),
        size = Size(w * 0.28f, h * 0.18f),
        cornerRadius = CornerRadius(3f, 3f)
    )
    drawRoundRect(
        color = Color(0xFF343941),
        topLeft = Offset(w * 0.24f, h * 0.64f),
        size = Size(w * 0.44f, h * 0.03f),
        cornerRadius = CornerRadius(4f, 4f)
    )
    // 咖啡杯
    drawCircle(
        color = Color.White.copy(alpha = 0.9f),
        radius = h * 0.065f,
        center = Offset(w * 0.78f, h * 0.6f)
    )
    drawCircle(
        color = Color(0xFF8B5A3C),
        radius = h * 0.04f,
        center = Offset(w * 0.78f, h * 0.6f)
    )
    // 绿植
    drawRect(
        color = Color(0xFFC97B4A),
        topLeft = Offset(w * 0.09f, h * 0.59f),
        size = Size(w * 0.085f, h * 0.1f)
    )
    drawOval(
        color = Color(0xFF5E9E6A).copy(alpha = 0.9f),
        topLeft = Offset(w * 0.055f, h * 0.47f),
        size = Size(w * 0.085f, h * 0.13f)
    )
    drawOval(
        color = Color(0xFF7DB987).copy(alpha = 0.9f),
        topLeft = Offset(w * 0.12f, h * 0.46f),
        size = Size(w * 0.08f, h * 0.13f)
    )
}

private fun DrawScope.drawPlant(w: Float, h: Float) {
    // 窗框
    drawRect(
        color = Color.White.copy(alpha = 0.16f),
        topLeft = Offset(w * 0.1f, h * 0.12f),
        size = Size(w * 0.34f, h * 0.4f)
    )
    drawLine(
        color = Color.White.copy(alpha = 0.4f),
        start = Offset(w * 0.27f, h * 0.12f),
        end = Offset(w * 0.27f, h * 0.52f),
        strokeWidth = 3f
    )
    drawLine(
        color = Color.White.copy(alpha = 0.4f),
        start = Offset(w * 0.1f, h * 0.32f),
        end = Offset(w * 0.44f, h * 0.32f),
        strokeWidth = 3f
    )
    // 陶盆
    drawRoundRect(
        color = Color(0xFFC97B4A),
        topLeft = Offset(w * 0.6f, h * 0.66f),
        size = Size(w * 0.16f, h * 0.16f),
        cornerRadius = CornerRadius(6f, 6f)
    )
    // 叶片
    drawOval(
        color = Color(0xFF4F9462).copy(alpha = 0.95f),
        topLeft = Offset(w * 0.6f, h * 0.38f),
        size = Size(w * 0.09f, h * 0.26f)
    )
    drawOval(
        color = Color(0xFF70B17F).copy(alpha = 0.95f),
        topLeft = Offset(w * 0.68f, h * 0.3f),
        size = Size(w * 0.1f, h * 0.3f)
    )
    drawOval(
        color = Color(0xFF3F7E52).copy(alpha = 0.9f),
        topLeft = Offset(w * 0.54f, h * 0.46f),
        size = Size(w * 0.1f, h * 0.22f)
    )
}

private fun DrawScope.drawFireworks(w: Float, h: Float) {
    drawRect(
        color = Color(0xFF151C2C).copy(alpha = 0.58f),
        size = Size(w, h)
    )
    val center = Offset(w * 0.52f, h * 0.36f)
    for (i in 0 until 16) {
        val angle = Math.PI * 2 * i / 16.0
        val inner = h * 0.06f
        val outer = if (i % 2 == 0) h * 0.28f else h * 0.2f
        val color = if (i % 2 == 0) Color(0xFFFFD36A) else Color(0xFFFF9EC4)
        drawLine(
            color = color.copy(alpha = 0.85f),
            start = Offset(
                center.x + (cos(angle) * inner).toFloat(),
                center.y + (sin(angle) * inner).toFloat()
            ),
            end = Offset(
                center.x + (cos(angle) * outer).toFloat(),
                center.y + (sin(angle) * outer).toFloat()
            ),
            strokeWidth = 3f
        )
        drawCircle(
            color = color.copy(alpha = 0.9f),
            radius = 3f,
            center = Offset(
                center.x + (cos(angle) * (outer + 0.03f * h)).toFloat(),
                center.y + (sin(angle) * (outer + 0.03f * h)).toFloat()
            )
        )
    }
    drawCircle(
        color = Color.White.copy(alpha = 0.92f),
        radius = h * 0.022f,
        center = center
    )
    // 远处城市剪影
    val base = h * 0.82f
    val widths = listOf(0.08f, 0.1f, 0.07f, 0.12f, 0.09f, 0.11f, 0.08f)
    var x = 0.02f
    widths.forEachIndexed { index, bw ->
        val bh = h * (0.07f + (index % 3) * 0.035f)
        drawRect(
            color = Color(0xFF0C1220).copy(alpha = 0.72f),
            topLeft = Offset(w * x, base - bh),
            size = Size(w * bw, h - (base - bh))
        )
        x += bw + 0.025f
    }
}

private fun DrawScope.drawSakura(w: Float, h: Float) {
    drawRect(
        color = Color(0xFFFFD7E5).copy(alpha = 0.32f),
        size = Size(w, h)
    )
    val mountain = Path().apply {
        moveTo(w * 0.08f, h * 0.76f)
        lineTo(w * 0.36f, h * 0.39f)
        lineTo(w * 0.5f, h * 0.52f)
        lineTo(w * 0.66f, h * 0.36f)
        lineTo(w * 0.95f, h * 0.76f)
        close()
    }
    drawPath(mountain, Color(0xFF6A708B).copy(alpha = 0.48f))
    val snow = Path().apply {
        moveTo(w * 0.3f, h * 0.51f)
        lineTo(w * 0.36f, h * 0.39f)
        lineTo(w * 0.43f, h * 0.46f)
        lineTo(w * 0.5f, h * 0.52f)
        lineTo(w * 0.44f, h * 0.49f)
        lineTo(w * 0.39f, h * 0.53f)
        lineTo(w * 0.35f, h * 0.48f)
        close()
    }
    drawPath(snow, Color.White.copy(alpha = 0.55f))
    for (i in 0 until 20) {
        val x = w * ((i * 37 + 11) % 100) / 100f
        val y = h * ((i * 53 + 7) % 72) / 100f
        drawCircle(
            color = if (i % 2 == 0) Color(0xFFFFF4F8).copy(alpha = 0.85f)
            else Color(0xFFFFC2D8).copy(alpha = 0.8f),
            radius = h * (if (i % 3 == 0) 0.018f else 0.012f),
            center = Offset(x, y)
        )
    }
    drawRect(
        color = Color.White.copy(alpha = 0.1f),
        topLeft = Offset(0f, h * 0.78f),
        size = Size(w, h * 0.22f)
    )
}
