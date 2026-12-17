package com.tablet.community.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tablet.community.CommunityViewModel
import com.tablet.community.core.ME_ID
import com.tablet.community.core.PostKind
import com.tablet.community.core.ResourceItem

private enum class MarketFilter(val label: String) {
    ALL("全部资源"),
    FREE("免费领取"),
    PAID("测试支付"),
    OWNED("已购资源"),
    MINE("我发布的")
}

@Composable
fun MarketScreen(vm: CommunityViewModel) {
    val state = vm.state
    var filter by rememberSaveable { mutableStateOf(MarketFilter.ALL) }

    val all = state.resources
    val counts: Map<MarketFilter, Int> = mapOf(
        MarketFilter.ALL to all.size,
        MarketFilter.FREE to all.count { it.isFree },
        MarketFilter.PAID to all.count { !it.isFree },
        MarketFilter.OWNED to all.count { state.purchaseFor(it.id) != null },
        MarketFilter.MINE to all.count { it.authorId == ME_ID }
    )
    val filtered: List<ResourceItem> = when (filter) {
        MarketFilter.ALL -> all
        MarketFilter.FREE -> all.filter { it.isFree }
        MarketFilter.PAID -> all.filter { !it.isFree }
        MarketFilter.OWNED -> all.filter { state.purchaseFor(it.id) != null }
        MarketFilter.MINE -> all.filter { it.authorId == ME_ID }
    }.sortedByDescending { it.createdAt }

    Column(modifier = Modifier.fillMaxSize().background(Cream)) {
        MarketTopBar(vm)
        if (vm.searchQuery.isNotBlank()) {
            SearchResults(vm = vm, marketOnly = true, modifier = Modifier.weight(1f).fillMaxWidth())
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 11.dp, bottom = 3.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MarketFilter.entries.forEach { item ->
                    FilterChipPill(
                        text = item.label,
                        selected = filter == item,
                        onClick = { filter = item },
                        count = counts[item] ?: 0
                    )
                }
            }

            LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Adaptive(minSize = 260.dp),
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalItemSpacing = 12.dp
            ) {
                item(span = StaggeredGridItemSpan.FullLine, key = "market_notice") {
                    NoticeCard(
                        title = "集市测试交易说明 · 不产生真实扣款",
                        body = "标价单位为测试瓜子。预览对所有人开放；测试支付或免费领取后在本机生成测试订单、交付凭证与交付内容，并开放已购评价。真实支付需配置商户参数，当前未接入。",
                        icon = Icons.Rounded.Info,
                        background = OrangeSoft.copy(alpha = 0.8f),
                        foreground = OrangeDeep
                    )
                }
                if (filtered.isEmpty()) {
                    item(span = StaggeredGridItemSpan.FullLine, key = "market_empty_${filter.name}") {
                        MarketEmptyState(
                            filter = filter,
                            onExplore = { filter = MarketFilter.ALL },
                            onPublish = { vm.startCompose(PostKind.RESOURCE) }
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { resource ->
                        ResourceCard(vm = vm, resource = resource)
                    }
                }
            }
        }
    }
}

@Composable
private fun MarketEmptyState(filter: MarketFilter, onExplore: () -> Unit, onPublish: () -> Unit) {
    val title: String
    val body: String
    when (filter) {
        MarketFilter.MINE -> {
            title = "你还没有发布原创资源"
            body = "在发布页选择「资源」类型，填写预览要点、价格与交付内容，即可上架到内测集市。"
        }
        MarketFilter.OWNED -> {
            title = "还没有已购资源"
            body = "挑一个感兴趣的资源，免费领取或使用测试瓜子完成测试支付，交付凭证会保存在这里。"
        }
        MarketFilter.FREE -> {
            title = "暂时没有免费资源"
            body = "可以切换到「全部资源」看看，或者自己发布一个免费测试资源。"
        }
        MarketFilter.PAID -> {
            title = "暂时没有付费测试资源"
            body = "可以切换到「全部资源」看看，或者发布一个带价格的原创资源测试完整交付流程。"
        }
        MarketFilter.ALL -> {
            title = "集市里还没有资源"
            body = "发布第一个内测原创资源，体验预览、测试支付、交付与已购评价的完整闭环。"
        }
    }
    EmptyState(
        icon = Icons.Rounded.Storefront,
        title = title,
        body = body,
        action = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (filter == MarketFilter.ALL || filter == MarketFilter.MINE) {
                    PrimaryActionButton(
                        text = "发布原创资源",
                        onClick = onPublish,
                        icon = Icons.Rounded.Add,
                        height = 38.dp
                    )
                }
                if (filter != MarketFilter.ALL) {
                    SecondaryActionButton(
                        text = "查看全部资源",
                        onClick = onExplore,
                        height = 38.dp,
                        container = CardWhite
                    )
                }
            }
        }
    )
}
