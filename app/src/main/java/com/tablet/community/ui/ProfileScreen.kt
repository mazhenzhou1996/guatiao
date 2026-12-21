package com.tablet.community.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items as lazyItems
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Headset
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tablet.community.CommunityViewModel
import com.tablet.community.core.AppDestination
import com.tablet.community.core.Comment
import com.tablet.community.core.ME_ID
import com.tablet.community.core.Post
import com.tablet.community.core.PostKind

private val XhsRed = Color(0xFFFF2442)
private val ProfileCoverTop = Color(0xFF8A7C70)
private val ProfileCoverBottom = Color(0xFF5D534B)
private val ProfileTabGray = Color(0xFF8A8A8A)

private enum class ProfileTab(val label: String, val locked: Boolean = false) {
    NOTES("帖子"),
    COMMENTS("评论", locked = true),
    FAVORITES("收藏"),
    LIKED("点赞", locked = true),
    HISTORY("浏览记录", locked = true)
}

@Composable
fun ProfileScreen(vm: CommunityViewModel) {
    val state = vm.state
    val me = state.currentUser()
    var tab by rememberSaveable { mutableStateOf(ProfileTab.NOTES) }

    val myPosts = state.posts.filter { it.authorId == ME_ID }.sortedByDescending { it.createdAt }
    val myComments = remember(state.posts) {
        state.posts.flatMap { post ->
            post.comments.filter { it.authorId == ME_ID }.map { post to it }
        }.sortedByDescending { it.second.createdAt }
    }
    val favorites = state.posts.filter { it.favoritedByMe }.sortedByDescending { it.createdAt }
    val liked = state.posts.filter { it.likedByMe }.sortedByDescending { it.createdAt }
    val receivedLikes = myPosts.sumOf { it.likes } + myPosts.sumOf { it.favorites }

    Column(modifier = Modifier.fillMaxSize().background(CardWhite)) {
        // 顶部资料区
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(ProfileCoverTop, ProfileCoverBottom)))
                .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 22.dp)
        ) {
            Spacer(Modifier.height(16.dp))

            // 头像 + 名称 + 信息
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF4A413B))
                        .border(1.5.dp, Color.White.copy(alpha = 0.55f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(Modifier.height(2.dp))
                        Text("上传头像", color = Color.White.copy(alpha = 0.85f), fontSize = 10.sp)
                    }
                }
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = me.name,
                            color = Color.White,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "瓜条号：${vm.currentSession?.username ?: me.handle}",
                            color = Color.White.copy(alpha = 0.75f),
                            fontSize = 12.sp
                        )
                        Spacer(Modifier.width(16.dp))
                        Text(
                            text = "退出登录",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color.White.copy(alpha = 0.18f))
                                .clickable { vm.logout() }
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                // 设置入口：有新版本时「设置」文字后面显示红点
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.White.copy(alpha = 0.18f))
                        .clickable { vm.navigateTo(AppDestination.SETTINGS) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "设置",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (vm.updateAvailable) {
                        Spacer(Modifier.width(5.dp))
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(XhsRed)
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // 关注 / 粉丝 / 获赞与收藏
            Row(verticalAlignment = Alignment.Bottom) {
                ProfileStatInline("${state.followedUserIds.size}", "关注")
                Spacer(Modifier.width(18.dp))
                ProfileStatInline("${me.followers}", "粉丝")
                Spacer(Modifier.width(18.dp))
                ProfileStatInline("$receivedLikes", "获赞与收藏")
            }
        }

        // 白色内容区（顶部圆角盖在头部上）
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                .background(CardWhite)
                .padding(top = 2.dp)
        ) {
            // 标签栏
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(46.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ProfileTab.entries.forEach { item ->
                    val selected = tab == item
                    Column(
                        modifier = Modifier
                            .clickable { tab = item }
                            .padding(end = 22.dp)
                            .height(46.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (item.locked) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = if (selected) Ink else ProfileTabGray,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(Modifier.width(3.dp))
                            }
                            Text(
                                text = item.label,
                                color = if (selected) Ink else ProfileTabGray,
                                fontSize = 15.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .width(if (selected) 20.dp else 0.dp)
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(XhsRed)
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "搜索",
                    tint = InkSoft,
                    modifier = Modifier.size(22.dp)
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color(0xFFF0F0F0))
            )

            // 内容区
            when (tab) {
                ProfileTab.NOTES -> {
                    if (myPosts.isEmpty()) {
                        ProfileEmptyState(
                            title = "来聊聊你的副业",
                            subtitle = "",
                            buttonText = "去发布",
                            onClick = { vm.navigateTo(AppDestination.PUBLISH) }
                        )
                    } else {
                        ProfilePostGrid(vm = vm, posts = myPosts, showDelete = true)
                    }
                }
                ProfileTab.COMMENTS -> {
                    if (myComments.isEmpty()) {
                        ProfileEmptyState(
                            title = "还没有发表过评论",
                            subtitle = "去看感兴趣的帖子，留下你的第一条评论",
                            buttonText = "去逛逛",
                            onClick = { vm.navigateTo(AppDestination.HOME) }
                        )
                    } else {
                        ProfileCommentList(vm = vm, comments = myComments)
                    }
                }
                ProfileTab.FAVORITES -> {
                    if (favorites.isEmpty()) {
                        ProfileEmptyState(
                            title = "还没有收藏内容",
                            subtitle = "遇到喜欢的内容点个收藏，方便以后找到",
                            buttonText = "去逛逛",
                            onClick = { vm.navigateTo(AppDestination.HOME) }
                        )
                    } else {
                        ProfilePostGrid(vm = vm, posts = favorites)
                    }
                }
                ProfileTab.LIKED -> {
                    if (liked.isEmpty()) {
                        ProfileEmptyState(
                            title = "还没有赞过的内容",
                            subtitle = "给喜欢的帖子点个赞，就会出现在这里",
                            buttonText = "去逛逛",
                            onClick = { vm.navigateTo(AppDestination.HOME) }
                        )
                    } else {
                        ProfilePostGrid(vm = vm, posts = liked)
                    }
                }
                ProfileTab.HISTORY -> {
                    ProfileEmptyState(
                        title = "还没有浏览记录",
                        subtitle = "看过的帖子会出现在这里",
                        buttonText = "去逛逛",
                        onClick = { vm.navigateTo(AppDestination.HOME) }
                    )
                }
            }
        }
    }

    }

