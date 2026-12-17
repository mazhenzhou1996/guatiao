package com.tablet.community.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Whatshot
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
import com.tablet.community.core.BountyStatus
import com.tablet.community.core.DAILY_REWARD
import com.tablet.community.core.HomeTab
import com.tablet.community.core.LedgerEntry
import com.tablet.community.core.LedgerType
import com.tablet.community.core.ME_ID
import com.tablet.community.core.PaymentReadiness
import com.tablet.community.core.Post
import com.tablet.community.core.PostKind
import com.tablet.community.core.RechargePackage
import com.tablet.community.core.ResourceItem
import com.tablet.community.core.TargetType
import com.tablet.community.core.WalletCatalog
import java.time.LocalDate

private enum class ProfileTab(val label: String) {
    OVERVIEW("概览"),
    WALLET("瓜子钱包"),
    LEDGER("账本"),
    CONTENT("我的内容")
}

@Composable
fun ProfileScreen(vm: CommunityViewModel) {
    val state = vm.state
    val me = state.currentUser()
    var tab by rememberSaveable { mutableStateOf(ProfileTab.OVERVIEW) }
    var rechargePack by remember { mutableStateOf<RechargePackage?>(null) }
    var showResetConfirm by remember { mutableStateOf(false) }

    val todayText = LocalDate.now().toString()
    val claimedToday = state.wallet.lastRewardDate == todayText
    val myPosts = state.posts.filter { it.authorId == ME_ID }.sortedByDescending { it.createdAt }
    val myResources = state.resources.filter { it.authorId == ME_ID }.sortedByDescending { it.createdAt }
    val myPurchases = state.purchases.filter { it.buyerId == ME_ID }.sortedByDescending { it.purchasedAt }
        .mapNotNull { purchase -> state.resource(purchase.resourceId)?.let { it to purchase } }
    val joined = state.communities.filter { it.id in state.joinedCommunityIds }
    val followedUsers = state.users.filter { it.id in state.followedUserIds }

    rechargePack?.let { pack ->
        ConfirmDialog(
            title = "测试充值 ¥${pack.priceYuan}",
            body = "将模拟支付 ¥${pack.priceYuan}，到账 ${pack.seeds} 测试瓜子。\n\n本操作不调用真实支付 SDK、不产生真实扣款，仅在本机账本写入一条测试充值流水（订单号以 TEST-RCH- 开头）。",
            confirmText = "确认测试充值 +${pack.seeds}",
            onConfirm = {
                vm.testRecharge(pack.id)
                rechargePack = null
            },
            onDismiss = { rechargePack = null }
        )
    }
    if (showResetConfirm) {
        ConfirmDialog(
            title = "恢复内测初始数据？",
            body = "将清除本机写入的帖子、互动、已购资源、悬赏、消息与瓜子流水，并重新载入带「内测样本」标识的初始测试数据。此操作不可撤销，只影响本应用本地数据。",
            confirmText = "恢复初始数据",
            confirmColor = Red,
            onConfirm = {
                showResetConfirm = false
                vm.resetTestData()
            },
            onDismiss = { showResetConfirm = false }
        )
    }

    Column(modifier = Modifier.fillMaxSize().background(Cream)) {
        // 个人资料头部
        ProfileHeader(
            vm = vm,
            myPostCount = myPosts.size,
            joinedCount = joined.size
        )

        // 页签
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFFEAE5DC))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            ProfileTab.entries.forEach { item ->
                val selected = tab == item
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (selected) CardWhite else Color.Transparent)
                        .clickable { tab = item },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = item.label,
                        color = if (selected) Ink else InkSoft,
                        fontSize = 12.5.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 100.dp)
        ) {
            when (tab) {
                ProfileTab.OVERVIEW -> OverviewTab(
                    vm = vm,
                    me = me,
                    claimedToday = claimedToday,
                    myPosts = myPosts,
                    myResources = myResources,
                    myPurchases = myPurchases,
                    joinedCount = joined.size,
                    onOpenWallet = { tab = ProfileTab.WALLET },
                    onOpenLedger = { tab = ProfileTab.LEDGER },
                    onOpenContent = { tab = ProfileTab.CONTENT }
                )
                ProfileTab.WALLET -> WalletTab(
                    vm = vm,
                    claimedToday = claimedToday,
                    onRecharge = { rechargePack = it },
                    onOpenLedger = { tab = ProfileTab.LEDGER }
                )
                ProfileTab.LEDGER -> LedgerTab(vm = vm)
                ProfileTab.CONTENT -> ContentTab(
                    vm = vm,
                    myPosts = myPosts,
                    myResources = myResources,
                    myPurchases = myPurchases,
                    joined = joined,
                    followedUsers = followedUsers,
                    onReset = { showResetConfirm = true }
                )
            }
        }
    }
}

