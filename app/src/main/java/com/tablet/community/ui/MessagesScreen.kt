package com.tablet.community.ui

import androidx.compose.foundation.background
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tablet.community.CommunityViewModel
import com.tablet.community.core.AppMessage
import com.tablet.community.core.MessageType
import com.tablet.community.core.Post
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private const val SHORTCUT_LIKES = "likes_fav"
private const val SHORTCUT_FOLLOW = "follow"
private const val SHORTCUT_COMMENTS = "comments"

private data class MessageShortcut(
    val key: String,
    val label: String,
    val icon: ImageVector,
    val background: Color,
    val foreground: Color
)

private val messageShortcuts = listOf(
    MessageShortcut(SHORTCUT_LIKES, "赞和收藏", Icons.Rounded.Favorite, Color(0xFFFFEEF0), Color(0xFFF43F5E)),
    MessageShortcut(SHORTCUT_FOLLOW, "新增关注", Icons.Rounded.PersonAdd, Color(0xFFEAF2FF), Color(0xFF3B82F6)),
    MessageShortcut(SHORTCUT_COMMENTS, "评论和@", Icons.Rounded.ChatBubble, Color(0xFFEAF8EE), Color(0xFF22A06B))
)

private fun matchesShortcut(message: AppMessage, key: String): Boolean {
    val text = "${message.title} ${message.body}"
    return when (key) {
        SHORTCUT_LIKES -> text.contains("赞") || text.contains("收藏")
        SHORTCUT_FOLLOW -> text.contains("关注") || text.contains("粉丝")
        SHORTCUT_COMMENTS -> text.contains("评论") || text.contains("@") || text.contains("回复")
        else -> true
    }
}

private data class ReceivedCommentEntry(
    val id: String,
    val actorName: String,
    val action: String,
    val timeLabel: String,
    val content: String,
    val quote: String,
    val post: Post?,
    val palette: Int,
    val commentId: String?,
    val liked: Boolean,
    val timestamp: Long,
    val notificationId: Long? = null
)

private fun cleanReplyText(raw: String): String =
    raw.replace(Regex("^回复\\s*@[^：:]+[：:]\\s*"), "").trim().ifBlank { raw }

private fun commentTimeLabel(timestamp: Long): String {
    if (timestamp <= 0L) return ""
    val now = Calendar.getInstance()
    val then = Calendar.getInstance().apply { timeInMillis = timestamp }
    val sameYear = now.get(Calendar.YEAR) == then.get(Calendar.YEAR)
    val dayDiff = now.get(Calendar.DAY_OF_YEAR) - then.get(Calendar.DAY_OF_YEAR)
    val diff = (System.currentTimeMillis() - timestamp).coerceAtLeast(0L)
    return when {
        sameYear && dayDiff == 0 && diff < 3_600_000L -> "刚刚"
        sameYear && dayDiff == 0 -> "${diff / 3_600_000L}小时前"
        sameYear && dayDiff == 1 ->
            "昨天 " + SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timestamp))
        else -> relativeShortTime(timestamp)
    }
}

