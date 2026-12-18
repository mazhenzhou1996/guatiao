package com.tablet.community.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tablet.community.CommunityViewModel

private val reportReasons = listOf(
    "垃圾广告",
    "辱骂攻击",
    "色情低俗",
    "违法违规",
    "侵犯隐私",
    "不实信息"
)

/**
 * 举报页：举报帖子或评论，选择原因后提交。
 */
@Composable
fun ReportPage(vm: CommunityViewModel) {
    if (!vm.reportVisible) return

    val comment = vm.reportedComment
    val post = vm.reportedPostId?.let { vm.state.post(it) }
    val key = comment?.id ?: post?.id ?: "none"

    var reason by remember(key) { mutableStateOf<String?>(null) }
    var extra by remember(key) { mutableStateOf("") }

    BackHandler { vm.closeReport() }

    Column(modifier = Modifier.fillMaxSize().background(PanelBg)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .padding(start = 10.dp, end = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .clickable { vm.closeReport() },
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
            Text(
                text = if (comment != null) "举报评论" else "举报内容",
                color = Ink,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
        ThinDivider(color = Line)

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 900.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 20.dp)
            ) {
            // 被举报内容预览
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(CardWhite)
                    .border(1.dp, Line, RoundedCornerShape(16.dp))
                    .padding(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppTag(
                        text = if (comment != null) "评论" else "帖子",
                        background = OrangeSoft,
                        foreground = OrangeDeep
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = comment?.authorName ?: (post?.authorName ?: "未知作者"),
                        color = Ink,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = comment?.content ?: (post?.title ?: "内容已不存在"),
                    color = Ink.copy(alpha = 0.85f),
                    fontSize = 12.5.sp,
                    lineHeight = 20.sp
                )
            }

            Spacer(Modifier.height(22.dp))
            Text("请选择举报原因", color = Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(CardWhite)
                    .border(1.dp, Line, RoundedCornerShape(16.dp))
            ) {
                reportReasons.forEachIndexed { index, item ->
                    val selected = reason == item
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { reason = item }
                            .padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .border(
                                    1.5.dp,
                                    if (selected) Orange else Line,
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(Orange)
                                )
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = item,
                            color = if (selected) Ink else InkSoft,
                            fontSize = 13.5.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                    if (index != reportReasons.lastIndex) {
                        ThinDivider(color = LineSoft, modifier = Modifier.padding(start = 44.dp))
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            Text("补充说明（选填）", color = Ink, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            BasicTextField(
                value = extra,
                onValueChange = { if (it.length <= 200) extra = it },
                minLines = 3,
                maxLines = 6,
                textStyle = TextStyle(fontSize = 13.sp, lineHeight = 20.sp, color = Ink),
                cursorBrush = SolidColor(Orange),
                modifier = Modifier.fillMaxWidth(),
                decorationBox = { inner ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFFFCFBF8))
                            .border(1.dp, Line, RoundedCornerShape(14.dp))
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        if (extra.isEmpty()) {
                            Text(
                                text = "描述一下具体问题，方便我们更快核实",
                                color = InkGhost,
                                fontSize = 12.5.sp,
                                lineHeight = 19.sp
                            )
                        }
                        inner()
                    }
                }
            )

            Spacer(Modifier.height(26.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (reason != null) Orange else CreamDeep)
                    .clickable(enabled = reason != null) {
                        val chosen = reason ?: return@clickable
                        if (comment != null) {
                            vm.submitCommentReport(chosen)
                        } else {
                            vm.submitPostReport(chosen)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "提交举报",
                    color = if (reason != null) Color.White else InkFaint,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "提交后由社区管理员核实处理；恶意举报会影响账号信用。",
                color = InkGhost,
                fontSize = 11.sp,
                lineHeight = 16.sp
            )
            Spacer(Modifier.height(24.dp))
            }
        }
    }
}
