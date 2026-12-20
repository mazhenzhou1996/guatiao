package com.tablet.community.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.tablet.community.CommunityViewModel
import com.tablet.community.core.BountyStatus
import com.tablet.community.core.DiscoverTab
import com.tablet.community.core.ME_ID
import com.tablet.community.core.Post
import com.tablet.community.core.PostKind
import com.tablet.community.core.SearchIndex
import com.tablet.community.core.UserProfile

@Composable
fun HomeScreen(
    vm: CommunityViewModel,
    onOpenSearch: () -> Unit = {},
    onOpenZhihuPost: (String) -> Unit = {}
) {
    HomeFeedScreen(vm, onOpenSearch, onOpenZhihuPost)
}

@Composable
private fun DiscoverPane(vm: CommunityViewModel, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        // 发现下仅保留 推荐 / 热点 / 吃瓜 / 资源 四个二级入口。
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFFEAE5DC))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            DiscoverTab.entries.forEach { tab ->
                val selected = vm.discoverTab == tab
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (selected) CardWhite else Color.Transparent)
                        .clickable { vm.selectDiscoverTab(tab) },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (selected) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(Orange)
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        text = tab.label,
                        color = if (selected) Ink else InkSoft,
                        fontSize = 12.5.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (vm.discoverTab) {
                DiscoverTab.RECOMMEND -> RecommendFeed(vm, Modifier.fillMaxSize())
                DiscoverTab.HOT -> HotFeed(vm, Modifier.fillMaxSize())
                DiscoverTab.GOSSIP -> GossipFeed(vm, Modifier.fillMaxSize())
                DiscoverTab.RESOURCE -> ResourceDiscoveryFeed(vm, Modifier.fillMaxSize())
                DiscoverTab.WOOL -> WoolFeed(vm, Modifier.fillMaxSize())
                DiscoverTab.ZHIHU -> ZhihuFeed(vm, Modifier.fillMaxSize())
            }
        }
    }
}

private val GridPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp)
private val GridArrangement = Arrangement.spacedBy(12.dp)

