package com.tablet.community.ui

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tablet.community.CommunityViewModel
import com.tablet.community.core.PostInlineBlock
import com.tablet.community.core.PostKind
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 发布页：完整复刻小红书「写文字」发布路径。
 *
 * 第一步 写想法（薄荷渐变 + 大引号卡片 + 写长文入口）→
 * 第二步 预览（3:4 大卡片 + 换搭配风格缩略图 + 选一个喜欢的卡片 / 下一步）→
 * 第三步 发布笔记（图片缩略图 + 添加标题 + 展开说说 + 话题 / 社区 / 网盘链接 + 存草稿 / 发布笔记）。
 */
@Composable
fun PublishScreen(vm: CommunityViewModel) {
    val context = LocalContext.current
    val publishScope = rememberCoroutineScope()
    var step by remember { mutableIntStateOf(0) }
    var draftText by remember { mutableStateOf(vm.savedDraftBody) }
    var title by remember { mutableStateOf(vm.savedDraftTitle) }
    var summary by remember { mutableStateOf("") }
    var topicInput by remember { mutableStateOf("") }
    val topics = remember { mutableStateListOf<String>() }
    // 社区默认选「全部」，也就是发布到瓜条社区。
    var communityId by remember { mutableStateOf("c_all") }
    var linkInput by remember { mutableStateOf("") }
    val links = remember { mutableStateListOf<String>() }
    var style by remember { mutableIntStateOf(0) }
    var styleVariant by remember { mutableIntStateOf(0) }
    var error by remember { mutableStateOf<String?>(null) }
    // 图片：本机相册多选，最多 9 张，只在编辑页预览。
    val images = remember { mutableStateListOf<Uri>() }
    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        uris.forEach { uri ->
            if (images.size < 9 && !images.contains(uri)) images.add(uri)
        }
    }

    val communities = vm.state.communities.filter { it.id != "c_wool" && it.id != "c_zhihu" }
    // 话题联想词库：社区帖子已有标签 + 常用词。
    val topicSuggestions = remember(vm.state.posts) {
        (
            vm.state.posts.flatMap { it.tags } +
                listOf("吃瓜", "资源", "羊毛", "内测", "推荐", "求助", "分享", "避坑", "开箱", "教程", "活动", "讨论")
            ).map { it.trim().removePrefix("#") }
            .filter { it.isNotBlank() }
            .distinct()
    }
    // 封面的文字只认第一步写的「想法」，展开说说另写。
    val coverText = draftText.ifBlank { "" }
    // 封面按“每行 8 字、每页 5 行”排版，写不完的自动排到下一页。
    val coverPageList = remember(coverText) { coverPagesOf(coverText) }
    var coverPage by remember { mutableIntStateOf(0) }
    LaunchedEffect(coverPageList) {
        if (coverPage > coverPageList.lastIndex) coverPage = 0
    }

    fun submit(blocks: List<EditorBlock>) {
        // 标题只认用户自己填的内容，不拿正文顶替。
        val inlineUris = blocks.filterIsInstance<EditorBlock.Image>().map { it.uri }
        val finalTitle = title.trim()
        val finalBody = summary.trim().ifBlank { draftText.trim() }
        val message = when {
            finalTitle.isBlank() -> "请输入标题"
            finalBody.isBlank() -> "请输入正文"
            communityId.isBlank() -> "先选择一个社区"
            else -> null
        }
        error = message
        if (message != null) return
        publishScope.launch {
            val savedByUri = if (inlineUris.isEmpty()) {
                emptyMap()
            } else {
                withContext(Dispatchers.IO) { copyInlineImagesToFiles(context, inlineUris) }
            }
            if (inlineUris.isNotEmpty() && savedByUri.isEmpty()) {
                error = "图片保存失败，请重试"
                return@launch
            }
            val inlineBlocks = mutableListOf<PostInlineBlock>()
            blocks.forEach { block ->
                when (block) {
                    is EditorBlock.Text -> {
                        if (block.value.text.isNotEmpty()) {
                            inlineBlocks.add(PostInlineBlock(text = block.value.text))
                        }
                    }
                    is EditorBlock.Image -> {
                        savedByUri[block.uri]?.let { path ->
                            inlineBlocks.add(PostInlineBlock(imageUrl = path))
                        }
                    }
                }
            }
            if (links.isNotEmpty()) {
                val linkText = links.joinToString("\n\n") { "网盘链接：$it" }
                val last = inlineBlocks.lastOrNull()
                if (last != null && last.imageUrl.isNullOrBlank()) {
                    inlineBlocks[inlineBlocks.lastIndex] = last.copy(text = last.text + "\n\n" + linkText)
                } else {
                    inlineBlocks.add(PostInlineBlock(text = linkText))
                }
            }
            vm.updateDraft(
                vm.publishDraft.copy(
                    kind = PostKind.IMAGE_TEXT,
                    communityId = communityId,
                    title = finalTitle,
                    content = buildString {
                        append(finalBody)
                        links.forEach { append("\n\n网盘链接：$it") }
                    },
                    tags = topics.toList(),
                    videoTitle = "",
                    coverPalette = style,
                    coverLabel = finalTitle.take(24),
                    coverPages = coverPagesOf(coverText),
                    inlineImagePaths = savedByUri.values.toList(),
                    inlineBlocks = inlineBlocks
                )
            )
            vm.clearLocalDraft()
            vm.publish()
        }
    }

    // 错误提示 2 秒后自动消失（整屏居中的大字提示）
    LaunchedEffect(error) {
        if (error != null) {
            delay(2000)
            error = null
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (step) {
            0 -> WriteThoughtStep(
                text = draftText,
                onTextChange = { draftText = it },
                onClose = { vm.closePublish() },
                onNext = {
                    error = null
                    step = 1
                }
            )
            1 -> PreviewStyleStep(
                pages = coverPageList,
                page = coverPage,
                onPageChange = { coverPage = it },
                style = style,
                variant = styleVariant,
                onSelectStyle = { index ->
                    if (style == index) {
                        styleVariant = (styleVariant + 1) % 2
                    } else {
                        style = index
                        styleVariant = 0
                    }
                },
                onBack = { step = 0 },
                onNext = { step = 2 }
            )
            else -> PublishMetaStep(
                title = title,
                onTitleChange = { title = it },
                summary = summary,
                onSummaryChange = { summary = it },
                topicInput = topicInput,
                onTopicInputChange = { topicInput = it },
                topics = topics,
                onAddTopic = { raw ->
                    val clean = raw.trim().removePrefix("#").trim().take(12)
                    if (clean.isNotEmpty() && topics.none { it == clean }) {
                        if (topics.size < 4) {
                            topics.add(clean)
                            error = null
                        } else {
                            error = "最多添加 4 个话题"
                        }
                    }
                },
                onRemoveTopic = { topics.remove(it) },
                topicSuggestions = topicSuggestions,
                communities = communities.map { it.id to if (it.id == "c_all") "全部" else it.name },
                communityId = communityId,
                onCommunityChange = { communityId = it },
                linkInput = linkInput,
                onLinkInputChange = { linkInput = it },
                links = links,
                onAddLink = { raw ->
                    val clean = normalizeNetdiskLink(raw)
                    if (clean.isNotEmpty()) links.add(clean)
                },
                onRemoveLink = { links.remove(it) },
                images = images,
                onPickImages = { imagePicker.launch("image/*") },
                onRemoveImage = { images.remove(it) },
                coverPages = coverPageList,
                coverStyle = style,
                coverVariant = styleVariant,
                onBack = { step = 1 },
                onSaveDraft = {
                    vm.saveLocalDraft(
                        title = title.trim(),
                        body = summary.trim().ifBlank { draftText.trim() }
                    )
                },
                onPublish = { blocks -> submit(blocks) }
            )
        }

        // 校验不通过时：屏幕正中间显示大号提示
        val tip = error
        if (tip != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .noRippleClickable { error = null },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = tip,
                    color = XhsRed,
                    fontSize = 42.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 第一步：写想法（仿小红书）
// ---------------------------------------------------------------------------

@Composable
private fun WriteThoughtStep(
    text: String,
    onTextChange: (String) -> Unit,
    onClose: () -> Unit,
    onNext: () -> Unit
) {
    val canNext = text.trim().isNotEmpty()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0f to Color(0xFFDFF6EC),
                    0.35f to Color(0xFFF1F4F2),
                    1f to Color(0xFFF3F4F3)
                )
            )
            .padding(horizontal = 16.dp)
    ) {
        // 顶栏：仿小红书——未输入时左侧 X、右上浅粉「下一步」；输入后左侧 <、居中「写想法」、右上红色「下一步」
        val typing = text.isNotEmpty()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .noRippleClickable { onClose() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "返回",
                    tint = Ink,
                    modifier = Modifier
                        .size(44.dp)
                        .rotate(180f)
                )
            }
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                if (typing) {
                    Text(
                        text = "写想法",
                        color = Ink,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Box(
                modifier = Modifier
                    .height(44.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(if (canNext) XhsRed else Color(0xFFFF8E9C))
                    .noRippleClickable { if (canNext) onNext() }
                    .padding(horizontal = 22.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "下一步",
                    color = Color.White,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Spacer(Modifier.height(6.dp))
        // 白色大卡片：大引号 + 写想法 + 输入区
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp)
        ) {
            // 叠放纸张效果：后面两张微微倾斜的白色卡片
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .padding(top = 10.dp, bottom = 2.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0x88FFFFFF))
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color.White)
                    .padding(horizontal = 28.dp, vertical = 26.dp)
            ) {
                val big = text.isNotEmpty()
                // 打字后（big）：只显示居中的大字，字号随字数自适应；未打字时显示大引号 + 大号「写想法」。
                val bigSize = when {
                    text.length <= 24 -> 42f
                    text.length <= 48 -> 36f
                    text.length <= 100 -> 30f
                    else -> 24f
                }
                if (!big) {
                    Text(
                        text = "“",
                        color = Color(0xFFE3E3E3),
                        fontSize = 76.sp,
                        lineHeight = 76.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(30.dp))
                    Text(
                        text = "写想法",
                        color = Ink,
                        fontSize = 34.sp,
                        lineHeight = 44.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(10.dp))
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = if (big) Alignment.Center else Alignment.TopStart
                ) {
                    BasicTextField(
                        value = text,
                        onValueChange = onTextChange,
                        modifier = if (big) Modifier.fillMaxWidth() else Modifier.fillMaxSize(),
                        textStyle = if (big) {
                            TextStyle(
                                fontSize = bigSize.sp,
                                lineHeight = (bigSize * 1.42f).sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                color = Color(0xFF3D3D3D)
                            )
                        } else {
                            TextStyle(
                                fontSize = 27.sp,
                                lineHeight = 40.sp,
                                color = Ink
                            )
                        },
                        cursorBrush = SolidColor(XhsRed),
                        decorationBox = { inner ->
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = if (big) Alignment.Center else Alignment.TopStart
                            ) {
                                if (!big) {
                                    Text(
                                        text = "说点什么或提个问题…",
                                        color = Color(0xFFB5B5B5),
                                        fontSize = 27.sp,
                                        lineHeight = 40.sp
                                    )
                                }
                                inner()
                            }
                        }
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        // 底部通栏红色「下一步」按钮（仿小红书）
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .clip(RoundedCornerShape(27.dp))
                .background(if (canNext) XhsRed else Color(0xFFFF8E9C))
                .noRippleClickable { if (canNext) onNext() },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "下一步",
                color = Color.White,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.height(20.dp))
    }
}

// ---------------------------------------------------------------------------
// 第二步：预览 + 选一个喜欢的卡片
// ---------------------------------------------------------------------------

private val cardStyleNames = listOf("基础", "插图", "美漫", "涂鸦", "边框", "清新", "备忘", "简约")

@Composable
private fun PreviewStyleStep(
    pages: List<String>,
    page: Int,
    onPageChange: (Int) -> Unit,
    style: Int,
    variant: Int,
    onSelectStyle: (Int) -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0f to Color(0xFFDFF6EC),
                    0.35f to Color(0xFFF1F4F2),
                    1f to Color(0xFFF3F4F3)
                )
            )
    ) {
        // 顶栏：返回 + 居中「预览」
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 6.dp)
                    .size(52.dp)
                    .clip(CircleShape)
                    .noRippleClickable { onBack() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "返回",
                    tint = Ink,
                    modifier = Modifier
                        .size(44.dp)
                        .rotate(180f)
                )
            }
            Text(
                text = "预览",
                color = Ink,
                fontSize = 19.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        // 3:4 大预览卡片
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            CoverCard(
                text = pages.getOrElse(page) { pages.first() },
                style = style,
                variant = variant,
                page = page,
                pageCount = pages.size,
                modifier = Modifier
                    .fillMaxHeight()
                    .aspectRatio(0.75f)
                    .clip(RoundedCornerShape(14.dp))
            )
        }

        // 多页指示点
        if (pages.size > 1) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                pages.indices.forEach { index ->
                    val active = index == page
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .noRippleClickable { onPageChange(index) },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (active) 7.dp else 6.dp)
                                .clip(CircleShape)
                                .background(if (active) XhsRed else Color(0xFFD9D9D9))
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        // 风格缩略图横排
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            cardStyleNames.forEachIndexed { index, name ->
                val selected = style == index
                Column(
                    modifier = Modifier
                        .width(62.dp)
                        .noRippleClickable { onSelectStyle(index) },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(0.75f)
                            .clip(RoundedCornerShape(8.dp))
                            .then(
                                if (selected) {
                                    Modifier.border(2.dp, XhsRed, RoundedCornerShape(8.dp))
                                } else {
                                    Modifier.border(1.dp, Color(0xFFE9E9E9), RoundedCornerShape(8.dp))
                                }
                            )
                    ) {
                        CoverCard(
                            text = pages.getOrElse(page) { pages.first() },
                            style = index,
                            variant = if (selected) variant else 0,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (selected) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color(0x99000000)),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = "换搭配",
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "换搭配",
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = name,
                        color = if (selected) Ink else InkSoft,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal
                    )
                }
            }
        }

        // 底部：左侧提示 + 右侧红色胶囊「下一步」
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .height(54.dp)
                    .clip(RoundedCornerShape(27.dp))
                    .background(XhsRed)
                    .noRippleClickable { onNext() }
                    .padding(horizontal = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "下一步",
                    color = Color.White,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 第三步：发布笔记（仿小红书发布页）
// ---------------------------------------------------------------------------

/** 展开说说里的图文块：文字和图片按用户插入顺序交错排列。 */
private sealed interface EditorBlock {
    val id: Long
    data class Text(override val id: Long, val value: TextFieldValue) : EditorBlock
    data class Image(override val id: Long, val uri: Uri) : EditorBlock
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun PublishMetaStep(
    title: String,
    onTitleChange: (String) -> Unit,
    summary: String,
    onSummaryChange: (String) -> Unit,
    topicInput: String,
    onTopicInputChange: (String) -> Unit,
    topics: List<String>,
    onAddTopic: (String) -> Unit,
    onRemoveTopic: (String) -> Unit,
    topicSuggestions: List<String>,
    communities: List<Pair<String, String>>,
    communityId: String,
    onCommunityChange: (String) -> Unit,
    linkInput: String,
    onLinkInputChange: (String) -> Unit,
    links: List<String>,
    onAddLink: (String) -> Unit,
    onRemoveLink: (String) -> Unit,
    images: List<Uri>,
    onPickImages: () -> Unit,
    onRemoveImage: (Uri) -> Unit,
    coverPages: List<String>,
    coverStyle: Int,
    coverVariant: Int,
    onBack: () -> Unit,
    onSaveDraft: () -> Unit,
    onPublish: (List<EditorBlock>) -> Unit
) {
    // 网盘链接弹窗：点上方「网盘」按钮弹出，确认后在正文下方插入网盘块。
    var linkDialogOpen by remember { mutableStateOf(false) }
    // 展开说说图文混排：按光标位置插入图片，图片前后都可以继续输入文字。
    val editorBlocks = remember {
        mutableStateListOf<EditorBlock>().apply {
            add(EditorBlock.Text(0L, TextFieldValue(summary)))
        }
    }
    var activeTextId by remember { mutableStateOf(0L) }
    var nextBlockId by remember { mutableIntStateOf(1) }
    var requestSummaryFocus by remember { mutableIntStateOf(0) }
    val summaryFocus = remember { FocusRequester() }
    val summaryKeyboard = LocalSoftwareKeyboardController.current
    val summaryBringIntoView = remember { BringIntoViewRequester() }
    val summaryScope = rememberCoroutineScope()
    var activeTextLayout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val activeEditorText = editorBlocks.firstOrNull { it.id == activeTextId } as? EditorBlock.Text
    val density = LocalDensity.current
    val imeVisible = WindowInsets.ime.getBottom(density) > 0

    fun bringCursorIntoView(layout: TextLayoutResult?) {
        val block = editorBlocks.firstOrNull { it.id == activeTextId } as? EditorBlock.Text ?: return
        val offset = block.value.selection.end.coerceIn(0, block.value.text.length)
        val lineBottom: Float
        val lineTop: Float
        val layoutWidth: Float
        if (layout != null) {
            val line = layout.getLineForOffset(offset).coerceIn(0, (layout.lineCount - 1).coerceAtLeast(0))
            lineTop = layout.getLineTop(line)
            lineBottom = layout.getLineBottom(line)
            layoutWidth = layout.size.width.toFloat()
        } else {
            lineTop = 0f
            lineBottom = with(density) { 30.dp.toPx() }
            layoutWidth = with(density) { 300.dp.toPx() }
        }
        val rectTop = (lineTop - 28f).coerceAtLeast(0f)
        // 额外留出约 50dp 空白，保证输入光标在底部存草稿 / 发布栏上方，不被贴近或盖住。
        val rectBottom = lineBottom + with(density) { 50.dp.toPx() }
        summaryScope.launch {
            runCatching {
                summaryBringIntoView.bringIntoView(
                    Rect(
                        left = 0f,
                        top = rectTop,
                        right = layoutWidth.coerceAtLeast(1f),
                        bottom = rectBottom
                    )
                )
            }
        }
    }

    fun syncSummary() {
        onSummaryChange(
            editorBlocks.filterIsInstance<EditorBlock.Text>().joinToString("") { it.value.text }
        )
    }

    fun removeEditorImage(id: Long) {
        val idx = editorBlocks.indexOfFirst { it.id == id && it is EditorBlock.Image }
        if (idx < 0) return
        editorBlocks.removeAt(idx)
        if (idx > 0 && idx < editorBlocks.size) {
            val left = editorBlocks[idx - 1]
            val right = editorBlocks[idx]
            if (left is EditorBlock.Text && right is EditorBlock.Text) {
                val merged = left.value.text + right.value.text
                editorBlocks[idx - 1] = EditorBlock.Text(
                    id = left.id,
                    value = TextFieldValue(merged, TextRange(merged.length))
                )
                editorBlocks.removeAt(idx)
                if (activeTextId == right.id) activeTextId = left.id
            }
        }
        syncSummary()
    }

    fun insertImagesAtCursor(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val imageCount = editorBlocks.count { it is EditorBlock.Image }
        val accepted = uris
            .distinct()
            .filter { uri -> editorBlocks.none { it is EditorBlock.Image && it.uri == uri } }
            .take((9 - imageCount).coerceAtLeast(0))
        if (accepted.isEmpty()) return
        var index = editorBlocks.indexOfFirst { it.id == activeTextId && it is EditorBlock.Text }
        if (index < 0) index = editorBlocks.indexOfLast { it is EditorBlock.Text }
        val current = editorBlocks.getOrNull(index) as? EditorBlock.Text
        val value = current?.value ?: TextFieldValue("")
        val rawStart = value.selection.start.coerceIn(0, value.text.length)
        val rawEnd = value.selection.end.coerceIn(0, value.text.length)
        val start = minOf(rawStart, rawEnd)
        val end = maxOf(rawStart, rawEnd)
        val before = value.text.substring(0, start)
        val after = value.text.substring(end)
        var insertAt: Int
        if (current != null) {
            if (before.isEmpty()) {
                editorBlocks.removeAt(index)
                insertAt = index
            } else {
                editorBlocks[index] = EditorBlock.Text(
                    id = current.id,
                    value = TextFieldValue(before, TextRange(before.length))
                )
                insertAt = index + 1
            }
        } else {
            insertAt = editorBlocks.size
        }
        accepted.forEach { uri ->
            editorBlocks.add(insertAt, EditorBlock.Image(nextBlockId++.toLong(), uri))
            insertAt++
        }
        val trailing = EditorBlock.Text(
            id = nextBlockId++.toLong(),
            value = TextFieldValue(after, TextRange(0))
        )
        editorBlocks.add(insertAt, trailing)
        activeTextId = trailing.id
        syncSummary()
        requestSummaryFocus++
    }

    val inlineImagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        insertImagesAtCursor(uris)
    }
    LaunchedEffect(requestSummaryFocus) {
        if (requestSummaryFocus > 0) {
            delay(60)
            runCatching { summaryFocus.requestFocus() }
            summaryKeyboard?.show()
        }
    }
    // 输入或键盘弹出时，把光标所在行滚到底部存草稿 / 发布栏上方，保证最后输入的文字始终可见并留有间距。
    LaunchedEffect(
        activeTextId,
        activeEditorText?.value?.text,
        activeEditorText?.value?.selection,
        imeVisible,
        requestSummaryFocus
    ) {
        delay(45)
        bringCursorIntoView(activeTextLayout)
    }
    // 插入图片或键盘弹出时布局会连续变化，多次校正滚动位置，确保图片下方的新输入框始终露出并留出间距。
    LaunchedEffect(activeTextId, requestSummaryFocus, imeVisible) {
        if (requestSummaryFocus > 0 || imeVisible) {
            delay(100)
            bringCursorIntoView(activeTextLayout)
            delay(220)
            bringCursorIntoView(activeTextLayout)
            delay(260)
            bringCursorIntoView(activeTextLayout)
            delay(300)
            bringCursorIntoView(activeTextLayout)
        }
    }
    // 社区选择用底部弹层。
    var communitySheet by remember { mutableStateOf(false) }
    val metaScroll = rememberScrollState()
    val context = LocalContext.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 顶栏：仿小红书发布页——左侧返回箭头；打字弹出键盘时右上角出现「存草稿 + 发布」胶囊
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .noRippleClickable { onBack() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "返回",
                        tint = Ink,
                        modifier = Modifier
                            .size(44.dp)
                            .rotate(180f)
                    )
                }
                Spacer(Modifier.weight(1f))
                if (imeVisible) {
                    Box(
                        modifier = Modifier
                            .height(32.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFFF2F2F2))
                            .noRippleClickable { onSaveDraft() }
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("存草稿", color = Ink, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .height(32.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(XhsRed)
                            .noRippleClickable {
                            onPublish(editorBlocks.toList())
                        }
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("发布", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(metaScroll)
                    .padding(horizontal = 16.dp)
            ) {
                // ---------------- 图片区：写想法生成的封面图 + 相册图片 + 浅灰加号 ----------------
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    coverPages.forEachIndexed { index, page ->
                        CoverCard(
                            text = page,
                            style = coverStyle,
                            variant = coverVariant,
                            page = index,
                            pageCount = coverPages.size,
                            modifier = Modifier
                                .height(116.dp)
                                .aspectRatio(0.75f)
                                .clip(RoundedCornerShape(10.dp))
                        )
                    }
                    images.forEach { uri ->
                        Box(
                            modifier = Modifier
                                .size(116.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(CardWhite)
                        ) {
                            LocalImageThumb(uri = uri, modifier = Modifier.fillMaxSize())
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(5.dp)
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(Color(0x99000000))
                                    .noRippleClickable { onRemoveImage(uri) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "移除图片",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(116.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFF5F5F5))
                            .noRippleClickable { onPickImages() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "添加图片",
                            tint = Color(0xFFBDBDBD),
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))
                // ---------------- 标题：无边框，加高输入区域 ----------------
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 60.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    BasicTextField(
                        value = title,
                        onValueChange = onTitleChange,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        textStyle = TextStyle(fontSize = 24.sp, color = Ink, fontWeight = FontWeight.Bold),
                        cursorBrush = SolidColor(XhsRed),
                        decorationBox = { inner ->
                            Box(contentAlignment = Alignment.CenterStart) {
                                if (title.isEmpty()) {
                                    Text(
                                        text = "添加标题",
                                        color = Color(0xFFC4C4C4),
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                inner()
                            }
                        }
                    )
                }

                Spacer(Modifier.height(10.dp))
                // ---------------- 展开说说：图文按光标位置交错排列，图片前后都能继续输入 ----------------
                val onlyEmptyText = editorBlocks.size == 1 &&
                    (editorBlocks.firstOrNull() as? EditorBlock.Text)?.value?.text?.isEmpty() == true
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 150.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (onlyEmptyText) Modifier.heightIn(min = 150.dp) else Modifier)
                    ) {
                        if (onlyEmptyText) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "展开说说",
                                    color = Color(0xFFBDBDBD),
                                    fontSize = 17.sp,
                                    lineHeight = 27.sp
                                )
                                Spacer(Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Rounded.Mic,
                                    contentDescription = null,
                                    tint = Color(0xFFBDBDBD),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.fillMaxWidth()) {
                            editorBlocks.forEach { block ->
                                when (block) {
                                    is EditorBlock.Text -> {
                                        if (block.id == activeTextId) {
                                            BasicTextField(
                                                value = block.value,
                                                onValueChange = { newValue ->
                                                    val i = editorBlocks.indexOfFirst { it.id == block.id }
                                                    if (i >= 0) {
                                                        editorBlocks[i] = block.copy(value = newValue)
                                                    }
                                                    syncSummary()
                                                },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .bringIntoViewRequester(summaryBringIntoView)
                                                    .padding(bottom = 18.dp)
                                                    .focusRequester(summaryFocus),
                                                textStyle = TextStyle(fontSize = 17.sp, lineHeight = 27.sp, color = Ink),
                                                cursorBrush = SolidColor(XhsRed),
                                                onTextLayout = { layout ->
                                                    activeTextLayout = layout
                                                    bringCursorIntoView(layout)
                                                    summaryScope.launch {
                                                        delay(120)
                                                        bringCursorIntoView(activeTextLayout)
                                                    }
                                                }
                                            )
                                        } else {
                                            Text(
                                                text = block.value.text.ifEmpty { " " },
                                                color = Ink,
                                                fontSize = 17.sp,
                                                lineHeight = 27.sp,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .noRippleClickable {
                                                        activeTextId = block.id
                                                        requestSummaryFocus++
                                                    }
                                            )
                                        }
                                    }
                                    is EditorBlock.Image -> {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(112.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(CardWhite)
                                            ) {
                                                LocalImageThumb(uri = block.uri, modifier = Modifier.fillMaxSize())
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(5.dp)
                                                        .size(22.dp)
                                                        .clip(CircleShape)
                                                        .background(Color(0x99000000))
                                                        .noRippleClickable { removeEditorImage(block.id) },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Close,
                                                        contentDescription = "移除正文图片",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(14.dp)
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

                if (links.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        links.forEach { item ->
                            LinkCard(
                                text = item,
                                onClick = { openNetdiskLink(context, item) },
                                onRemove = { onRemoveLink(item) }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                // ---------------- 图片 / 网盘：放在话题上方 ----------------
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .height(36.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xFFF5F5F5))
                            .noRippleClickable { inlineImagePicker.launch("image/*") }
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoLibrary,
                            contentDescription = "插入图片",
                            tint = InkSoft,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("图片", color = InkSoft, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    }
                    Row(
                        modifier = Modifier
                            .height(36.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xFFF5F5F5))
                            .noRippleClickable { linkDialogOpen = true }
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Cloud,
                            contentDescription = "添加网盘链接",
                            tint = InkSoft,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("网盘", color = InkSoft, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(0.6.dp)
                        .background(Color(0xFFEDEDED))
                )
                Spacer(Modifier.height(4.dp))
                // ---------------- 话题：跟社区一样的纯文字功能提醒，不做胶囊外壳、不折叠 ----------------
                val topicFocus = remember { FocusRequester() }
                val keyboard = LocalSoftwareKeyboardController.current
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .noRippleClickable {
                            // 点话题行只聚焦输入框；光标在前，直接输入话题名称，# 由系统自动补在前面
                            topicFocus.requestFocus()
                            keyboard?.show()
                        },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "#",
                        color = InkSoft,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.width(21.dp),
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(text = "话题", color = Ink, fontSize = 17.sp, modifier = Modifier.weight(1f))
                    if (topics.isNotEmpty()) {
                        Text("${topics.size}/4", color = InkFaint, fontSize = 15.5.sp)
                    }
                }

                // ---------------- 话题输入 + 已选话题 + 推荐选择 ----------------
                run {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFF5F5F5))
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (topics.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .horizontalScroll(rememberScrollState())
                                        .padding(end = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    topics.forEach { topic ->
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(Color(0xFFFFECEF))
                                                .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "#$topic",
                                                color = XhsRed,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                            Spacer(Modifier.width(2.dp))
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(CircleShape)
                                                    .noRippleClickable { onRemoveTopic(topic) },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = "删除话题 $topic",
                                                    tint = XhsRed,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            val topicSentinel = "\u200B"
                            val fieldValue = if (topicInput.isEmpty() && topics.isNotEmpty()) topicSentinel else topicInput
                            Box(modifier = Modifier.weight(1f)) {
                                if (fieldValue.isEmpty()) {
                                    Text("输入话题名称，如 吃瓜", color = InkGhost, fontSize = 15.sp)
                                }
                                BasicTextField(
                                    value = fieldValue,
                                    onValueChange = { raw ->
                                        if (topicInput.isEmpty() && topics.isNotEmpty() && raw.length < fieldValue.length) {
                                            // 输入框已空时按退格：删掉最后一个话题。
                                            onRemoveTopic(topics.last())
                                        } else {
                                            // 直接输入话题名称即可；# 由系统统一加在话题前面，不需要用户自己敲
                                            val clean = raw.replace(topicSentinel, "").replace("#", "")
                                            onTopicInputChange(clean)
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(topicFocus),
                                    singleLine = true,
                                    textStyle = TextStyle(fontSize = 15.sp, color = Ink),
                                    cursorBrush = SolidColor(XhsRed)
                                )
                            }
                        }
                    }
                    // 推荐话题：没写关键词时给热门话题，写了关键词就按关键词筛选。
                    val keyword = topicInput.trim().trimStart('#')
                    val recs = topicSuggestions
                        .filter { it !in topics && (keyword.isEmpty() || it.contains(keyword, ignoreCase = true)) }
                        .take(6)
                    val showCustom = keyword.isNotEmpty() && keyword !in topics && recs.none { it.equals(keyword, ignoreCase = true) }
                    if (recs.isNotEmpty() || showCustom) {
                        Spacer(Modifier.height(8.dp))
                        if (keyword.isEmpty()) {
                            Text("热门话题", color = InkGhost, fontSize = 12.5.sp)
                            Spacer(Modifier.height(6.dp))
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (showCustom) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(Color(0xFFFFECEF))
                                        .noRippleClickable {
                                            onAddTopic(keyword)
                                            onTopicInputChange("")
                                        }
                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("#$keyword", color = XhsRed, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                    Spacer(Modifier.width(4.dp))
                                    Text("新建", color = XhsRed, fontSize = 11.sp)
                                }
                            }
                            recs.forEach { suggestion ->
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(Color(0xFFF5F5F5))
                                        .noRippleClickable {
                                            onAddTopic(suggestion)
                                            onTopicInputChange("")
                                            topicFocus.requestFocus()
                                        }
                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("#$suggestion", color = InkSoft, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(0.6.dp)
                        .background(Color(0xFFEDEDED))
                )

                // ---------------- 社区：点一下弹出底部选择 ----------------
                val selectedCommunityName = communities.firstOrNull { it.first == communityId }?.second
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .noRippleClickable { communitySheet = !communitySheet },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Groups,
                        contentDescription = null,
                        tint = InkSoft,
                        modifier = Modifier.size(21.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(text = "社区", color = Ink, fontSize = 17.sp, modifier = Modifier.weight(1f))
                    Text(
                        text = selectedCommunityName ?: "选择社区",
                        color = if (selectedCommunityName != null) InkFaint else Color(0xFFB5B5B5),
                        fontSize = 15.5.sp
                    )
                    Spacer(Modifier.width(2.dp))
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "选择社区",
                        tint = Color(0xFFB5B5B5),
                        modifier = Modifier
                            .size(22.dp)
                            .rotate(if (communitySheet) 90f else 0f)
                    )
                }

                // 底部留白
                Spacer(Modifier.height(20.dp))
            }

            // ---------------- 固定底栏上方分割线 ----------------
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(0.6.dp)
                    .background(Color(0xFFEDEDED))
            )

            // ---------------- 固定底栏：存草稿 + 发布笔记 ----------------
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(100.dp)
                        .height(44.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color.White)
                        .border(1.dp, Color(0xFFE0E0E0), RoundedCornerShape(22.dp))
                        .noRippleClickable { onSaveDraft() },
                    contentAlignment = Alignment.Center
                ) {
                    Text("存草稿", color = Ink, fontSize = 15.5.sp)
                }
                Spacer(Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(XhsRed)
                        .noRippleClickable {
                        onPublish(editorBlocks.toList())
                    },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "发布帖子",
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // 社区选择：底部弹层，列出全部社区，点一下即选中并收起
        if (communitySheet) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Color(0x66000000))
                    .noRippleClickable { communitySheet = false }
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                    .background(Color.White)
                    .noRippleClickable { }
                    .padding(top = 8.dp, bottom = 18.dp)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(36.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color(0xFFE0E0E0))
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "选择社区",
                        color = Ink,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .noRippleClickable { communitySheet = false },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "关闭",
                            tint = InkSoft,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    communities.forEach { (id, name) ->
                        val active = id == communityId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) Color(0xFFFFECEF) else Color(0xFFF5F5F5))
                                .noRippleClickable {
                                    onCommunityChange(id)
                                    communitySheet = false
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = name,
                                color = if (active) XhsRed else Ink,
                                fontSize = 16.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                modifier = Modifier.weight(1f)
                            )
                            if (active) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "已选择",
                                    tint = XhsRed,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (linkDialogOpen) {
            AlertDialog(
                onDismissRequest = {
                    onLinkInputChange("")
                    linkDialogOpen = false
                },
                containerColor = Color.White,
                shape = RoundedCornerShape(16.dp),
                title = {
                    Text("添加网盘链接", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                },
                text = {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFF5F5F5))
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        BasicTextField(
                            value = linkInput,
                            onValueChange = onLinkInputChange,
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            textStyle = TextStyle(fontSize = 15.sp, color = Ink),
                            cursorBrush = SolidColor(XhsRed),
                            decorationBox = { inner ->
                                Box {
                                    if (linkInput.isEmpty()) {
                                        Text("粘贴百度网盘 / 夸克 / 阿里云盘链接", color = Color(0xFFB0B0B0), fontSize = 15.sp)
                                    }
                                    inner()
                                }
                            }
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        val clean = linkInput.trim()
                        if (clean.isNotEmpty()) {
                            onAddLink(clean)
                            onLinkInputChange("")
                            linkDialogOpen = false
                        }
                    }) {
                        Text("确认", color = XhsRed, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = {
                        onLinkInputChange("")
                        linkDialogOpen = false
                    }) {
                        Text("取消", color = InkSoft, fontSize = 15.sp)
                    }
                }
            )
        }
    }
}

/** 小红书工具胶囊（# 话题 / 网盘等）。 */
@Composable
private fun XhsToolPill(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    active: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .height(38.dp)
            .clip(RoundedCornerShape(19.dp))
            .background(if (active) Color(0xFFECECEC) else Color(0xFFF5F5F5))
            .noRippleClickable { onClick() }
            .padding(horizontal = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Ink,
                modifier = Modifier.size(17.dp)
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(text = text, color = Ink, fontSize = 15.5.sp)
    }
}

private fun normalizeNetdiskLink(raw: String): String {
    val input = raw.trim()
    if (input.isEmpty()) return ""
    val withScheme = Regex("""https?://[^\s]+""").find(input)?.value
    val bare = Regex("""(?:[A-Za-z0-9-]+\.)+[A-Za-z]{2,}/[^\s]+""").find(input)?.value
    val candidate = withScheme ?: bare?.let { "https://$it" } ?: input
    val normalized = if (candidate.startsWith("http://") || candidate.startsWith("https://")) candidate else "https://$candidate"
    return normalized.trimEnd('，', '。', '；', '）', ')', '”', '’')
}

private fun openNetdiskLink(context: Context, raw: String) {
    val url = normalizeNetdiskLink(raw)
    if (url.isBlank()) return
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        try {
            val fallback = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://www.baidu.com/s?wd=" + Uri.encode(url))
            ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            context.startActivity(fallback)
        } catch (_: Exception) {
        }
    }
}

/** 网盘链接卡片：点击卡片打开链接，右侧红叉删除。 */
@Composable
private fun LinkCard(text: String, onClick: () -> Unit, onRemove: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFFF7F7F7))
            .noRippleClickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "网盘",
            color = XhsRed,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFFFFECEF))
                .padding(horizontal = 8.dp, vertical = 4.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = text,
            color = InkSoft,
            fontSize = 15.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = "打开",
            color = XhsRed,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(Color(0xFFE3E3E3))
                .noRippleClickable { onRemove() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "删除网盘链接",
                tint = InkSoft,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

/** 本机图片缩略图：不引第三方图片库，直接按需解码 Uri。 */
@Composable
private fun LocalImageThumb(uri: Uri, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(initialValue = null, key1 = uri) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, bounds)
                }
                var sample = 1
                while (bounds.outWidth / (sample * 2) >= 320 && sample < 16) sample *= 2
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, opts)
                }?.asImageBitmap()
            }.getOrNull()
        }
    }
    Box(modifier = modifier.background(CreamDeep), contentAlignment = Alignment.Center) {
        val image = bitmap
        if (image != null) {
            Image(
                bitmap = image,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text("图片", color = InkGhost, fontSize = 11.sp)
        }
    }
}