@Composable
private fun ProfileHeader(vm: CommunityViewModel, myPostCount: Int, joinedCount: Int) {
    val me = vm.state.currentUser()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 14.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF201D19), Color(0xFF33281F), Color(0xFF5E3719))
                )
            )
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 10.dp, end = 26.dp)
                .size(96.dp)
                .clip(CircleShape)
                .background(Orange.copy(alpha = 0.14f))
        )
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .border(2.dp, Color.White.copy(alpha = 0.85f), CircleShape)
                        .padding(2.dp)
                ) {
                    InitialAvatar(name = me.name, palette = me.palette, size = 52.dp)
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = me.name,
                            color = Color.White,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.width(7.dp))
                        TestBadge(me.badge, background = Orange, foreground = Color.White)
                        Spacer(Modifier.width(5.dp))
                        TestBadge("内测账号", background = Color.White.copy(alpha = 0.12f), foreground = Color.White.copy(alpha = 0.8f))
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "${me.handle} · 本地持久化测试账号",
                        color = Color.White.copy(alpha = 0.58f),
                        fontSize = 11.5.sp
                    )
                }
            }
            Spacer(Modifier.height(9.dp))
            Text(
                text = me.bio,
                color = Color.White.copy(alpha = 0.78f),
                fontSize = 12.sp,
                lineHeight = 18.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(13.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ProfileStat("我的内容", "${myPostCount + 0}", Modifier.weight(1f))
                ProfileStat("已加入社群", "$joinedCount", Modifier.weight(1f))
                ProfileStat("关注", "${me.following}", Modifier.weight(1f))
                ProfileStat("粉丝", "${me.followers}", Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ProfileStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(1.dp))
        Text(text = label, color = Color.White.copy(alpha = 0.56f), fontSize = 10.sp)
    }
}

// ---------------------------------------------------------------------------
// 概览
// ---------------------------------------------------------------------------

