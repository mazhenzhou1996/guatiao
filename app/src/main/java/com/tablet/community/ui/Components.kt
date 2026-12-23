package com.tablet.community.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tablet.community.BuildConfig
import com.tablet.community.core.VideoAttachment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

// ---------------------------------------------------------------------------
// 文本与时间格式化
// ---------------------------------------------------------------------------

fun formatRelativeTime(timestamp: Long, now: Long = System.currentTimeMillis()): String {
    val diff = (now - timestamp).coerceAtLeast(0L)
    return when {
        diff < 60_000L -> "刚刚"
        diff < 3_600_000L -> "${diff / 60_000L} 分钟前"
        diff < 86_400_000L -> "${diff / 3_600_000L} 小时前"
        diff < 7 * 86_400_000L -> "${diff / 86_400_000L} 天前"
        else -> DateTimeFormatter.ofPattern("MM-dd", Locale.CHINA)
            .format(Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()))
    }
}

fun formatDateTime(timestamp: Long): String =
    DateTimeFormatter.ofPattern("MM-dd HH:mm", Locale.CHINA)
        .format(Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()))

fun formatFullDateTime(timestamp: Long): String =
    DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.CHINA)
        .format(Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()))

fun formatCount(count: Int): String = when {
    count >= 10_000 -> String.format(Locale.CHINA, "%.1f万", count / 10_000f)
    else -> count.toString()
}

fun formatSeeds(amount: Int): String = if (amount > 0) "+$amount" else amount.toString()

fun formatRating(value: Double): String = String.format(Locale.CHINA, "%.1f", value)

// ---------------------------------------------------------------------------
// 基础标识：头像、测试标识、标签
// ---------------------------------------------------------------------------

@Composable
fun InitialAvatar(
    name: String,
    palette: Int,
    size: Dp,
    modifier: Modifier = Modifier,
    textColor: Color = Color.White,
    square: Boolean = false
) {
    val colors = coverPalette(palette)
    Box(
        modifier = modifier
            .size(size)
            .clip(if (square) RoundedCornerShape(size * 0.24f) else CircleShape)
            .background(Brush.linearGradient(listOf(colors[0], colors[1]))),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = name.trim().take(1).ifEmpty { "友" },
            color = textColor,
            fontWeight = FontWeight.Bold,
            fontSize = (size.value * 0.4f).sp,
            lineHeight = (size.value * 0.46f).sp
        )
    }
}