/** 把展开说说里插入的图片复制到应用私有目录，发帖后即使相册授权失效也能继续显示。 */
private fun copyInlineImagesToFiles(context: Context, uris: List<Uri>): Map<Uri, String> {
    if (uris.isEmpty()) return emptyMap()
    val dir = File(context.filesDir, "published_images").apply { mkdirs() }
    val stamp = System.currentTimeMillis()
    val result = linkedMapOf<Uri, String>()
    uris.distinct().forEachIndexed { index, uri ->
        runCatching {
            val target = File(dir, "inline_${stamp}_$index.img")
            val copied = context.contentResolver.openInputStream(uri)?.use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
                true
            } ?: false
            if (copied && target.length() > 0L) result[uri] = target.absolutePath
        }
    }
    return result
}

// ---------------------------------------------------------------------------
// 封面卡片：8 套小红书风卡片（基础 / 插图 / 美漫 / 涂鸦 / 边框 / 清新 / 备忘 / 简约）
// ---------------------------------------------------------------------------

private data class CoverScheme(
    val bg: List<Color>,
    val fg: Color,
    val accent: Color,
    val quote: Color
)

private fun coverScheme(style: Int, variant: Int): CoverScheme {
    val v = ((variant % 2) + 2) % 2
    return when (style) {
        0 -> if (v == 0) CoverScheme(
            listOf(Color(0xFF7A7A7A), Color(0xFF5D5D5D)),
            Color.White, Color(0xFF8F8F8F), Color(0xFF909090)
        ) else CoverScheme(
            listOf(Color(0xFF35445C), Color(0xFF202B3C)),
            Color(0xFFF3F3F3), Color(0xFF55688A), Color(0xFF5C6E8C)
        )
        1 -> if (v == 0) CoverScheme(
            listOf(Color(0xFFFDF8EC), Color(0xFFF7EFD9)),
            Color(0xFF3B3324), Color(0xFFE7B877), Color(0xFFE0D2B8)
        ) else CoverScheme(
            listOf(Color(0xFFF4F8FF), Color(0xFFE3EEFF)),
            Color(0xFF233A5E), Color(0xFF7FA8E8), Color(0xFFB9CFF0)
        )
        2 -> if (v == 0) CoverScheme(
            listOf(Color(0xFFE1EEFB), Color(0xFFC9DDF2)),
            Color(0xFF1F2B46), Color(0xFF4D7CFE), Color(0xFF9DB9E8)
        ) else CoverScheme(
            listOf(Color(0xFFFFF1E2), Color(0xFFFFE1C2)),
            Color(0xFF4A2D12), Color(0xFFFF7A3D), Color(0xFFE8B48E)
        )
        3 -> if (v == 0) CoverScheme(
            listOf(Color(0xFFFCFCFC), Color(0xFFF2F2F2)),
            Color(0xFF232323), Color(0xFF6FC47C), Color(0xFFCFCFCF)
        ) else CoverScheme(
            listOf(Color(0xFFFFF8E8), Color(0xFFFFEFC8)),
            Color(0xFF2C2C2C), Color(0xFFF08A4B), Color(0xFFD9CBA8)
        )
        4 -> if (v == 0) CoverScheme(
            listOf(Color(0xFFFFFFFF), Color(0xFFFFFFFF)),
            Color(0xFF2D5BFF), Color(0xFF3F7CFF), Color(0xFFDCE5FF)
        ) else CoverScheme(
            listOf(Color(0xFFFFFFFF), Color(0xFFFFFFFF)),
            Color(0xFF1F8F6B), Color(0xFF2BA97C), Color(0xFFD5EFE5)
        )
        5 -> if (v == 0) CoverScheme(
            listOf(Color(0xFFEAF7F0), Color(0xFFD5EEE1)),
            Color(0xFF27503F), Color(0xFF8FCBAF), Color(0xFFBEDFCF)
        ) else CoverScheme(
            listOf(Color(0xFFF0F1FA), Color(0xFFDDE0F5)),
            Color(0xFF333A66), Color(0xFF9CA3DE), Color(0xFFC9CDEE)
        )
        6 -> if (v == 0) CoverScheme(
            listOf(Color(0xFFFCF4E1), Color(0xFFF6E9CB)),
            Color(0xFF57452A), Color(0xFFE5C27B), Color(0xFFD9C6A0)
        ) else CoverScheme(
            listOf(Color(0xFFFDEFF1), Color(0xFFF8DCE1)),
            Color(0xFF5E3138), Color(0xFFE79AA8), Color(0xFFE5B8C0)
        )
        else -> if (v == 0) CoverScheme(
            listOf(Color(0xFFFFFFFF), Color(0xFFFFFFFF)),
            Color(0xFF2B2B2B), Color(0xFFDCDCDC), Color(0xFF8A8A8A)
        ) else CoverScheme(
            listOf(Color(0xFFFBFBF7), Color(0xFFF4F3EC)),
            Color(0xFF2B2B2B), Color(0xFFCFCDBF), Color(0xFF9A9684)
        )
    }
}

