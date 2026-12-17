package com.tablet.community.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tablet.community.CommunityViewModel
import com.tablet.community.core.MIN_BOUNTY_REWARD
import com.tablet.community.core.PostKind
import com.tablet.community.core.PublishDraft
import com.tablet.community.core.RESOURCE_CATEGORIES

@Composable
private fun kindIcon(kind: PostKind): ImageVector = when (kind) {
    PostKind.IMAGE_TEXT -> Icons.Rounded.Image
    PostKind.QUESTION -> Icons.Rounded.HelpOutline
    PostKind.BOUNTY -> Icons.Rounded.Whatshot
    PostKind.RESOURCE -> Icons.Rounded.Storefront
}

@Composable
private fun kindHint(kind: PostKind): String = when (kind) {
    PostKind.IMAGE_TEXT -> "图文可附一段测试视频；配图由 Compose 本地绘制为测试占位。发布到未加入的社群时会自动加入。"
    PostKind.QUESTION -> "提问帖不带视频；发布后进入推荐、关注与搜索，机友可以在右侧详情评论互动。"
    PostKind.BOUNTY -> "悬赏固定发布到「吃瓜情报局」并立即冻结瓜子。采纳投稿后结算；可退回投稿；撤回悬赏则全额退回冻结瓜子。仅限瓜子，不支持现金。"
    PostKind.RESOURCE -> "原创资源先公开预览要点；用户测试支付或免费领取后得到交付凭证与交付内容，并可完成已购评价。"
}

