package com.tablet.community.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tablet.community.CommunityViewModel
import com.tablet.community.core.AppMessage
import com.tablet.community.core.MessageType
import com.tablet.community.core.TargetType

@Composable
private fun messageVisual(type: MessageType): Triple<ImageVector, Color, Color> = when (type) {
    MessageType.BOUNTY -> Triple(Icons.Rounded.Whatshot, AmberSoft, Amber)
    MessageType.RESOURCE -> Triple(Icons.Rounded.Storefront, GreenSoft, Green)
    MessageType.WALLET -> Triple(Icons.Rounded.AccountBalanceWallet, OrangeSoft, OrangeDark)
    MessageType.INTERACTION -> Triple(Icons.Rounded.Favorite, BlueSoft, Blue)
    MessageType.SYSTEM -> Triple(Icons.Rounded.Info, Color(0xFFF0ECE5), InkSoft)
}

@Composable
fun MessagesScreen(vm: CommunityViewModel) {
    val messages = vm.state.messages.sortedByDescending { it.createdAt }
    val unread = vm.state.unreadMessageCount()
    var filter by rememberSaveable { mutableStateOf<MessageType?>(null) }
    val visible = if (filter == null) messages else messages.filter { it.type == filter }

    Column(modifier = Modifier.fillMaxSize().background(Cream)) {
        // 页头
        Column(modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 18.dp, top = 16.dp, bottom = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("消息", color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(8.dp))
                TestBadge("内测消息中心")
                Spacer(Modifier.weight(1f))
                Text(
                    text = "未读 $unread 条 · 共 ${messages.size} 条",
                    color = InkFaint,
                    fontSize = 11.5.sp,
                    modifier = Modifier.padding(end = 10.dp)
                )
                SecondaryActionButton(
                    text = "全部已读",
                    onClick = { vm.markAllMessagesRead() },
                    enabled = unread > 0,
                    height = 36.dp,
                    container = CardWhite
                )
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = "悬赏投稿与结算、资源交付、瓜子奖励与充值都会在这里留下测试通知；带「查看」的消息可直接跳到右侧详情。",
                color = InkFaint,
                fontSize = 11.5.sp,
                lineHeight = 17.sp
            )
        }

        // 分类筛选
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChipPill(
                text = "全部",
                selected = filter == null,
                onClick = { filter = null },
                count = messages.size
            )
            MessageType.entries.forEach { type ->
                FilterChipPill(
                    text = type.label,
                    selected = filter == type,
                    onClick = { filter = if (filter == type) null else type },
                    count = messages.count { it.type == type }
                )
            }
        }

        if (visible.isEmpty()) {
            EmptyState(
                icon = Icons.Rounded.Info,
                title = if (filter == null) "暂时没有消息" else "「${filter?.label}」分类暂无消息",
                body = "完成每日奖励、测试充值、资源测试支付或悬赏投稿后，新的内测通知会出现在这里。"
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(visible, key = { it.id }) { message ->
                    MessageCard(message = message, onClick = { vm.openMessage(message.id) })
                }
            }
        }
    }
}

@Composable
private fun MessageCard(message: AppMessage, onClick: () -> Unit) {
    val (icon, iconBg, iconFg) = messageVisual(message.type)
    val hasTarget = message.targetType != null && message.targetId != null
    val targetLabel = when (message.targetType) {
        TargetType.BOUNTY -> "进入悬赏详情"
        TargetType.RESOURCE -> "查看资源与交付"
        TargetType.POST -> "查看帖子详情"
        null -> null
    }
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (message.read) CardWhite.copy(alpha = 0.82f) else CardWhite)
            .border(1.dp, if (message.read) Line else Orange.copy(alpha = 0.34f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box {
            SoftIconBadge(icon = icon, background = iconBg, foreground = iconFg, size = 40.dp, iconSize = 21.dp)
            if (!message.read) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(Orange)
                        .border(1.5.dp, CardWhite, CircleShape)
                )
            }
        }
        Spacer(Modifier.width(11.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = message.title,
                    color = Ink,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                    fontWeight = if (message.read) FontWeight.SemiBold else FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = formatRelativeTime(message.createdAt),
                    color = InkFaint,
                    fontSize = 10.5.sp,
                    maxLines = 1
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = message.body,
                color = InkSoft,
                fontSize = 12.sp,
                lineHeight = 19.sp,
                maxLines = 4
            )
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppTag(text = message.type.label, background = iconBg, foreground = iconFg)
                Spacer(Modifier.width(6.dp))
                AppTag(text = "内测消息", background = Color(0xFFF5F2EC), foreground = InkFaint)
                if (!message.read) {
                    Spacer(Modifier.width(6.dp))
                    TestBadge("未读", background = Orange, foreground = Color.White)
                }
                Spacer(Modifier.weight(1f))
                if (targetLabel != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = targetLabel,
                            color = OrangeDark,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = OrangeDark,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                } else if (!message.read) {
                    Text(
                        text = "点按标为已读",
                        color = InkFaint,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}