@Composable
internal fun CoverCard(
    text: String,
    style: Int,
    variant: Int = 0,
    page: Int = 0,
    pageCount: Int = 1,
    modifier: Modifier = Modifier,
    maxFontRatio: Float = 0.24f,
    cornerRadius: Dp = 12.dp
) {
    val s = ((style % 8) + 8) % 8
    val scheme = coverScheme(s, variant)
    BoxWithConstraints(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(Brush.linearGradient(scheme.bg))
    ) {
        val wDp = (if (maxWidth.value.isFinite()) maxWidth.value else maxHeight.value * 0.75f).dp
        val hDpValue = if (maxHeight.value.isFinite()) maxHeight.value else wDp.value * 1.3333f
        // 各风格的装饰层
        when (s) {
            0 -> {
                // 基础：左上大引号 + 右下短横线
                Text(
                    text = "“",
                    color = scheme.quote,
                    fontSize = (wDp.value * 0.07f).coerceIn(11f, 44f).sp,
                    lineHeight = (wDp.value * 0.085f).coerceIn(13f, 52f).sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = wDp * 0.07f, top = wDp * 0.04f)
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = wDp * 0.08f, bottom = wDp * 0.08f)
                        .size(width = (wDp * 0.075f).coerceAtLeast(5.dp), height = (wDp * 0.012f).coerceAtLeast(1.5.dp))
                        .background(scheme.quote, RoundedCornerShape(2.dp))
                )
            }
            1 -> IllustrationDecor(scheme)
            2 -> ComicDecor(scheme)
            3 -> DoodleDecor(scheme)
            4 -> FrameDecor(scheme, wDp)
            5 -> FreshDecor(scheme)
            6 -> MemoDecor(scheme)
            else -> MinimalDecor(scheme)
        }
        // 文字层：像小红书一样按宽度自动排版——能一行显示就一行，放不下再换行并相应缩小字号
        val layout = coverTextLayout(text, wDp.value, maxFontRatio, hDpValue)
        val lines = layout.first
        val base = layout.second
        val wrapped = lines.joinToString("\n")
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = (wDp * 0.12f).coerceAtLeast(10.dp), vertical = 8.dp)
        ) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = wrapped,
                    color = scheme.fg,
                    fontSize = base.sp,
                    lineHeight = (base * 1.44f).sp,
                    letterSpacing = (base * 0.02f).sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 12,
                    softWrap = false,
                    overflow = TextOverflow.Clip,
                    textAlign = TextAlign.Start,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (pageCount > 1) {
                Text(
                    text = "${page + 1} / $pageCount",
                    color = scheme.quote,
                    fontSize = (base * 0.14f).coerceIn(8f, 13f).sp,
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }
    }
}