@Composable
fun TestBadge(
    text: String,
    background: Color = OrangeSoft,
    foreground: Color = OrangeDeep,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(background)
            .padding(horizontal = 6.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = foreground,
            fontSize = 10.sp,
            lineHeight = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

/** 种子数据标注“内测样本”，用户本机新写入数据标注“本机测试”。 */
@Composable
fun OriginBadge(isSeed: Boolean, modifier: Modifier = Modifier) {
    if (isSeed) {
        TestBadge("内测样本", OrangeSoft, OrangeDeep, modifier)
    } else {
        TestBadge("本机测试", GreenSoft, Green, modifier)
    }
}

@Composable
fun AppTag(
    text: String,
    modifier: Modifier = Modifier,
    background: Color = Color(0xFFF3EFE8),
    foreground: Color = InkSoft
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .background(background)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            color = foreground,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
fun FilterChipPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    count: Int? = null
) {
    val background = if (selected) Ink else CardWhite
    val foreground = if (selected) Color.White else InkSoft
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(background)
            .border(1.dp, if (selected) Ink else Line, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = text, color = foreground, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1)
        if (count != null) {
            Spacer(Modifier.width(5.dp))
            Text(
                text = count.toString(),
                color = if (selected) OrangeLight else InkFaint,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

// ---------------------------------------------------------------------------
// 本地绘制的测试配图 / 视频占位
// ---------------------------------------------------------------------------

private val networkImageCache = mutableMapOf<String, ImageBitmap>()

@Composable
fun NetworkImage(
    url: String,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    contentScale: ContentScale = ContentScale.Crop,
    backgroundColor: Color = Color(0xFFF2F2F2)
) {
    val isLocalFile = url.startsWith("/") || url.startsWith("file://")
    val localPath = if (url.startsWith("file://")) url.removePrefix("file://") else url
    val fullUrl = if (url.startsWith("http://") || url.startsWith("https://")) url else BuildConfig.API_BASE + url
    val cacheKey = if (isLocalFile) "local:$localPath" else fullUrl
    var bitmap by remember(cacheKey) { mutableStateOf(networkImageCache[cacheKey]) }
    LaunchedEffect(cacheKey) {
        if (bitmap == null) {
            val loaded = withContext(Dispatchers.IO) {
                if (isLocalFile) {
                    runCatching {
                        android.graphics.BitmapFactory.decodeFile(localPath)?.asImageBitmap()
                    }.getOrNull()
                } else {
                    runCatching {
                        val conn = (URL(fullUrl).openConnection() as HttpURLConnection).apply {
                            connectTimeout = 8000
                            readTimeout = 12000
                            instanceFollowRedirects = true
                        }
                        conn.inputStream.use { stream ->
                            android.graphics.BitmapFactory.decodeStream(stream)?.asImageBitmap()
                        }
                    }.getOrNull()
                }
            }
            if (loaded != null) {
                if (networkImageCache.size > 40) networkImageCache.clear()
                networkImageCache[cacheKey] = loaded
                bitmap = loaded
            }
        }
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(backgroundColor)
    ) {
        bitmap?.let {
            Image(
                bitmap = it,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = contentScale
            )
        }
    }
}

@Composable
fun QuestionCoverCard(
    title: String,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 12.dp,
    fontSize: TextUnit? = null,
    borderWidth: Dp = 2.5.dp
) {
    val clean = title.trim()
    val fs = fontSize ?: when {
        clean.length <= 12 -> 21.sp
        clean.length <= 20 -> 18.sp
        else -> 15.sp
    }
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .clip(shape)
            .background(Color.White)
            .border(borderWidth, Color(0xFF2F6BFF), shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = clean,
            color = Color(0xFF2F6BFF),
            fontSize = fs,
            lineHeight = (fs.value * 1.45f).sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 6,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun CoverArt(
    palette: Int,
    label: String,
    modifier: Modifier = Modifier,
    height: Dp = 140.dp,
    cornerRadius: Dp = 16.dp,
    videoDuration: String? = null,
    watermark: String = "测试配图",
    labelMaxLines: Int = 2,
    labelSize: TextUnit? = null,
    /** 文字卡片：把文字块整体放到图片正中（左右居中、上下居中），并收起底部暗角。 */
    centerLabel: Boolean = false,
    onClick: (() -> Unit)? = null,
    imageUrl: String? = null
) {
    if (!imageUrl.isNullOrBlank()) {
        var imgModifier = modifier.fillMaxWidth().height(height)
        if (onClick != null) imgModifier = imgModifier.clickable(onClick = onClick)
        NetworkImage(url = imageUrl, modifier = imgModifier, cornerRadius = cornerRadius)
        return
    }
    val colors = coverPalette(palette)
    val shape = RoundedCornerShape(cornerRadius)
    var base = modifier
        .height(height)
        .clip(shape)
        .background(Brush.linearGradient(colors))
    if (onClick != null) base = base.clickable(onClick = onClick)

    Box(modifier = base) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val frameR = if (cornerRadius.value <= 8f) CornerRadius.Zero else CornerRadius(18f, 18f)
            val blockR = if (cornerRadius.value <= 8f) CornerRadius.Zero else CornerRadius(8f, 8f)
            val w = size.width
            val h = size.height
            drawCircle(
                color = Color.White.copy(alpha = 0.16f),
                radius = h * 0.66f,
                center = Offset(w * 0.9f, h * 0.06f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.09f),
                radius = h * 0.44f,
                center = Offset(w * 0.08f, h * 0.98f)
            )
            // 象征“横屏平板”的线框与内容块。
            drawRoundRect(
                color = Color.White.copy(alpha = 0.2f),
                topLeft = Offset(w * 0.6f, h * 0.2f),
                size = Size(w * 0.31f, h * 0.56f),
                cornerRadius = frameR,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.5f)
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.12f),
                topLeft = Offset(w * 0.64f, h * 0.28f),
                size = Size(w * 0.1f, h * 0.3f),
                cornerRadius = blockR
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.18f),
                topLeft = Offset(w * 0.76f, h * 0.28f),
                size = Size(w * 0.11f, h * 0.12f),
                cornerRadius = blockR
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.18f),
                topLeft = Offset(w * 0.76f, h * 0.44f),
                size = Size(w * 0.11f, h * 0.24f),
                cornerRadius = blockR
            )
        }
        // 底部暗角，保证浅色渐变上的文字可读；文字居中时不需要这层。
        if (!centerLabel) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(height * 0.62f)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.46f))
                        )
                    )
            )
        }
        TestBadge(
            text = watermark,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp),
            background = Color.Black.copy(alpha = 0.28f),
            foreground = Color.White
        )
        Text(
            text = label,
            color = Color.White,
            fontSize = labelSize ?: if (height < 120.dp) 13.sp else 15.sp,
            lineHeight = (labelSize ?: if (height < 120.dp) 13.sp else 15.sp) * 1.45f,
            fontWeight = FontWeight.Bold,
            maxLines = labelMaxLines,
            overflow = TextOverflow.Ellipsis,
            textAlign = if (centerLabel) TextAlign.Center else TextAlign.Start,
            modifier = if (centerLabel) {
                Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp)
            } else {
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 12.dp, end = if (videoDuration != null) 68.dp else 12.dp, bottom = 11.dp)
            }
        )
        if (videoDuration != null) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.5f))
                    .padding(horizontal = 7.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(12.dp)
                )
                Spacer(Modifier.width(2.dp))
                Text(text = videoDuration, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun VideoHero(
    video: VideoAttachment,
    palette: Int,
    modifier: Modifier = Modifier,
    height: Dp = 196.dp
) {
    var showNotice by remember(video.testClipId) { mutableStateOf(false) }
    Column(modifier = modifier.fillMaxWidth()) {
        Box {
            CoverArt(
                palette = palette,
                label = video.title,
                modifier = Modifier.fillMaxWidth(),
                height = height,
                cornerRadius = 18.dp,
                videoDuration = video.duration,
                watermark = "内测视频占位",
                onClick = { showNotice = !showNotice }
            )
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.94f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "播放测试视频占位",
                    tint = Ink,
                    modifier = Modifier.size(34.dp)
                )
            }
        }
        if (showNotice) {
            Spacer(Modifier.height(8.dp))
            Surface(color = AmberSoft, shape = RoundedCornerShape(12.dp)) {
                Text(
                    text = "内测提示：视频播放为占位交互，未接入真实媒体文件、上传或播放器。",
                    color = Amber,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 按钮、标题、提示、对话框
// ---------------------------------------------------------------------------

@Composable
fun PrimaryActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    container: Color = Orange,
    contentColor: Color = Color.White,
    height: Dp = 44.dp
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(height),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = container,
            contentColor = contentColor,
            disabledContainerColor = Color(0xFFE7E1D8),
            disabledContentColor = InkGhost
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text = text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
fun SecondaryActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    contentColor: Color = Ink,
    borderColor: Color = Line,
    container: Color = Color.Transparent,
    height: Dp = 40.dp
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(height),
        shape = RoundedCornerShape(13.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = container,
            contentColor = contentColor,
            disabledContentColor = InkGhost
        ),
        border = BorderStroke(1.dp, if (enabled) borderColor else LineSoft),
        contentPadding = PaddingValues(horizontal = 13.dp, vertical = 0.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
        }
        Text(text = text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold, lineHeight = 20.sp)
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(text = subtitle, color = InkFaint, fontSize = 11.sp, lineHeight = 16.sp)
            }
        }
        if (trailing != null) trailing()
    }
}

