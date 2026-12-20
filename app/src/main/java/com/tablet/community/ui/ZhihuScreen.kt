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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Headset
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SentimentDissatisfied
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tablet.community.CommunityViewModel
import com.tablet.community.core.Post
import com.tablet.community.core.PostKind

private val ZhihuBlue = Color(0xFF1772F6)
private val ZhihuText = Color(0xFF1A1A1A)
private val ZhihuBody = Color(0xFF222222)
private val ZhihuGray = Color(0xFF8590A6)
private val ZhihuMuted = Color(0xFF9AA3B2)
private val ZhihuDivider = Color(0xFFF1F2F3)
private val ZhihuLine = Color(0xFFE3E5E8)
private val ZhihuSoftBlue = Color(0xFFEBF3FF)
private val ZhihuFollowBg = Color(0xFFFFEBEE)
private val ZhihuFollowRed = Color(0xFFF04438)

private fun zhihuShortDate(timestamp: Long): String {
    if (timestamp <= 0L) return "12-20"
    return java.text.SimpleDateFormat("MM-dd", java.util.Locale.CHINA)
        .format(java.util.Date(timestamp))
}

/** 去掉种子提问标题里的「提问：」「询问：」前缀，贴近知乎的问题标题。 */
internal fun zhihuQuestionTitle(title: String): String =
    title.removePrefix("提问：").removePrefix("询问：").trim()

/** 从提问帖的评论里选一条作为「回答」，优先选点赞最高且内容最长的那条。 */
internal fun zhihuBestAnswer(post: Post): Pair<String, String> {
    val best = post.comments.maxWithOrNull(
        compareBy<com.tablet.community.core.Comment> { it.content.length.coerceAtMost(80) }
            .thenBy { it.likes }
    )
    return if (best != null) {
        best.authorName to best.content.trim()
    } else {
        post.authorName to post.content.trim()
    }
}

/** 回答正文：把评论拆成多段，模拟知乎长回答的段落排版。 */
internal fun zhihuAnswerParagraphs(post: Post): List<String> {
    val comments = post.comments.sortedByDescending { it.likes }
    val paragraphs = mutableListOf<String>()
    comments.forEach { c ->
        c.content.split("\n").map { it.trim() }.filter { it.isNotEmpty() }.forEach { paragraphs.add(it) }
    }
    if (paragraphs.isEmpty()) {
        post.content.split("\n").map { it.trim() }.filter { it.isNotEmpty() }.forEach { paragraphs.add(it) }
    }
    return paragraphs.ifEmpty { listOf(post.content.trim()) }
}