@Composable
private fun IllustrationDecor(scheme: CoverScheme) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        // 右下暖色山丘
        drawCircle(
            color = scheme.accent.copy(alpha = 0.28f),
            radius = w * 0.42f,
            center = Offset(w * 0.86f, h * 0.98f)
        )
        drawCircle(
            color = scheme.accent.copy(alpha = 0.38f),
            radius = w * 0.30f,
            center = Offset(w * 0.12f, h * 1.02f)
        )
        // 右上小太阳
        drawCircle(
            color = scheme.accent.copy(alpha = 0.55f),
            radius = w * 0.075f,
            center = Offset(w * 0.83f, h * 0.11f)
        )
    }
}

@Composable
private fun ComicDecor(scheme: CoverScheme) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        // 右上角网点
        val r = w * 0.016f
        val gap = w * 0.052f
        for (row in 0..4) {
            for (col in 0..4) {
                val x = w - w * 0.05f - col * gap - (if (row % 2 == 1) gap / 2 else 0f)
                val y = h * 0.07f + row * gap
                if (x > w * 0.55f) {
                    drawCircle(color = scheme.accent.copy(alpha = 0.30f), radius = r, center = Offset(x, y))
                }
            }
        }
        // 左下角斜条纹
        val stroke = w * 0.012f
        repeat(4) { i ->
            val y = h * 0.93f - i * w * 0.04f
            drawLine(
                color = scheme.accent.copy(alpha = 0.25f),
                start = Offset(w * 0.06f, y),
                end = Offset(w * 0.32f, y - w * 0.09f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun DoodleDecor(scheme: CoverScheme) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val stroke = (w * 0.012f).coerceAtLeast(1.2f)
        val a = scheme.accent
        // 左上弯箭头
        drawLine(a.copy(alpha = 0.75f), Offset(w * 0.10f, h * 0.07f), Offset(w * 0.26f, h * 0.055f), stroke, StrokeCap.Round)
        drawLine(a.copy(alpha = 0.75f), Offset(w * 0.26f, h * 0.055f), Offset(w * 0.22f, h * 0.035f), stroke, StrokeCap.Round)
        drawLine(a.copy(alpha = 0.75f), Offset(w * 0.26f, h * 0.055f), Offset(w * 0.24f, h * 0.085f), stroke, StrokeCap.Round)
        // 右上波浪
        val y0 = h * 0.14f
        var x = w * 0.72f
        var up = true
        repeat(5) {
            val nx = x + w * 0.04f
            val ny = y0 + (if (up) -w * 0.035f else w * 0.035f)
            drawLine(a.copy(alpha = 0.55f), Offset(x, y0), Offset(nx, ny), stroke, StrokeCap.Round)
            x = nx
            up = !up
        }
        // 右下小圆圈
        drawCircle(a.copy(alpha = 0.55f), w * 0.05f, Offset(w * 0.84f, h * 0.86f), style = Stroke(stroke))
    }
}

@Composable
private fun FrameDecor(scheme: CoverScheme, wDp: Dp) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val inset = size.width * 0.055f
        val stroke = (size.width * 0.028f).coerceAtLeast(2f)
        drawRoundRect(
            color = scheme.accent,
            topLeft = Offset(inset, inset),
            size = Size(size.width - inset * 2, size.height - inset * 2),
            cornerRadius = CornerRadius(size.width * 0.055f, size.width * 0.055f),
            style = Stroke(width = stroke)
        )
    }
}