private fun buildReceivedCommentEntries(vm: CommunityViewModel): List<ReceivedCommentEntry> {
    val state = vm.state
    val currentUser = state.currentUser()
    val remoteEntries = vm.remoteNotifications
        .filter { it.type == "comment" && !it.read }
        .map { item ->
            val body = item.body
            val actor = body.substringBefore("：").substringBefore(":").ifBlank { "有人" }
            val content = body.substringAfter("：", body.substringAfter(":", ""))
                .ifBlank { "回复了你的评论" }
            val post = item.postId?.let { state.post(it) }
            val quote = post?.let { p ->
                p.comments.firstOrNull { it.authorId == currentUser.id }?.content
                    ?: p.title.ifBlank { p.content }
            } ?: "你的评论"
            ReceivedCommentEntry(
                id = "remote_${item.id}",
                actorName = actor,
                action = "回复了你的评论",
                timeLabel = commentTimeLabel(item.createdAt),
                content = cleanReplyText(content),
                quote = cleanReplyText(quote),
                post = post,
                palette = post?.media?.firstOrNull()?.palette
                    ?: ((actor.hashCode() and 0x7FFFFFFF) % 8),
                commentId = null,
                liked = false,
                timestamp = item.createdAt,
                notificationId = item.id
            )
        }
    if (remoteEntries.isNotEmpty()) return remoteEntries.sortedByDescending { it.timestamp }

    // 暂无服务端提醒时，从当前作品的回复记录中生成评论提醒列表。
    val fallback = mutableListOf<ReceivedCommentEntry>()
    state.posts.forEach { post ->
        post.comments.forEach { comment ->
            if (comment.replyToAuthor == null || comment.authorId == currentUser.id) return@forEach
            val parent = post.comments.firstOrNull { it.id == comment.parentId }
                ?: post.comments.firstOrNull {
                    it.authorName == comment.replyToAuthor && it.id != comment.id
                }
            val quote = parent?.content?.takeIf { it.isNotBlank() } ?: post.title
            fallback += ReceivedCommentEntry(
                id = "local_${comment.id}",
                actorName = comment.authorName.ifBlank { "瓜条用户" },
                action = "回复了你的评论",
                timeLabel = commentTimeLabel(comment.createdAt),
                content = cleanReplyText(comment.content.ifBlank { post.title }),
                quote = cleanReplyText(quote),
                post = post,
                palette = post.media.firstOrNull()?.palette
                    ?: ((comment.authorName.hashCode() and 0x7FFFFFFF) % 8),
                commentId = comment.id,
                liked = comment.likedByMe,
                timestamp = comment.createdAt
            )
        }
    }
    return fallback.sortedByDescending { it.timestamp }.take(12)
}

private data class ReceivedLikeEntry(
    val id: String,
    val actorName: String,
    val action: String,
    val timeLabel: String,
    val content: String,
    val post: Post?,
    val palette: Int,
    val timestamp: Long,
    val notificationId: Long? = null
)

private fun relativeShortTime(timestamp: Long): String =
    if (timestamp <= 0L) "" else formatRelativeTime(timestamp).replace(" ", "")

private fun buildReceivedLikeEntries(vm: CommunityViewModel): List<ReceivedLikeEntry> {
    val state = vm.state
    val remoteEntries = vm.remoteNotifications
        .filter { (it.type == "like" || it.type == "favorite" || it.type == "comment_like") && !it.read }
        .map { item ->
            val body = item.body
            val actor = when (item.type) {
                "comment_like" -> body.substringBefore(" 赞了")
                "favorite" -> body.substringBefore(" 收藏了")
                else -> body.substringBefore(" 赞了")
            }.ifBlank { "有人" }
            val action = when (item.type) {
                "comment_like" -> "赞了你的评论"
                "favorite" -> "收藏了你的帖子"
                else -> "赞了你的帖子"
            }
            val post = item.postId?.let { state.post(it) }
            val content = when (item.type) {
                "comment_like" -> body.substringAfter("：", "")
                else -> post?.let { it.title.ifBlank { it.content } }
                    ?: body.substringAfter("《", "").substringBeforeLast("》", "")
            }.ifBlank { "赞了你的内容" }
            val palette = post?.media?.firstOrNull()?.palette
                ?: ((actor.hashCode() and 0x7FFFFFFF) % 8)
            ReceivedLikeEntry(
                id = "remote_${item.id}",
                actorName = actor,
                action = action,
                timeLabel = relativeShortTime(item.createdAt),
                content = content,
                post = post,
                palette = palette,
                timestamp = item.createdAt,
                notificationId = item.id
            )
        }
    if (remoteEntries.isNotEmpty()) return remoteEntries.sortedByDescending { it.timestamp }

    // 暂未收到服务端提醒时，用当前作品里已有的高赞评论展示页面结构。
    val currentUserId = state.currentUser().id
    val users = state.users.filter { it.id != currentUserId }
    val fallback = mutableListOf<ReceivedLikeEntry>()
    state.posts.forEach { post ->
        post.comments.forEach { comment ->
            if (comment.likes <= 0) return@forEach
            val pool = users.filter { it.id != comment.authorId }.ifEmpty { users }
            val actor = if (pool.isEmpty()) "瓜条用户"
            else pool[(comment.id.hashCode() and 0x7FFFFFFF) % pool.size].name
            fallback += ReceivedLikeEntry(
                id = "local_${comment.id}",
                actorName = actor,
                action = "赞了你的评论",
                timeLabel = relativeShortTime(comment.createdAt),
                content = comment.content.ifBlank { post.title },
                post = post,
                palette = post.media.firstOrNull()?.palette
                    ?: ((actor.hashCode() and 0x7FFFFFFF) % 8),
                timestamp = comment.createdAt
            )
        }
    }
    return fallback.sortedByDescending { it.timestamp }.take(12)
}