/** 为内测种子提问配的示范长回答，让知乎信息流和详情页有完整、可读的问答内容。 */
private val zhihuDemoAnswers: Map<String, Pair<String, List<String>>> = mapOf(
    "p_extra_c_code_7" to ("阿照不加糖" to listOf(
        "先说结论：每天写两小时、两三天充一次电，属于正常范围，不用太担心。",
        "主动式手写笔的耗电大头不是写字本身，而是笔尖压感采样和与屏幕的持续握手。只要笔处于配对状态，即使没有落笔，它也会以很低的频率发送心跳包；落笔之后采样率拉高，电量自然掉得更快。",
        "可以按三步排查：第一，看笔记应用是否开了低延迟或笔迹预测模式，这类模式会提高采样频率；第二，用完把笔吸附回平板或放进笔槽，避免长时间悬空待机；第三，检查是否开启了按压调出菜单、悬停预览等常驻功能。",
        "如果某天突然从两三天变成半天就没电，更可能是固件或电池老化，可以先更新固件、重置配对，再观察一两个充电周期。"
    )),
    "p_extra_c_gossip_7" to ("林檎同学" to listOf(
        "看文档累不累，主要取决于三件事：字号、行距和每行字数。字号太小会逼着眼睛凑近，行距太密会让视线换行时找不到下一行。",
        "我自己的设置是：正文 16–18pt，行距 1.5 倍左右，页边距留到屏幕宽度的 8%–10%。这样一屏大概 35–45 个汉字一行，换行时眼睛不需要大幅度回扫。",
        "另外两个容易被忽略的点：一是亮度不要比环境光高太多，夜间开暖色模式；二是每 20 分钟把视线移到远处 20 秒，比单纯调字号更管用。",
        "如果用的是平板，建议开启护眼或纸质模式后再微调字号，因为底色变暖以后，同样的字重看起来会略小半号。"
    )),
    "p_extra_c_efficiency_7" to ("可可写代码" to listOf(
        "预算三百以内，我的建议是先明确你是不是长时间打字。如果每天要写两三千字，优先考虑手感；如果只是偶尔回消息、记提纲，第三方便携键盘更划算。",
        "原装键盘的优势是磁吸即连、触控板完整、系统级快捷键适配好，缺点是贵、重，坏了只能整体更换。第三方蓝牙键盘选择多，但要注意三件事：键程最好在 1 毫米以上、连接方式支持蓝牙 5.0 以上、能同时记忆两台设备。",
        "三百这个价位，可以看看口碑较好的第三方矮轴键盘，再单独配一个折叠支架；如果遇到原装键盘打折到接近预算，直接上原装，长期使用的完成度更高。"
    )),
    "p_extra_c_photo_7" to ("林檎同学" to listOf(
        "如果你写字多，选可调节角度的；如果主要看视频，固定角度就够。",
        "写字时手腕需要一个稳定、略倾斜的支撑面，理想角度在 30°–45° 之间；看视频则更接近 60°–75°。固定支架只能覆盖其中一种场景，可调节支架能兼顾，但要重点看阻尼。",
        "挑可调节支架时，优先选铝合金双轴、阻尼偏紧的款式，用久了不容易点头；底座要有防滑垫，平板横放时不晃。廉价塑料齿槽结构刚开始很稳，用一两个月就容易松动。"
    )),
    "p_extra_c_pad_7" to ("阿照不加糖" to listOf(
        "多设备同步最怕的不是慢，而是冲突覆盖。所以选方案时先看它有没有版本历史，再看它是否支持离线修改。",
        "如果三台设备都在同一生态里，优先用系统自带云同步，延迟最低、冲突处理也最省心；如果跨品牌，建议选支持标准协议或导出为通用格式的笔记应用，并开启自动备份。",
        "我的做法是双层保险：主力笔记应用负责实时同步，每周再导出一份 PDF 或 Markdown 到网盘归档。这样即使某次同步出错，也能从归档里找回内容。"
    )),
    "p_1006" to ("林檎同学" to listOf(
        "三百以内基本买不到全新原装，除非遇到清仓或二手。这个预算我更推荐第三方键盘，但要把钱花在键程和连接稳定性上。",
        "长时间写论文，最影响体验的是键程和配列。键程太短会像敲桌面，时间一长手指累；配列太挤则容易误触。建议去店里实际打一段两百字，重点感受退格、回车和空格的位置。",
        "另外注意重量和供电方式：磁吸一体款更稳但偏重，蓝牙分体款更轻便，记得选支持 Type-C 充电、单次续航 20 小时以上的型号。"
    )),
    "p_1003" to ("可可写代码" to listOf(
        "先按顺序排查软件，再看硬件。第一步确认笔记应用确实开启了低延迟手写模式，有些应用升级后会把开关重置；第二步关掉后台省电限制，并把笔记应用加入电池优化白名单。",
        "第三步检查分屏方式。分屏后 GPU 要同时渲染两个应用，如果另一边是视频或高刷动画，手写采样就会被挤占。可以试试把视频端切到小窗或降低清晰度，延迟通常会明显下降。",
        "硬件方面，类纸膜主要提升阻尼感，对降低延迟帮助不大，甚至会因为增加视差让人觉得更慢。刷新率设置保持系统默认的高刷即可，不必强行锁帧。",
        "如果以上都试过还是慢半拍，可以记录延迟出现的具体场景，带上笔记应用版本号反馈给开发者，问题往往出在分屏下的触控事件分发。"
    ))
)

/** 返回：答主昵称 + 回答段落列表。 */
internal fun zhihuAnswerOf(post: Post): Pair<String, List<String>> {
    zhihuDemoAnswers[post.id]?.let { return it }
    val (author, _) = zhihuBestAnswer(post)
    return author to zhihuAnswerParagraphs(post)
}

