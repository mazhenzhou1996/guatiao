package com.tablet.community.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tablet.community.CommunityViewModel
import kotlinx.coroutines.delay
import com.tablet.community.core.AppDestination
import com.tablet.community.core.Community
import com.tablet.community.core.DetailTarget
import com.tablet.community.core.DiscoverTab
import com.tablet.community.core.HomeTab
import com.tablet.community.core.ME_ID
import com.tablet.community.core.Post
import com.tablet.community.core.PostKind
import com.tablet.community.core.SearchIndex
import com.tablet.community.core.TargetType
import kotlin.math.cos
import kotlin.math.sin

/**
 * 参考图对应的首页：白色顶栏（关注 / 发现 / 视频 + 圆角搜索框），
 * 内容区为全宽四列可滚动图文卡片，底部固定白色导航。
 */
@Composable
fun HomeFeedScreen(vm: CommunityViewModel) {
    val query = vm.searchQuery.trim()
    // 切换频道 / 二级标签 / 搜索词时重置滚动位置。
    val feedKey = Triple(vm.homeTab, vm.discoverTab, query)
    val gridState = key(feedKey) { rememberLazyGridState() }
    // 列表上滑后隐藏二级标签（推荐 / 热点 / 吃瓜 / 资源），回到顶部再显示。
    val showSubtabs by remember(gridState) {
        derivedStateOf {
            gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset < 16
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(CardWhite)) {
        HomeTopBar(vm, showSubtabs = showSubtabs)
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (vm.homeTab == HomeTab.COMMUNITY && query.isEmpty()) {
                CommunitySection(vm)
                return@Box
            }
            if (vm.homeTab == HomeTab.QA && query.isEmpty()) {
                QaSection(vm)
                return@Box
            }
            val posts = if (query.isNotEmpty()) {
                SearchIndex.posts(vm.state, query).sortedByDescending { it.createdAt }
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
                        "社区列表为空时请恢复内测数据。"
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

/** 问答频道：暂未开放，页面只留一个禁止通行的提示。 */
@Composable
private fun QaSection(vm: CommunityViewModel) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Rounded.Block,
                contentDescription = null,
                tint = InkGhost,
                modifier = Modifier.size(110.dp)
            )
            Spacer(Modifier.height(18.dp))
            Text(
                text = "暂未开放",
                color = InkFaint,
                fontSize = 24.sp,
                fontWeight = FontWeight.Medium
            )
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
                .filter { it.communityId in joined || it.authorId in followed || it.authorId == ME_ID }
                .ifEmpty { state.posts }
                .sortedByDescending { it.createdAt }
        }
        HomeTab.DISCOVER -> when (vm.discoverTab) {
            DiscoverTab.RECOMMEND -> state.posts.sortedByDescending { it.createdAt }
            DiscoverTab.HOT -> state.posts.sortedWith(
                compareByDescending<Post> { it.hotScore }.thenByDescending { it.createdAt }
            )
            DiscoverTab.GOSSIP -> state.posts
                .filter { it.kind == PostKind.BOUNTY }
                .sortedByDescending { it.createdAt }
            DiscoverTab.RESOURCE -> state.posts
                .filter { it.kind == PostKind.RESOURCE }
                .sortedByDescending { it.createdAt }
        }
        HomeTab.COMMUNITY -> emptyList()
        HomeTab.QA -> state.posts
            .filter { it.kind == PostKind.QUESTION }
            .sortedByDescending { it.createdAt }
    }
}

@Composable
private fun HomePostGrid(
    vm: CommunityViewModel,
    posts: List<Post>,
    gridState: LazyGridState
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(4),
        state = gridState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        gridItems(posts, key = { it.id }) { post ->
            HomePostCard(vm = vm, post = post)
        }
    }
}