@Composable
private fun ZhihuFeed(vm: CommunityViewModel, modifier: Modifier = Modifier) {
    val posts = vm.state.posts
        .filter { it.kind == PostKind.QUESTION }
        .sortedWith(compareByDescending<Post> { it.hotScore }.thenByDescending { it.createdAt })
    LazyVerticalStaggeredGrid(
        columns = StaggeredGridCells.Adaptive(minSize = 270.dp),
        modifier = modifier,
        contentPadding = GridPadding,
        horizontalArrangement = GridArrangement,
        verticalItemSpacing = 12.dp
    ) {
        if (posts.isEmpty()) {
            item(span = StaggeredGridItemSpan.FullLine, key = "zhihu_empty") {
                EmptyState(
                    icon = Icons.Rounded.Explore,
                    title = "还没有问答",
                    body = "发布第一个提问帖，和大家一起讨论。"
                )
            }
        } else {
            items(posts, key = { it.id }) { post ->
                PostCard(vm = vm, post = post)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 发现 · 推荐
// ---------------------------------------------------------------------------

@Composable
private fun RecommendFeed(vm: CommunityViewModel, modifier: Modifier = Modifier) {
    val posts = vm.state.posts.sortedByDescending { it.createdAt }
    LazyVerticalStaggeredGrid(
        columns = StaggeredGridCells.Adaptive(minSize = 270.dp),
        modifier = modifier,
        contentPadding = GridPadding,
        horizontalArrangement = GridArrangement,
        verticalItemSpacing = 12.dp
    ) {
        item(span = StaggeredGridItemSpan.FullLine, key = "recommend_hero") {
            RecommendHero(vm)
        }
        if (posts.isEmpty()) {
            item(span = StaggeredGridItemSpan.FullLine, key = "recommend_empty") {
                EmptyState(
                    icon = Icons.Rounded.Explore,
                    title = "还没有内容",
                    body = "点击左侧「发布」写下第一条内测内容，或恢复内测初始数据。"
                )
            }
        } else {
            items(posts, key = { it.id }) { post ->
                PostCard(vm = vm, post = post)
            }
        }
    }
}

@Composable
private fun WoolFeed(vm: CommunityViewModel, modifier: Modifier = Modifier) {
    val posts = vm.state.posts
        .filter { it.communityId == "c_wool" || it.tags.any { tag -> tag.contains("羊毛") } }
        .sortedByDescending { it.createdAt }
    LazyVerticalStaggeredGrid(
        columns = StaggeredGridCells.Adaptive(minSize = 270.dp),
        modifier = modifier,
        contentPadding = GridPadding,
        horizontalArrangement = GridArrangement,
        verticalItemSpacing = 12.dp
    ) {
        if (posts.isEmpty()) {
            item(span = StaggeredGridItemSpan.FullLine, key = "wool_empty") {
                EmptyState(
                    icon = Icons.Rounded.Explore,
                    title = "还没有羊毛",
                    body = "到「羊毛」社区分享第一个优惠信息，领取门槛、有效期都写清楚。"
                )
            }
        } else {
            items(posts, key = { it.id }) { post ->
                PostCard(vm = vm, post = post)
            }
        }
    }
}

@Composable
private fun RecommendHero(vm: CommunityViewModel) {
    val state = vm.state
    val openBounties = state.bounties.count { it.status == BountyStatus.OPEN }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF201D19), Color(0xFF35271D), Color(0xFF6B3A16))
                )
            )
    ) {
        // 装饰圆形
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 18.dp, end = 22.dp)
                .size(94.dp)
                .clip(CircleShape)
                .background(Orange.copy(alpha = 0.16f))
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 86.dp)
                .size(46.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.06f))
        )
        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TestBadge("内测版 V1.0", background = Orange, foreground = Color.White)
                Spacer(Modifier.width(7.dp))
                TestBadge(
                    "本地持久化测试数据",
                    background = Color.White.copy(alpha = 0.1f),
                    foreground = Color.White.copy(alpha = 0.82f)
                )
            }
            Spacer(Modifier.height(11.dp))
            Text(
                text = "一屏逛社区，右边看详情",
                color = Color.White,
                fontSize = 22.sp,
                lineHeight = 29.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(5.dp))
            Text(
                text = "加入社群与统一发帖 · 搜索互动 · 原创资源预览与测试交付 · 瓜子账本 · 吃瓜悬赏冻结结算",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 12.sp,
                lineHeight = 19.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(13.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HeroStat("可用瓜子", "${state.wallet.balance}")
                HeroStat("冻结", "${state.wallet.frozen}")
                HeroStat("进行中悬赏", "$openBounties")
            }
        }
    }
}