@Composable
private fun TriangleIcon(up: Boolean, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            if (up) {
                moveTo(w / 2f, h * 0.08f)
                lineTo(w * 0.94f, h * 0.92f)
                lineTo(w * 0.06f, h * 0.92f)
            } else {
                moveTo(w / 2f, h * 0.92f)
                lineTo(w * 0.94f, h * 0.08f)
                lineTo(w * 0.06f, h * 0.08f)
            }
            close()
        }
        drawPath(path, color = color)
    }
}

/**
 * 发现 · 知乎：仿知乎「推荐」信息流的单列列表。
 * 每条包含：大号问题标题、答主头像 + 昵称、回答摘要、底部赞同 / 收藏 / 评论 / 关闭。
 */
@Composable
fun ZhihuFeedList(
    vm: CommunityViewModel,
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val posts = remember(vm.state.posts) {
        vm.state.posts
            .filter { it.kind == PostKind.QUESTION }
            .sortedWith(compareByDescending<Post> { it.hotScore }.thenByDescending { it.createdAt })
    }
    if (posts.isEmpty()) {
        EmptyState(
            icon = Icons.Rounded.Search,
            title = "还没有问答",
            body = "发布第一个提问帖，和大家一起讨论。"
        )
        return
    }
    LazyColumn(
        modifier = modifier.fillMaxSize().background(Color.White),
        contentPadding = PaddingValues(bottom = 18.dp)
    ) {
        items(posts, key = { it.id }) { post ->
            ZhihuFeedCard(post = post, onClick = { onOpen(post.id) })
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(0.6.dp)
                    .background(ZhihuDivider)
            )
        }
    }
}