@Composable
private fun OverviewTab(
    vm: CommunityViewModel,
    me: com.tablet.community.core.UserProfile,
    claimedToday: Boolean,
    myPosts: List<Post>,
    myResources: List<ResourceItem>,
    myPurchases: List<Pair<ResourceItem, com.tablet.community.core.Purchase>>,
    joinedCount: Int,
    onOpenWallet: () -> Unit,
    onOpenLedger: () -> Unit,
    onOpenContent: () -> Unit
) {
    val state = vm.state
    // 瓜子快捷卡
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.linearGradient(listOf(Color(0xFFFF7A24), Color(0xFFFFA24F)))
            )
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("瓜子钱包", color = Color.White.copy(alpha = 0.82f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.width(6.dp))
                    TestBadge("测试瓜子 · 无真实价值", background = Color.White.copy(alpha = 0.2f), foreground = Color.White)
                }
                Spacer(Modifier.height(5.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("${state.wallet.balance}", color = Color.White, fontSize = 34.sp, lineHeight = 38.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(6.dp))
                    Text("可用瓜子", color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp, modifier = Modifier.padding(bottom = 5.dp))
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "冻结 ${state.wallet.frozen} · 总额 ${state.wallet.total} · 连续活跃 ${state.wallet.streak} 天",
                    color = Color.White.copy(alpha = 0.82f),
                    fontSize = 11.5.sp
                )
            }
            SecondaryActionButton(
                text = "账本",
                onClick = onOpenLedger,
                height = 34.dp,
                container = Color.White.copy(alpha = 0.16f),
                borderColor = Color.Transparent,
                contentColor = Color.White
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            PrimaryActionButton(
                text = if (claimedToday) "今日活跃奖励已领取" else "领取每日活跃奖励 +$DAILY_REWARD 瓜子",
                onClick = { vm.claimDailyReward() },
                enabled = !claimedToday,
                icon = Icons.Rounded.Bolt,
                height = 38.dp,
                container = Color.White,
                contentColor = OrangeDeep
            )
            Spacer(Modifier.width(8.dp))
            SecondaryActionButton(
                text = "测试充值",
                onClick = onOpenWallet,
                height = 38.dp,
                container = Color.White.copy(alpha = 0.14f),
                borderColor = Color.Transparent,
                contentColor = Color.White
            )
        }
    }
    Spacer(Modifier.height(12.dp))

    // 我的已购资源
    OverviewSection(
        title = "已购资源",
        subtitle = "${myPurchases.size} 个已购/已领取 · 测试支付后交付",
        trailingText = "查看全部",
        onTrailing = { vm.navigateTo(AppDestination.MARKET) }
    ) {
        if (myPurchases.isEmpty()) {
            Text("还没有已购资源，去集市用测试瓜子体验预览、支付、交付与评价闭环。", color = InkFaint, fontSize = 12.sp, lineHeight = 18.sp)
        } else {
            myPurchases.take(3).forEachIndexed { index, (resource, _) ->
                if (index > 0) Spacer(Modifier.height(7.dp))
                val reviewed = state.reviewFor(resource.id) != null
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(13.dp))
                        .background(Color(0xFFF8F6F2))
                        .clickable { vm.openDetail(com.tablet.community.core.DetailTarget(TargetType.RESOURCE, resource.id)) }
                        .padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CoverArt(
                        palette = resource.palette,
                        label = "",
                        modifier = Modifier.width(58.dp),
                        height = 42.dp,
                        cornerRadius = 10.dp,
                        watermark = ""
                    )
                    Spacer(Modifier.width(9.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = resource.title,
                            color = Ink,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (resource.price == 0) "免费领取 · 已交付" else "测试支付 ${resource.price} 瓜子 · 已交付",
                            color = InkFaint,
                            fontSize = 10.5.sp
                        )
                    }
                    TestBadge(
                        text = if (reviewed) "已评价" else "待评价",
                        background = if (reviewed) GreenSoft else OrangeSoft,
                        foreground = if (reviewed) Green else OrangeDeep
                    )
                }
            }
        }
    }
    Spacer(Modifier.height(12.dp))

    // 我的创作
    OverviewSection(
        title = "我的创作",
        subtitle = "帖子 ${myPosts.size} 条 · 原创资源 ${myResources.size} 个 · 已加入社群 $joinedCount 个",
        trailingText = "管理内容",
        onTrailing = onOpenContent
    ) {
        if (myPosts.isEmpty() && myResources.isEmpty()) {
            Text("还没有发布过内容。点击左侧「发布」，可发布图文、提问、悬赏或原创资源。", color = InkFaint, fontSize = 12.sp, lineHeight = 18.sp)
        } else {
            myPosts.take(2).forEach { post ->
                CompactPostRow(vm = vm, post = post)
                Spacer(Modifier.height(7.dp))
            }
            if (myResources.isNotEmpty()) {
                Text(
                    text = "原创资源：${myResources.joinToString("、") { it.title }}",
                    color = InkSoft,
                    fontSize = 11.5.sp,
                    lineHeight = 17.sp
                )
            }
        }
    }
    Spacer(Modifier.height(12.dp))

    NoticeCard(
        title = "我的关注",
        body = "已关注 ${state.followedUserIds.size} 位创作者；在「关注」流中会优先看到已加入社群与关注作者的动态。可在「我的内容」中管理关注。",
        icon = Icons.Rounded.Info,
        background = Color.White,
        foreground = InkSoft
    )
}

@Composable
private fun OverviewSection(
    title: String,
    subtitle: String,
    trailingText: String? = null,
    onTrailing: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(CardWhite)
            .border(1.dp, Line, RoundedCornerShape(20.dp))
            .padding(15.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, color = Ink, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(2.dp))
                Text(text = subtitle, color = InkFaint, fontSize = 11.sp, lineHeight = 16.sp)
            }
            if (trailingText != null && onTrailing != null) {
                Text(
                    text = "$trailingText →",
                    color = OrangeDark,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onTrailing)
                        .padding(horizontal = 5.dp, vertical = 4.dp)
                )
            }
        }
        Spacer(Modifier.height(11.dp))
        content()
    }
}