@Composable
private fun ProfileTopAction(
    text: String? = null,
    icon: ImageVector? = null,
    showText: Boolean = false,
    onClick: () -> Unit = {}
) {
    Box(
        modifier = Modifier
            .clip(if (showText) RoundedCornerShape(18.dp) else CircleShape)
            .background(Color.White.copy(alpha = 0.22f))
            .clickable(onClick = onClick)
            .padding(horizontal = if (showText) 14.dp else 9.dp, vertical = if (showText) 7.dp else 9.dp),
        contentAlignment = Alignment.Center
    ) {
        if (showText && text != null) {
            Text(text = text, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        } else if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun ProfileStatInline(value: String, label: String) {
    Row(verticalAlignment = Alignment.Bottom) {
        Text(text = value, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(3.dp))
        Text(text = label, color = Color.White.copy(alpha = 0.78f), fontSize = 12.5.sp, modifier = Modifier.padding(bottom = 1.dp))
    }
}

@Composable
private fun ProfileFeatureCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.16f))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text(title, color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
            Spacer(Modifier.height(2.dp))
            Text(subtitle, color = Color.White.copy(alpha = 0.68f), fontSize = 10.sp, maxLines = 1)
        }
    }
}

@Composable
private fun ProfileEmptyState(
    title: String,
    subtitle: String,
    buttonText: String,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = 60.dp, bottom = 30.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 图片占位插画（浅灰相册图标）
        Icon(
            imageVector = Icons.Rounded.PhotoLibrary,
            contentDescription = null,
            tint = Color(0xFFD8D8D8),
            modifier = Modifier.size(84.dp)
        )
        Spacer(Modifier.height(14.dp))
        Text(title, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Normal)
        if (subtitle.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(subtitle, color = InkSoft, fontSize = 12.5.sp)
        }
        Spacer(Modifier.height(16.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(22.dp))
                .border(1.dp, Color(0xFFDDDDDD), RoundedCornerShape(22.dp))
                .background(CardWhite)
                .clickable(onClick = onClick)
                .padding(horizontal = 26.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(buttonText, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun ProfilePostGrid(vm: CommunityViewModel, posts: List<Post>, showDelete: Boolean = false) {
    // 个人主页的帖子 / 收藏 / 赞过：左图右文的横向卡片（右侧上标题，下方观看/点赞/回复/收藏）
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        lazyItems(posts, key = { it.id }) { post ->
            ProfilePostRow(vm = vm, post = post, showDelete = showDelete)
        }
    }
}

@Composable
private fun ProfilePostRow(vm: CommunityViewModel, post: Post, showDelete: Boolean = false) {
    val state = vm.state
    val firstMedia = post.media.firstOrNull()
    val isTextCover = !post.isSeed && post.kind == PostKind.IMAGE_TEXT && firstMedia != null
    var showDeleteConfirm by remember(post.id) { mutableStateOf(false) }
    val coverModifier = Modifier
        .width(96.dp)
        .aspectRatio(3f / 4f)
        .clip(RoundedCornerShape(10.dp))
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(CardWhite)
            .border(1.dp, Color(0xFFEDEAE4), RoundedCornerShape(12.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { vm.openDetail(state.targetOf(post)) }
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isTextCover) {
                val pages = coverRepaginate(post.media.map { it.label })
                CoverCard(
                    text = pages.firstOrNull() ?: firstMedia!!.label,
                    style = firstMedia!!.palette,
                    variant = 0,
                    page = 0,
                    pageCount = pages.size,
                    modifier = coverModifier,
                    maxFontRatio = 0.66f
                )
            } else {
                HomeCover(
                    title = post.title,
                    palette = firstMedia?.palette
                        ?: ((post.authorId.hashCode() and 0x7FFFFFFF) % 8),
                    modifier = coverModifier
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f).height(128.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = post.title,
                    color = Ink,
                    fontSize = 15.5.sp,
                    lineHeight = 21.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = if (showDelete) 26.dp else 0.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProfileStat(Icons.Rounded.Headset, formatCount(post.viewTotal))
                    Spacer(Modifier.width(12.dp))
                    ProfileStat(
                        if (post.likedByMe) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        formatCount(post.likes),
                        tint = if (post.likedByMe) Color(0xFFF04444) else null,
                        textColor = if (post.likedByMe) Color(0xFFF04444) else null
                    )
                    Spacer(Modifier.width(12.dp))
                    ProfileStat(Icons.Rounded.ChatBubbleOutline, formatCount(post.comments.size))
                    Spacer(Modifier.width(12.dp))
                    ProfileStat(
                        if (post.favoritedByMe) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        formatCount(post.favorites),
                        tint = if (post.favoritedByMe) Color(0xFFE2691E) else null,
                        textColor = if (post.favoritedByMe) Color(0xFFE2691E) else null
                    )
                }
            }
        }

        // 帖子卡片右下角：红色删除图标，点击后确认删除。
        if (showDelete) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 8.dp, bottom = 8.dp)
                    .size(30.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { showDeleteConfirm = true },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = "删除帖子",
                    tint = Color(0xFFE23A2E),
                    modifier = Modifier.size(19.dp)
                )
            }
            if (showDeleteConfirm) {
                ConfirmDialog(
                    title = "删除帖子",
                    body = "确定要删除这条帖子吗？删除后无法恢复。",
                    confirmText = "删除",
                    confirmColor = Color(0xFFE23A2E),
                    onConfirm = {
                        showDeleteConfirm = false
                        vm.deletePost(post.id)
                    },
                    onDismiss = { showDeleteConfirm = false }
                )
            }
        }
    }
}

@Composable
private fun ProfileStat(
    icon: ImageVector,
    value: String,
    tint: Color? = null,
    textColor: Color? = null
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint ?: Color(0xFF9A9690),
            modifier = Modifier.size(15.dp)
        )
        Spacer(Modifier.width(3.dp))
        Text(
            text = value,
            color = textColor ?: Color(0xFF7F7B75),
            fontSize = 12.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun ProfileCommentList(vm: CommunityViewModel, comments: List<Pair<Post, Comment>>) {
    val state = vm.state
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        comments.forEachIndexed { index, (post, comment) ->
            if (index > 0) Spacer(Modifier.height(8.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFFAFAFA))
                    .clickable { vm.openDetail(state.targetOf(post)) }
                    .padding(12.dp)
            ) {
                Text(comment.content, color = Ink, fontSize = 13.sp, lineHeight = 19.sp)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "评论于《${post.title}》 · ${formatRelativeTime(comment.createdAt)}",
                    color = InkFaint,
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}