@Composable
internal fun ZhihuFeedCard(post: Post, onClick: () -> Unit) {
    val title = zhihuQuestionTitle(post.title)
    val (answerAuthor, answerParagraphs) = zhihuAnswerOf(post)
    val authorPalette = ((answerAuthor.hashCode() and 0x7FFFFFFF) % 8)
    val excerpt = answerParagraphs.first().replace("\n", " ").trim()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp)
    ) {
        Text(
            text = title,
            color = ZhihuText,
            fontSize = 18.sp,
            lineHeight = 26.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(7.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            InitialAvatar(name = answerAuthor, palette = authorPalette, size = 20.dp)
            Spacer(Modifier.width(6.dp))
            Text(
                text = answerAuthor,
                color = ZhihuGray,
                fontSize = 12.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = excerpt,
            color = ZhihuBody,
            fontSize = 15.sp,
            lineHeight = 23.sp,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(10.dp))
        val viewRaw = post.likes * 150 + 520
        val viewText = if (viewRaw >= 10000) {
            String.format(java.util.Locale.CHINA, "%.1f万", viewRaw / 10000f)
        } else {
            viewRaw.toString()
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.material3.Icon(
                imageVector = Icons.Rounded.FavoriteBorder,
                contentDescription = "点赞",
                tint = ZhihuMuted,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = post.likes.toString(),
                color = ZhihuGray,
                fontSize = 13.sp
            )
            Spacer(Modifier.width(22.dp))
            androidx.compose.material3.Icon(
                imageVector = Icons.Rounded.ChatBubbleOutline,
                contentDescription = "回复",
                tint = ZhihuMuted,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = post.comments.size.toString(),
                color = ZhihuGray,
                fontSize = 13.sp
            )
            Spacer(Modifier.width(22.dp))
            androidx.compose.material3.Icon(
                imageVector = Icons.Rounded.StarBorder,
                contentDescription = "收藏",
                tint = ZhihuMuted,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = post.favorites.coerceAtLeast(post.comments.size).toString(),
                color = ZhihuGray,
                fontSize = 13.sp
            )
            Spacer(Modifier.width(22.dp))
            androidx.compose.material3.Icon(
                imageVector = Icons.Rounded.Headset,
                contentDescription = "观看",
                tint = ZhihuMuted,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = viewText,
                color = ZhihuGray,
                fontSize = 13.sp
            )
        }
    }
}

/** 知乎问题详情页：问题标题 + 答主 + 长回答 + 底部操作栏。 */
@Composable
fun ZhihuDetailPage(
    vm: CommunityViewModel,
    postId: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val post = vm.state.post(postId)
    if (post == null) {
        onClose()
        return
    }
    val title = zhihuQuestionTitle(post.title)
    val (answerAuthor, paragraphs) = zhihuAnswerOf(post)
    val authorPalette = ((answerAuthor.hashCode() and 0x7FFFFFFF) % 8)
    val answerCount = post.comments.size.coerceAtLeast(1)
    val followCount = post.likes * 3 + 12
    val readRaw = post.likes * 150 + 520
    val readText = if (readRaw >= 10000) {
        String.format(java.util.Locale.CHINA, "%.1f万人", readRaw / 10000f)
    } else {
        "$readRaw 人"
    }
    val listened = post.likes * 2 + 6
    val community = vm.state.community(post.communityId)
    val authorBio = when (answerAuthor) {
        "林檎同学" -> "数码配件长期使用者，专注平板与手写场景"
        "可可写代码" -> "效率工具控，喜欢把复杂问题拆成步骤"
        "阿照不加糖" -> "手写笔记五年，踩过的坑都写在这里"
        else -> "认真回答每一个问题，分享真实使用体验"
    }
    val scroll = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        // 顶部栏：返回 / 邀请回答 / 写回答 / 搜索
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            androidx.compose.material3.IconButton(onClick = onClose) {
                androidx.compose.material3.Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "返回",
                    tint = ZhihuText,
                    modifier = Modifier
                        .size(36.dp)
                        .rotate(180f)
                )
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = "写回答",
                color = ZhihuBlue,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.width(12.dp))
            androidx.compose.material3.Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "搜索",
                tint = ZhihuText,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(6.dp))
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scroll)
                    .padding(horizontal = 16.dp)
            ) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = title,
                    color = ZhihuText,
                    fontSize = 21.sp,
                    lineHeight = 29.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "$answerCount 个回答 · $followCount 个关注 · ${readText}阅读  ›",
                    color = ZhihuGray,
                    fontSize = 12.5.sp
                )
                Spacer(Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(ZhihuLine)
                )
                Spacer(Modifier.height(14.dp))

                // 答主栏：头像 + 昵称/签名 + 关注 + 分享
                Row(verticalAlignment = Alignment.CenterVertically) {
                    InitialAvatar(name = answerAuthor, palette = authorPalette, size = 38.dp)
                    Spacer(Modifier.width(9.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = answerAuthor,
                            color = ZhihuText,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = authorBio,
                            color = ZhihuGray,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color.White)
                            .border(1.dp, ZhihuFollowRed, RoundedCornerShape(999.dp))
                            .padding(horizontal = 13.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "+ 关注",
                            color = ZhihuFollowRed,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    androidx.compose.material3.Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = "分享",
                        tint = ZhihuGray,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${post.likes} 人赞同了该回答  ›",
                        color = ZhihuGray,
                        fontSize = 12.5.sp,
                        modifier = Modifier.weight(1f)
                    )
                    androidx.compose.material3.Icon(
                        imageVector = Icons.Rounded.Headset,
                        contentDescription = null,
                        tint = ZhihuBlue,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "$listened 人看过",
                        color = ZhihuBlue,
                        fontSize = 12.5.sp
                    )
                }
                Spacer(Modifier.height(14.dp))

                // 回答正文：一段一段排，行距宽松，贴近知乎阅读体验
                paragraphs.forEach { paragraph ->
                    Text(
                        text = paragraph,
                        color = ZhihuBody,
                        fontSize = 16.sp,
                        lineHeight = 28.sp
                    )
                    Spacer(Modifier.height(16.dp))
                }
                // 短分隔线 + 结尾一句 + 发布时间/属地
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(vertical = 4.dp)
                        .width(110.dp)
                        .height(1.dp)
                        .background(Color(0xFFE7E7E7))
                )
                Spacer(Modifier.height(20.dp))
                Text(
                    text = "以上是答主的个人经验，欢迎在评论区补充你的看法。",
                    color = ZhihuBody,
                    fontSize = 16.sp,
                    lineHeight = 28.sp
                )
                Spacer(Modifier.height(18.dp))
                Text(
                    text = "${formatDateTime(post.createdAt)} · 山东",
                    color = ZhihuMuted,
                    fontSize = 12.5.sp
                )
                Spacer(Modifier.height(16.dp))

                // 相关社区：直接复用社区主页的推荐卡片，点击整卡跳转到该社区主页
                if (community != null) {
                    Text(
                        text = "相关社区",
                        color = ZhihuGray,
                        fontSize = 12.5.sp
                    )
                    Spacer(Modifier.height(8.dp))
                    CommunityRecCard(
                        community = community,
                        stats = communityStatsText(vm.state, community),
                        selected = false,
                        onClick = {
                            onClose()
                            vm.openCommunityChannel(post.communityId)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        trailingLabel = "进入社区"
                    )
                    Spacer(Modifier.height(6.dp))
                }

                // 评论区
                Text(
                    text = "评论 ${post.comments.size}",
                    color = ZhihuText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    InitialAvatar(name = "我", palette = 2, size = 26.dp)
                    Spacer(Modifier.width(8.dp))
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0xFFF3F4F6))
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "写评论",
                            color = ZhihuMuted,
                            fontSize = 13.5.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Text("☺", color = ZhihuGray, fontSize = 16.sp)
                        Spacer(Modifier.width(10.dp))
                        Text("@", color = ZhihuGray, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    }
                }
                Spacer(Modifier.height(14.dp))
                post.comments.forEachIndexed { index, comment ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        InitialAvatar(
                            name = comment.authorName,
                            palette = ((comment.authorName.hashCode() and 0x7FFFFFFF) % 8),
                            size = 32.dp
                        )
                        Spacer(Modifier.width(9.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = comment.authorName,
                                color = ZhihuGray,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = comment.content,
                                color = ZhihuBody,
                                fontSize = 15.sp,
                                lineHeight = 23.sp
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "${zhihuShortDate(comment.createdAt)} · 山东",
                                    color = ZhihuMuted,
                                    fontSize = 12.sp
                                )
                                if (index == 0) {
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "热评",
                                        color = Color(0xFFFF8A00),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "回复",
                                    color = ZhihuGray,
                                    fontSize = 12.sp
                                )
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            androidx.compose.material3.Icon(
                                imageVector = Icons.Rounded.FavoriteBorder,
                                contentDescription = null,
                                tint = ZhihuMuted,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = (comment.likes + 12).toString(),
                                color = ZhihuGray,
                                fontSize = 12.5.sp
                            )
                            Spacer(Modifier.width(10.dp))
                            androidx.compose.material3.Icon(
                                imageVector = Icons.Rounded.SentimentDissatisfied,
                                contentDescription = "不喜欢",
                                tint = ZhihuMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                // 查看全部评论
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "查看全部评论  ›",
                        color = ZhihuGray,
                        fontSize = 13.5.sp
                    )
                }
                Spacer(Modifier.height(16.dp))

                // 分隔带 + 第二个回答（仿知乎同一问题下的多个回答）
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .background(Color(0xFFF6F7F8))
                )
                Spacer(Modifier.height(14.dp))
                val secondAuthor = post.comments.firstOrNull()?.authorName ?: "路过的答主"
                val secondPalette = ((secondAuthor.hashCode() and 0x7FFFFFFF) % 8)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    InitialAvatar(name = secondAuthor, palette = secondPalette, size = 34.dp)
                    Spacer(Modifier.width(9.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = secondAuthor,
                            color = ZhihuText,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "也来分享一点自己的经验",
                            color = ZhihuGray,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color.White)
                            .border(1.dp, ZhihuFollowRed, RoundedCornerShape(999.dp))
                            .padding(horizontal = 13.dp, vertical = 6.dp)
                    ) {
                        Text("+ 关注", color = ZhihuFollowRed, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                    Spacer(Modifier.width(8.dp))
                    androidx.compose.material3.Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        tint = ZhihuGray,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${(post.likes * 2 + 15)} 人赞同了该回答  ›",
                        color = ZhihuGray,
                        fontSize = 12.5.sp,
                        modifier = Modifier.weight(1f)
                    )
                    androidx.compose.material3.Icon(
                        imageVector = Icons.Rounded.Headset,
                        contentDescription = null,
                        tint = ZhihuBlue,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${(post.likes / 2 + 3)} 人看过",
                        color = ZhihuBlue,
                        fontSize = 12.5.sp
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "补充一个不同角度：这个问题没有唯一标准答案，关键还是看自己的使用场景和预算。先想清楚最在意的一点，再对照上面的建议做取舍，基本就不会选错。",
                    color = ZhihuBody,
                    fontSize = 16.sp,
                    lineHeight = 28.sp
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "${zhihuShortDate(post.createdAt)} 15:32 · 浙江",
                    color = ZhihuMuted,
                    fontSize = 12.5.sp
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0xFFF3F4F6))
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text("欢迎参与讨论", color = ZhihuMuted, fontSize = 13.sp)
                    }
                    Spacer(Modifier.width(12.dp))
                    TriangleIcon(up = true, color = ZhihuGray, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text((post.likes * 2 + 15).toString(), color = ZhihuGray, fontSize = 12.5.sp)
                    Spacer(Modifier.width(14.dp))
                    TriangleIcon(up = false, color = ZhihuGray, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(14.dp))
                    androidx.compose.material3.Icon(
                        imageVector = Icons.Rounded.StarBorder,
                        contentDescription = null,
                        tint = ZhihuGray,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(Modifier.width(14.dp))
                    androidx.compose.material3.Icon(
                        imageVector = Icons.Rounded.ChatBubbleOutline,
                        contentDescription = null,
                        tint = ZhihuGray,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFF7F8FA))
                        .padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    InitialAvatar(
                        name = post.comments.firstOrNull()?.authorName ?: "网友",
                        palette = secondPalette,
                        size = 22.dp
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = post.comments.firstOrNull()?.content ?: "说得很有道理，学到了。",
                        color = ZhihuBody,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    androidx.compose.material3.Icon(
                        imageVector = Icons.Rounded.FavoriteBorder,
                        contentDescription = null,
                        tint = ZhihuMuted,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = (post.likes * 5 + 18).toString(),
                        color = ZhihuGray,
                        fontSize = 12.sp
                    )
                }
                Spacer(Modifier.height(18.dp))

                // 下一个问题预告
                val nextQuestion = vm.state.posts
                    .filter { it.kind == PostKind.QUESTION && it.id != post.id }
                    .sortedByDescending { it.hotScore }
                    .firstOrNull()
                if (nextQuestion != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .background(Color(0xFFF6F7F8))
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = zhihuQuestionTitle(nextQuestion.title),
                        color = ZhihuText,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 25.sp
                    )
                }
                Spacer(Modifier.height(24.dp))
            }
            // 右下角悬浮的「回到底部」圆钮
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 14.dp, bottom = 14.dp)
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(1.dp, Color(0xFFEDEDED), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.material3.Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = ZhihuGray,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // 底部操作栏
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.6.dp)
                .background(ZhihuDivider)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            InitialAvatar(name = answerAuthor, palette = authorPalette, size = 26.dp)
            Spacer(Modifier.width(7.dp))
            Text(
                text = answerAuthor,
                color = ZhihuText,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "+ 关注",
                color = ZhihuFollowRed,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.weight(1f))
            ZhihuActionIcon(Icons.Rounded.FavoriteBorder, post.likes.toString(), "赞同")
            Spacer(Modifier.width(12.dp))
            ZhihuActionIcon(Icons.Rounded.SentimentDissatisfied, null, "不喜欢")
            Spacer(Modifier.width(12.dp))
            ZhihuActionIcon(Icons.Rounded.StarBorder, (post.likes / 2 + 3).toString(), "收藏")
            Spacer(Modifier.width(12.dp))
            ZhihuActionIcon(Icons.Rounded.ChatBubbleOutline, post.comments.size.toString(), "评论")
            Spacer(Modifier.width(12.dp))
            androidx.compose.material3.Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = "更多",
                tint = ZhihuText,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun ZhihuActionIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    count: String?,
    contentDescription: String
) {
    Box(modifier = Modifier.size(32.dp)) {
        androidx.compose.material3.Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = ZhihuText,
            modifier = Modifier
                .size(26.dp)
                .align(Alignment.Center)
        )
        if (count != null) {
            Text(
                text = count,
                color = ZhihuGray,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 2.dp, y = (-2).dp)
            )
        }
    }
}