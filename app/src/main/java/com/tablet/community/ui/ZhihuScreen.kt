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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Headset
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SentimentDissatisfied
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import com.tablet.community.CommunityViewModel
import com.tablet.community.core.Comment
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

/** 知乎问题下的回答列表：只使用真实保存的回答或真实评论，没有内容时返回空列表。 */
internal fun zhihuAnswersOf(post: Post): List<com.tablet.community.core.Comment> {
    val saved = post.answers.orEmpty().filter { it.content.isNotBlank() }
    if (saved.isNotEmpty()) return saved
    if (post.comments.isNotEmpty()) {
        val best = post.comments.maxWithOrNull(
            compareBy<Comment> { it.content.length.coerceAtMost(80) }
                .thenBy { it.likes }
        ) ?: return emptyList()
        return listOf(
            Comment(
                id = "best_${post.id}",
                authorId = best.authorId,
                authorName = best.authorName,
                content = zhihuAnswerParagraphs(post).joinToString("\n"),
                createdAt = post.createdAt,
                likes = best.likes
            )
        )
    }
    return emptyList()
}

/** 返回：答主昵称 + 回答段落列表；没有真实回答时返回 null。 */
internal fun zhihuAnswerOf(post: Post): Pair<String, List<String>>? {
    val first = zhihuAnswersOf(post).firstOrNull() ?: return null
    return first.authorName to first.content.split("\n").map { it.trim() }.filter { it.isNotEmpty() }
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
internal data class ZhihuFeedItem(val post: Post, val answer: Comment?, val key: String)

internal fun expandZhihuFeed(posts: List<Post>): List<ZhihuFeedItem> = posts.flatMap { post ->
    val answers = post.answers.orEmpty()
    if (answers.isNotEmpty()) {
        answers.mapIndexed { index, answer ->
            ZhihuFeedItem(post = post, answer = answer, key = "${post.id}_ans_${answer.id}_$index")
        }
    } else {
        listOf(ZhihuFeedItem(post = post, answer = null, key = post.id))
    }
}

internal fun zhihuLastReplyAt(post: Post): Long {
    var latest = post.createdAt
    post.comments.maxOfOrNull { it.createdAt }?.let { if (it > latest) latest = it }
    post.answers?.maxOfOrNull { it.createdAt }?.let { if (it > latest) latest = it }
    post.answerComments?.values?.forEach { list ->
        list.maxOfOrNull { it.createdAt }?.let { if (it > latest) latest = it }
    }
    return latest
}

internal fun zhihuAnswerCommentsFor(post: Post, answerId: String): List<Comment> {
    val map = post.answerComments ?: return emptyList()
    val direct = map[answerId]
    if (!direct.isNullOrEmpty()) return direct
    val firstId = post.answers?.firstOrNull()?.id ?: return emptyList()
    return map[firstId].orEmpty()
}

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
    val feedItems = remember(posts) { expandZhihuFeed(posts) }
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
        items(feedItems, key = { it.key }) { entry ->
            ZhihuFeedCard(
                post = entry.post,
                answer = entry.answer,
                onClick = {
                    vm.zhihuAnswerAutoOpen = false
                    onOpen(entry.post.id)
                }
            )
        }
        item(key = "__zhihu_write_answer__") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(62.dp)
                        .clip(RoundedCornerShape(31.dp))
                        .background(Color(0xFF1772F6))
                        .clickable {
                            val targetId = feedItems.firstOrNull()?.post?.id ?: posts.firstOrNull()?.id
                            if (targetId != null) {
                                vm.zhihuAnswerAutoOpen = false
                                vm.zhihuWriteAnswerPostId = targetId
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "写回答",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
internal fun ZhihuFeedCard(post: Post, answer: Comment? = null, onClick: () -> Unit) {
    val title = zhihuQuestionTitle(post.title)
    val displayAnswer = answer ?: zhihuAnswersOf(post).firstOrNull()
    val answerAuthor = displayAnswer?.authorName?.takeIf { it.isNotBlank() }.orEmpty()
    val excerpt = displayAnswer?.content?.trim().orEmpty()
    val hasAnswer = displayAnswer != null && excerpt.isNotBlank()
    val authorPalette = ((answerAuthor.hashCode() and 0x7FFFFFFF) % 8)
    val commentCount = if (displayAnswer != null) zhihuAnswerCommentsFor(post, displayAnswer.id).size else post.comments.size
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .background(Color.White)
            .padding(horizontal = 16.dp, vertical = 13.dp)
    ) {
        // 仿知乎信息流：无边框，标题 → 答主头像网名 → 回答摘要 → 赞同/收藏/评论
        Text(
            text = title,
            color = ZhihuText,
            fontSize = 17.sp,
            lineHeight = 25.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(6.dp))
        if (hasAnswer) {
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
        } else {
            Text(
                text = "还没有回答",
                color = ZhihuMuted,
                fontSize = 14.5.sp,
                lineHeight = 22.sp
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "△",
                color = ZhihuGray,
                fontSize = 17.sp,
                lineHeight = 18.sp
            )
            Spacer(Modifier.width(3.dp))
            Text(
                text = formatCount(post.likes),
                color = ZhihuGray,
                fontSize = 13.sp,
                maxLines = 1,
                softWrap = false
            )
            Spacer(Modifier.width(16.dp))
            androidx.compose.material3.Icon(
                imageVector = Icons.Rounded.StarBorder,
                contentDescription = "收藏",
                tint = ZhihuGray,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = formatCount(post.favorites),
                color = ZhihuGray,
                fontSize = 13.sp,
                maxLines = 1,
                softWrap = false
            )
            Spacer(Modifier.width(16.dp))
            androidx.compose.material3.Icon(
                imageVector = Icons.Rounded.ChatBubbleOutline,
                contentDescription = "评论",
                tint = ZhihuGray,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = formatCount(commentCount),
                color = ZhihuGray,
                fontSize = 13.sp,
                maxLines = 1,
                softWrap = false
            )
            Spacer(Modifier.weight(1f))
            val lastReply = zhihuLastReplyAt(post)
            if (lastReply > 0L) {
                Text(
                    text = "最后回复 ${formatRelativeTime(lastReply)}",
                    color = ZhihuGray,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    softWrap = false
                )
                Spacer(Modifier.width(10.dp))
            }
        }
        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Color(0xFFE6E8EB))
        )
    }
}

