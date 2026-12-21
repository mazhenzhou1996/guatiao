package com.tablet.community.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tablet.community.CommunityViewModel
import com.tablet.community.core.AppState
import com.tablet.community.core.Community

/** 社区统计：成员数 · 内容数 · 观看次数（由内容互动量换算的展示数据）。 */
fun communityStatsText(state: AppState, community: Community): String {
    // 瓜条社区是汇总社区：统计全部内容；其他社区只统计本社区内容。
    val posts = if (community.id == "c_all") {
        state.posts.filter { it.kind != com.tablet.community.core.PostKind.BOUNTY }
    } else {
        state.posts.filter { it.communityId == community.id }
    }
    val viewRaw = posts.sumOf { if (it.isSeed) it.likes * 180 + 420 else it.views } + community.memberCount * 3
    val viewText = if (viewRaw >= 10000) {
        String.format(java.util.Locale.CHINA, "%.1f万", viewRaw / 10000f)
    } else {
        viewRaw.toString()
    }
    return "${community.memberCount} 位成员 · ${posts.size} 条内容 · $viewText 次阅读"
}

/**
 * 社区页：从详情页的社区卡片进入，展示该社区的全部内容。
 */
@Composable
fun CommunityPage(vm: CommunityViewModel) {
    val communityId = vm.openedCommunityId ?: return
    val state = vm.state
    val community = state.communities.firstOrNull { it.id == communityId } ?: return
    val posts = state.posts.filter { it.communityId == communityId }

    BackHandler { vm.closeCommunity() }

    Column(modifier = Modifier.fillMaxSize().background(PanelBg)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
                .padding(start = 10.dp, end = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .clickable { vm.closeCommunity() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "返回",
                    tint = Ink,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(6.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = community.name,
                    color = Ink,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Spacer(Modifier.height(1.dp))
                Text(
                    text = communityStatsText(state, community),
                    color = InkFaint,
                    fontSize = 11.sp,
                    maxLines = 1
                )
            }
        }
        ThinDivider(color = Line)

        if (posts.isEmpty()) {
            EmptyState(
                icon = Icons.Rounded.Info,
                title = "这个社区还没有内容",
                body = "回到首页换个社区看看，或者自己发一条。"
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(18.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(posts, key = { it.id }) { post ->
                    PostCard(vm = vm, post = post)
                }
            }
        }
    }
}
