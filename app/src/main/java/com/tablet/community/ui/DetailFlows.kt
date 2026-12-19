package com.tablet.community.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tablet.community.CommunityViewModel
import com.tablet.community.core.Bounty
import com.tablet.community.core.BountyStatus
import com.tablet.community.core.BountySubmission
import com.tablet.community.core.ME_ID
import com.tablet.community.core.ResourceItem
import com.tablet.community.core.SubmissionStatus

// ===========================================================================
// 原创资源详情：预览（公开）→ 测试支付 / 免费领取 → 交付 → 已购评价
// ===========================================================================

@Composable
fun ResourceDetailPanel(vm: CommunityViewModel, resourceId: String) {
    val state = vm.state
    val resource = state.resource(resourceId)
    if (resource == null) {
        PanelScaffold(title = "原创资源", onClose = vm::closeDetail) {
            EmptyState(
                icon = Icons.Rounded.Info,
                title = "这个资源不存在",
                body = "可能已被清除，回到大集选择其他原创资源。"
            )
        }
        return
    }

    val author = state.user(resource.authorId)
    val mine = resource.authorId == ME_ID
    val purchase = state.purchaseFor(resource.id)
    val myReview = state.reviewFor(resource.id)
    val allReviews = state.reviewsOf(resource.id)
    val following = state.isFollowing(resource.authorId)
    var confirmBuy by remember(resource.id) { mutableStateOf(false) }

    if (confirmBuy) {
        ConfirmDialog(
            title = "确认测试支付 ${resource.price} 瓜子",
            body = "将模拟支付 ${resource.price} 测试瓜子购买「${resource.title}」。\n\n" +
                "本操作不调用真实支付、不产生真实扣款；确认后会从可用瓜子（当前 ${state.wallet.balance}）扣除，" +
                "写入一条测试流水、生成 TEST 订单号与交付凭证，并立即解锁交付内容与已购评价。",
            confirmText = "确认测试支付",
            onConfirm = {
                confirmBuy = false
                vm.purchaseResource(resource.id)
            },
            onDismiss = { confirmBuy = false }
        )
    }

    PanelScaffold(
        title = "原创资源",
        onClose = vm::closeDetail
    ) {
        // 封面
        CoverArt(
            palette = resource.palette,
            label = resource.coverLabel,
            modifier = Modifier.fillMaxWidth(),
            height = 172.dp,
            cornerRadius = 18.dp,
            watermark = "原创资源 · 测试样本"
        )
        Spacer(Modifier.height(11.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            AppTag(resource.category, background = CreamDeep, foreground = InkSoft)
            Spacer(Modifier.width(6.dp))
            AppTag(resource.version, background = Color(0xFFF5F2EC), foreground = InkFaint)
            Spacer(Modifier.width(6.dp))
            AppTag(resource.fileSize, background = Color(0xFFF5F2EC), foreground = InkFaint)
            Spacer(Modifier.weight(1f))
            OriginBadge(isSeed = resource.isSeed)
        }
        Spacer(Modifier.height(9.dp))
        Text(
            text = resource.title,
            color = Ink,
            fontSize = 20.sp,
            lineHeight = 28.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(5.dp))
        Text(
            text = resource.summary,
            color = InkSoft,
            fontSize = 12.5.sp,
            lineHeight = 19.sp
        )
        Spacer(Modifier.height(11.dp))

        // 作者
        Row(verticalAlignment = Alignment.CenterVertically) {
            InitialAvatar(name = resource.authorName, palette = author?.palette ?: 0, size = 36.dp)
            Spacer(Modifier.width(9.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(resource.authorName, color = Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.width(6.dp))
                    if (mine) {
                        TestBadge("我发布的 · 作者", background = BlueSoft, foreground = Blue)
                    } else if (author != null) {
                        TestBadge(author.badge, background = CreamDeep, foreground = InkSoft)
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "发布于 ${formatDateTime(resource.createdAt)} · 原创测试资源",
                    color = InkFaint,
                    fontSize = 10.5.sp
                )
            }
            if (!mine) {
                if (following) {
                    SecondaryActionButton(
                        text = "已关注",
                        onClick = { vm.toggleFollow(resource.authorId) },
                        height = 32.dp,
                        contentColor = InkSoft,
                        container = CardWhite
                    )
                } else {
                    PrimaryActionButton(
                        text = "关注作者",
                        onClick = { vm.toggleFollow(resource.authorId) },
                        height = 32.dp,
                        container = Ink
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        // 数据条
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(CardWhite)
                .border(1.dp, Line, RoundedCornerShape(16.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("价格", color = InkFaint, fontSize = 10.5.sp)
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (resource.isFree) "免费领取" else "${resource.price} 瓜子",
                    color = if (resource.isFree) Green else OrangeDark,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("已售 / 已领", color = InkFaint, fontSize = 10.5.sp)
                Spacer(Modifier.height(4.dp))
                Text("${resource.salesCount}", color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            Column(modifier = Modifier.weight(1.3f)) {
                Text("已购评分", color = InkFaint, fontSize = 10.5.sp)
                Spacer(Modifier.height(3.dp))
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
                }
            }
        }
        Spacer(Modifier.height(13.dp))

        // 资源介绍
        PanelBlock(title = "资源介绍") {
            Text(
                text = resource.description,
                color = Ink.copy(alpha = 0.9f),
                fontSize = 13.sp,
                lineHeight = 22.sp
            )
        }
        Spacer(Modifier.height(12.dp))

        // 公开预览
        PanelBlock(
            title = "公开预览",
            subtitle = "预览对所有人开放；以下要点仅为测试样本内容"
        ) {
            resource.previewHighlights.forEachIndexed { index, highlight ->
                val (previewHeading, previewBody) = splitPreview(highlight)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = if (index == 0) 0.dp else 7.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFF8F6F2))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(OrangeSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${index + 1}",
                            color = OrangeDark,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        if (previewHeading != null) {
                            Text(previewHeading, color = Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(1.dp))
                        }
                        Text(previewBody, color = InkSoft, fontSize = 12.sp, lineHeight = 18.sp)
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        // 交付与获取状态
        when {
            mine -> AuthorDeliveryCard(resource)
            purchase != null -> OwnedDeliveryCard(resource, purchase, replayed = true)
            else -> LockedDeliveryCard(
                resource = resource,
                balance = state.wallet.balance,
                onBuy = {
                    if (resource.isFree) vm.purchaseResource(resource.id) else confirmBuy = true
                }
            )
        }
        Spacer(Modifier.height(13.dp))

        // 评价区
        PanelBlock(
            title = "已购评价 · ${allReviews.size}",
            subtitle = "仅完成测试支付或免费领取的已购用户可评价，每位已购用户限评一次"
        ) {
            if (!mine && purchase != null && myReview == null) {
                ReviewForm(
                    resourceId = resource.id,
                    onSubmit = { rating, content -> vm.submitReview(resource.id, rating, content) }
                )
                if (allReviews.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    ThinDivider()
                    Spacer(Modifier.height(12.dp))
                }
            } else if (myReview != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(13.dp))
                        .background(GreenSoft.copy(alpha = 0.65f))
                        .padding(horizontal = 11.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = Green,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = "你已完成评价（${myReview.rating} 星），感谢反馈；每位已购用户限评一次。",
                        color = Green,
                        fontSize = 11.5.sp,
                        lineHeight = 17.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                if (allReviews.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    ThinDivider()
                    Spacer(Modifier.height(12.dp))
                }
            } else if (!mine && purchase == null) {
                NoticeCard(
                    title = "评价权限已锁定",
                    body = "完成测试支付或免费领取后，这里会开放星级与文字评价表单。",
                    icon = Icons.Rounded.Lock,
                    background = Color(0xFFF3EFE8),
                    foreground = InkSoft
                )
                if (allReviews.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                }
            }
            if (allReviews.isEmpty()) {
                Text(
                    text = "还没有已购用户评价，成为第一个评价的人。",
                    color = InkFaint,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
            } else {
                allReviews.forEachIndexed { index, review ->
                    if (index > 0) {
                        Spacer(Modifier.height(10.dp))
                        ThinDivider()
                        Spacer(Modifier.height(10.dp))
                    }
                    Row(verticalAlignment = Alignment.Top) {
                        InitialAvatar(
                            name = review.userName,
                            palette = if (review.userId == ME_ID) 0 else (review.userId.hashCode() and 0x7FFFFFFF) % 8,
                            size = 30.dp
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = review.userName + if (review.userId == ME_ID) "（我）" else "",
                                    color = Ink,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(Modifier.width(6.dp))
                                StarRatingDisplay(rating = review.rating.toDouble(), starSize = 13.dp)
                                Spacer(Modifier.weight(1f))
                                OriginBadge(isSeed = review.isSeed)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = review.content,
                                color = InkSoft,
                                fontSize = 12.5.sp,
                                lineHeight = 20.sp
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = "已购评价 · ${formatRelativeTime(review.createdAt)} · ${formatDateTime(review.createdAt)}",
                                color = InkFaint,
                                fontSize = 10.5.sp
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        NoticeCard(
            title = "内测交付说明",
            body = "交付凭证、提取码与交付内容均为本地测试文本，不包含真实文件、下载链接或网盘地址；真实交付需在接入真实支付与文件服务后实现。",
            icon = Icons.Rounded.Info,
            background = OrangeSoft.copy(alpha = 0.65f),
            foreground = OrangeDeep
        )
    }
}

/** 将「预览 01｜说明」这类格式拆成小标题与正文，没有分隔符时只返回正文。 */
private fun splitPreview(text: String): Pair<String?, String> {
    val separators = listOf("｜", "|", "：", ":")
    for (sep in separators) {
        val index = text.indexOf(sep)
        if (index in 1..14) {
            return text.substring(0, index).trim() to text.substring(index + sep.length).trim()
        }
    }
    return null to text
}

@Composable
private fun PanelBlock(
    title: String,
    subtitle: String? = null,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(CardWhite)
            .border(1.dp, Line, RoundedCornerShape(18.dp))
            .padding(14.dp)
    ) {
        Text(title, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(subtitle, color = InkFaint, fontSize = 11.sp, lineHeight = 16.sp)
        }
        Spacer(Modifier.height(10.dp))
        content()
    }
}

@Composable
private fun LockedDeliveryCard(resource: ResourceItem, balance: Int, onBuy: () -> Unit) {
    val enough = resource.price <= balance
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(CardWhite)
            .border(1.dp, if (resource.isFree) Green.copy(alpha = 0.25f) else Orange.copy(alpha = 0.3f), RoundedCornerShape(18.dp))
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SoftIconBadge(
                icon = Icons.Rounded.Lock,
                background = OrangeSoft,
                foreground = OrangeDark,
                size = 36.dp,
                iconSize = 19.dp
            )
            Spacer(Modifier.width(9.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (resource.isFree) "免费原创资源 · 领取后交付" else "交付内容已锁定 · 测试支付后交付",
                    color = Ink,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "当前可用 ${balance} 瓜子 · 支付后展示测试订单、交付凭证、交付内容并开放评价",
                    color = InkFaint,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
            }
        }
        Spacer(Modifier.height(11.dp))

        // 锁定态占位
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(13.dp))
                .background(Color(0xFFF8F6F2))
                .padding(horizontal = 12.dp, vertical = 11.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = InkGhost, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(6.dp))
                Text("交付内容 / 测试提取码（已锁定）", color = InkSoft, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "••••••••  ••••••••  ••••••••\n完成${if (resource.isFree) "免费领取" else "测试支付"}后在此原样展示作者填写的交付说明与测试提取信息。",
                color = InkGhost,
                fontSize = 11.5.sp,
                lineHeight = 18.sp
            )
        }
        Spacer(Modifier.height(11.dp))

        if (!resource.isFree && !enough) {
            NoticeCard(
                title = "可用瓜子不足",
                body = "还差 ${resource.price - balance} 瓜子。可先到「我的 → 瓜子钱包」领取每日活跃奖励或使用测试充值（模拟支付，无真实扣款）。",
                icon = Icons.Rounded.Info,
                background = AmberSoft.copy(alpha = 0.75f),
                foreground = Amber
            )
            Spacer(Modifier.height(9.dp))
        }

        PrimaryActionButton(
            text = if (resource.isFree) "免费领取并交付" else "测试支付 ${resource.price} 瓜子并获取交付",
            onClick = onBuy,
            modifier = Modifier.fillMaxWidth(),
            height = 42.dp,
            container = if (resource.isFree) Green else Orange
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (resource.isFree) {
                "不扣除瓜子；领取后立即生成 0 瓜子测试订单、交付凭证与交付内容，并写入一条测试流水。"
            } else {
                "点击后先弹出确认框；确认仅模拟扣除测试瓜子，不调用真实支付 SDK，不产生真实扣款。"
            },
            color = InkGhost,
            fontSize = 10.5.sp,
            lineHeight = 15.sp
        )
    }
}

@Composable
private fun OwnedDeliveryCard(
    resource: ResourceItem,
    purchase: com.tablet.community.core.Purchase,
    replayed: Boolean
) {
    val clipboard = LocalClipboardManager.current
    var copied by remember(purchase.orderNo) { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(CardWhite)
            .border(1.dp, Green.copy(alpha = 0.3f), RoundedCornerShape(18.dp))
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SoftIconBadge(
                icon = Icons.Rounded.CheckCircle,
                background = GreenSoft,
                foreground = Green,
                size = 36.dp,
                iconSize = 20.dp
            )
            Spacer(Modifier.width(9.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("已交付", color = Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(6.dp))
                    TestBadge("测试交付凭证", background = GreenSoft, foreground = Green)
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (purchase.pricePaid == 0) "免费领取 · 支付 0 瓜子 · ${formatDateTime(purchase.purchasedAt)}"
                    else "测试支付 ${purchase.pricePaid} 瓜子 · ${formatDateTime(purchase.purchasedAt)}",
                    color = InkFaint,
                    fontSize = 11.sp
                )
            }
        }
        Spacer(Modifier.height(11.dp))

        // 订单与凭证
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(13.dp))
                .background(Color(0xFFF8F6F2))
                .padding(horizontal = 11.dp, vertical = 9.dp)
        ) {
            DeliveryMetaRow("测试订单号", purchase.orderNo)
            Spacer(Modifier.height(5.dp))
            DeliveryMetaRow("交付凭证", purchase.deliveryToken)
            Spacer(Modifier.height(5.dp))
            DeliveryMetaRow("支付方式", if (purchase.pricePaid == 0) "免费领取（0 瓜子）" else "测试瓜子 · 模拟支付（无真实扣款）")
        }
        Spacer(Modifier.height(9.dp))

        // 交付内容
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("交付内容", color = Ink, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(6.dp))
            TestBadge("仅已购可见", background = OrangeSoft, foreground = OrangeDeep)
            Spacer(Modifier.weight(1f))
            SecondaryActionButton(
                text = if (copied) "已复制" else "复制交付",
                onClick = {
                    val payload = buildString {
                        append("「${resource.title}」测试交付\n")
                        append("测试订单：${purchase.orderNo}\n")
                        append("交付凭证：${purchase.deliveryToken}\n")
                        append("交付说明：${resource.deliveryNote}\n")
                        append("交付内容：\n${resource.deliveryContent}")
                    }
                    clipboard.setText(AnnotatedString(payload))
                    copied = true
                },
                icon = Icons.Rounded.ContentCopy,
                height = 30.dp,
                contentColor = InkSoft
            )
        }
        Spacer(Modifier.height(7.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(13.dp))
                .background(GreenSoft.copy(alpha = 0.55f))
                .border(1.dp, Green.copy(alpha = 0.16f), RoundedCornerShape(13.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Text(
                text = resource.deliveryNote.ifBlank { "完整交付内容 + 使用说明（测试占位交付）" },
                color = Green,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 17.sp
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = resource.deliveryContent.ifBlank { "（作者未填写交付内容）" },
                color = Ink,
                fontSize = 12.5.sp,
                lineHeight = 21.sp
            )
        }
        Spacer(Modifier.height(7.dp))
        Text(
            text = if (replayed) "交付内容保存在本机订单中，重启应用后仍可在此查看并复制；以上为测试文本，不含真实文件。" else "以上为测试文本，不含真实文件。",
            color = InkGhost,
            fontSize = 10.5.sp,
            lineHeight = 15.sp
        )
    }
}

@Composable
private fun DeliveryMetaRow(label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = InkFaint, fontSize = 11.sp, modifier = Modifier.width(70.dp))
        Text(
            text = value,
            color = Ink,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun AuthorDeliveryCard(resource: ResourceItem) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(CardWhite)
            .border(1.dp, Blue.copy(alpha = 0.25f), RoundedCornerShape(18.dp))
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SoftIconBadge(
                icon = Icons.Rounded.CheckCircle,
                background = BlueSoft,
                foreground = Blue,
                size = 36.dp,
                iconSize = 20.dp
            )
            Spacer(Modifier.width(9.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("作者视角 · 无需支付", color = Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(6.dp))
                    TestBadge("我发布的原创资源", background = BlueSoft, foreground = Blue)
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "已售/已领 ${resource.salesCount} 次 · 评分 ${if (resource.ratingCount == 0) "暂无评价" else "${formatRating(resource.ratingAverage)}（${resource.ratingCount}）"}",
                    color = InkFaint,
                    fontSize = 11.sp
                )
            }
        }
        Spacer(Modifier.height(11.dp))
        Text("对外展示的交付说明（已购用户支付后可见）", color = InkFaint, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(5.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(13.dp))
                .background(GreenSoft.copy(alpha = 0.55f))
                .border(1.dp, Green.copy(alpha = 0.16f), RoundedCornerShape(13.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Text(
                text = resource.deliveryNote.ifBlank { "完整交付内容 + 使用说明（测试占位交付）" },
                color = Green,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 17.sp
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = resource.deliveryContent.ifBlank { "（未填写交付内容）" },
                color = Ink,
                fontSize = 12.5.sp,
                lineHeight = 21.sp
            )
        }
        Spacer(Modifier.height(7.dp))
        Text(
            text = "作者本人不能购买或评价自己的资源；其他用户测试支付 / 免费领取后会自动获得 TEST 订单与交付凭证。",
            color = InkGhost,
            fontSize = 10.5.sp,
            lineHeight = 15.sp
        )
    }
}

@Composable
private fun ReviewForm(
    resourceId: String,
    onSubmit: (Int, String) -> com.tablet.community.core.EngineResult
) {
    var rating by remember(resourceId) { mutableIntStateOf(0) }
    var content by remember(resourceId) { mutableStateOf("") }
    val ratingLabels = listOf("", "很不满意", "不太满意", "一般", "比较满意", "非常满意")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(OrangeSoft.copy(alpha = 0.48f))
            .border(1.dp, Orange.copy(alpha = 0.2f), RoundedCornerShape(14.dp))
            .padding(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("写下你的已购评价", color = Ink, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(6.dp))
            TestBadge("已购可评", background = GreenSoft, foreground = Green)
        }
        Spacer(Modifier.height(9.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            for (index in 1..5) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { rating = index }
                        .padding(3.dp)
                ) {
                    Icon(
                        imageVector = if (index <= rating) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = "评 $index 星",
                        tint = if (index <= rating) Color(0xFFF5A623) else InkGhost,
                        modifier = Modifier.size(27.dp)
                    )
                }
            }
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (rating == 0) "点星评分（1-5 星）" else "$rating 星 · ${ratingLabels[rating]}",
                color = if (rating == 0) InkFaint else OrangeDark,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(Modifier.height(8.dp))
        PanelTextField(
            value = content,
            onValueChange = { content = it },
            hint = "说说资源的使用体验（2-500 字，本机测试）…",
            singleLine = false,
            minLines = 3,
            maxChars = 500,
            counter = true
        )
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (rating == 0) "请先选择 1-5 星" else if (content.trim().length < 2) "评价内容至少 2 个字" else "提交后计入资源评分，且不可重复评价",
                color = InkGhost,
                fontSize = 10.5.sp,
                lineHeight = 15.sp,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            PrimaryActionButton(
                text = "提交评价",
                onClick = {
                    val result = onSubmit(rating, content)
                    if (result.ok) {
                        content = ""
                        rating = 0
                    }
                },
                enabled = rating in 1..5 && content.trim().length >= 2,
                icon = Icons.Rounded.Send,
                height = 36.dp
            )
        }
    }
}

// ===========================================================================
// 吃瓜悬赏详情：冻结 → 投稿 → 采纳 / 退回 → 撤回退回
// ===========================================================================

@Composable
fun BountyDetailPanel(vm: CommunityViewModel, bountyId: String) {
    // 悬赏功能暂未开放：即使从消息里点到悬赏，也只提示暂未开放
    PanelScaffold(title = "吃瓜悬赏", onClose = vm::closeDetail) {
        EmptyState(
            icon = Icons.Rounded.Lock,
            title = "悬赏暂未开放",
            body = "该功能暂时不开放。"
        )
    }
}

/** 原悬赏详情流程（暂时保留代码，不开放入口）。 */
@Suppress("unused")
@Composable
private fun BountyDetailPanelLegacy(vm: CommunityViewModel, bountyId: String) {
    val state = vm.state
    val bounty = state.bounty(bountyId)
    if (bounty == null) {
        PanelScaffold(title = "吃瓜悬赏", onClose = vm::closeDetail) {
            EmptyState(
                icon = Icons.Rounded.Info,
                title = "这个悬赏不存在",
                body = "可能已被清除，回到吃瓜频道选择其他悬赏。"
            )
        }
        return
    }

    val isPublisher = bounty.publisherId == ME_ID
    val publisher = state.user(bounty.publisherId)
    val myLatestSubmission = bounty.submissions.lastOrNull { it.authorId == ME_ID }
    val adoptedSubmission = bounty.adoptedSubmissionId?.let { id -> bounty.submissions.firstOrNull { it.id == id } }

    var confirmAdoptId by remember(bounty.id) { mutableStateOf<String?>(null) }
    var confirmReturnId by remember(bounty.id) { mutableStateOf<String?>(null) }
    var confirmWithdraw by remember(bounty.id) { mutableStateOf(false) }

    confirmAdoptId?.let { submissionId ->
        val submission = bounty.submissions.firstOrNull { it.id == submissionId }
        if (submission != null) {
            ConfirmDialog(
                title = "采纳这份投稿并结算？",
                body = "将采纳 ${submission.authorName} 的投稿，悬赏状态变为「已采纳结算」。\n\n" +
                    "资金变化：冻结的 ${bounty.reward} 瓜子从冻结中扣除并结算给投稿人（内测模拟）；你的可用余额不变（仍为 ${state.wallet.balance}），冻结变为 ${(state.wallet.frozen - bounty.reward).coerceAtLeast(0)}。\n\n" +
                    "该悬赏的其他待处理投稿会自动变为「未采纳」。此操作不可撤销。",
                confirmText = "确认采纳并结算",
                confirmColor = Green,
                onConfirm = {
                    confirmAdoptId = null
                    vm.adoptSubmission(bounty.id, submissionId)
                },
                onDismiss = { confirmAdoptId = null }
            )
        } else {
            confirmAdoptId = null
        }
    }

    confirmReturnId?.let { submissionId ->
        val submission = bounty.submissions.firstOrNull { it.id == submissionId }
        if (submission != null) {
            ConfirmDialog(
                title = "退回这份投稿？",
                body = "将把 ${submission.authorName} 的这份投稿退回，状态变为「已退回可重投」。\n\n" +
                    "退回只修改投稿状态，不会动任何瓜子：悬赏仍保持征集，冻结的 ${bounty.reward} 瓜子继续托管；对方可修改内容后重新投稿。",
                confirmText = "确认退回",
                confirmColor = Amber,
                onConfirm = {
                    confirmReturnId = null
                    vm.returnSubmission(bounty.id, submissionId)
                },
                onDismiss = { confirmReturnId = null }
            )
        } else {
            confirmReturnId = null
        }
    }

    if (confirmWithdraw) {
        ConfirmDialog(
            title = "撤回悬赏并退回冻结瓜子？",
            body = "撤回后悬赏立即结束，不可再投稿或采纳。\n\n" +
                "资金变化：冻结的 ${bounty.reward} 瓜子全额退回可用余额（可用 ${state.wallet.balance} → ${state.wallet.balance + bounty.reward}，冻结 ${state.wallet.frozen} → ${(state.wallet.frozen - bounty.reward).coerceAtLeast(0)}），并写入一条「悬赏退回」测试流水。\n\n" +
                "仍处于待处理的投稿会变为「未采纳」。此操作不可撤销。",
            confirmText = "确认撤回并退回",
            confirmColor = Red,
            onConfirm = {
                confirmWithdraw = false
                vm.withdrawBounty(bounty.id)
            },
            onDismiss = { confirmWithdraw = false }
        )
    }

    PanelScaffold(
        title = "吃瓜悬赏",
        onClose = vm::closeDetail
    ) {
        // 状态行
        Row(verticalAlignment = Alignment.CenterVertically) {
            val statusColor = when (bounty.status) {
                BountyStatus.OPEN -> Orange
                BountyStatus.ADOPTED -> Green
                BountyStatus.WITHDRAWN -> InkFaint
            }
            TestBadge(bounty.status.label, background = statusColor.copy(alpha = 0.13f), foreground = statusColor)
            Spacer(Modifier.width(6.dp))
            AppTag("瓜子悬赏 · 不支持现金", background = AmberSoft, foreground = Amber)
            Spacer(Modifier.weight(1f))
            OriginBadge(isSeed = bounty.isSeed)
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = bounty.title,
            color = Ink,
            fontSize = 20.sp,
            lineHeight = 28.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(10.dp))

        // 发布者
        Row(verticalAlignment = Alignment.CenterVertically) {
            InitialAvatar(name = bounty.publisherName, palette = publisher?.palette ?: 0, size = 34.dp)
            Spacer(Modifier.width(9.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(bounty.publisherName, color = Ink, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.width(6.dp))
                    if (isPublisher) {
                        TestBadge("我发布的悬赏", background = OrangeSoft, foreground = OrangeDeep)
                    } else {
                        TestBadge(publisher?.badge ?: "机友", background = CreamDeep, foreground = InkSoft)
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "发布于 ${formatDateTime(bounty.createdAt)} · 吃瓜情报局 · 悬赏 ${bounty.reward} 瓜子",
                    color = InkFaint,
                    fontSize = 10.5.sp
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        // 赏金 / 冻结状态卡
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(
                    when (bounty.status) {
                        BountyStatus.OPEN -> OrangeSoft.copy(alpha = 0.85f)
                        BountyStatus.ADOPTED -> GreenSoft.copy(alpha = 0.85f)
                        BountyStatus.WITHDRAWN -> Color(0xFFF1EDE6)
                    }
                )
                .padding(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("悬赏瓜子", color = InkSoft, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text("${bounty.reward}", color = Ink, fontSize = 30.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(5.dp))
                        Text("瓜子", color = InkSoft, fontSize = 12.sp, modifier = Modifier.padding(bottom = 5.dp))
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    when (bounty.status) {
                        BountyStatus.OPEN -> {
                            TestBadge("冻结托管中", background = Orange, foreground = Color.White)
                            Spacer(Modifier.height(5.dp))
                            Text("当前钱包冻结 ${state.wallet.frozen} 瓜子", color = OrangeDeep, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(2.dp))
                            Text("采纳前不可挪用，撤回可全额退回", color = InkSoft, fontSize = 10.5.sp)
                        }
                        BountyStatus.ADOPTED -> {
                            TestBadge("已采纳并结算", background = Green, foreground = Color.White)
                            Spacer(Modifier.height(5.dp))
                            Text("冻结已扣除 ${bounty.reward} 瓜子（模拟结算）", color = Green, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(2.dp))
                            Text("当前钱包冻结 ${state.wallet.frozen} 瓜子", color = InkSoft, fontSize = 10.5.sp)
                        }
                        BountyStatus.WITHDRAWN -> {
                            TestBadge("已撤回并退回", background = InkSoft, foreground = Color.White)
                            Spacer(Modifier.height(5.dp))
                            Text("冻结的 ${bounty.reward} 瓜子已全额退回", color = InkSoft, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(2.dp))
                            Text("退回时间 ${formatDateTime(bounty.withdrawnAt ?: bounty.createdAt)}", color = InkFaint, fontSize = 10.5.sp)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        // 悬赏说明
        PanelBlock(title = "悬赏说明") {
            Text(
                text = bounty.description,
                color = Ink.copy(alpha = 0.9f),
                fontSize = 13.sp,
                lineHeight = 22.sp
            )
        }
        Spacer(Modifier.height(12.dp))

        // 操作区（按身份与状态）
        when {
            bounty.status == BountyStatus.OPEN && isPublisher -> {
                NoticeCard(
                    title = "你是发布者 · 等待投稿处理",
                    body = "当前已冻结 ${bounty.reward} 瓜子。采纳投稿：冻结减少 ${bounty.reward}、可用余额不变，结算给投稿人（模拟）；退回投稿：只改状态、不动资金；撤回悬赏：全额退回余额并解冻。",
                    icon = Icons.Rounded.Whatshot,
                    background = OrangeSoft.copy(alpha = 0.75f),
                    foreground = OrangeDeep
                )
                Spacer(Modifier.height(9.dp))
                SecondaryActionButton(
                    text = "撤回悬赏并退回 ${bounty.reward} 瓜子",
                    onClick = { confirmWithdraw = true },
                    icon = Icons.Rounded.Undo,
                    modifier = Modifier.fillMaxWidth(),
                    height = 38.dp,
                    contentColor = Red,
                    borderColor = Red.copy(alpha = 0.35f),
                    container = RedSoft.copy(alpha = 0.5f)
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "撤回后悬赏不再可投稿或采纳，待处理投稿变为未采纳；冻结瓜子退回可用余额。",
                    color = InkGhost,
                    fontSize = 10.5.sp,
                    lineHeight = 15.sp
                )
                Spacer(Modifier.height(12.dp))
            }

            bounty.status == BountyStatus.OPEN && !isPublisher -> {
                if (myLatestSubmission?.status == SubmissionStatus.SUBMITTED) {
                    NoticeCard(
                        title = "你已投稿，等待发布者处理",
                        body = "发布者可以采纳并结算，或退回让你修改后重新投稿；退回不会影响悬赏冻结，也不会影响你的瓜子。",
                        icon = Icons.Rounded.CheckCircle,
                        background = GreenSoft.copy(alpha = 0.75f),
                        foreground = Green
                    )
                    Spacer(Modifier.height(12.dp))
                } else {
                    BountySubmitForm(vm = vm, bounty = bounty, returned = myLatestSubmission)
                    Spacer(Modifier.height(12.dp))
                }
            }

            bounty.status == BountyStatus.ADOPTED -> {
                NoticeCard(
                    title = if (isPublisher) "已采纳并完成结算" else "悬赏已结束 · 已采纳结算",
                    body = buildString {
                        append("采纳投稿：${adoptedSubmission?.authorName ?: "投稿人"}；")
                        append("冻结的 ${bounty.reward} 瓜子已结算给投稿人（内测模拟），余额不变、冻结减少。")
                        if (isPublisher) append(" 你的可用余额保持 ${state.wallet.balance} 瓜子。")
                    },
                    icon = Icons.Rounded.CheckCircle,
                    background = GreenSoft.copy(alpha = 0.75f),
                    foreground = Green
                )
                Spacer(Modifier.height(12.dp))
            }

            bounty.status == BountyStatus.WITHDRAWN -> {
                NoticeCard(
                    title = "悬赏已撤回，冻结瓜子已退回",
                    body = "撤回悬赏后，冻结的 ${bounty.reward} 瓜子已全额退回发布者可用余额，待处理投稿自动变为未采纳；撤回不可撤销。",
                    icon = Icons.Rounded.Undo,
                    background = Color(0xFFF1EDE6),
                    foreground = InkSoft
                )
                Spacer(Modifier.height(12.dp))
            }
        }

        // 投稿列表
        PanelBlock(
            title = "投稿 · ${bounty.submissions.size}",
            subtitle = when {
                bounty.status == BountyStatus.OPEN && isPublisher -> "待处理的投稿可采纳或退回；退回只改状态，不影响冻结瓜子"
                bounty.status == BountyStatus.OPEN -> "投稿需填写内容（≥10 字）与来源/证据说明（≥2 字）；同一时间只能有一份待处理投稿"
                else -> "悬赏结束后投稿状态已确定，不再变化"
            }
        ) {
            if (bounty.submissions.isEmpty()) {
                Text(
                    text = if (isPublisher) "还没有机友投稿，等待大家提交线索；可随时撤回悬赏退回冻结瓜子。"
                    else "还没有投稿，点击上方表单提交第一份线索。",
                    color = InkFaint,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
            } else {
                // 待处理在前，其次按更新时间倒序，便于发布者处理。
                val ordered = bounty.submissions.sortedWith(
                    compareBy<BountySubmission> { if (it.status == SubmissionStatus.SUBMITTED) 0 else 1 }
                        .thenByDescending { it.updatedAt }
                )
                ordered.forEachIndexed { index, submission ->
                    if (index > 0) {
                        Spacer(Modifier.height(10.dp))
                        ThinDivider()
                        Spacer(Modifier.height(10.dp))
                    }
                    SubmissionCard(
                        submission = submission,
                        isMine = submission.authorId == ME_ID,
                        canHandle = isPublisher && bounty.status == BountyStatus.OPEN && submission.status == SubmissionStatus.SUBMITTED,
                        onAdopt = { confirmAdoptId = submission.id },
                        onReturn = { confirmReturnId = submission.id }
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        NoticeCard(
            title = "吃瓜悬赏规则",
            body = "仅限瓜子悬赏，不支持现金、提现或真实转账；所有冻结、结算与退回均为本地测试账本流水。采纳后其他待处理投稿自动变为未采纳；被退回的投稿可修改后重投。",
            icon = Icons.Rounded.Info,
            background = OrangeSoft.copy(alpha = 0.62f),
            foreground = OrangeDeep
        )
    }
}

@Composable
private fun BountySubmitForm(
    vm: CommunityViewModel,
    bounty: Bounty,
    returned: BountySubmission?
) {
    val wasReturned = returned?.status == SubmissionStatus.RETURNED
    var content by remember(bounty.id) { mutableStateOf(if (wasReturned) returned?.content ?: "" else "") }
    var evidence by remember(bounty.id) { mutableStateOf(if (wasReturned) returned?.evidence ?: "" else "") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(CardWhite)
            .border(1.dp, Orange.copy(alpha = 0.3f), RoundedCornerShape(18.dp))
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SoftIconBadge(
                icon = Icons.Rounded.Send,
                background = OrangeSoft,
                foreground = OrangeDark,
                size = 34.dp,
                iconSize = 18.dp
            )
            Spacer(Modifier.width(9.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (wasReturned) "修改并重新投稿" else "我要投稿", color = Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(6.dp))
                    TestBadge("被采纳可得 ${bounty.reward} 瓜子", background = AmberSoft, foreground = Amber)
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (wasReturned) "你上一份投稿已被退回，修改内容后可重新投稿；采纳前悬赏瓜子保持冻结。" else "投稿不扣瓜子；发布者采纳后，冻结的 ${bounty.reward} 瓜子结算给投稿人（模拟）。",
                    color = InkFaint,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
            }
        }
        if (wasReturned) {
            Spacer(Modifier.height(9.dp))
            NoticeCard(
                title = "上次投稿被退回",
                body = "已为你填入上次的内容，可补充证据或调整表述后重新提交。",
                icon = Icons.Rounded.Undo,
                background = AmberSoft.copy(alpha = 0.7f),
                foreground = Amber
            )
        }
        Spacer(Modifier.height(11.dp))
        PanelTextField(
            label = "投稿内容（10-1000 字）",
            value = content,
            onValueChange = { content = it },
            hint = "写下你掌握的信息、核实结果或线索说明…",
            singleLine = false,
            minLines = 4,
            maxChars = 1000,
            counter = true
        )
        Spacer(Modifier.height(10.dp))
        PanelTextField(
            label = "来源 / 证据说明（2-300 字）",
            value = evidence,
            onValueChange = { evidence = it },
            hint = "例如：公开报道标题、官方公告日期或可核对的出处说明（内测仅文本）",
            singleLine = false,
            minLines = 2,
            maxChars = 300,
            counter = true
        )
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = when {
                    content.trim().length < 10 -> "投稿内容至少 10 个字"
                    evidence.trim().length < 2 -> "请补充来源或证据说明"
                    else -> "提交后生成一条投稿与消息通知，可等待发布者处理"
                },
                color = InkGhost,
                fontSize = 10.5.sp,
                lineHeight = 15.sp,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            PrimaryActionButton(
                text = if (wasReturned) "重新投稿" else "提交投稿",
                onClick = { vm.submitBounty(bounty.id, content, evidence) },
                enabled = content.trim().length >= 10 && evidence.trim().length >= 2,
                icon = Icons.Rounded.Send,
                height = 38.dp
            )
        }
    }
}

@Composable
private fun SubmissionCard(
    submission: BountySubmission,
    isMine: Boolean,
    canHandle: Boolean,
    onAdopt: () -> Unit,
    onReturn: () -> Unit
) {
    val (bg, fg) = when (submission.status) {
        SubmissionStatus.SUBMITTED -> OrangeSoft to OrangeDeep
        SubmissionStatus.ADOPTED -> GreenSoft to Green
        SubmissionStatus.RETURNED -> AmberSoft to Amber
        SubmissionStatus.NOT_SELECTED -> Color(0xFFF1EDE6) to InkSoft
    }
    val authorPalette = if (submission.authorId == ME_ID) 0 else (submission.authorId.hashCode() and 0x7FFFFFFF) % 8

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (submission.status == SubmissionStatus.SUBMITTED) Color(0xFFFFFBF6) else Color(0xFFF8F6F2))
            .border(
                1.dp,
                if (submission.status == SubmissionStatus.SUBMITTED) Orange.copy(alpha = 0.24f) else Color.Transparent,
                RoundedCornerShape(14.dp)
            )
            .padding(11.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            InitialAvatar(name = submission.authorName, palette = authorPalette, size = 28.dp)
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = submission.authorName + if (isMine) "（我）" else "",
                        color = Ink,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.width(5.dp))
                    OriginBadge(isSeed = submission.isSeed)
                }
                Spacer(Modifier.height(1.dp))
                Text(
                    text = "提交 ${formatDateTime(submission.createdAt)}" +
                        if (submission.updatedAt != submission.createdAt) " · 更新 ${formatDateTime(submission.updatedAt)}" else "",
                    color = InkFaint,
                    fontSize = 10.sp
                )
            }
            Spacer(Modifier.width(6.dp))
            TestBadge(submission.status.label, background = bg, foreground = fg)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = submission.content,
            color = Ink.copy(alpha = 0.9f),
            fontSize = 12.5.sp,
            lineHeight = 20.sp
        )
        Spacer(Modifier.height(7.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFFF1EDE6))
                .padding(horizontal = 9.dp, vertical = 7.dp)
        ) {
            Text("来源 / 证据说明", color = InkFaint, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(2.dp))
            Text(submission.evidence, color = InkSoft, fontSize = 11.5.sp, lineHeight = 18.sp)
        }
        if (canHandle) {
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "待处理投稿",
                    color = OrangeDeep,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                SecondaryActionButton(
                    text = "退回投稿",
                    onClick = onReturn,
                    icon = Icons.Rounded.Undo,
                    height = 34.dp,
                    contentColor = Amber,
                    borderColor = Amber.copy(alpha = 0.35f),
                    container = CardWhite
                )
                PrimaryActionButton(
                    text = "采纳并结算",
                    onClick = onAdopt,
                    icon = Icons.Rounded.CheckCircle,
                    height = 34.dp,
                    container = Green
                )
            }
        }
    }
}