@Composable
private fun kindSubtitle(kind: PostKind): String = when (kind) {
    PostKind.IMAGE_TEXT -> "可带视频"
    PostKind.QUESTION -> "求助答疑"
    PostKind.BOUNTY -> "冻结瓜子"
    PostKind.RESOURCE -> "原创资源"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PublishScreen(vm: CommunityViewModel) {
    val draft = vm.publishDraft
    val state = vm.state

    // 标签输入保留原始文本，避免输入空格时被立即拆分导致无法输入第二个标签。
    var tagsInput by rememberSaveable { mutableStateOf(draft.tags.joinToString(" ")) }
    val parsedTags = remember(tagsInput) {
        tagsInput.split(Regex("[\\s,，、#]+")).map { it.trim() }.filter { it.isNotEmpty() }
    }
    val selectedCommunity = state.community(
        if (draft.kind == PostKind.BOUNTY) "c_gossip" else draft.communityId
    )

    fun submit() {
        val prepared = vm.publishDraft.copy(tags = parsedTags)
        vm.updateDraft(prepared)
        vm.publish()
    }

    Box(modifier = Modifier.fillMaxSize().background(Cream)) {
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .widthIn(max = 760.dp)
                .verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 100.dp)
        ) {
            // 页头
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("发布", color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(8.dp))
                TestBadge("统一发布 · 仅四种类型")
                Spacer(Modifier.weight(1f))
                TestBadge("写入本地测试数据", background = GreenSoft, foreground = Green)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "选择类型 → 填写内容 → 发布后自动回流到对应频道并打开右侧详情。",
                color = InkFaint,
                fontSize = 12.sp,
                lineHeight = 18.sp
            )
            Spacer(Modifier.height(13.dp))

            // 类型选择：仅 图文 / 提问 / 悬赏 / 资源
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PostKind.entries.forEach { kind ->
                    val selected = draft.kind == kind
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (selected) Ink else CardWhite)
                            .border(
                                1.dp,
                                if (selected) Ink else Line,
                                RoundedCornerShape(16.dp)
                            )
                            .clickable { vm.changePublishKind(kind) }
                            .padding(horizontal = 4.dp, vertical = 11.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = kindIcon(kind),
                            contentDescription = null,
                            tint = if (selected) OrangeLight else InkSoft,
                            modifier = Modifier.size(21.dp)
                        )
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = kind.label,
                            color = if (selected) Color.White else Ink,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(1.dp))
                        Text(
                            text = kindSubtitle(kind),
                            color = if (selected) Color.White.copy(alpha = 0.62f) else InkFaint,
                            fontSize = 10.sp,
                            maxLines = 1
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            NoticeCard(
                title = "「${draft.kind.label}」发布说明",
                body = kindHint(draft.kind),
                icon = Icons.Rounded.Info,
                background = OrangeSoft.copy(alpha = 0.72f),
                foreground = OrangeDeep
            )
            Spacer(Modifier.height(12.dp))

            // 社群选择（悬赏固定为吃瓜情报局）
            FormCard(title = "发布到社群", subtitle = if (draft.kind == PostKind.BOUNTY) "吃瓜悬赏专属社群" else "可发布到任意内测社群") {
                if (draft.kind == PostKind.BOUNTY) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SoftIconBadge(
                            icon = Icons.Rounded.Whatshot,
                            background = Orange,
                            foreground = Color.White,
                            size = 38.dp,
                            iconSize = 20.dp
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("吃瓜情报局", color = Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(6.dp))
                                TestBadge("悬赏固定社群", background = OrangeSoft, foreground = OrangeDeep)
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "只聊公开信息，悬赏有据可查 · 单独冻结与结算",
                                color = InkFaint,
                                fontSize = 11.sp,
                                lineHeight = 15.sp
                            )
                        }
                    }
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        state.communities.forEach { community ->
                            FilterChipPill(
                                text = community.name,
                                selected = draft.communityId == community.id,
                                onClick = { vm.updateDraft(draft.copy(communityId = community.id)) }
                            )
                        }
                    }
                }
                if (selectedCommunity != null) {
                    val joined = state.isJoined(selectedCommunity.id)
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(13.dp))
                            .background(Color(0xFFF8F6F2))
                            .padding(horizontal = 11.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        InitialAvatar(
                            name = selectedCommunity.name,
                            palette = selectedCommunity.palette,
                            size = 28.dp
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selectedCommunity.slogan,
                                color = Ink,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                            Text(
                                text = "${selectedCommunity.memberCount} 成员（测试计数）· ${selectedCommunity.tags.joinToString(" / ")}",
                                color = InkFaint,
                                fontSize = 10.5.sp,
                                maxLines = 1
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        if (joined) {
                            TestBadge("已加入", GreenSoft, Green)
                        } else {
                            TestBadge("发布后自动加入", OrangeSoft, OrangeDeep)
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))

            // 基本信息
            FormCard(title = "基本信息", subtitle = "标题与正文会写入本地持久化数据，并标注「本机测试」") {
                AppTextField(
                    label = "标题",
                    value = draft.title,
                    onValueChange = { vm.updateDraft(draft.copy(title = it)) },
                    hint = when (draft.kind) {
                        PostKind.IMAGE_TEXT -> "例如：我的平板横屏桌面分享（内测）"
                        PostKind.QUESTION -> "例如：分屏记笔记时手写延迟怎么降低？"
                        PostKind.BOUNTY -> "例如：求核实某型号平板新品发布时间"
                        PostKind.RESOURCE -> "例如：平板横屏周计划模板（内测原创）"
                    },
                    maxChars = 60,
                    showCounter = true,
                    supporting = "4-60 个字"
                )
                Spacer(Modifier.height(12.dp))
                AppTextField(
                    label = when (draft.kind) {
                        PostKind.RESOURCE -> "资源介绍"
                        PostKind.BOUNTY -> "悬赏说明"
                        else -> "正文"
                    },
                    value = draft.content,
                    onValueChange = { vm.updateDraft(draft.copy(content = it)) },
                    hint = when (draft.kind) {
                        PostKind.RESOURCE -> "说明资源包含什么、适合谁使用、更新了什么…"
                        PostKind.BOUNTY -> "说清楚要核实或征集什么、对投稿的要求与判断标准…"
                        else -> "分享你的经验、问题细节或测试过程…"
                    },
                    singleLine = false,
                    minLines = 5,
                    maxChars = 3000,
                    supporting = "至少 10 个字，最多 3000 个字"
                )
                Spacer(Modifier.height(12.dp))
                AppTextField(
                    label = "标签（可选，用空格分隔，最多 4 个）",
                    value = tagsInput,
                    onValueChange = { tagsInput = it.take(60) },
                    hint = "例如：横屏效率 内测 桌面布局",
                    maxChars = 60,
                    supporting = "已输入 ${parsedTags.size}/4 个标签" + if (parsedTags.size > 4) "，超出时发布会失败" else ""
                )
            }
            Spacer(Modifier.height(12.dp))

            // 封面选择（图文与资源）
            if (draft.kind == PostKind.IMAGE_TEXT || draft.kind == PostKind.RESOURCE) {
                FormCard(
                    title = if (draft.kind == PostKind.RESOURCE) "资源封面（测试占位）" else "测试配图（本地绘制占位）",
                    subtitle = "从 8 套渐变配色中选择一套，不读取相册，也不上传任何图片"
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("选择配色", color = InkSoft, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(7.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                (0..7).forEach { palette ->
                                    val selected = draft.coverPalette == palette
                                    Box(
                                        modifier = Modifier
                                            .size(width = 34.dp, height = 26.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                androidx.compose.ui.graphics.Brush.linearGradient(
                                                    coverPalette(palette).take(2)
                                                )
                                            )
                                            .border(
                                                if (selected) 2.5.dp else 1.dp,
                                                if (selected) Ink else Color.White.copy(alpha = 0.75f),
                                                RoundedCornerShape(8.dp)
                                            )
                                            .clickable { vm.updateDraft(draft.copy(coverPalette = palette)) }
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "当前配色 #${draft.coverPalette + 1} · 仅用于界面占位展示",
                                color = InkFaint,
                                fontSize = 10.5.sp,
                                lineHeight = 15.sp
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        CoverArt(
                            palette = draft.coverPalette,
                            label = if (draft.kind == PostKind.RESOURCE) "资源封面预览" else "本机测试配图预览",
                            modifier = Modifier.width(158.dp),
                            height = 96.dp,
                            cornerRadius = 14.dp,
                            watermark = "封面预览"
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            // 图文：可选测试视频
            if (draft.kind == PostKind.IMAGE_TEXT) {
                FormCard(title = "测试视频（可选）", subtitle = "只有「图文」可以带视频；视频为测试占位，不含真实媒体文件") {
                    val videoEnabled = draft.videoTitle.isNotBlank()
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (videoEnabled) "已启用测试视频" else "不附带视频",
                                color = Ink,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = if (videoEnabled) "发布后会出现在顶部「视频」频道与详情页。" else "开启后可设置视频标题与时长，并预览播放占位。",
                                color = InkFaint,
                                fontSize = 11.sp,
                                lineHeight = 16.sp
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Switch(
                            checked = videoEnabled,
                            onCheckedChange = { checked ->
                                if (checked) {
                                    vm.updateDraft(draft.copy(videoTitle = "内测视频：我的图文实测短片", videoDuration = "02:18"))
                                } else {
                                    vm.updateDraft(draft.copy(videoTitle = "", videoDuration = "02:18"))
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = Orange,
                                uncheckedThumbColor = Color.White,
                                uncheckedTrackColor = Color(0xFFD8D1C6),
                                uncheckedBorderColor = Color.Transparent
                            )
                        )
                    }
                    if (videoEnabled) {
                        Spacer(Modifier.height(12.dp))
                        AppTextField(
                            label = "测试视频标题",
                            value = draft.videoTitle,
                            onValueChange = { vm.updateDraft(draft.copy(videoTitle = it)) },
                            hint = "给这段测试视频起个标题",
                            maxChars = 40,
                            supporting = "仅作为占位标题，不读取或上传本地视频"
                        )
                        Spacer(Modifier.height(10.dp))
                        Text("测试时长", color = InkSoft, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf("00:42", "01:36", "02:18", "03:05").forEach { duration ->
                                FilterChipPill(
                                    text = duration,
                                    selected = draft.videoDuration == duration,
                                    onClick = { vm.updateDraft(draft.copy(videoDuration = duration)) }
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        VideoHero(
                            video = com.tablet.community.core.VideoAttachment(
                                title = draft.videoTitle.ifBlank { "测试视频" },
                                duration = draft.videoDuration,
                                testClipId = "draft-preview",
                                isTestPlaceholder = true
                            ),
                            palette = draft.coverPalette,
                            height = 152.dp
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "点按上方封面可查看占位提示。",
                            color = InkGhost,
                            fontSize = 10.5.sp
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            // 悬赏：冻结瓜子
            if (draft.kind == PostKind.BOUNTY) {
                val rewardValid = draft.bountyReward >= MIN_BOUNTY_REWARD
                val enough = draft.bountyReward <= state.wallet.balance
                FormCard(title = "悬赏冻结", subtitle = "发布即从可用瓜子中冻结，结算前不可挪作他用") {
                    AppTextField(
                        label = "悬赏瓜子（发布时冻结）",
                        value = if (draft.bountyReward == 0) "" else draft.bountyReward.toString(),
                        onValueChange = { raw ->
                            val digits = raw.filter { it.isDigit() }.take(6)
                            vm.updateDraft(draft.copy(bountyReward = digits.toIntOrNull() ?: 0))
                        },
                        hint = "最低 $MIN_BOUNTY_REWARD",
                        keyboardType = KeyboardType.Number,
                        maxChars = 6
                    )
                    Spacer(Modifier.height(8.dp))
                    FastAmountChips(
                        amounts = listOf(20, 30, 50, 100),
                        selectedAmount = draft.bountyReward,
                        onSelect = { vm.updateDraft(draft.copy(bountyReward = it)) }
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(13.dp))
                            .background(Color(0xFFF8F6F2))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("当前可用 ${state.wallet.balance} 瓜子", color = InkSoft, fontSize = 11.5.sp)
                            Spacer(Modifier.height(2.dp))
                            Text("当前冻结 ${state.wallet.frozen} 瓜子", color = InkFaint, fontSize = 10.5.sp)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("发布后可用 ${state.wallet.balance - draft.bountyReward} 瓜子", color = OrangeDark, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(2.dp))
                            Text("冻结变为 ${state.wallet.frozen + draft.bountyReward} 瓜子", color = InkFaint, fontSize = 10.5.sp)
                        }
                    }
                    if (!rewardValid) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "悬赏瓜子不能少于 $MIN_BOUNTY_REWARD。",
                            color = Red,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    } else if (!enough) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "可用瓜子不足，还差 ${draft.bountyReward - state.wallet.balance} 瓜子。可先到「我的」领取每日活跃奖励或测试充值。",
                            color = Red,
                            fontSize = 11.5.sp,
                            lineHeight = 17.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            // 资源：价格、分类、预览、交付
            if (draft.kind == PostKind.RESOURCE) {
                FormCard(title = "原创资源设置", subtitle = "预览对所有人开放；交付内容仅已购用户与作者可见") {
                    AppTextField(
                        label = "资源价格（瓜子，0 为免费）",
                        value = if (draft.resourcePrice == 0) "" else draft.resourcePrice.toString(),
                        onValueChange = { raw ->
                            val digits = raw.filter { it.isDigit() }.take(3)
                            vm.updateDraft(draft.copy(resourcePrice = digits.toIntOrNull() ?: 0))
                        },
                        hint = "0 为免费领取，最高 999 瓜子",
                        keyboardType = KeyboardType.Number,
                        maxChars = 3,
                        supporting = if (draft.resourcePrice == 0) "当前为免费资源：用户点击「免费领取」后交付并可评价。" else "当前为付费测试资源：用户需测试支付 ${draft.resourcePrice} 瓜子后交付。"
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                        listOf(0, 9, 19, 39, 59).forEach { price ->
                            FilterChipPill(
                                text = if (price == 0) "免费" else "$price 瓜子",
                                selected = draft.resourcePrice == price,
                                onClick = { vm.updateDraft(draft.copy(resourcePrice = price)) }
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("资源分类", color = Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        RESOURCE_CATEGORIES.forEach { category ->
                            FilterChipPill(
                                text = category,
                                selected = draft.resourceCategory == category,
                                onClick = { vm.updateDraft(draft.copy(resourceCategory = category)) }
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    AppTextField(
                        label = "一句话摘要（可选）",
                        value = draft.resourceSummary,
                        onValueChange = { vm.updateDraft(draft.copy(resourceSummary = it)) },
                        hint = "用于资源卡片列表展示；留空时自动取资源介绍前 60 字",
                        maxChars = 120,
                        showCounter = true
                    )
                    Spacer(Modifier.height(12.dp))
                    AppTextField(
                        label = "预览要点（每行一条，所有人可见）",
                        value = draft.resourcePreview,
                        onValueChange = { vm.updateDraft(draft.copy(resourcePreview = it)) },
                        hint = "预览 01｜包含哪些内容、解决什么问题\n预览 02｜适合的使用场景或亮点\n交付清单｜购买后可获得的交付内容说明",
                        singleLine = false,
                        minLines = 4,
                        maxChars = 600,
                        supporting = "至少 10 个字；按行展示，最多展示前 6 条"
                    )
                    Spacer(Modifier.height(12.dp))
                    AppTextField(
                        label = "交付内容 / 测试提取码（仅已购用户与作者可见）",
                        value = draft.resourceDelivery,
                        onValueChange = { vm.updateDraft(draft.copy(resourceDelivery = it)) },
                        hint = "例如：交付包名称 + 测试提取码 + 使用说明。\n内测为测试凭证交付，请勿填写真实网盘链接或敏感信息。",
                        singleLine = false,
                        minLines = 3,
                        maxChars = 600,
                        supporting = "至少 4 个字；测试支付或免费领取后原样展示给已购用户"
                    )
                }
                Spacer(Modifier.height(12.dp))
            }

            // 提交区
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(CardWhite)
                    .border(1.dp, Line, RoundedCornerShape(20.dp))
                    .padding(15.dp)
            ) {
                val bountyBlocked = draft.kind == PostKind.BOUNTY &&
                    (draft.bountyReward < MIN_BOUNTY_REWARD || draft.bountyReward > state.wallet.balance)
                val buttonText = when (draft.kind) {
                    PostKind.IMAGE_TEXT -> if (draft.videoTitle.isNotBlank()) "发布带测试视频的图文" else "发布图文"
                    PostKind.QUESTION -> "发布提问"
                    PostKind.BOUNTY -> "发布悬赏并冻结 ${draft.bountyReward} 瓜子"
                    PostKind.RESOURCE -> if (draft.resourcePrice == 0) "发布免费原创资源" else "发布原创资源（${draft.resourcePrice} 瓜子）"
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "发布后立即生效并写入本机",
                            color = Ink,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "不需要网络；内容带「本机测试」标识，重启应用后保留。",
                            color = InkFaint,
                            fontSize = 11.sp,
                            lineHeight = 16.sp
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    SecondaryActionButton(
                        text = "重置表单",
                        onClick = {
                            tagsInput = ""
                            vm.startCompose(draft.kind)
                        },
                        height = 42.dp
                    )
                    Spacer(Modifier.width(8.dp))
                    PrimaryActionButton(
                        text = buttonText,
                        onClick = { submit() },
                        enabled = !bountyBlocked,
                        height = 44.dp
                    )
                }
            }
        }
    }
}

@Composable
private fun FormCard(
    title: String,
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(CardWhite)
            .border(1.dp, Line, RoundedCornerShape(20.dp))
            .padding(15.dp)
    ) {
        Text(text = title, color = Ink, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(text = subtitle, color = InkFaint, fontSize = 11.sp, lineHeight = 16.sp)
        }
        Spacer(Modifier.height(12.dp))
        content()
    }
}

@Composable
private fun FastAmountChips(
    amounts: List<Int>,
    selectedAmount: Int,
    onSelect: (Int) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("快捷金额", color = InkSoft, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.width(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            amounts.forEach { amount ->
                FilterChipPill(
                    text = "$amount 瓜子",
                    selected = selectedAmount == amount,
                    onClick = { onSelect(amount) }
                )
            }
        }
    }
}

@Composable
private fun AppTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    hint: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxChars: Int = 200,
    showCounter: Boolean = false,
    supporting: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()

    Column(modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = label, color = Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            if (showCounter) {
                Text(
                    text = "${value.length}/$maxChars",
                    color = if (value.length > maxChars) Red else InkGhost,
                    fontSize = 10.5.sp
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        BasicTextField(
            value = value,
            onValueChange = { if (it.length <= maxChars) onValueChange(it) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = singleLine,
            minLines = if (singleLine) 1 else minLines,
            maxLines = if (singleLine) 1 else 10,
            textStyle = TextStyle(fontSize = 13.sp, lineHeight = 21.sp, color = Ink),
            cursorBrush = SolidColor(Orange),
            interactionSource = interactionSource,
            keyboardOptions = KeyboardOptions(
                keyboardType = keyboardType,
                imeAction = if (singleLine) ImeAction.Next else ImeAction.Default
            ),
            decorationBox = { inner ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFFCFBF8))
                        .border(
                            1.dp,
                            if (focused) Orange else Line,
                            RoundedCornerShape(14.dp)
                        )
                        .padding(horizontal = 13.dp, vertical = if (singleLine) 11.dp else 12.dp)
                ) {
                    if (value.isEmpty()) {
                        Text(
                            text = hint,
                            color = InkGhost,
                            fontSize = 12.5.sp,
                            lineHeight = 20.sp,
                            maxLines = if (singleLine) 1 else 3
                        )
                    }
                    inner()
                }
            }
        )
        if (!supporting.isNullOrBlank()) {
            Spacer(Modifier.height(5.dp))
            Text(
                text = supporting,
                color = if (supporting.startsWith("超出")) Red else InkFaint,
                fontSize = 10.5.sp,
                lineHeight = 15.sp
            )
        }
    }
}