@Composable
private fun HeroStat(label: String, value: String) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.09f))
            .padding(horizontal = 9.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, color = Color.White.copy(alpha = 0.65f), fontSize = 10.sp)
        Spacer(Modifier.width(5.dp))
        Text(text = value, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

// ---------------------------------------------------------------------------
// 发现 · 热点
// ---------------------------------------------------------------------------

@Composable
private fun HotFeed(vm: CommunityViewModel, modifier: Modifier = Modifier) {
    val posts = vm.state.posts.sortedWith(
        compareByDescending<Post> { it.hotScore }.thenByDescending { it.createdAt }
    )
    LazyVerticalStaggeredGrid(
        columns = StaggeredGridCells.Adaptive(minSize = 270.dp),
        modifier = modifier,
        contentPadding = GridPadding,
        horizontalArrangement = GridArrangement,
        verticalItemSpacing = 12.dp
    ) {
        item(span = StaggeredGridItemSpan.FullLine, key = "hot_header") {
            NoticeCard(
                title = "本机热度榜 · 内测排序",
                body = "热度 = 点赞×2 + 收藏×3 + 评论×6 + 视频加权，实时在本机计算；仅用于内测内容发现，不涉及线上推荐服务。",
                icon = Icons.Rounded.Whatshot,
                background = AmberSoft,
                foreground = Amber
            )
        }
        itemsIndexed(posts, key = { _, post -> post.id }) { index, post ->
            PostCard(vm = vm, post = post, rank = index + 1)
        }
    }
}

// ---------------------------------------------------------------------------
// 顶部 · 视频
// ---------------------------------------------------------------------------

@Composable
private fun VideoFeed(vm: CommunityViewModel, modifier: Modifier = Modifier) {
    val videos = vm.state.posts.filter { it.video != null }.sortedByDescending { it.createdAt }
    LazyVerticalStaggeredGrid(
        columns = StaggeredGridCells.Adaptive(minSize = 270.dp),
        modifier = modifier,
        contentPadding = GridPadding,
        horizontalArrangement = GridArrangement,
        verticalItemSpacing = 12.dp
    ) {
        item(span = StaggeredGridItemSpan.FullLine, key = "video_header") {
            Column {
                NoticeCard(
                    title = "内测视频 · 仅播放入口占位",
                    body = "视频只能作为「图文」的附属内容，不能单独发布为视频类型。当前不含真实媒体文件、上传或播放器。",
                    icon = Icons.Rounded.PlayArrow,
                    background = BlueSoft,
                    foreground = Blue
                )
                Spacer(Modifier.height(10.dp))
                PrimaryActionButton(
                    text = "去发布带测试视频的图文",
                    onClick = { vm.startCompose(PostKind.IMAGE_TEXT) },
                    icon = Icons.Rounded.Add,
                    height = 36.dp
                )
            }
        }
        if (videos.isEmpty()) {
            item(span = StaggeredGridItemSpan.FullLine, key = "video_empty") {
                EmptyState(
                    icon = Icons.Rounded.PlayArrow,
                    title = "还没有视频内容",
                    body = "发布「图文」时选择一段测试视频，即可出现在这里。"
                )
            }
        } else {
            items(videos, key = { it.id }) { post ->
                VideoCard(vm = vm, post = post)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 顶部 · 关注（我的社群 + 关注作者）
// ---------------------------------------------------------------------------

@Composable
private fun FollowFeed(vm: CommunityViewModel, modifier: Modifier = Modifier) {
    val state = vm.state
    val joined = state.communities.filter { it.id in state.joinedCommunityIds }
    val joinedIds = joined.map { it.id }.toSet()
    var selectedCommunityId by rememberSaveable { mutableStateOf<String?>(null) }
    var showManager by remember { mutableStateOf(false) }
    val activeId = selectedCommunityId?.takeIf { it in joinedIds }

    val followPosts = state.posts.filter {
        it.communityId in joinedIds || state.isFollowing(it.authorId) || it.authorId == ME_ID
    }
    val visible = followPosts
        .filter { activeId == null || it.communityId == activeId }
        .sortedByDescending { it.createdAt }

    if (showManager) {
        CommunityManagerDialog(
            vm = vm,
            onDismiss = { showManager = false },
            onCompose = { communityId ->
                showManager = false
                vm.composeInCommunity(communityId)
            }
        )
    }

    LazyVerticalStaggeredGrid(
        columns = StaggeredGridCells.Adaptive(minSize = 270.dp),
        modifier = modifier,
        contentPadding = GridPadding,
        horizontalArrangement = GridArrangement,
        verticalItemSpacing = 12.dp
    ) {
        item(span = StaggeredGridItemSpan.FullLine, key = "follow_header") {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "我的关注流",
                            color = Ink,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "已加入 ${joined.size} 个社群 · 关注 ${state.followedUserIds.size} 位机友 · 均为内测数据",
                            color = InkFaint,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                    }
                    SecondaryActionButton(
                        text = "管理社群",
                        onClick = { showManager = true },
                        icon = Icons.Rounded.Explore,
                        height = 34.dp,
                        container = CardWhite
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChipPill(
                        text = "全部",
                        selected = activeId == null,
                        onClick = { selectedCommunityId = null },
                        count = followPosts.size
                    )
                    joined.forEach { community ->
                        FilterChipPill(
                            text = community.name,
                            selected = activeId == community.id,
                            onClick = { selectedCommunityId = community.id },
                            count = followPosts.count { it.communityId == community.id }
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
        }

        if (visible.isEmpty()) {
            item(span = StaggeredGridItemSpan.FullLine, key = "follow_empty") {
                EmptyState(
                    icon = Icons.Rounded.Explore,
                    title = if (activeId != null) "这个社群还没有内容" else "关注流还是空的",
                    body = if (activeId != null) {
                        "把第一条内测内容发到这里，或切换到其他社群看看。"
                    } else {
                        "加入感兴趣的社群、关注创作者，或在发布页选择社群发帖。"
                    },
                    action = {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PrimaryActionButton(
                                text = "管理社群",
                                onClick = { showManager = true },
                                icon = Icons.Rounded.Explore,
                                height = 38.dp
                            )
                            SecondaryActionButton(
                                text = "去发布",
                                onClick = { vm.startCompose(PostKind.IMAGE_TEXT) },
                                icon = Icons.Rounded.Add,
                                height = 38.dp,
                                container = CardWhite
                            )
                        }
                    }
                )
            }
        } else {
            items(visible, key = { it.id }) { post ->
                PostCard(vm = vm, post = post, highlightCommunityId = activeId)
            }
        }
    }
}

@Composable
private fun CommunityManagerDialog(
    vm: CommunityViewModel,
    onDismiss: () -> Unit,
    onCompose: (String) -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 780.dp)
                .fillMaxWidth(0.9f)
                .heightIn(max = 610.dp),
            shape = RoundedCornerShape(26.dp),
            color = CardWhite,
            shadowElevation = 18.dp
        ) {
            Column(modifier = Modifier.padding(22.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("内测社群", color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(8.dp))
                            TestBadge("统一加入与发帖")
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "加入社群后，动态会进入「关注」；向未加入的社群发帖时会自动加入。成员数为测试计数。",
                            color = InkFaint,
                            fontSize = 12.sp,
                            lineHeight = 18.sp
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Cream)
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "关闭社群管理", tint = InkSoft, modifier = Modifier.size(18.dp))
                    }
                }
                Spacer(Modifier.height(14.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(vm.state.communities, key = { it.id }) { community ->
                        val joined = vm.state.isJoined(community.id)
                        val postCount = vm.state.posts.count { it.communityId == community.id }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(if (joined) OrangeSoft.copy(alpha = 0.55f) else Color(0xFFF8F6F2))
                                .border(
                                    1.dp,
                                    if (joined) Orange.copy(alpha = 0.28f) else Line,
                                    RoundedCornerShape(18.dp)
                                )
                                .padding(14.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                SoftIconBadge(
                                    icon = communityIcon(community.iconKey),
                                    background = coverPalette(community.palette).first(),
                                    foreground = Color.White,
                                    size = 42.dp,
                                    iconSize = 22.dp
                                )
                                Spacer(Modifier.width(11.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = community.name,
                                            color = Ink,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.width(7.dp))
                                        if (joined) {
                                            TestBadge("已加入", GreenSoft, Green)
                                        } else {
                                            TestBadge("未加入", Color(0xFFF0ECE5), InkSoft)
                                        }
                                    }
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "${community.slogan} · ${communityStatsText(vm.state, community)}",
                                        color = InkFaint,
                                        fontSize = 11.sp,
                                        lineHeight = 15.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = community.description,
                                color = InkSoft,
                                fontSize = 12.sp,
                                lineHeight = 18.sp
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = community.tags.joinToString("  ") { "#$it" },
                                    color = OrangeDark,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (joined) {
                                    SecondaryActionButton(
                                        text = "去发帖",
                                        onClick = { onCompose(community.id) },
                                        height = 34.dp,
                                        container = CardWhite,
                                        contentColor = OrangeDark,
                                        borderColor = Orange.copy(alpha = 0.35f)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    SecondaryActionButton(
                                        text = "退出",
                                        onClick = { vm.toggleCommunityJoin(community.id) },
                                        height = 34.dp,
                                        container = CardWhite,
                                        contentColor = InkSoft
                                    )
                                } else {
                                    PrimaryActionButton(
                                        text = "加入社群",
                                        onClick = { vm.toggleCommunityJoin(community.id) },
                                        height = 34.dp,
                                        container = Ink
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 发现 · 吃瓜（独立悬赏流程）
// ---------------------------------------------------------------------------

@Composable
private fun GossipFeed(vm: CommunityViewModel, modifier: Modifier = Modifier) {
    val state = vm.state
    val bounties = SearchIndex.sortedBounties(state)
    val openCount = bounties.count { it.status == BountyStatus.OPEN }

    LazyVerticalStaggeredGrid(
        columns = StaggeredGridCells.Adaptive(minSize = 270.dp),
        modifier = modifier,
        contentPadding = GridPadding,
        horizontalArrangement = GridArrangement,
        verticalItemSpacing = 12.dp
    ) {
        item(span = StaggeredGridItemSpan.FullLine, key = "gossip_header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFFFFF0DF), Color(0xFFFFE5CD), Color(0xFFFFF7EF))
                        )
                    )
                    .border(1.dp, Orange.copy(alpha = 0.22f), RoundedCornerShape(22.dp))
                    .padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.Top) {
                    SoftIconBadge(
                        icon = Icons.Rounded.Whatshot,
                        background = Orange,
                        foreground = Color.White,
                        size = 40.dp,
                        iconSize = 22.dp
                    )
                    Spacer(Modifier.width(11.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("吃瓜悬赏", color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(7.dp))
                            TestBadge("独立冻结结算")
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "发布悬赏即冻结瓜子 → 其他机友投稿 → 发布者采纳后结算。可退回投稿让对方重投；撤回悬赏则全额退回冻结瓜子。仅瓜子悬赏，不涉及现金。",
                            color = InkSoft,
                            fontSize = 12.sp,
                            lineHeight = 18.sp
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppTag("冻结中 ${state.wallet.frozen} 瓜子", background = Color.White.copy(alpha = 0.7f), foreground = OrangeDeep)
                    Spacer(Modifier.width(6.dp))
                    AppTag("进行中 $openCount 个", background = Color.White.copy(alpha = 0.7f), foreground = InkSoft)
                    Spacer(Modifier.weight(1f))
                    PrimaryActionButton(
                        text = "发布悬赏",
                        onClick = { vm.startCompose(PostKind.BOUNTY) },
                        icon = Icons.Rounded.Add,
                        height = 36.dp
                    )
                }
            }
        }
        if (bounties.isEmpty()) {
            item(span = StaggeredGridItemSpan.FullLine, key = "gossip_empty") {
                EmptyState(
                    icon = Icons.Rounded.Whatshot,
                    title = "还没有悬赏",
                    body = "发布第一个吃瓜悬赏，冻结瓜子后等待大家投稿。"
                )
            }
        } else {
            items(bounties, key = { it.id }) { bounty ->
                BountyCard(vm = vm, bounty = bounty)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 发现 · 资源
// ---------------------------------------------------------------------------

@Composable
private fun ResourceDiscoveryFeed(vm: CommunityViewModel, modifier: Modifier = Modifier) {
    val resources = vm.state.resources.sortedByDescending { it.createdAt }
    LazyVerticalStaggeredGrid(
        columns = StaggeredGridCells.Adaptive(minSize = 270.dp),
        modifier = modifier,
        contentPadding = GridPadding,
        horizontalArrangement = GridArrangement,
        verticalItemSpacing = 12.dp
    ) {
        item(span = StaggeredGridItemSpan.FullLine, key = "resource_discover_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(GreenSoft.copy(alpha = 0.78f))
                    .border(1.dp, Green.copy(alpha = 0.16f), RoundedCornerShape(20.dp))
                    .padding(horizontal = 15.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SoftIconBadge(
                    icon = Icons.Rounded.Storefront,
                    background = Green,
                    foreground = Color.White,
                    size = 38.dp,
                    iconSize = 20.dp
                )
                Spacer(Modifier.width(11.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("原创资源", color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "先看预览，再测试支付或免费领取；交付凭证与已购评价都在右侧详情完成。",
                        color = InkSoft,
                        fontSize = 11.5.sp,
                        lineHeight = 17.sp
                    )
                }
                Spacer(Modifier.width(8.dp))
                SecondaryActionButton(
                    text = "去大集",
                    onClick = { vm.navigateTo(com.tablet.community.core.AppDestination.MARKET) },
                    icon = Icons.Rounded.ArrowForward,
                    height = 34.dp,
                    container = CardWhite,
                    contentColor = Green,
                    borderColor = Green.copy(alpha = 0.25f)
                )
            }
        }
        if (resources.isEmpty()) {
            item(span = StaggeredGridItemSpan.FullLine, key = "resource_discover_empty") {
                EmptyState(
                    icon = Icons.Rounded.Storefront,
                    title = "还没有原创资源",
                    body = "在发布页选择「资源」类型，填写预览要点与交付内容即可上架测试。"
                )
            }
        } else {
            items(resources, key = { it.id }) { resource ->
                ResourceCard(vm = vm, resource = resource)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 搜索：帖子 / 资源 / 悬赏 / 机友统一检索与互动
// ---------------------------------------------------------------------------

private val SearchSuggestions = listOf("横屏效率", "模板", "悬赏核实", "调色", "Compose", "林檎同学")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SuggestionRow(vm: CommunityViewModel, suggestions: List<String> = SearchSuggestions) {
    Column {
        Text("试试搜索", color = InkFaint, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(7.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            suggestions.forEach { suggestion ->
                FilterChipPill(
                    text = suggestion,
                    selected = false,
                    onClick = { vm.useSearchSuggestion(suggestion) }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchResults(vm: CommunityViewModel, marketOnly: Boolean, modifier: Modifier = Modifier) {
    val query = vm.searchQuery.trim()
    key(query, marketOnly) {
        LazyVerticalStaggeredGrid(
            columns = StaggeredGridCells.Adaptive(minSize = 270.dp),
            modifier = modifier,
            contentPadding = GridPadding,
            horizontalArrangement = GridArrangement,
            verticalItemSpacing = 12.dp
        ) {
            if (marketOnly) {
                val resources = SearchIndex.resources(vm.state, query)
                item(span = StaggeredGridItemSpan.FullLine, key = "market_search_header") {
                    SearchResultHeader(
                        vm = vm,
                        title = "在大集搜索「$query」",
                        subtitle = "找到 ${resources.size} 个原创资源 · 支持标题、分类、预览要点与作者",
                        onClear = vm::clearSearch
                    )
                }
                if (resources.isEmpty()) {
                    item(span = StaggeredGridItemSpan.FullLine, key = "market_search_empty") {
                        Column {
                            EmptyState(
                                icon = Icons.Rounded.Search,
                                title = "没有找到相关资源",
                                body = "换一个关键词试试，以下内测标签可以直接点击搜索。"
                            )
                            Box(modifier = Modifier.padding(horizontal = 18.dp)) {
                                SuggestionRow(vm, listOf("横屏", "模板", "笔记", "调色", "Compose"))
                            }
                        }
                    }
                } else {
                    items(resources, key = { it.id }) { resource ->
                        ResourceCard(vm = vm, resource = resource)
                    }
                }
            } else {
                val posts = SearchIndex.posts(vm.state, query)
                val users = SearchIndex.users(vm.state, query)
                item(span = StaggeredGridItemSpan.FullLine, key = "home_search_header") {
                    SearchResultHeader(
                        vm = vm,
                        title = "搜索「$query」",
                        subtitle = "内容 ${posts.size} 条 · 机友 ${users.size} 位 · 所有关键词同时匹配",
                        onClear = vm::clearSearch
                    )
                }
                if (posts.isEmpty() && users.isEmpty()) {
                    item(span = StaggeredGridItemSpan.FullLine, key = "home_search_empty") {
                        Column {
                            EmptyState(
                                icon = Icons.Rounded.Search,
                                title = "没有找到「$query」",
                                body = "当前搜索覆盖帖子正文、标签、社群、原创资源与机友资料，换个关键词试试。"
                            )
                            Box(modifier = Modifier.padding(horizontal = 18.dp)) {
                                SuggestionRow(vm)
                            }
                        }
                    }
                } else {
                    if (users.isNotEmpty()) {
                        item(span = StaggeredGridItemSpan.FullLine, key = "home_search_users") {
                            UserSearchSection(vm = vm, users = users.take(6))
                        }
                    }
                    if (posts.isNotEmpty()) {
                        item(span = StaggeredGridItemSpan.FullLine, key = "home_search_posts_header") {
                            SectionHeader(
                                title = "内容、悬赏与原创资源 · ${posts.size} 条",
                                subtitle = "点击卡片在右侧查看详情；点赞、收藏、评论和关注即时生效并写入本地。"
                            )
                        }
                        items(posts, key = { it.id }) { post ->
                            PostCard(vm = vm, post = post)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchResultHeader(
    vm: CommunityViewModel,
    title: String,
    subtitle: String,
    onClear: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CardWhite)
            .border(1.dp, Line, RoundedCornerShape(16.dp))
            .padding(start = 14.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = Ink,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(text = subtitle, color = InkFaint, fontSize = 11.sp, lineHeight = 15.sp)
        }
        Spacer(Modifier.width(8.dp))
        SecondaryActionButton(text = "清空搜索", onClick = onClear, height = 34.dp, contentColor = InkSoft)
    }
}

@Composable
private fun UserSearchSection(vm: CommunityViewModel, users: List<UserProfile>) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(CardWhite)
            .border(1.dp, Line, RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Text(
            text = "相关机友 · ${users.size} 位",
            color = Ink,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
        users.forEachIndexed { index, user ->
            if (index > 0) {
                Spacer(Modifier.height(8.dp))
                ThinDivider()
                Spacer(Modifier.height(8.dp))
            } else {
                Spacer(Modifier.height(7.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                InitialAvatar(name = user.name, palette = user.palette, size = 38.dp)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = user.name,
                            color = Ink,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.width(6.dp))
                        TestBadge(user.badge, background = CreamDeep, foreground = InkSoft)
                        Spacer(Modifier.width(5.dp))
                        OriginBadge(isSeed = user.isTestData)
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${user.handle} · ${user.bio}",
                        color = InkFaint,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                if (user.id == ME_ID) {
                    AppTag("我自己")
                } else {
                    val following = vm.state.isFollowing(user.id)
                    if (following) {
                        SecondaryActionButton(
                            text = "已关注",
                            onClick = { vm.toggleFollow(user.id) },
                            height = 34.dp,
                            contentColor = InkSoft,
                            container = Color(0xFFF8F6F2)
                        )
                    } else {
                        PrimaryActionButton(
                            text = "关注",
                            onClick = { vm.toggleFollow(user.id) },
                            height = 34.dp,
                            container = Ink
                        )
                    }
                }
            }
        }
    }
}