private data class BuiltInMessage(
    val title: String,
    val preview: String,
    val badge: String,
    val icon: ImageVector,
    val background: Color,
    val foreground: Color,
    val detail: String
)

private val builtInMessages = listOf(
    BuiltInMessage(
        title = "系统消息",
        preview = "欢迎使用瓜条，社区规范与版本通知会在这里提醒",
        badge = "官方",
        icon = Icons.Rounded.Notifications,
        background = Color(0xFFEAF2FF),
        foreground = Color(0xFF2F6BFF),
        detail = "欢迎使用瓜条。\n\n这里会集中展示与你账号相关的系统通知，包括版本更新、社区规范提醒和账号安全提示。如有需要，也可以随时在「设置」中检查版本更新。"
    ),
    BuiltInMessage(
        title = "活动消息",
        preview = "社区活动与福利提醒",
        badge = "官方",
        icon = Icons.Rounded.Whatshot,
        background = Color(0xFFEAF8EE),
        foreground = Color(0xFF22A06B),
        detail = "这里会展示瓜条社区的活动与福利提醒。\n\n当前暂无进行中的活动，有新活动上线时会第一时间通知你。"
    )
)

private fun messageVisual(message: AppMessage): Triple<ImageVector, Color, Color> {
    val text = "${message.title} ${message.body}"
    return when {
        message.type == MessageType.INTERACTION && (text.contains("关注") || text.contains("粉丝")) ->
            Triple(Icons.Rounded.Person, Color(0xFFEAF2FF), Color(0xFF3B82F6))
        message.type == MessageType.INTERACTION && (text.contains("评论") || text.contains("@") || text.contains("回复")) ->
            Triple(Icons.Rounded.ChatBubble, Color(0xFFEAF8EE), Color(0xFF22A06B))
        message.type == MessageType.INTERACTION ->
            Triple(Icons.Rounded.Favorite, Color(0xFFFFEEF0), Color(0xFFF43F5E))
        message.type == MessageType.BOUNTY ->
            Triple(Icons.Rounded.Whatshot, AmberSoft, Amber)
        message.type == MessageType.RESOURCE ->
            Triple(Icons.Rounded.Storefront, GreenSoft, Green)
        message.type == MessageType.WALLET ->
            Triple(Icons.Rounded.AccountBalanceWallet, OrangeSoft, OrangeDark)
        else ->
            Triple(Icons.Rounded.Notifications, Color(0xFFEAF2FF), Color(0xFF2F6BFF))
    }
}

private fun messageTimeLabel(timestamp: Long): String {
    if (timestamp <= 0L) return ""
    val now = Calendar.getInstance()
    val then = Calendar.getInstance().apply { timeInMillis = timestamp }
    val sameYear = now.get(Calendar.YEAR) == then.get(Calendar.YEAR)
    val dayDiff = now.get(Calendar.DAY_OF_YEAR) - then.get(Calendar.DAY_OF_YEAR)
    return when {
        sameYear && dayDiff == 0 -> SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timestamp))
        sameYear && dayDiff == 1 -> "昨天"
        sameYear && dayDiff in 2..6 -> SimpleDateFormat("EEEE", Locale.CHINA).format(Date(timestamp))
        sameYear -> SimpleDateFormat("M月d日", Locale.getDefault()).format(Date(timestamp))
        else -> SimpleDateFormat("yyyy/M/d", Locale.getDefault()).format(Date(timestamp))
    }
}