/** 知乎问题详情页：问题标题 + 答主 + 长回答 + 底部操作栏。 */
@Composable
fun ZhihuDetailPage(
    vm: CommunityViewModel,
    postId: String,
    onClose: () -> Unit,
    startWithAnswerEditor: Boolean = false,
    onOpenWriteAnswer: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val post = vm.state.post(postId)
    if (post == null) {
        onClose()
        return
    }
    val title = zhihuQuestionTitle(post.title)
    val answers = zhihuAnswersOf(post)
    val answerAuthor = answers.firstOrNull()?.authorName.orEmpty()
    val authorPalette = ((answerAuthor.hashCode() and 0x7FFFFFFF) % 8)
    val answerCount = answers.size
    val hasAnswer = answers.isNotEmpty()
    val readRaw = post.views
    val readText = if (readRaw >= 10000) {
        String.format(java.util.Locale.CHINA, "%.1f万人", readRaw / 10000f)
    } else {
        "$readRaw 人"
    }
    val community = vm.state.community(post.communityId)
    val scroll = rememberScrollState()
    var detailExpanded by remember(post.id) { mutableStateOf(false) }
    var answerInput by remember(post.id) { mutableStateOf("") }
    var answerEditorOpen by remember(post.id) { mutableStateOf(startWithAnswerEditor) }
    var answerError by remember(post.id) { mutableStateOf<String?>(null) }
    var commentSheetAnswerId by remember(post.id) { mutableStateOf<String?>(null) }
    var sheetComposerOpen by remember(post.id) { mutableStateOf(false) }
    var sheetInput by remember(post.id) { mutableStateOf("") }
    var sheetSort by remember(post.id) { mutableStateOf("default") }
    var sheetSortMenuOpen by remember(post.id) { mutableStateOf(false) }
    val answerFocus = remember { FocusRequester() }
    val sheetFocus = remember { FocusRequester() }
    val answerKeyboard = LocalSoftwareKeyboardController.current
    val imeHeight = WindowInsets.ime.getBottom(LocalDensity.current)

    fun closeCommentSheet() {
        commentSheetAnswerId = null
        sheetComposerOpen = false
        sheetInput = ""
        sheetSortMenuOpen = false
        answerKeyboard?.hide()
    }

    LaunchedEffect(sheetComposerOpen, commentSheetAnswerId) {
        if (commentSheetAnswerId != null && sheetComposerOpen) {
            delay(80)
            runCatching { sheetFocus.requestFocus() }
            answerKeyboard?.show()
        }
    }

    fun submitAnswer() {
        val content = answerInput.trim()
        if (content.length < 2) {
            answerError = "回答至少写 2 个字"
            return
        }
        val result = vm.addComment(post.id, content)
        if (result.ok) {
            answerInput = ""
            answerError = null
            answerEditorOpen = false
            answerKeyboard?.hide()
        } else {
            answerError = result.message.ifBlank { "发布失败，请重试" }
        }
    }

    LaunchedEffect(answerEditorOpen) {
        if (answerEditorOpen) {
            delay(80)
            runCatching { answerFocus.requestFocus() }
            answerKeyboard?.show()
        }
    }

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
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable {
                        answerError = null
                        onOpenWriteAnswer()
                    }
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            )
            Spacer(Modifier.width(4.dp))
            androidx.compose.material3.Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "搜索",
                tint = ZhihuText,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(6.dp))
        }

        // 问题标题 + 回答/关注/阅读 + 展开问题：固定在顶部，滚动回答时始终可见
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "$answerCount 个回答 · ${formatCount(post.likes)} 个赞同 · ${readText}阅读  ›",
                    color = ZhihuGray,
                    fontSize = 12.5.sp
                )
                Spacer(Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(ZhihuSoftBlue)
                        .clickable { detailExpanded = !detailExpanded }
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (detailExpanded) "收起问题" else "展开问题",
                        color = ZhihuBlue,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(ZhihuLine)
            )
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scroll)
                    .padding(horizontal = 16.dp)
            ) {
                Spacer(Modifier.height(12.dp))

                // 展开问题：先展开原帖配图，配图下方显示原帖详细内容
                if (detailExpanded) {
                    if (post.media.isNotEmpty()) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            post.media.forEach { item ->
                                CoverArt(
                                    palette = item.palette,
                                    label = item.label,
                                    modifier = Modifier.fillMaxWidth(),
                                    height = 220.dp,
                                    cornerRadius = 10.dp,
                                    watermark = "内测配图",
                                    labelMaxLines = 4,
                                    labelSize = 22.sp,
                                    centerLabel = true,
                                    imageUrl = item.imageUrl
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                    }
                    val questionDetail = post.content.trim()
                    if (questionDetail.isNotBlank()) {
                        Text(
                            text = questionDetail,
                            color = ZhihuBody,
                            fontSize = 16.sp,
                            lineHeight = 28.sp
                        )
                        Spacer(Modifier.height(14.dp))
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(ZhihuLine)
                    )
                    Spacer(Modifier.height(14.dp))
                }

                if (answerEditorOpen) {
                    ZhihuAnswerEditor(
                        value = answerInput,
                        onValueChange = {
                            answerInput = it
                            answerError = null
                        },
                        onSubmit = { submitAnswer() },
                        onCancel = {
                            answerInput = ""
                            answerError = null
                            answerEditorOpen = false
                            answerKeyboard?.hide()
                        },
                        error = answerError,
                        placeholder = "写下你的回答…",
                        focusRequester = answerFocus
                    )
                    Spacer(Modifier.height(14.dp))
                }

                answers.forEachIndexed { index, answer ->
                    val aAuthor = answer.authorName.ifBlank { "知乎用户" }
                    val aPalette = ((aAuthor.hashCode() and 0x7FFFFFFF) % 8)
                    val authorUser = vm.state.users.firstOrNull { it.id == answer.authorId && answer.authorId.isNotBlank() }
                        ?: vm.state.users.firstOrNull { it.name == aAuthor }
                    val aBio = authorUser?.bio?.trim().orEmpty()
                    val aAgree = answer.likes.coerceAtLeast(0)
                    val aParagraphs = answer.content.split("\n").map { it.trim() }.filter { it.isNotEmpty() }
                    val aDate = if (answer.createdAt > 0L) answer.createdAt else post.createdAt
                    if (index > 0) {
                        Spacer(Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(12.dp)
                                .background(Color(0xFFF3F5F8))
                        )
                        Spacer(Modifier.height(26.dp))
                    }
                    // 答主栏：头像 + 昵称/签名 + 关注 + 分享
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        InitialAvatar(name = aAuthor, palette = aPalette, size = 38.dp)
                        Spacer(Modifier.width(9.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = aAuthor,
                                color = ZhihuText,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (aBio.isNotBlank()) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = aBio,
                                    color = ZhihuGray,
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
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
                        text = "$aAgree 人赞同了该回答  ›",
                        color = ZhihuGray,
                        fontSize = 12.5.sp,
                        modifier = Modifier.weight(1f)
                    )
                    }
                    Spacer(Modifier.height(14.dp))

                    // 回答正文：一段一段排，行距宽松，贴近知乎阅读体验
                    aParagraphs.forEach { paragraph ->
                        Text(
                            text = paragraph,
                            color = ZhihuBody,
                            fontSize = 16.sp,
                            lineHeight = 28.sp
                        )
                        Spacer(Modifier.height(16.dp))
                    }
                    // 发布时间/属地
                    Text(
                        text = zhihuShortDate(aDate),
                        color = ZhihuMuted,
                        fontSize = 12.5.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    val answerCs = zhihuAnswerCommentsFor(post, answer.id)
                    val topLikedComments = answerCs.sortedByDescending { it.likes }.take(2)
                    // IP 下的评论区：评论数 + 写评论 + 两条点赞最多评论 + 查看全部评论
                    Text(
                        text = "评论 ${answerCs.size} 条",
                        color = ZhihuText,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(9.dp))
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
                    Spacer(Modifier.height(12.dp))
                    topLikedComments.forEach { c ->
                        CommentRow(
                            comment = c,
                            canReply = true,
                            canLike = true,
                            onLike = {},
                            onReply = {}
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp)
                            .clickable {
                                sheetComposerOpen = false
                                sheetInput = ""
                                sheetSort = "default"
                                sheetSortMenuOpen = false
                                commentSheetAnswerId = answer.id
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "查看全部评论  ›",
                            color = ZhihuBlue,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    // 「查看全部评论」下方操作栏：头像+昵称+关注 / 赞同 / 反对 / 收藏 / 评论 / 更多
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            InitialAvatar(name = aAuthor, palette = aPalette, size = 26.dp)
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = aAuthor,
                                color = ZhihuText,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "+关注",
                                color = ZhihuBlue,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        ZhihuTriangleAction(up = true, count = formatCount(aAgree))
                        ZhihuTriangleAction(up = false, count = null)
                        ZhihuInlineIconAction(
                            icon = Icons.Rounded.StarBorder,
                            count = null,
                            contentDescription = "收藏"
                        )
                        ZhihuInlineIconAction(
                            icon = Icons.Rounded.ChatBubbleOutline,
                            count = answerCs.size.toString(),
                            contentDescription = "评论"
                        )
                        androidx.compose.material3.Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "更多",
                            tint = ZhihuText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.height(18.dp))
                }
                if (!hasAnswer) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "还没有回答",
                            color = ZhihuText,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "写下第一个回答，分享你的真实经验。",
                            color = ZhihuGray,
                            fontSize = 13.5.sp
                        )
                        Spacer(Modifier.height(16.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(ZhihuBlue)
                                .clickable {
                                    answerError = null
                                    onOpenWriteAnswer()
                                }
                                .padding(horizontal = 28.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "写回答",
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
                Spacer(Modifier.height(2.dp))
                Spacer(Modifier.height(6.dp))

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

        // 查看全部评论：底部弹出、左右铺满
        if (commentSheetAnswerId != null) {
            val sheetId = commentSheetAnswerId ?: ""
            val rawSheetComments = zhihuAnswerCommentsFor(post, sheetId)
            val sheetComments = if (sheetSort == "latest") {
                rawSheetComments.sortedByDescending { it.createdAt }
            } else {
                rawSheetComments.sortedByDescending { it.likes }
            }
            val sheetAuthor = answers.firstOrNull { it.id == sheetId }?.authorName
                ?.ifBlank { "知乎用户" } ?: post.authorName.ifBlank { "知乎用户" }
            val sheetAuthorPalette = ((sheetAuthor.hashCode() and 0x7FFFFFFF) % 8)
            Dialog(
                onDismissRequest = { closeCommentSheet() },
                properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
            ) {
                Box(
                    modifier = Modifier.fillMaxSize().imePadding(),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(0.78f)
                            .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                            .background(Color.White)
                            .navigationBarsPadding()
                            .padding(bottom = if (imeHeight > 0) 44.dp else 26.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().height(50.dp).padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            InitialAvatar(name = sheetAuthor, palette = sheetAuthorPalette, size = 34.dp)
                            Spacer(Modifier.width(9.dp))
                            Text(
                                text = sheetAuthor,
                                color = ZhihuText,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .border(1.dp, ZhihuFollowRed, RoundedCornerShape(999.dp))
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "+ 关注",
                                    color = ZhihuFollowRed,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Spacer(Modifier.width(4.dp))
                            androidx.compose.material3.IconButton(onClick = { closeCommentSheet() }) {
                                androidx.compose.material3.Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "关闭",
                                    tint = ZhihuGray
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(ZhihuDivider)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "评论 ${sheetComments.size}",
                                color = ZhihuText,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.width(8.dp))
                            Box {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable { sheetSortMenuOpen = true }
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (sheetSort == "latest") "最新" else "默认",
                                        color = ZhihuBlue,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Spacer(Modifier.width(2.dp))
                                    androidx.compose.material3.Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = "排序",
                                        tint = ZhihuBlue,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                DropdownMenu(
                                    expanded = sheetSortMenuOpen,
                                    onDismissRequest = { sheetSortMenuOpen = false }
                                ) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = "默认",
                                                color = if (sheetSort == "default") ZhihuBlue else ZhihuText,
                                                fontSize = 14.sp
                                            )
                                        },
                                        onClick = {
                                            sheetSort = "default"
                                            sheetSortMenuOpen = false
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = "最新",
                                                color = if (sheetSort == "latest") ZhihuBlue else ZhihuText,
                                                fontSize = 14.sp
                                            )
                                        },
                                        onClick = {
                                            sheetSort = "latest"
                                            sheetSortMenuOpen = false
                                        }
                                    )
                                }
                            }
                        }
                        if (sheetComments.isEmpty()) {
                            Text(
                                text = "还没有评论",
                                color = ZhihuMuted,
                                fontSize = 14.sp,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 24.dp)
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .padding(horizontal = 16.dp)
                            ) {
                                items(sheetComments, key = { it.id }) { c ->
                                    CommentRow(
                                        comment = c,
                                        canReply = true,
                                        canLike = true,
                                        onLike = {},
                                        onReply = {}
                                    )
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(ZhihuDivider)
                        )
                        if (sheetComposerOpen) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 64.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFFF4F4F4))
                                        .padding(10.dp)
                                ) {
                                    if (sheetInput.isEmpty()) {
                                        Text(
                                            text = "写评论…",
                                            color = ZhihuMuted,
                                            fontSize = 15.sp
                                        )
                                    }
                                    BasicTextField(
                                        value = sheetInput,
                                        onValueChange = { sheetInput = it },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 42.dp)
                                            .focusRequester(sheetFocus),
                                        textStyle = TextStyle(
                                            color = ZhihuText,
                                            fontSize = 15.sp,
                                            lineHeight = 22.sp
                                        ),
                                        cursorBrush = SolidColor(ZhihuBlue)
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Spacer(Modifier.weight(1f))
                                    val canSend = sheetInput.trim().isNotEmpty()
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(if (canSend) ZhihuBlue else Color(0xFFBFC8D6))
                                            .clickable {
                                                if (canSend) {
                                                    sheetInput = ""
                                                    sheetComposerOpen = false
                                                    answerKeyboard?.hide()
                                                }
                                            }
                                            .padding(horizontal = 20.dp, vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "发送",
                                            color = Color.White,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                InitialAvatar(name = "我", palette = 2, size = 30.dp)
                                Spacer(Modifier.width(10.dp))
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(Color(0xFFF4F4F4))
                                        .clickable { sheetComposerOpen = true }
                                        .padding(horizontal = 14.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Text(
                                        text = "写评论…",
                                        color = ZhihuMuted,
                                        fontSize = 15.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ZhihuTriangleAction(up: Boolean, count: String?) {
    Box(modifier = Modifier.size(38.dp)) {
        Text(
            text = if (up) "△" else "▽",
            color = ZhihuText,
            fontSize = 20.sp,
            lineHeight = 20.sp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 2.dp)
        )
        if (count != null) {
            Text(
                text = count,
                color = ZhihuText,
                fontSize = 9.5.sp,
                modifier = Modifier.align(Alignment.TopEnd)
            )
        }
    }
}

@Composable
private fun ZhihuInlineIconAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    count: String?,
    contentDescription: String
) {
    Box(modifier = Modifier.size(38.dp)) {
        androidx.compose.material3.Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = ZhihuText,
            modifier = Modifier
                .size(21.dp)
                .align(Alignment.BottomCenter)
                .padding(bottom = 2.dp)
        )
        if (count != null) {
            Text(
                text = count,
                color = ZhihuText,
                fontSize = 9.5.sp,
                modifier = Modifier.align(Alignment.TopEnd)
            )
        }
    }
}

/** 独立「写回答」页面：顶部问题（可展开）+ 横线 + 回答输入区 + 底部工具栏。 */
@Composable
fun ZhihuWriteAnswerPage(
    vm: CommunityViewModel,
    postId: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val post = vm.state.post(postId)
    val title = post?.let { zhihuQuestionTitle(it.title) } ?: ""
    val detail = post?.content?.trim().orEmpty().ifBlank { title }
    var expanded by remember(postId) { mutableStateOf(false) }
    var text by remember(postId) { mutableStateOf("") }
    var bold by remember(postId) { mutableStateOf(false) }
    var error by remember(postId) { mutableStateOf<String?>(null) }
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    LaunchedEffect(postId) {
        delay(120)
        runCatching { focus.requestFocus() }
        keyboard?.show()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .imePadding()
    ) {
        // 顶部栏
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            androidx.compose.material3.IconButton(onClick = onClose) {
                androidx.compose.material3.Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "返回",
                    tint = ZhihuText,
                    modifier = Modifier.size(26.dp)
                )
            }
            Text(
                text = "写回答",
                color = ZhihuText,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // 问题区域：标题 + 展开问题
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 8.dp)
        ) {
            Text(
                text = title,
                color = ZhihuText,
                fontSize = 21.sp,
                lineHeight = 29.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { expanded = !expanded }
                    .padding(vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (expanded) "收起问题" else "展开问题",
                    color = ZhihuBlue,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.width(2.dp))
                androidx.compose.material3.Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "展开问题",
                    tint = ZhihuBlue,
                    modifier = Modifier
                        .size(20.dp)
                        .rotate(if (expanded) 180f else 0f)
                )
            }
            if (expanded) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = detail,
                    color = ZhihuBody,
                    fontSize = 15.sp,
                    lineHeight = 25.sp
                )
            }
        }

        // 横线分割
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Color(0xFFE6E8EB))
        )

        // 回答文本输入区
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            BasicTextField(
                value = text,
                onValueChange = {
                    if (it.length <= 3000) {
                        text = it
                        if (error != null) error = null
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .focusRequester(focus),
                textStyle = TextStyle(
                    color = ZhihuBody,
                    fontSize = 17.sp,
                    lineHeight = 28.sp,
                    fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal
                ),
                cursorBrush = SolidColor(ZhihuBlue),
                decorationBox = { inner ->
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (text.isEmpty()) {
                            Text(
                                text = "写下你的回答…",
                                color = ZhihuMuted,
                                fontSize = 17.sp,
                                lineHeight = 28.sp
                            )
                        }
                        inner()
                    }
                }
            )
        }

        if (!error.isNullOrBlank()) {
            Text(
                text = error ?: "",
                color = ZhihuFollowRed,
                fontSize = 12.5.sp,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 2.dp)
            )
        }

        // 底部工具栏：左侧加粗、图片；右侧发送
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (bold) Color(0xFFE8F1FF) else Color.Transparent)
                    .noRippleClickable { bold = !bold }
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                androidx.compose.material3.Icon(
                    imageVector = Icons.Rounded.FormatBold,
                    contentDescription = "加粗",
                    tint = if (bold) ZhihuBlue else ZhihuText,
                    modifier = Modifier.size(21.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "加粗",
                    color = if (bold) ZhihuBlue else ZhihuText,
                    fontSize = 15.sp,
                    fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium
                )
            }
            Spacer(Modifier.width(6.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable {
                        val prefix = if (text.isEmpty() || text.endsWith("\n")) "" else "\n"
                        text = text + prefix + "[图片]\n"
                        error = null
                    }
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                androidx.compose.material3.Icon(
                    imageVector = Icons.Rounded.Image,
                    contentDescription = "图片",
                    tint = ZhihuText,
                    modifier = Modifier.size(21.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "图片",
                    color = ZhihuText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            Spacer(Modifier.weight(1f))
            val ready = text.trim().length >= 2
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (ready) ZhihuBlue else Color(0xFFB7D3FB))
                    .clickable(enabled = ready) {
                        val result = vm.addZhihuAnswer(postId, text)
                        if (result.ok) {
                            keyboard?.hide()
                            onClose()
                        } else {
                            error = result.message.ifBlank { "发布失败，请重试" }
                        }
                    }
                    .padding(horizontal = 26.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "发送",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun ZhihuAnswerEditor(
    value: String,
    onValueChange: (String) -> Unit,
    onSubmit: () -> Unit,
    error: String?,
    placeholder: String,
    focusRequester: FocusRequester,
    onCancel: (() -> Unit)? = null
) {
    val ready = value.trim().length >= 2
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFFF7F8FA))
            .border(1.dp, ZhihuLine, RoundedCornerShape(12.dp))
            .padding(12.dp)
    ) {
        BasicTextField(
            value = value,
            onValueChange = { if (it.length <= 300) onValueChange(it) },
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester),
            textStyle = TextStyle(color = ZhihuBody, fontSize = 15.sp, lineHeight = 24.sp),
            cursorBrush = SolidColor(ZhihuBlue),
            decorationBox = { inner ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 82.dp)
                ) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            color = ZhihuMuted,
                            fontSize = 14.5.sp,
                            lineHeight = 22.sp
                        )
                    }
                    inner()
                }
            }
        )
        if (!error.isNullOrBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(error, color = ZhihuFollowRed, fontSize = 12.sp)
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("${value.length}/300", color = ZhihuMuted, fontSize = 11.5.sp)
            Spacer(Modifier.weight(1f))
            if (onCancel != null) {
                Text(
                    text = "取消",
                    color = ZhihuGray,
                    fontSize = 13.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { onCancel() }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                )
                Spacer(Modifier.width(6.dp))
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (ready) ZhihuBlue else Color(0xFFB7D3FB))
                    .clickable(enabled = ready) { onSubmit() }
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "发布回答",
                    color = Color.White,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium
                )
            }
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