/** 社区频道：左侧「关注（社区 / 小组）」，右侧社区主页（搜索 + 社区推荐 + 热帖推荐）。 */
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
    val showAllFollow = remember { mutableStateOf(false) }
    val joined = communities.filter { it.id in vm.state.joinedCommunityIds }
    val visibleFollow = if (showAllFollow.value) joined else joined.take(4)
    val communityQuery = remember { mutableStateOf("") }
    val groupQuery = remember { mutableStateOf("") }
    val openedCommunityId = remember { mutableStateOf<String?>(null) }
    val joinedGroups = remember {
        mutableStateOf(setOf(groupsOf(communities.first()).first().first))
    }

    Row(modifier = Modifier.fillMaxSize().background(CardWhite)) {
        Column(
            modifier = Modifier
                .width(196.dp)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(start = 14.dp, end = 12.dp, top = 0.dp, bottom = 0.dp)
        ) {
            SearchField(
                value = communityQuery.value,
                onValueChange = { communityQuery.value = it },
                placeholder = "搜索社区",
                modifier = Modifier.fillMaxWidth(),
                containerColor = Color(0xFFF3F3F3),
                borderColor = Color.Transparent,
                height = 30.dp,
                cornerRadius = 15.dp,
                placeholderSize = 11.sp
            )
            Spacer(Modifier.height(4.dp))
            val communityKey = communityQuery.value.trim()
            val followShown = if (communityKey.isEmpty()) {
                visibleFollow
            } else {
                joined.filter { it.name.contains(communityKey, ignoreCase = true) }
            }
            followShown.forEach { community ->
                CommunityRow(
                    community = community,
                    selected = false,
                    onClick = { openedCommunityId.value = community.id }
                )
            }
            if (followShown.isEmpty()) {
                Text(
                    text = if (communityKey.isEmpty()) "还没有关注的社区" else "没有找到「$communityKey」",
                    color = InkFaint,
                    fontSize = 11.5.sp,
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            } else if (joined.size > 4 && communityKey.isEmpty()) {
                Text(
                    text = if (showAllFollow.value) "收起" else "展开全部 ${joined.size} 个",
                    color = InkFaint,
                    fontSize = 12.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { showAllFollow.value = !showAllFollow.value }
                        .padding(vertical = 5.dp, horizontal = 2.dp)
                )
            }

            // 中间灰线分割
            Spacer(Modifier.height(10.dp))
            ThinDivider(color = Line)
            Spacer(Modifier.height(10.dp))

            // 小组关注
            Text(
                text = "小组关注",
                color = Ink,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 5.dp)
            )
            SearchField(
                value = groupQuery.value,
                onValueChange = { groupQuery.value = it },
                placeholder = "搜索小组",
                modifier = Modifier.fillMaxWidth(),
                containerColor = Color(0xFFF3F3F3),
                borderColor = Color.Transparent,
                height = 30.dp,
                cornerRadius = 15.dp,
                placeholderSize = 11.sp
            )
            Spacer(Modifier.height(4.dp))
            val groupKey = groupQuery.value.trim()
            val myGroups = communities
                .flatMap { c -> groupsOf(c).map { Triple(c.id, it.first, it.second) } }
                .filter { it.second in joinedGroups.value }
                .filter { groupKey.isEmpty() || it.second.contains(groupKey, ignoreCase = true) }
            if (myGroups.isEmpty()) {
                Text(
                    text = if (groupKey.isEmpty()) "还没有加入的小组" else "没有找到「$groupKey」",
                    color = InkFaint,
                    fontSize = 11.5.sp,
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            } else {
                myGroups.forEach { entry ->
                    SimpleGroupRow(
                        name = entry.second,
                        count = entry.third,
                        onClick = { openedCommunityId.value = entry.first }
                    )
                }
            }
        }
        Box(Modifier.width(1.dp).fillMaxHeight().background(Line))
        val opened = communities.firstOrNull { it.id == openedCommunityId.value }
        if (opened == null) {
            CommunityExplorePane(vm = vm, communities = communities, onOpenCommunity = { openedCommunityId.value = it })
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    CommunityHomePane(
                        vm = vm,
                        community = opened,
                        joinedGroups = joinedGroups.value,
                        onToggleGroup = { name ->
                            joinedGroups.value = if (name in joinedGroups.value) {
                                joinedGroups.value - name
                            } else {
                                joinedGroups.value + name
                            }
                        }
                    )
                }
            }
        }
    }
}