@Composable
fun MessagesScreen(vm: CommunityViewModel) {
    val allMessages = remember(vm.state.messages) { vm.state.messages.sortedByDescending { it.createdAt } }
    var openedShortcut by rememberSaveable { mutableStateOf<String?>(null) }
    var searching by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var menuOpen by remember { mutableStateOf(false) }
    var builtInDetail by remember { mutableStateOf<BuiltInMessage?>(null) }

    LaunchedEffect(Unit) { vm.refreshNotifications() }
    val receivedLikeCount = remember(vm.remoteNotifications, vm.state.posts, vm.state.users) {
        buildReceivedLikeEntries(vm).size
    }
    val receivedCommentCount = remember(vm.remoteNotifications, vm.state.posts, vm.state.users) {
        buildReceivedCommentEntries(vm).size
    }

    if (openedShortcut != null || searching) {
        BackHandler {
            if (searching) {
                searching = false
                query = ""
            } else {
                openedShortcut = null
            }
        }
    }

    if (openedShortcut == SHORTCUT_LIKES) {
        ReceivedLikesPage(vm = vm, onBack = {
            vm.messageSubpageOpen = false
            openedShortcut = null
        })
        return
    }
    if (openedShortcut == SHORTCUT_COMMENTS) {
        ReceivedCommentsPage(vm = vm, onBack = {
            vm.messageSubpageOpen = false
            openedShortcut = null
        })
        return
    }

    val shortcut = messageShortcuts.firstOrNull { it.key == openedShortcut }
    val showBuiltIns = openedShortcut == null && query.isBlank()
    val visible = allMessages.filter { message ->
        !message.read &&
        run {
            val shortcutOk = openedShortcut == null || matchesShortcut(message, openedShortcut!!)
            val queryOk = query.isBlank() || "${message.title} ${message.body}".contains(query.trim(), ignoreCase = true)
            shortcutOk && queryOk
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(CardWhite)) {
        // 顶部栏：居中标题，右侧搜索与加号菜单
        Box(modifier = Modifier.fillMaxWidth().height(52.dp)) {
            if (openedShortcut != null || searching) {
                IconButton(
                    onClick = {
                        if (searching) {
                            searching = false
                            query = ""
                        } else {
                            openedShortcut = null
                        }
                    },
                    modifier = Modifier.align(Alignment.CenterStart).padding(start = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "返回",
                        tint = Ink,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Text(
                text = shortcut?.label ?: "消息",
                color = Ink,
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.align(Alignment.Center)
            )
            Row(
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = {
                    if (searching) {
                        searching = false
                        query = ""
                    } else {
                        searching = true
                        openedShortcut = null
                    }
                }) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "搜索消息",
                        tint = Ink,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(
                            imageVector = Icons.Rounded.AddCircle,
                            contentDescription = "更多操作",
                            tint = Ink,
                            modifier = Modifier.size(25.dp)
                        )
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("全部标为已读", fontSize = 14.sp) },
                            onClick = {
                                menuOpen = false
                                vm.markAllMessagesRead()
                            }
                        )
                        if (openedShortcut != null || query.isNotBlank() || searching) {
                            DropdownMenuItem(
                                text = { Text("重置筛选", fontSize = 14.sp) },
                                onClick = {
                                    menuOpen = false
                                    openedShortcut = null
                                    searching = false
                                    query = ""
                                }
                            )
                        }
                    }
                }
            }
        }

        if (searching) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .height(40.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFFF5F5F5))
                    .padding(horizontal = 13.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = InkFaint,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text("搜索消息", color = InkFaint, fontSize = 14.sp)
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(color = Ink, fontSize = 14.sp),
                        cursorBrush = SolidColor(Orange),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (query.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "清空",
                        tint = InkFaint,
                        modifier = Modifier.size(18.dp).clickable { query = "" }
                    )
                }
            }
        }

        // 三个快捷分类入口（主页且未搜索时展示）
        if (openedShortcut == null && !searching) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 14.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Top
            ) {
                messageShortcuts.forEach { item ->
                    val hasUnread = allMessages.any { !it.read && matchesShortcut(it, item.key) }
                    val badgeCount = when (item.key) {
                        SHORTCUT_LIKES -> receivedLikeCount
                        SHORTCUT_COMMENTS -> receivedCommentCount
                        else -> 0
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                openedShortcut = item.key
                                if (item.key == SHORTCUT_LIKES || item.key == SHORTCUT_COMMENTS) {
                                    vm.messageSubpageOpen = true
                                }
                            }
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(contentAlignment = Alignment.TopEnd) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(item.background),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.label,
                                    tint = item.foreground,
                                    modifier = Modifier.size(27.dp)
                                )
                            }
                            if (badgeCount > 0) {
                                // 红色「+数字」角标：放在图标右上角外侧，留足内边距，避免压住图标或裁切数字
                                Box(
                                    modifier = Modifier
                                        .offset(x = 10.dp, y = (-6).dp)
                                        .heightIn(min = 20.dp)
                                        .widthIn(min = 25.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(Color(0xFFF43F5E))
                                        .border(1.5.dp, CardWhite, RoundedCornerShape(999.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "+${badgeCount.coerceAtMost(99)}",
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        lineHeight = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            } else if (hasUnread) {
                                Box(
                                    modifier = Modifier
                                        .offset(x = 2.dp, y = (-2).dp)
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFF43F5E))
                                        .border(1.5.dp, CardWhite, CircleShape)
                                )
                            }
                        }
                        Spacer(Modifier.height(7.dp))
                        Text(
                            text = item.label,
                            color = Ink,
                            fontSize = 13.sp,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        if (visible.isEmpty() && !showBuiltIns) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFF5F5F5)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Notifications,
                        contentDescription = null,
                        tint = Color(0xFFBDBDBD),
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = when {
                        query.isNotBlank() -> "没有找到相关消息"
                        shortcut != null -> "暂无${shortcut.label}消息"
                        else -> "暂时没有消息"
                    },
                    color = InkSoft,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (query.isNotBlank()) "换个关键词试试" else "新的通知会显示在这里",
                    color = InkFaint,
                    fontSize = 12.5.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(visible, key = { it.id }) { message ->
                    MessageRow(message = message, onClick = { vm.openMessage(message.id) })
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 72.dp, end = 16.dp)
                            .height(0.6.dp)
                            .background(Color(0xFFF2F2F2))
                    )
                }
                if (showBuiltIns) {
                    items(builtInMessages, key = { "builtin_${it.title}" }) { entry ->
                        BuiltInMessageRow(entry = entry, onClick = { builtInDetail = entry })
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 72.dp, end = 16.dp)
                                .height(0.6.dp)
                                .background(Color(0xFFF2F2F2))
                        )
                    }
                }
            }
        }
    }

    builtInDetail?.let { entry ->
        AlertDialog(
            onDismissRequest = { builtInDetail = null },
            containerColor = CardWhite,
            title = {
                Text(entry.title, color = Ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            },
            text = {
                Text(entry.detail, color = InkSoft, fontSize = 14.sp, lineHeight = 21.sp)
            },
            confirmButton = {
                TextButton(onClick = { builtInDetail = null }) {
                    Text("知道了", color = Color(0xFFFF2442), fontSize = 14.sp, fontWeight = FontWeight.Medium)
                }
            }
        )
    }
}

