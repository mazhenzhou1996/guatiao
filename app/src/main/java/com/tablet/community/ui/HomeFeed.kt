package com.tablet.community.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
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
import com.tablet.community.core.DiscoverTab
import com.tablet.community.core.HomeTab
import com.tablet.community.core.ME_ID
import com.tablet.community.core.Post
import com.tablet.community.core.PostKind
import com.tablet.community.core.SearchIndex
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
                    vm.homeTab == HomeTab.VIDEO -> Triple(
                        Icons.Rounded.PlayArrow,
                        "还没有视频内容",
                        "发布「图文」时附带一段测试视频占位，即可出现在视频频道。"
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
        HomeTab.VIDEO -> state.posts.filter { it.video != null }.sortedByDescending { it.createdAt }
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