@Composable
private fun FreshDecor(scheme: CoverScheme) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        drawCircle(scheme.accent.copy(alpha = 0.35f), w * 0.30f, Offset(w * 0.93f, h * 0.06f))
        drawCircle(scheme.accent.copy(alpha = 0.28f), w * 0.22f, Offset(w * 0.02f, h * 0.96f))
        drawCircle(scheme.accent.copy(alpha = 0.20f), w * 0.12f, Offset(w * 0.88f, h * 0.93f))
    }
}

@Composable
private fun MemoDecor(scheme: CoverScheme) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val bandW = w * 0.36f
        val bandH = w * 0.11f
        drawRoundRect(
            color = scheme.accent.copy(alpha = 0.6f),
            topLeft = Offset(w * 0.55f, -bandH * 0.35f),
            size = Size(bandW, bandH + bandH * 0.35f),
            cornerRadius = CornerRadius(w * 0.02f, w * 0.02f)
        )
        // 左下角小点
        val r = w * 0.022f
        repeat(3) { i ->
            drawCircle(
                color = scheme.accent.copy(alpha = 0.5f),
                radius = r,
                center = Offset(w * 0.10f + i * w * 0.065f, size.height * 0.93f)
            )
        }
    }
}

@Composable
private fun MinimalDecor(scheme: CoverScheme) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val gap = size.height / 11f
        var y = gap
        while (y < size.height) {
            drawLine(
                color = scheme.accent.copy(alpha = 0.55f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.dp.toPx()
            )
            y += gap
        }
        // 左上角小色块
        drawRoundRect(
            color = scheme.quote.copy(alpha = 0.55f),
            topLeft = Offset(size.width * 0.07f, size.height * 0.05f),
            size = Size(size.width * 0.12f, size.height * 0.014f),
            cornerRadius = CornerRadius(4f, 4f)
        )
    }
}