@Composable
private fun ReceivedCommentsPage(vm: CommunityViewModel, onBack: () -> Unit) {
    BackHandler { onBack() }
    val state = vm.state
    val entries = remember(vm.remoteNotifications, state.posts, state.users) {
        buildReceivedCommentEntries(vm)
    }
    var likedRemoteIds by remember { mutableStateOf(setOf<String>()) }
    LaunchedEffect(Unit) { vm.refreshNotifications() }
    DisposableEffect(Unit) {
        onDispose { vm.messageSubpageOpen = false }
    }

    Column(modifier = Modifier.fillMaxSize().background(CardWhite)) {
        Box(modifier = Modifier.fillMaxWidth().height(52.dp)) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.align(Alignment.CenterStart).padding(start = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "返回",
                    tint = Ink,
                    modifier = Modifier.size(24.dp)
                )
            }
            Text(
                text = "收到的评论和@",
                color = Ink,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        if (entries.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFEAF8EE)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChatBubbleOutline,
                        contentDescription = null,
                        tint = Color(0xFF22A06B),
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text("还没有收到评论和@", color = InkSoft, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(4.dp))
                Text("有人回复或@你后会显示在这里", color = InkFaint, fontSize = 12.5.sp)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                items(entries, key = { it.id }) { entry ->
                    val liveComment = entry.commentId?.let { commentId ->
                        entry.post?.comments?.firstOrNull { it.id == commentId }
                    }
                    val liked = if (entry.commentId != null && liveComment != null) {
                        liveComment.likedByMe
                    } else {
                        entry.id in likedRemoteIds
                    }
                    ReceivedCommentRow(
                        entry = entry,
                        liked = liked,
                        onOpen = {
                            entry.notificationId?.let { vm.markRemoteNotificationRead(it) }
                            entry.post?.let { vm.openDetail(state.targetOf(it)) }
                        },
                        onReply = {
                            entry.notificationId?.let { vm.markRemoteNotificationRead(it) }
                            entry.post?.let { vm.openDetail(state.targetOf(it)) }
                        },
                        onLike = {
                            entry.notificationId?.let { vm.markRemoteNotificationRead(it) }
                            val post = entry.post
                            if (post != null && entry.commentId != null) {
                                vm.toggleCommentLike(post.id, entry.commentId)
                            } else {
                                likedRemoteIds = if (entry.id in likedRemoteIds) {
                                    likedRemoteIds - entry.id
                                } else {
                                    likedRemoteIds + entry.id
                                }
                            }
                        }
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 66.dp, end = 16.dp)
                            .height(0.6.dp)
                            .background(Color(0xFFF2F2F2))
                    )
                }
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "- THE END -",
                            color = Color(0xFFB8B8B8),
                            fontSize = 11.5.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReceivedCommentRow(
    entry: ReceivedCommentEntry,
    liked: Boolean,
    onOpen: () -> Unit,
    onReply: () -> Unit,
    onLike: () -> Unit
) {
    val avatarPalette = (entry.actorName.hashCode() and 0x7FFFFFFF) % 8
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.Top
    ) {
        InitialAvatar(
            name = entry.actorName,
            palette = avatarPalette,
            size = 40.dp
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.actorName,
                        color = Ink,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "${entry.action} ${entry.timeLabel}".trim(),
                        color = Color(0xFF999999),
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                HomeCover(
                    title = entry.post?.title ?: "瓜条",
                    palette = entry.palette,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = entry.content,
                color = Color(0xFF222222),
                fontSize = 14.5.sp,
                lineHeight = 21.sp,
                maxLines = 6,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(9.dp))
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(2.5.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color(0xFFD9D9D9))
                )
                Spacer(Modifier.width(9.dp))
                Text(
                    text = entry.quote,
                    color = Color(0xFF666666),
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CommentActionPill(
                    icon = Icons.Rounded.ChatBubbleOutline,
                    label = "回复",
                    active = false,
                    onClick = onReply
                )
                CommentActionPill(
                    icon = if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    label = "赞",
                    active = liked,
                    onClick = onLike
                )
            }
        }
    }
}

