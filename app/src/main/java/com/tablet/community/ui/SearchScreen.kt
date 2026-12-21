package com.tablet.community.ui

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tablet.community.CommunityViewModel
import kotlinx.coroutines.delay

/**
 * 独立搜索页：顶部返回箭头 + 圆角搜索框（自动聚焦弹键盘）+ 搜索按钮，
 * 下方未输入时展示搜索发现，输入后实时展示搜索结果。
 */
@Composable
fun SearchPage(
    vm: CommunityViewModel,
    marketOnly: Boolean = false,
    onClose: () -> Unit
) {
    val query = vm.searchQuery.trim()
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    LaunchedEffect(Unit) {
        delay(180)
        runCatching { focusRequester.requestFocus() }
        keyboard?.show()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CardWhite)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .padding(start = 6.dp, end = 18.dp),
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
                        .size(40.dp)
                        .rotate(180f)
                )
            }
            SearchField(
                value = vm.searchQuery,
                onValueChange = vm::updateSearchQuery,
                placeholder = if (marketOnly) "搜索资源、分类或作者" else "搜索帖子、话题、作者",
                modifier = Modifier.weight(1f),
                onClear = vm::clearSearch,
                focusManager = focusManager,
                containerColor = Color(0xFFF3F3F3),
                borderColor = Color.Transparent,
                height = 42.dp,
                cornerRadius = 21.dp,
                placeholderSize = 14.sp,
                focusRequester = focusRequester
            )
            Spacer(Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(18.dp))
                    .noRippleClickable {
                        focusManager.clearFocus()
                        keyboard?.hide()
                    }
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "搜索",
                    color = Orange,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        ThinDivider(color = Color(0xFFEFEDE8))

        if (query.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                Text(
                    text = if (marketOnly) "搜索商店" else "搜索发现",
                    color = Ink,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(12.dp))
                if (marketOnly) {
                    SuggestionRow(vm, listOf("横屏", "模板", "笔记", "调色", "Compose"))
                } else {
                    SuggestionRow(vm)
                }
            }
        } else {
            SearchResults(
                vm = vm,
                marketOnly = marketOnly,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            )
        }
    }
}