// ---------------------------------------------------------------------------
// 常量与工具函数
// ---------------------------------------------------------------------------

/** 小红书品牌红。 */
private val XhsRed = Color(0xFFFF2442)

private const val COVER_CHARS_PER_LINE = 6
private const val COVER_LINES_PER_PAGE = 5
private const val COVER_MAX_CHARS_PER_LINE = 7

/**
 * 按字数自适应折行（小红书式）：每行最多 7 个字，按总字数算出需要的行数（最多 5 行），
 * 再把字尽量平均分配到每一行，避免最后一行只剩一两个字的孤行。
 * 例：21 字 → 3 行 7/7/7；25 字 → 4 行 6/6/6/7；30 字 → 5 行 6/6/6/6/6。
 */
private fun coverBalancedLines(flat: String, maxCharsPerLine: Int = COVER_MAX_CHARS_PER_LINE, maxLines: Int = COVER_LINES_PER_PAGE): List<String> {
    val n = flat.length
    if (n == 0) return listOf("")
    val lineCount = minOf(maxLines, (n + maxCharsPerLine - 1) / maxCharsPerLine).coerceAtLeast(1)
    val capacity = maxCharsPerLine * maxLines
    val text = if (n > capacity) flat.substring(0, capacity) else flat
    val count = lineCount
    val base = text.length / count
    val extra = text.length % count
    val lines = mutableListOf<String>()
    var pos = 0
    for (i in 0 until count) {
        val len = base + if (i >= count - extra) 1 else 0
        if (len > 0) {
            lines.add(text.substring(pos, pos + len))
            pos += len
        }
    }
    return lines.ifEmpty { listOf("") }
}