@Composable
private fun CommentActionPill(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .height(30.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(Color(0xFFF5F5F5))
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (active) Color(0xFFF43F5E) else Color(0xFF444444),
            modifier = Modifier.size(15.dp)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            color = if (active) Color(0xFFF43F5E) else Color(0xFF444444),
            fontSize = 12.5.sp
        )
    }
}

@Composable
private fun ReceivedLikesPage(vm: CommunityViewModel, onBack: () -> Unit) {
    BackHandler { onBack() }
    val state = vm.state
    val entries = remember(vm.remoteNotifications, state.posts, state.users) {
        buildReceivedLikeEntries(vm)
    }
    LaunchedEffect(Unit) { vm.refreshNotifications() }
    DisposableEffect(Unit) {
        onDispose { vm.messageSubpageOpen = false }
    }

    Column(modifier = Modifier.fillMaxSize().background(CardWhite)) {
        Box(modifier = Modifier.fillMaxWidth().height(52.dp)) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.align(Alignment.CenterStart).padding(start = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "返回",
                    tint = Ink,
                    modifier = Modifier.size(24.dp)
                )
            }
            Text(
                text = "收到的赞和收藏",
                color = Ink,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        if (entries.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFFEEF0)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = Color(0xFFF43F5E),
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text("还没有收到赞和收藏", color = InkSoft, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(4.dp))
                Text("有人赞或收藏你的内容后会显示在这里", color = InkFaint, fontSize = 12.5.sp)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(entries, key = { it.id }) { entry ->
                    ReceivedLikeRow(entry = entry, onClick = {
                        entry.notificationId?.let { vm.markRemoteNotificationRead(it) }
                        entry.post?.let { post -> vm.openDetail(state.targetOf(post)) }
                    })
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 68.dp, end = 16.dp)
                            .height(0.6.dp)
                            .background(Color(0xFFF2F2F2))
                    )
                }
            }
        }
    }
}