@Composable
private fun CompactPostRow(vm: CommunityViewModel, post: Post) {
    val state = vm.state
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .background(Color(0xFFF8F6F2))
            .clickable { vm.openDetail(state.targetOf(post)) }
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppTag(text = post.kind.label, background = kindColors(post.kind).first, foreground = kindColors(post.kind).second)
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = post.title,
                color = Ink,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "${formatRelativeTime(post.createdAt)} · ${post.likes} 赞 · ${post.comments.size} 评论 · 本机测试",
                color = InkFaint,
                fontSize = 10.5.sp
            )
        }
    }
}

// ---------------------------------------------------------------------------
// 瓜子钱包：每日活跃奖励 / 测试充值
// ---------------------------------------------------------------------------

@Composable
private fun WalletTab(
    vm: CommunityViewModel,
    claimedToday: Boolean,
    onRecharge: (RechargePackage) -> Unit,
    onOpenLedger: () -> Unit
) {
    val wallet = vm.state.wallet
    val streak = wallet.streak.coerceAtLeast(0)

    // 余额总览
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(CardWhite)
            .border(1.dp, Line, RoundedCornerShape(20.dp))
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SoftIconBadge(
                icon = Icons.Rounded.AccountBalanceWallet,
                background = OrangeSoft,
                foreground = OrangeDark,
                size = 40.dp,
                iconSize = 21.dp
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("瓜子余额", color = Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text("内测测试瓜子 · 不可提现、不可兑换现金", color = InkFaint, fontSize = 11.sp)
            }
            SecondaryActionButton(text = "查看账本", onClick = onOpenLedger, height = 34.dp, contentColor = InkSoft)
        }
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Column(modifier = Modifier.weight(1f)) {
                Text("可用瓜子", color = InkFaint, fontSize = 11.sp)
                Spacer(Modifier.height(2.dp))
                Text("${wallet.balance}", color = Ink, fontSize = 32.sp, lineHeight = 36.sp, fontWeight = FontWeight.Bold)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("冻结瓜子", color = InkFaint, fontSize = 11.sp)
                Spacer(Modifier.height(2.dp))
                Text("${wallet.frozen}", color = Amber, fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold)
                Text("悬赏托管中", color = InkFaint, fontSize = 10.sp)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("总额", color = InkFaint, fontSize = 11.sp)
                Spacer(Modifier.height(2.dp))
                Text("${wallet.total}", color = Ink, fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold)
                Text("可用 + 冻结", color = InkFaint, fontSize = 10.sp)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFFF8F6F2))
                .padding(horizontal = 11.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("账本核对", color = InkSoft, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.width(8.dp))
            Text(
                text = "最新流水余额 ${vm.state.ledger.firstOrNull()?.balanceAfter ?: wallet.balance} · 冻结 ${vm.state.ledger.firstOrNull()?.frozenAfter ?: wallet.frozen} · 每笔可追溯",
                color = InkFaint,
                fontSize = 10.5.sp
            )
        }
    }
    Spacer(Modifier.height(12.dp))

    // 每日活跃奖励
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(CardWhite)
            .border(1.dp, if (claimedToday) Line else Orange.copy(alpha = 0.3f), RoundedCornerShape(20.dp))
            .padding(15.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SoftIconBadge(
                icon = Icons.Rounded.Bolt,
                background = OrangeSoft,
                foreground = OrangeDark,
                size = 38.dp,
                iconSize = 20.dp
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("每日活跃奖励", color = Ink, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(6.dp))
                    TestBadge("每天 +$DAILY_REWARD 瓜子", background = OrangeSoft, foreground = OrangeDeep)
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "每个自然日可领取一次，按设备本地日期判断；连续领取天数断签后从 1 重新计算。",
                    color = InkFaint,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("连续活跃 $streak 天", color = Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.width(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(7) { index ->
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(if (index < streak.coerceAtMost(7)) Orange else Line)
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = if (claimedToday) "今日已领取，明日再来" else "今日尚未领取",
                color = if (claimedToday) Green else OrangeDark,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(Modifier.height(11.dp))
        PrimaryActionButton(
            text = if (claimedToday) "今日活跃奖励已领取" else "领取每日活跃奖励 +$DAILY_REWARD 瓜子",
            onClick = { vm.claimDailyReward() },
            enabled = !claimedToday,
            icon = Icons.Rounded.Bolt,
            modifier = Modifier.fillMaxWidth(),
            height = 42.dp
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "奖励到账后自动写入瓜子账本并生成一条消息通知；不涉及签到补领、提现或现金兑换。",
            color = InkGhost,
            fontSize = 10.5.sp,
            lineHeight = 15.sp
        )
    }
    Spacer(Modifier.height(12.dp))

    // 测试充值
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(CardWhite)
            .border(1.dp, Line, RoundedCornerShape(20.dp))
            .padding(15.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("测试充值", color = Ink, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(6.dp))
                    TestBadge("模拟支付 · 无真实扣款", background = BlueSoft, foreground = Blue)
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "固定测试档位 1 元 = 10 瓜子；点击后仅在本机入账并写入 TEST-RCH 订单号。",
                    color = InkFaint,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        WalletCatalog.rechargePackages.chunked(2).forEachIndexed { rowIndex, rowPacks ->
            if (rowIndex > 0) Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                rowPacks.forEach { pack ->
                    RechargeCard(
                        pack = pack,
                        modifier = Modifier.weight(1f),
                        onClick = { onRecharge(pack) }
                    )
                }
                if (rowPacks.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(11.dp))
        NoticeCard(
            title = "真实支付待商户参数",
            body = PaymentReadiness.NOTICE + " 缺少：" + PaymentReadiness.missingMerchantParams.joinToString("；") + "。",
            icon = Icons.Rounded.Info,
            background = AmberSoft.copy(alpha = 0.7f),
            foreground = Amber
        )
    }
}

@Composable
private fun RechargeCard(pack: RechargePackage, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFFFAF8F4))
            .border(1.dp, Line, RoundedCornerShape(16.dp))
            .padding(13.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TestBadge(
                text = pack.tag,
                background = if (pack.tag == "超值") OrangeSoft else CreamDeep,
                foreground = if (pack.tag == "超值") OrangeDeep else InkSoft
            )
            Spacer(Modifier.weight(1f))
            Text("¥${pack.priceYuan}", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text("${pack.seeds}", color = Ink, fontSize = 25.sp, lineHeight = 29.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(5.dp))
            Text("瓜子", color = InkSoft, fontSize = 12.sp, modifier = Modifier.padding(bottom = 4.dp))
            Spacer(Modifier.weight(1f))
            Text("测试充值", color = InkFaint, fontSize = 10.5.sp, modifier = Modifier.padding(bottom = 4.dp))
        }
        Spacer(Modifier.height(10.dp))
        PrimaryActionButton(
            text = "测试充值 ¥${pack.priceYuan}",
            onClick = onClick,
            modifier = Modifier.fillMaxWidth(),
            height = 36.dp,
            container = Ink
        )
    }
}

// ---------------------------------------------------------------------------
// 账本
// ---------------------------------------------------------------------------

@Composable
private fun LedgerTab(vm: CommunityViewModel) {
    val state = vm.state
    val entries = state.ledgerNewestFirst()
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(CardWhite)
                .border(1.dp, Line, RoundedCornerShape(20.dp))
                .padding(15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SoftIconBadge(
                icon = Icons.Rounded.Whatshot,
                background = AmberSoft,
                foreground = Amber,
                size = 38.dp,
                iconSize = 20.dp
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("瓜子账本 · ${entries.size} 笔测试流水", color = Ink, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "可用 ${state.wallet.balance} · 冻结 ${state.wallet.frozen} · 总额 ${state.wallet.total} 瓜子；金额 + 为入账、- 为支出。",
                    color = InkFaint,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        NoticeCard(
            title = "测试账本说明",
            body = "每日活跃奖励、测试充值、资源测试支付、悬赏冻结 / 结算 / 退回都会写入这里。最新一笔的「余额」「冻结」始终与钱包一致；全部为本地测试数据，不代表真实资产。",
            icon = Icons.Rounded.Info,
            background = OrangeSoft.copy(alpha = 0.62f),
            foreground = OrangeDeep
        )
        Spacer(Modifier.height(10.dp))
        entries.forEachIndexed { index, entry ->
            if (index > 0) Spacer(Modifier.height(8.dp))
            LedgerRow(entry)
        }
    }
}

private fun ledgerVisual(type: LedgerType): Triple<ImageVector, Color, Color> = when (type) {
    LedgerType.ACTIVITY_REWARD -> Triple(Icons.Rounded.Bolt, OrangeSoft, OrangeDark)
    LedgerType.RECHARGE -> Triple(Icons.Rounded.AccountBalanceWallet, BlueSoft, Blue)
    LedgerType.RESOURCE_BUY -> Triple(Icons.Rounded.Storefront, GreenSoft, Green)
    LedgerType.BOUNTY_FREEZE, LedgerType.BOUNTY_ADOPT, LedgerType.BOUNTY_INCOME, LedgerType.BOUNTY_REFUND ->
        Triple(Icons.Rounded.Whatshot, AmberSoft, Amber)
}

@Composable
private fun LedgerRow(entry: LedgerEntry) {
    val (icon, iconBg, iconFg) = ledgerVisual(entry.type)
    val amountText: String
    val amountColor: Color
    if (entry.amount == 0 && entry.frozenDelta != 0) {
        amountText = "冻结 ${formatSeeds(entry.frozenDelta)}"
        amountColor = Amber
    } else {
        amountText = "${formatSeeds(entry.amount)} 瓜子"
        amountColor = if (entry.amount > 0) Green else Ink
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(17.dp))
            .background(CardWhite)
            .border(1.dp, Line, RoundedCornerShape(17.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        SoftIconBadge(icon = icon, background = iconBg, foreground = iconFg, size = 36.dp, iconSize = 18.dp)
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = entry.title,
                    color = Ink,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.width(6.dp))
                Text(text = amountText, color = amountColor, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
            Spacer(Modifier.height(3.dp))
            Text(text = entry.note, color = InkSoft, fontSize = 11.5.sp, lineHeight = 17.sp)
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppTag(text = entry.type.label, background = iconBg, foreground = iconFg)
                Spacer(Modifier.width(6.dp))
                if (entry.frozenDelta != 0 && entry.amount != 0) {
                    AppTag(
                        text = "冻结 ${formatSeeds(entry.frozenDelta)}",
                        background = AmberSoft,
                        foreground = Amber
                    )
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    text = formatDateTime(entry.createdAt),
                    color = InkFaint,
                    fontSize = 10.5.sp
                )
            }
            Spacer(Modifier.height(5.dp))
            Text(
                text = buildString {
                    append("余额 ${entry.balanceAfter} · 冻结 ${entry.frozenAfter}")
                    if (!entry.orderNo.isNullOrBlank()) append(" · 订单 ${entry.orderNo}")
                    append(" · 测试流水")
                },
                color = InkGhost,
                fontSize = 10.5.sp,
                lineHeight = 15.sp
            )
        }
    }
}

// ---------------------------------------------------------------------------
// 我的内容：帖子 / 原创资源 / 已购 / 社群 / 关注 / 重置
// ---------------------------------------------------------------------------

@Composable
private fun ContentTab(
    vm: CommunityViewModel,
    myPosts: List<Post>,
    myResources: List<ResourceItem>,
    myPurchases: List<Pair<ResourceItem, com.tablet.community.core.Purchase>>,
    joined: List<com.tablet.community.core.Community>,
    followedUsers: List<com.tablet.community.core.UserProfile>,
    onReset: () -> Unit
) {
    val state = vm.state

    // 我发布的帖子
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(CardWhite)
            .border(1.dp, Line, RoundedCornerShape(20.dp))
            .padding(15.dp)
    ) {
        Text("我发布的内容 · ${myPosts.size}", color = Ink, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(2.dp))
        Text("包含图文、提问、悬赏与资源帖；点击可在右侧查看详情。", color = InkFaint, fontSize = 11.sp, lineHeight = 16.sp)
        Spacer(Modifier.height(10.dp))
        if (myPosts.isEmpty()) {
            Text("还没有发布内容，去左侧「发布」写下第一条内测动态。", color = InkFaint, fontSize = 12.sp, lineHeight = 18.sp)
        } else {
            myPosts.forEachIndexed { index, post ->
                if (index > 0) Spacer(Modifier.height(7.dp))
                CompactPostRow(vm = vm, post = post)
            }
        }
    }
    Spacer(Modifier.height(10.dp))

    // 我的原创资源
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(CardWhite)
            .border(1.dp, Line, RoundedCornerShape(20.dp))
            .padding(15.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("我的原创资源 · ${myResources.size}", color = Ink, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(2.dp))
                Text("作者无需测试支付即可在详情查看交付内容；其他用户测试支付/领取后可评价。", color = InkFaint, fontSize = 11.sp, lineHeight = 16.sp)
            }
            SecondaryActionButton(
                text = "发布原创资源",
                onClick = { vm.startCompose(PostKind.RESOURCE) },
                height = 34.dp,
                contentColor = Green,
                borderColor = Green.copy(alpha = 0.3f)
            )
        }
        if (myResources.isEmpty()) {
            Spacer(Modifier.height(9.dp))
            Text("还没有原创资源。发布时可填写预览要点、价格与交付内容，上架到内测集市。", color = InkFaint, fontSize = 12.sp, lineHeight = 18.sp)
        } else {
            myResources.forEachIndexed { index, resource ->
                if (index > 0) Spacer(Modifier.height(7.dp)) else Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(13.dp))
                        .background(Color(0xFFF8F6F2))
                        .clickable { vm.openDetail(com.tablet.community.core.DetailTarget(TargetType.RESOURCE, resource.id)) }
                        .padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppTag("原创", background = GreenSoft, foreground = Green)
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(resource.title, color = Ink, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "${resource.category} · ${if (resource.isFree) "免费" else "${resource.price} 瓜子"} · ${resource.salesCount} 人已购 · 评分 ${if (resource.ratingCount == 0) "暂无" else formatRating(resource.ratingAverage)}",
                            color = InkFaint,
                            fontSize = 10.5.sp
                        )
                    }
                }
            }
        }
    }
    Spacer(Modifier.height(10.dp))

    // 已购资源
    OverviewSection(
        title = "已购与已领取 · ${myPurchases.size}",
        subtitle = "仅已购资源可以评价，每位已购用户每个资源限评一次"
    ) {
        if (myPurchases.isEmpty()) {
            Text("暂无已购资源。在集市选择资源完成免费领取或测试支付后，会出现在这里。", color = InkFaint, fontSize = 12.sp, lineHeight = 18.sp)
        } else {
            myPurchases.forEachIndexed { index, (resource, purchase) ->
                if (index > 0) Spacer(Modifier.height(7.dp))
                val reviewed = state.reviewFor(resource.id) != null
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(13.dp))
                        .background(Color(0xFFF8F6F2))
                        .clickable { vm.openDetail(com.tablet.community.core.DetailTarget(TargetType.RESOURCE, resource.id)) }
                        .padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(resource.title, color = Ink, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "订单 ${purchase.orderNo} · 支付 ${purchase.pricePaid} 瓜子 · 凭证 ${purchase.deliveryToken}",
                            color = InkFaint,
                            fontSize = 10.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    TestBadge(
                        text = if (reviewed) "已评价" else "待评价",
                        background = if (reviewed) GreenSoft else OrangeSoft,
                        foreground = if (reviewed) Green else OrangeDeep
                    )
                }
            }
        }
    }
    Spacer(Modifier.height(10.dp))

    // 已加入社群
    OverviewSection(
        title = "已加入社群 · ${joined.size}",
        subtitle = "加入后社群动态进入「关注」；可在关注流顶部继续管理社群",
        trailingText = "去关注流",
        onTrailing = {
            vm.navigateTo(AppDestination.HOME)
            vm.selectHomeTab(HomeTab.FOLLOW)
        }
    ) {
        if (joined.isEmpty()) {
            Text("还没有加入任何社群。在关注流点击「管理社群」选择感兴趣的社群加入。", color = InkFaint, fontSize = 12.sp, lineHeight = 18.sp)
        } else {
            joined.forEachIndexed { index, community ->
                if (index > 0) Spacer(Modifier.height(7.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(13.dp))
                        .background(Color(0xFFF8F6F2))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    InitialAvatar(name = community.name, palette = community.palette, size = 30.dp)
                    Spacer(Modifier.width(9.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(community.name, color = Ink, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "${community.slogan} · ${community.memberCount} 成员（测试计数）",
                            color = InkFaint,
                            fontSize = 10.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    SecondaryActionButton(
                        text = "去发帖",
                        onClick = { vm.composeInCommunity(community.id) },
                        height = 32.dp,
                        container = CardWhite,
                        contentColor = OrangeDark,
                        borderColor = Orange.copy(alpha = 0.3f)
                    )
                    Spacer(Modifier.width(6.dp))
                    SecondaryActionButton(
                        text = "退出",
                        onClick = { vm.toggleCommunityJoin(community.id) },
                        height = 32.dp,
                        container = CardWhite,
                        contentColor = InkSoft
                    )
                }
            }
        }
    }
    Spacer(Modifier.height(10.dp))

    // 关注的人
    OverviewSection(
        title = "关注的创作者 · ${followedUsers.size}",
        subtitle = "在「关注」流中会优先展示他们的动态；点击可取消或重新关注"
    ) {
        if (followedUsers.isEmpty()) {
            Text("还没有关注创作者。在帖子详情或搜索结果中点击「关注」即可。", color = InkFaint, fontSize = 12.sp, lineHeight = 18.sp)
        } else {
            followedUsers.forEachIndexed { index, user ->
                if (index > 0) Spacer(Modifier.height(7.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(13.dp))
                        .background(Color(0xFFF8F6F2))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    InitialAvatar(name = user.name, palette = user.palette, size = 32.dp)
                    Spacer(Modifier.width(9.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(user.name, color = Ink, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.width(6.dp))
                            TestBadge(user.badge, background = CreamDeep, foreground = InkSoft)
                        }
                        Spacer(Modifier.height(1.dp))
                        Text(
                            text = "${user.handle} · ${user.followers} 粉丝（测试计数）",
                            color = InkFaint,
                            fontSize = 10.5.sp
                        )
                    }
                    SecondaryActionButton(
                        text = "取消关注",
                        onClick = { vm.toggleFollow(user.id) },
                        height = 32.dp,
                        container = CardWhite,
                        contentColor = InkSoft
                    )
                }
            }
        }
    }
    Spacer(Modifier.height(10.dp))

    // 内测边界与重置
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(CardWhite)
            .border(1.dp, Line, RoundedCornerShape(20.dp))
            .padding(15.dp)
    ) {
        Text("内测数据与能力边界", color = Ink, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(5.dp))
        Text(
            text = "本版本不包含：礼仪测试、二创、现金悬赏、背景认证；陪审与 AI 审核仅预留案件数据结构，不开放入口、不参与流程。真实支付待商户参数。",
            color = InkSoft,
            fontSize = 11.5.sp,
            lineHeight = 18.sp
        )
        Spacer(Modifier.height(11.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("恢复内测初始数据", color = Ink, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(2.dp))
                Text("清除本机所有写入并重置为种子测试数据，用于反复验证核心闭环。", color = InkFaint, fontSize = 10.5.sp, lineHeight = 15.sp)
            }
            Spacer(Modifier.width(10.dp))
            SecondaryActionButton(
                text = "恢复初始数据",
                onClick = onReset,
                height = 36.dp,
                contentColor = Red,
                borderColor = Red.copy(alpha = 0.35f),
                container = RedSoft.copy(alpha = 0.45f)
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = "数据仅保存在本应用 SharedPreferences 中；当前共有 ${state.posts.size} 条内容、${state.resources.size} 个资源、${state.bounties.size} 个悬赏、${state.ledger.size} 笔流水。",
            color = InkGhost,
            fontSize = 10.5.sp,
            lineHeight = 15.sp
        )
    }
}