/** 右侧：社区主页（搜索社区 + 推荐社区三行 + 热帖推荐）。 */
@Composable
private fun CommunityExplorePane(
    vm: CommunityViewModel,
    communities: List<Community>,
    onOpenCommunity: (String) -> Unit
) {
    val state = vm.state
    val query = remember { mutableStateOf("") }
    val recommended = remember(communities) {
        communities.sortedByDescending { it.memberCount }
    }
    val hotPosts = remember(state.posts) {
        state.posts.sortedByDescending { it.hotScore }.take(6)
    }
    val listState = rememberLazyListState()
    val headerVisible = remember { mutableStateOf(true) }
    LaunchedEffect(listState) {
        var prevIndex = 0
        var prevOffset = 0
        snapshotFlow {
            listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
        }.collect { pair ->
            val index = pair.first
            val offset = pair.second
            val scrollingDown = index > prevIndex || (index == prevIndex && offset > prevOffset)
            if (index == 0 && offset <= 0) {
                headerVisible.value = true
            } else if (scrollingDown && offset > 12) {
                headerVisible.value = false
            } else if (!scrollingDown) {
                headerVisible.value = true
            }
            prevIndex = index
            prevOffset = offset
        }
    }
    val keyword = query.value.trim()
    val shown = if (keyword.isEmpty()) {
        recommended
    } else {
        communities.filter { it.name.contains(keyword, ignoreCase = true) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 24.dp)
    ) {
        SearchField(
            value = query.value,
            onValueChange = { query.value = it },
            placeholder = "搜索社区",
            modifier = Modifier.fillMaxWidth(0.46f),
            containerColor = Color(0xFFF3F3F3),
            borderColor = Color.Transparent,
            height = 42.dp,
            cornerRadius = 21.dp,
            placeholderSize = 13.sp
        )
        Spacer(Modifier.height(14.dp))

        if (shown.isEmpty()) {
            Text(
                text = "没有找到「$keyword」",
                color = InkFaint,
                fontSize = 12.sp,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        } else {
            // 只显示 4 个社区，每 4 秒整体切换一次，轮流推荐不同社区
            val page = remember { mutableStateOf(0) }
            LaunchedEffect(keyword, shown.size) {
                if (keyword.isEmpty() && shown.size > 4) {
                    while (true) {
                        delay(9000)
                        page.value = page.value + 1
                    }
                }
            }
            Crossfade(targetState = page.value, animationSpec = tween(900), label = "community-recommend") { tick ->
                val count = minOf(4, shown.size)
                val rotated = (0 until count).map { offset ->
                    shown[(tick % shown.size + offset) % shown.size]
                }
                Column(modifier = Modifier.fillMaxWidth()) {
                    rotated.chunked(2).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowItems.forEach { community ->
                                CommunityRecCard(
                                    community = community,
                                    selected = false,
                                    onClick = { onOpenCommunity(community.id) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(2 - rowItems.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                    }
                }
            }
        }

        Spacer(Modifier.height(4.dp))
        ThinDivider(color = Line)
        Text(
            text = "热帖推荐",
            color = Color(0xFFE23A2E),
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 10.dp, bottom = 4.dp)
        )
        hotPosts.forEach { post ->
            HotPostRow(
                post = post,
                communityName = communities.firstOrNull { it.id == post.communityId }?.name ?: "",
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

/** 某个社区下的三个小组。 */
private fun groupsOf(community: Community): List<Pair<String, Int>> = listOf(
    "${community.name} · 交流" to community.memberCount / 3,
    "${community.name} · 新手" to community.memberCount / 6,
    "${community.name} · 资源" to community.memberCount / 9
)

/** 左栏小组列表的一行。 */
@Composable
private fun SimpleGroupRow(name: String, count: Int, onClick: (() -> Unit)? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        InitialAvatar(name = name, palette = count, size = 26.dp, square = true)
        Spacer(Modifier.width(9.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = name,
                color = Ink,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(1.dp))
            Text(
                text = "$count 人 · 小组",
                color = InkFaint,
                fontSize = 10.5.sp,
                maxLines = 1
            )
        }
    }
}

/** 右侧「社区推荐」卡片：方形 logo + 名称 / 成员数 + 简介。 */
@Composable
private fun CommunityRecCard(
    community: Community,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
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
                    text = "${community.memberCount} 位成员",
                    color = InkFaint,
                    fontSize = 10.5.sp,
                    maxLines = 1
                )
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
private fun HotPostRow(post: Post, communityName: String, onClick: () -> Unit) {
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
            text = "$communityName · 热度 ${post.hotScore}",
            color = InkFaint,
            fontSize = 10.5.sp,
            maxLines = 1
        )
    }
}

/** 社区内帖子行：传统贴吧式单列列表（标题 + 摘要 + 作者/时间/回复）。 */
@Composable
private fun ForumPostRow(vm: CommunityViewModel, post: Post) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { vm.openDetail(vm.state.targetOf(post)) }
            .padding(horizontal = 18.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = post.title,
                    color = Ink,
                    fontSize = 15.5.sp,
                    lineHeight = 21.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (post.content.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = post.content,
                        color = InkSoft,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    InitialAvatar(
                        name = post.authorName,
                        palette = post.likes + post.title.length,
                        size = 20.dp
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = post.authorName,
                        color = InkFaint,
                        fontSize = 11.5.sp,
                        maxLines = 1
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = formatRelativeTime(post.createdAt),
                        color = InkFaint,
                        fontSize = 11.5.sp,
                        maxLines = 1
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "${post.comments.size} 回复",
                        color = InkFaint,
                        fontSize = 11.5.sp,
                        maxLines = 1
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "赞 ${post.likes}",
                        color = InkFaint,
                        fontSize = 11.5.sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
    ThinDivider(
        color = Line,
        modifier = Modifier.padding(horizontal = 18.dp)
    )
}

/** 右侧：社区主页（logo + 名称 + 关注/发帖 + 横条封面 + 精华/帖子/集市）。 */
@Composable
private fun CommunityHomePane(
    vm: CommunityViewModel,
    community: Community,
    joinedGroups: Set<String>,
    onToggleGroup: (String) -> Unit
) {
    val state = vm.state
    val posts = state.posts.filter { it.communityId == community.id }
    val joined = state.isJoined(community.id)
    val tabIndex = remember(community.id) { mutableStateOf(1) }
    val tab = tabIndex.value
    val query = remember(community.id) { mutableStateOf("") }
    val shown = when (tab) {
        0 -> posts.sortedByDescending { it.hotScore }
        2 -> posts
            .filter { it.kind == PostKind.RESOURCE || it.kind == PostKind.BOUNTY }
            .sortedByDescending { it.createdAt }
        else -> posts.sortedByDescending { it.createdAt }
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
                    text = "${community.memberCount} 位成员 · ${posts.size} 条内容",
                    color = InkFaint,
                    fontSize = 11.5.sp,
                    maxLines = 1
                )
            }
            // 关注按钮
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
                        vm.updateDraft(vm.publishDraft.copy(communityId = community.id))
                        vm.navigateTo(AppDestination.PUBLISH)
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
        Spacer(Modifier.height(6.dp))
        ThinDivider(color = Line)

        // 精华 / 帖子 / 集市
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .padding(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(26.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf("精华", "帖子", "集市", "小组").forEachIndexed { index, label ->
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
                    Spacer(Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .width(16.dp)
                            .height(2.dp)
                            .background(if (selected) Color(0xFFE23A2E) else Color.Transparent)
                    )
                }
            }
        }
        ThinDivider(color = Line)

        }
    }

    Column(modifier = Modifier.fillMaxSize().background(CardWhite)) {
        if (tab == 3) {
            headerBlock()
            CommunityGroupGrid(community, joinedGroups, onToggleGroup)
        } else {
            LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                item(key = "__header__") { headerBlock() }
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
                } else {
                    items(visible, key = { it.id }) { post ->
                        ForumPostRow(vm = vm, post = post)
                    }
                }
            }
        }
    }
}

/** 社区下的群组列表。 */
@Composable
private fun CommunityGroupGrid(
    community: Community,
    joinedGroups: Set<String>,
    onToggleGroup: (String) -> Unit
) {
    val groups = remember(community.id) { groupsOf(community) }
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        gridItems(groups, key = { it.first }) { entry ->
            val name = entry.first
            val count = entry.second
            val joined = name in joinedGroups
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.dp, Line, RoundedCornerShape(10.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                InitialAvatar(
                    name = name,
                    palette = community.palette + count,
                    size = 40.dp,
                    square = true
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = name,
                        color = Ink,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "$count 人 · 小组",
                        color = InkFaint,
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .border(
                            1.dp,
                            if (joined) InkGhost else Color(0xFFE23A2E),
                            RoundedCornerShape(6.dp)
                        )
                        .clickable { onToggleGroup(name) }
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = if (joined) "已加入" else "加入",
                        color = if (joined) InkSoft else Color(0xFFE23A2E),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun HomePostCard(vm: CommunityViewModel, post: Post) {
    val state = vm.state
    val author = state.user(post.authorId)
    val liked = post.likedByMe

    // 无外框：照片铺满卡片宽度并直接作为圆角封面，文字紧随其下。
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .noRippleClickable { vm.openDetail(state.targetOf(post)) }
    ) {
        HomeCover(
            title = post.title,
            palette = post.media.firstOrNull()?.palette
                ?: ((post.authorId.hashCode() and 0x7FFFFFFF) % 8),
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(3f / 4f)
                .clip(RoundedCornerShape(12.dp))
        )
        Column(modifier = Modifier.padding(start = 3.dp, end = 3.dp, top = 7.dp, bottom = 6.dp)) {
            Text(
                text = post.title,
                color = Ink,
                fontSize = 14.sp,
                lineHeight = 19.sp,
                fontWeight = FontWeight.SemiBold,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(7.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                InitialAvatar(
                    name = post.authorName,
                    palette = author?.palette ?: 0,
                    size = 18.dp
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = post.authorName,
                    color = Color(0xFF8D8983),
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(4.dp))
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
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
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
private fun HomeCover(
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
