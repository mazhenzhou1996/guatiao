package com.tablet.community.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tablet.community.CommunityViewModel
import com.tablet.community.core.DiscoverTab
import com.tablet.community.core.HomeTab

@Composable
fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    onClear: () -> Unit = { onValueChange("") },
    focusManager: FocusManager? = null,
    containerColor: Color = CardWhite,
    borderColor: Color = Line,
    height: Dp = 38.dp,
    cornerRadius: Dp = 13.dp,
    placeholderSize: TextUnit = 12.sp,
    focusRequester: FocusRequester? = null
) {
    val fm = focusManager ?: LocalFocusManager.current
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = if (focusRequester != null) modifier.focusRequester(focusRequester) else modifier,
        singleLine = true,
        textStyle = TextStyle(fontSize = 13.sp, color = Ink, fontWeight = FontWeight.Medium),
        cursorBrush = SolidColor(Orange),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { fm.clearFocus() }),
        decorationBox = { inner ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(height)
                    .clip(RoundedCornerShape(cornerRadius))
                    .background(containerColor)
                    .border(
                        1.dp,
                        if (value.isNotEmpty()) Orange.copy(alpha = 0.55f) else borderColor,
                        RoundedCornerShape(cornerRadius)
                    )
                    .padding(horizontal = 13.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = if (value.isNotEmpty()) Orange else InkFaint,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(Modifier.width(7.dp))
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            color = InkFaint,
                            fontSize = placeholderSize,
                            maxLines = 1
                        )
                    }
                    inner()
                }
                if (value.isNotEmpty()) {
                    Spacer(Modifier.width(4.dp))
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .noRippleClickable { onClear() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "清空搜索",
                            tint = InkFaint,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    )
}

@Composable
fun HomeTopBar(
    vm: CommunityViewModel,
    showSubtabs: Boolean = true,
    onSearchClick: () -> Unit = {}
) {
    Column(modifier = Modifier.fillMaxWidth().background(CardWhite)) {
        // 顶栏：关注 / 发现 / 视频 整组水平居中，搜索框保持右侧；高度压窄。
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .padding(horizontal = 28.dp)
        ) {
            val searchWidth: Dp = if (maxWidth < 860.dp) 220.dp else 280.dp
            Row(
                modifier = Modifier.align(Alignment.Center),
                horizontalArrangement = Arrangement.spacedBy(32.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HomeTab.entries.forEach { tab ->
                    val selected = vm.homeTab == tab
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .noRippleClickable {
                                if (tab == HomeTab.COMMUNITY) {
                                    vm.openCommunityHome()
                                } else {
                                    vm.selectHomeTab(tab)
                                }
                            }
                            .padding(horizontal = 2.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tab.label,
                            color = if (selected) Ink else InkSoft,
                            fontSize = if (selected) 19.sp else 17.sp,
                            lineHeight = 26.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
            // 搜索按钮：纯放大镜图标，点击后进入独立搜索页
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(40.dp)
                    .clip(CircleShape)
                    .noRippleClickable { onSearchClick() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "搜索",
                    tint = Ink,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // 细线隔开顶栏与二级标签（社区频道不需要这条灰线）。
        if (vm.homeTab != HomeTab.COMMUNITY) {
            ThinDivider(color = Color(0xFFEFEDE8))
        }

        // 二级标签：推荐 / 热点 / 吃瓜 / 资源，靠左排列；列表上滑后整行收起。
        AnimatedVisibility(
            visible = showSubtabs && vm.homeTab == HomeTab.DISCOVER,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(modifier = Modifier.fillMaxWidth().background(CardWhite)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .padding(horizontal = 28.dp),
                    horizontalArrangement = Arrangement.spacedBy(32.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DiscoverTab.entries.forEach { tab ->
                        val selected = vm.homeTab == HomeTab.DISCOVER && vm.discoverTab == tab
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .noRippleClickable {
                                    if (vm.homeTab != HomeTab.DISCOVER) {
                                        vm.selectHomeTab(HomeTab.DISCOVER)
                                    }
                                    vm.selectDiscoverTab(tab)
                                }
                                .padding(horizontal = 2.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tab.label,
                                color = if (selected) Ink else InkSoft,
                                fontSize = if (selected) 19.sp else 17.sp,
                                lineHeight = 26.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MarketTopBar(vm: CommunityViewModel) {
    Column(modifier = Modifier.fillMaxWidth().background(Cream)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .padding(start = 20.dp, end = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "商店",
                        color = Ink,
                        fontSize = 22.sp,
                        lineHeight = 28.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(8.dp))
                    TestBadge("原创资源 · 测试支付")
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "免费预览 · 测试支付 · 测试交付凭证 · 已购评价",
                    color = InkFaint,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    maxLines = 1
                )
            }
            Spacer(Modifier.width(12.dp))
            SearchField(
                value = vm.searchQuery,
                onValueChange = vm::updateSearchQuery,
                placeholder = "搜索资源、分类或作者",
                modifier = Modifier.width(238.dp),
                onClear = vm::clearSearch
            )
        }
        ThinDivider(color = Line)
    }
}