@Composable
private fun ReceivedLikeRow(entry: ReceivedLikeEntry, onClick: () -> Unit) {
    val avatarPalette = (entry.actorName.hashCode() and 0x7FFFFFFF) % 8
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = entry.post != null, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.Top
    ) {
        InitialAvatar(
            name = entry.actorName,
            palette = avatarPalette,
            size = 40.dp
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.actorName,
                color = Ink,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = "${entry.action} ${entry.timeLabel}".trim(),
                color = Color(0xFF999999),
                fontSize = 12.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(2.5.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color(0xFFD9D9D9))
                )
                Spacer(Modifier.width(9.dp))
                Text(
                    text = entry.content,
                    color = Color(0xFF333333),
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(10.dp))
                HomeCover(
                    title = entry.post?.title ?: "瓜条",
                    palette = entry.palette,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
            }
        }
    }
}

@Composable
private fun BuiltInMessageRow(entry: BuiltInMessage, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(entry.background),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = entry.icon,
                contentDescription = null,
                tint = entry.foreground,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = entry.title,
                    color = Ink,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = entry.badge,
                    color = Color(0xFF9E9E9E),
                    fontSize = 11.5.sp,
                    maxLines = 1
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = entry.preview,
                color = Color(0xFF8A8A8A),
                fontSize = 13.sp,
                lineHeight = 18.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MessageRow(message: AppMessage, onClick: () -> Unit) {
    val (icon, iconBg, iconFg) = messageVisual(message)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconFg,
                    modifier = Modifier.size(22.dp)
                )
            }
            if (!message.read) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFF43F5E))
                        .border(1.5.dp, CardWhite, CircleShape)
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = message.title.ifBlank { message.type.label },
                    color = Ink,
                    fontSize = 15.sp,
                    fontWeight = if (message.read) FontWeight.Medium else FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = messageTimeLabel(message.createdAt),
                    color = Color(0xFF9E9E9E),
                    fontSize = 11.5.sp,
                    maxLines = 1
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = message.body,
                color = Color(0xFF8A8A8A),
                fontSize = 13.sp,
                lineHeight = 18.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}