package com.tablet.community.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Headset
import androidx.compose.material.icons.rounded.QuestionAnswer
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Tablet
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tablet.community.CommunityViewModel
import com.tablet.community.core.Bounty
import com.tablet.community.core.BountyStatus
import com.tablet.community.core.DetailTarget
import com.tablet.community.core.Post
import com.tablet.community.core.PostKind
import com.tablet.community.core.ResourceItem
import com.tablet.community.core.TargetType

fun communityIcon(key: String): ImageVector = when (key) {
    "camera" -> Icons.Rounded.PhotoCamera
    "bolt" -> Icons.Rounded.Bolt
    "gossip" -> Icons.Rounded.Whatshot
    "code" -> Icons.Rounded.Code
    "zhihu" -> Icons.Rounded.QuestionAnswer
    else -> Icons.Rounded.Tablet
}

fun kindColors(kind: PostKind): Pair<Color, Color> = when (kind) {
    PostKind.IMAGE_TEXT -> Color(0xFFF1EDE6) to InkSoft
    PostKind.QUESTION -> BlueSoft to Blue
    PostKind.BOUNTY -> AmberSoft to Amber
    PostKind.RESOURCE -> GreenSoft to Green
}

@Composable
fun CommunityMiniLabel(name: String, palette: Int, modifier: Modifier = Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(coverPalette(palette).first().copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            InitialAvatar(name = name, palette = palette, size = 16.dp)
        }
        Spacer(Modifier.width(6.dp))
        Text(
            text = name,
            color = InkFaint,
            fontSize = 11.sp,
            lineHeight = 15.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PostCard(
    vm: CommunityViewModel,
    post: Post,
    modifier: Modifier = Modifier,
    rank: Int? = null,
    highlightCommunityId: String? = null
) {
    val state = vm.state
    val community = state.community(post.communityId)
    val author = state.user(post.authorId)
    val (kindBg, kindFg) = kindColors(post.kind)
    val cardShape = RoundedCornerShape(20.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(CardWhite)
            .border(
                1.dp,
                if (rank != null && rank <= 3) Orange.copy(alpha = 0.28f) else Line,
                cardShape
            )
            .clickable { vm.openDetail(state.targetOf(post)) }
            .padding(14.dp)
    ) {
        // 顶部：社群 + 类型 + 测试标识
        Row(verticalAlignment = Alignment.CenterVertically) {
            CommunityMiniLabel(
                name = community?.name ?: "未知社群",
                palette = community?.palette ?: 0,
                modifier = Modifier.weight(1f)
            )
            if (post.kind != PostKind.IMAGE_TEXT) {
                AppTag(text = post.kind.label, background = kindBg, foreground = kindFg)
                Spacer(Modifier.width(5.dp))
            }
            if (post.kind == PostKind.IMAGE_TEXT && post.video != null) {
                AppTag(text = "含视频", background = BlueSoft, foreground = Blue)
                Spacer(Modifier.width(5.dp))
            }
            if (rank != null) {
                TestBadge(
                    text = if (rank <= 99) "热度 #$rank" else "热度",
                    background = if (rank <= 3) OrangeSoft else Color(0xFFF3EFE8),
                    foreground = if (rank <= 3) OrangeDeep else InkSoft
                )
                Spacer(Modifier.width(5.dp))
            }
            OriginBadge(isSeed = post.isSeed)
        }

        Spacer(Modifier.height(9.dp))
        Text(
            text = post.title,
            color = Ink,
            fontSize = 15.5.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = post.content.replace("\n", " "),
            color = InkSoft,
            fontSize = 12.5.sp,
            lineHeight = 19.sp,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )

        // 图文：测试配图 / 视频封面。提问不配图。
        if (post.kind == PostKind.QUESTION) {
            Spacer(Modifier.height(10.dp))
            QuestionCoverCard(
                title = post.title,
                modifier = Modifier.fillMaxWidth().height(150.dp),
                cornerRadius = 14.dp,
                fontSize = 19.sp
            )
        } else if ((post.kind == PostKind.IMAGE_TEXT || post.media.any { !it.imageUrl.isNullOrBlank() }) && post.media.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            val media = post.media.first()
            CoverArt(
                palette = media.palette,
                label = media.label,
                modifier = Modifier.fillMaxWidth(),
                height = 132.dp,
                cornerRadius = 14.dp,
                videoDuration = post.video?.duration,
                watermark = if (post.video != null) "测试视频占位" else "测试配图",
                imageUrl = media.imageUrl
            )
            if (post.media.size > 1) {
                Spacer(Modifier.height(5.dp))
                Text(
                    text = "共 ${post.media.size} 张测试配图 · 点击查看详情",
                    color = InkGhost,
                    fontSize = 10.5.sp,
                    lineHeight = 14.sp
                )
            }
        }

        // 资源 / 悬赏小摘要，让综合信息流也能一眼识别独立流程。
        if (post.kind == PostKind.RESOURCE) {
            state.resourceByPost(post.id)?.let { resource ->
                Spacer(Modifier.height(10.dp))
                ResourceMiniStrip(resource = resource, owned = state.purchaseFor(resource.id) != null)
            }
        }
        if (post.kind == PostKind.BOUNTY) {
            state.bountyByPost(post.id)?.let { bounty ->
                Spacer(Modifier.height(10.dp))
                BountyMiniStrip(bounty = bounty)
            }
        }

        if (post.tags.isNotEmpty()) {
            Spacer(Modifier.height(9.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                post.tags.take(4).forEach { tag ->
                    Text(
                        text = "#$tag",
                        color = if (highlightCommunityId == post.communityId) OrangeDark else InkFaint,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        Spacer(Modifier.height(11.dp))
        ThinDivider()
        Spacer(Modifier.height(9.dp))

        // 底部：作者、时间、点赞 / 收藏 / 评论
        Row(verticalAlignment = Alignment.CenterVertically) {
            InitialAvatar(
                name = post.authorName,
                palette = author?.palette ?: 0,
                size = 27.dp
            )
            Spacer(Modifier.width(7.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = post.authorName,
                    color = Ink,
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = formatRelativeTime(post.createdAt),
                    color = InkFaint,
                    fontSize = 10.sp,
                    lineHeight = 13.sp,
                    maxLines = 1
                )
            }
            MetricButton(
                icon = if (post.likedByMe) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                count = post.likes,
                active = post.likedByMe,
                activeColor = Orange,
                contentDescription = if (post.likedByMe) "取消点赞" else "点赞",
                onClick = { vm.toggleLike(post.id) }
            )
            Spacer(Modifier.width(4.dp))
            MetricButton(
                icon = if (post.favoritedByMe) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                count = post.favorites,
                active = post.favoritedByMe,
                activeColor = Orange,
                contentDescription = if (post.favoritedByMe) "取消收藏" else "收藏",
                onClick = { vm.toggleFavorite(post.id) }
            )
            Spacer(Modifier.width(4.dp))
            MetricButton(
                icon = Icons.Rounded.ChatBubbleOutline,
                count = post.comments.size,
                active = false,
                activeColor = InkSoft,
                contentDescription = "查看评论",
                onClick = { vm.openDetail(state.targetOf(post)) }
            )
            Spacer(Modifier.width(6.dp))
            Icon(
                imageVector = Icons.Rounded.Headset,
                contentDescription = "观看",
                tint = InkFaint,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(3.dp))
            Text(
                text = formatCount(post.viewTotal),
                color = InkFaint,
                fontSize = 11.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MetricButton(
    icon: ImageVector,
    count: Int,
    active: Boolean,
    activeColor: Color,
    contentDescription: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (active) activeColor else InkFaint,
            modifier = Modifier.size(15.dp)
        )
        Spacer(Modifier.width(3.dp))
        Text(
            text = formatCount(count),
            color = if (active) activeColor else InkFaint,
            fontSize = 10.5.sp,
            lineHeight = 14.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}

@Composable
private fun ResourceMiniStrip(resource: ResourceItem, owned: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(11.dp))
            .background(GreenSoft.copy(alpha = 0.72f))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = resource.category,
            color = Green,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = "原创资源",
            color = InkSoft,
            fontSize = 10.5.sp
        )
        Spacer(Modifier.weight(1f))
        if (owned) {
            TestBadge("已购", GreenSoft, Green)
            Spacer(Modifier.width(5.dp))
        }
        Text(
            text = if (resource.isFree) "免费" else "${resource.price} 瓜子",
            color = if (resource.isFree) Green else OrangeDark,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun BountyMiniStrip(bounty: Bounty) {
    val (bg, fg) = when (bounty.status) {
        BountyStatus.OPEN -> OrangeSoft to OrangeDeep
        BountyStatus.ADOPTED -> GreenSoft to Green
        BountyStatus.WITHDRAWN -> Color(0xFFF1EDE6) to InkSoft
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(11.dp))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = bounty.status.label,
            color = fg,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.width(7.dp))
        Text(
            text = "${bounty.reward} 瓜子",
            color = OrangeDark,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.weight(1f))
        Text(
            text = "${bounty.submissions.size} 份投稿",
            color = InkSoft,
            fontSize = 10.5.sp
        )
    }
}

@Composable
fun ResourceCard(
    vm: CommunityViewModel,
    resource: ResourceItem,
    modifier: Modifier = Modifier
) {
    val state = vm.state
    val owned = state.purchaseFor(resource.id) != null
    val mine = resource.authorId == com.tablet.community.core.ME_ID
    val cardShape = RoundedCornerShape(20.dp)
    val author = state.user(resource.authorId)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(CardWhite)
            .border(1.dp, if (owned) Green.copy(alpha = 0.28f) else Line, cardShape)
            .clickable { vm.openDetail(DetailTarget(TargetType.RESOURCE, resource.id)) }
            .padding(11.dp)
    ) {
        CoverArt(
            palette = resource.palette,
            label = resource.coverLabel,
            modifier = Modifier.fillMaxWidth(),
            height = 128.dp,
            cornerRadius = 14.dp,
            watermark = "原创资源 · 测试样本"
        )
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppTag(resource.category, background = CreamDeep, foreground = InkSoft)
            Spacer(Modifier.width(6.dp))
            AppTag(resource.version, background = Color(0xFFF5F2EC), foreground = InkFaint)
            Spacer(Modifier.weight(1f))
            when {
                mine -> TestBadge("我发布的", BlueSoft, Blue)
                owned -> TestBadge("已购 · 待评价/已评价", GreenSoft, Green)
                resource.isFree -> TestBadge("免费领取", GreenSoft, Green)
                else -> TestBadge("测试支付", OrangeSoft, OrangeDeep)
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = resource.title,
            color = Ink,
            fontSize = 15.sp,
            lineHeight = 21.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(5.dp))
        Text(
            text = resource.summary,
            color = InkSoft,
            fontSize = 12.sp,
            lineHeight = 18.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            StarRatingDisplay(rating = resource.ratingAverage, starSize = 13.dp)
            Spacer(Modifier.width(5.dp))
            Text(
                text = if (resource.ratingCount == 0) "暂无评价"
                else "${formatRating(resource.ratingAverage)}（${resource.ratingCount}）",
                color = InkSoft,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = "已售 ${resource.salesCount}",
                color = InkFaint,
                fontSize = 11.sp
            )
        }
        Spacer(Modifier.height(9.dp))
        ThinDivider()
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            InitialAvatar(
                name = resource.authorName,
                palette = author?.palette ?: 0,
                size = 22.dp
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = resource.authorName,
                color = InkSoft,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = if (resource.isFree) "免费" else "${resource.price} 瓜子",
                color = if (resource.isFree) Green else OrangeDark,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun BountyCard(
    vm: CommunityViewModel,
    bounty: Bounty,
    modifier: Modifier = Modifier
) {
    val state = vm.state
    val cardShape = RoundedCornerShape(20.dp)
    val (statusBg, statusFg) = when (bounty.status) {
        BountyStatus.OPEN -> OrangeSoft to OrangeDeep
        BountyStatus.ADOPTED -> GreenSoft to Green
        BountyStatus.WITHDRAWN -> Color(0xFFF1EDE6) to InkSoft
    }
    val pendingCount = bounty.submissions.count { it.status == com.tablet.community.core.SubmissionStatus.SUBMITTED }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(CardWhite)
            .border(1.dp, if (bounty.status == BountyStatus.OPEN) Orange.copy(alpha = 0.32f) else Line, cardShape)
            .clickable { vm.openDetail(DetailTarget(TargetType.BOUNTY, bounty.id)) }
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TestBadge(bounty.status.label, background = statusBg, foreground = statusFg)
            Spacer(Modifier.width(6.dp))
            AppTag("吃瓜悬赏", background = AmberSoft, foreground = Amber)
            Spacer(Modifier.weight(1f))
            OriginBadge(isSeed = bounty.isSeed)
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = bounty.title,
            color = Ink,
            fontSize = 15.5.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = bounty.description,
            color = InkSoft,
            fontSize = 12.5.sp,
            lineHeight = 19.sp,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(11.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(13.dp))
                .background(if (bounty.status == BountyStatus.OPEN) OrangeSoft else Color(0xFFF5F2EC))
                .padding(horizontal = 11.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "悬赏瓜子（冻结托管）",
                    color = if (bounty.status == BountyStatus.OPEN) OrangeDeep.copy(alpha = 0.75f) else InkFaint,
                    fontSize = 10.sp,
                    lineHeight = 13.sp
                )
                Text(
                    text = "${bounty.reward} 瓜子",
                    color = if (bounty.status == BountyStatus.OPEN) OrangeDark else InkSoft,
                    fontSize = 17.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${bounty.submissions.size} 份投稿 · $pendingCount 份待处理",
                    color = InkSoft,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (bounty.publisherId == com.tablet.community.core.ME_ID) "我发布的悬赏" else "点击查看 / 投稿",
                    color = if (bounty.publisherId == com.tablet.community.core.ME_ID) OrangeDark else InkFaint,
                    fontSize = 10.5.sp
                )
            }
        }
        Spacer(Modifier.height(9.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            val publisher = state.user(bounty.publisherId)
            InitialAvatar(
                name = bounty.publisherName,
                palette = publisher?.palette ?: 0,
                size = 22.dp
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = bounty.publisherName,
                color = InkSoft,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = formatRelativeTime(bounty.createdAt),
                color = InkFaint,
                fontSize = 10.5.sp
            )
        }
    }
}

@Composable
fun VideoCard(
    vm: CommunityViewModel,
    post: Post,
    modifier: Modifier = Modifier
) {
    val state = vm.state
    val video = post.video ?: return
    val author = state.user(post.authorId)
    val palette = post.media.firstOrNull()?.palette ?: 0
    val cardShape = RoundedCornerShape(20.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(CardWhite)
            .border(1.dp, Line, cardShape)
            .clickable { vm.openDetail(DetailTarget(TargetType.POST, post.id)) }
            .padding(10.dp)
    ) {
        CoverArt(
            palette = palette,
            label = "",
            modifier = Modifier.fillMaxWidth(),
            height = 136.dp,
            cornerRadius = 14.dp,
            videoDuration = video.duration,
            watermark = "内测视频占位"
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = post.title,
            color = Ink,
            fontSize = 14.5.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = video.title,
            color = InkFaint,
            fontSize = 11.sp,
            lineHeight = 15.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            InitialAvatar(
                name = post.authorName,
                palette = author?.palette ?: 0,
                size = 22.dp
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = post.authorName,
                color = InkSoft,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${post.likes} 赞 · ${post.favorites} 收藏",
                color = InkFaint,
                fontSize = 10.5.sp
            )
        }
    }
}