/**
 * 封面文字排版：固定「一行 6 个字、一页 5 行」。
 * 行数由字数硬性决定，字号取不超过 66% 卡片宽度、且所有行都能放进宽度和高度里的最大值。
 * 返回：每行文本 + 字号（dp）。
 */
private fun coverTextLayout(
    rawText: String,
    cardWidthDp: Float,
    maxFontRatio: Float = 0.24f,
    cardHeightDp: Float = cardWidthDp * 1.3333f
): Pair<List<String>, Float> {
    // 分页标签里的换行只是排版符，先去掉再按每行 6 字重新排，避免把换行当成空格
    val flat = rawText.replace("\r", "").replace("\n", "")
        .replace(Regex(" +"), " ").trim()
    val maxFont = (cardWidthDp * maxFontRatio).coerceAtLeast(7f)
    val maxWidth = cardWidthDp * 0.76f
    val maxHeight = cardHeightDp * 0.80f
    if (flat.isEmpty()) return Pair(listOf(""), (cardWidthDp * 0.117f).coerceAtLeast(7f))
    // 像小红书一样按字数自适应：先按每行最多 7 字算需要几行，再把字数尽量均匀分到各行，
    // 避免出现“最后一行只剩一两个字”的孤行；行数最多 5 行
    val lines = coverBalancedLines(flat)
    fun unitW(c: Char): Float = when {
        c == ' ' -> 0.30f
        c.code < 128 -> 0.60f
        else -> 1.02f
    }
    val maxLineUnits = lines.maxOf { line ->
        var w = 0f
        for (ch in line) w += unitW(ch)
        w
    }.coerceAtLeast(1f)
    val fitByWidth = maxWidth / maxLineUnits
    val fitByHeight = maxHeight / (lines.size * 1.42f)
    val font = minOf(maxFont, fitByWidth, fitByHeight).coerceAtLeast(6.5f)
    return Pair(lines, font)
}

/** 把正文按「一行 6 字、一页 5 行」切成封面页，每页内部用换行符固定分行。 */
internal fun coverPagesOf(text: String): List<String> {
    val flat = text.replace("\r", "").replace("\n", " ")
        .replace(Regex(" +"), " ")
        .trim()
    if (flat.isEmpty()) return listOf("")
    val capacity = COVER_CHARS_PER_LINE * COVER_LINES_PER_PAGE
    return flat.chunked(capacity).map { page ->
        coverBalancedLines(page).joinToString("\n")
    }
}

/** 旧帖子按 8 字/行存了封面页：渲染时按新规则（6 字/行、5 行/页）重新分页。 */
internal fun coverRepaginate(labels: List<String>): List<String> =
    coverPagesOf(labels.joinToString("") { it.replace("\n", "") })

private fun displayNameOf(context: Context, uri: Uri): String {
    var name = "已选择的文件"
    runCatching {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) {
                val value = cursor.getString(idx)
                if (!value.isNullOrBlank()) name = value
            }
        }
    }
    return name
}