@Composable
fun NoticeCard(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    background: Color = OrangeSoft,
    foreground: Color = OrangeDeep
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(background)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = foreground,
                modifier = Modifier
                    .padding(top = 1.dp)
                    .size(17.dp)
            )
            Spacer(Modifier.width(9.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = foreground, fontSize = 12.sp, fontWeight = FontWeight.Bold, lineHeight = 17.sp)
            if (body.isNotBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(text = body, color = foreground.copy(alpha = 0.86f), fontSize = 11.5.sp, lineHeight = 18.sp)
            }
        }
    }
}

@Composable
fun StarRatingDisplay(
    rating: Double,
    modifier: Modifier = Modifier,
    starSize: Dp = 14.dp,
    activeColor: Color = Color(0xFFF5A623),
    inactiveColor: Color = Color(0xFFDCD5CA)
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        for (index in 0 until 5) {
            val filled = rating >= index + 0.5
            Icon(
                imageVector = if (filled) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                contentDescription = null,
                tint = if (filled) activeColor else inactiveColor,
                modifier = Modifier.size(starSize)
            )
        }
    }
}

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(OrangeSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = Orange, modifier = Modifier.size(30.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text(text = title, color = Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(5.dp))
        Text(
            text = body,
            color = InkFaint,
            fontSize = 12.5.sp,
            lineHeight = 19.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        if (action != null) {
            Spacer(Modifier.height(14.dp))
            action()
        }
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    body: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismissText: String = "取消",
    confirmColor: Color = Orange,
    confirmContentColor: Color = Color.White
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardWhite,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(text = title, color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold, lineHeight = 26.sp)
        },
        text = {
            Text(text = body, color = InkSoft, fontSize = 13.sp, lineHeight = 21.sp)
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = confirmColor, contentColor = confirmContentColor),
                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                modifier = Modifier.height(40.dp)
            ) {
                Text(text = confirmText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = dismissText, color = InkSoft, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }
        }
    )
}

/** 带底部提示条的容器，用于右栏滚动内容与根布局复用。 */
@Composable
fun BoxScope.ScrimOverlay(visible: Boolean, onClick: () -> Unit) {
    if (visible) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(Color.Black.copy(alpha = 0.35f))
                .clickable(onClick = onClick)
        )
    }
}

@Composable
fun MenuLabel(text: String, color: Color = InkFaint, modifier: Modifier = Modifier) {
    Text(
        text = text,
        color = color,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.6.sp,
        modifier = modifier
    )
}

@Composable
fun ThinDivider(modifier: Modifier = Modifier, color: Color = LineSoft) {
    Box(modifier = modifier.fillMaxWidth().height(1.dp).background(color))
}

@Composable
fun SoftIconBadge(
    icon: ImageVector,
    background: Color,
    foreground: Color,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    iconSize: Dp = 19.dp
) {
    Box(
        modifier = modifier.size(size).clip(RoundedCornerShape(12.dp)).background(background),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = foreground, modifier = Modifier.size(iconSize))
    }
}

@Suppress("unused")
@Composable
private fun PreviewColorFilterUnused() {
    val unused: ColorFilter? = null
    if (unused != null) Spacer(Modifier.fillMaxSize())
}
